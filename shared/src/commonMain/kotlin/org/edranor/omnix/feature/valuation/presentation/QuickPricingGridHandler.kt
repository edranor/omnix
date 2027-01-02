/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.valuation.presentation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * Bundled query parameters for loading Quick-Pricing Grid reference items.
 */
internal data class QuickPricingSearchRequest(
    val query: String,
    val categoryId: String?,
    val countryId: String?,
    val countries: List<CountryModel>,
    val fallbackAll: List<ReferenceItemModel>,
    val limit: Long = DEFAULT_QUICK_PRICING_LIMIT,
)

private const val DEFAULT_QUICK_PRICING_LIMIT = 2000L

/**
 * Delegate encapsulating Quick-Pricing Grid search, filter/draft state updates, and in-place
 * catalog baseline persistence for [ValuationToolsViewModel].
 */
class QuickPricingGridHandler internal constructor(
    private val scope: CoroutineScope,
    private val stateFlow: MutableStateFlow<ValuationToolsUiState>,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val valuationRepository: ValuationRepository,
    private val settingsRepository: SettingsRepository?,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onRefreshBaselinesInPlace: suspend (clearedDraftKeys: Set<String>, message: String) -> Unit,
) {
    private var searchJob: Job? = null
    private var lastAppliedInitialCategoryId: String? = null

    /** Cancels any in-flight Quick-Pricing search coroutine. */
    fun cancel() {
        searchJob?.cancel()
    }

    /** Syncs the Quick-Pricing Grid category filter when the host's active [categoryId] changes. */
    fun applyInitialCategory(categoryId: String?) {
        val cleanId = categoryId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (lastAppliedInitialCategoryId == cleanId) return
        lastAppliedInitialCategoryId = cleanId
        if (stateFlow.value.quickPricingCategoryId == cleanId) return
        updateSearch(
            query = stateFlow.value.quickPricingQuery,
            categoryId = cleanId,
            countryId = stateFlow.value.quickPricingCountryId,
        )
    }

    /** Executes a Catalog-style dynamic search query for the Quick-Pricing Grid. */
    fun updateSearch(
        query: String,
        categoryId: String? = stateFlow.value.quickPricingCategoryId,
        countryId: String? = stateFlow.value.quickPricingCountryId,
    ) {
        searchJob?.cancel()
        stateFlow.update {
            it.copy(
                quickPricingQuery = query,
                quickPricingCategoryId = categoryId,
                quickPricingCountryId = countryId,
                isSearchingQuickPricing = true,
            )
        }
        searchJob =
            scope.launch {
                try {
                    val current = stateFlow.value
                    val (results, total) =
                        withContext(ioDispatcher) {
                            loadSearchResults(
                                QuickPricingSearchRequest(
                                    query = query,
                                    categoryId = categoryId,
                                    countryId = countryId,
                                    countries = current.countries,
                                    fallbackAll = current.referenceItems,
                                ),
                            )
                        }
                    stateFlow.update {
                        it.copy(
                            quickPricingResults = results,
                            quickPricingTotalCount = total,
                            isSearchingQuickPricing = false,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    OmnixLogger.e("QuickPricingGridHandler", "Quick pricing search failed: ${e.message}", e)
                    stateFlow.update {
                        it.copy(
                            isSearchingQuickPricing = false,
                            statusMessage = "Search failed: ${e.message ?: "Unknown error"}",
                        )
                    }
                }
            }
    }

    /** Loads matching Quick-Pricing reference items and total count for [request]. */
    internal suspend fun loadSearchResults(request: QuickPricingSearchRequest): Pair<List<ReferenceItemModel>, Long> {
        val effectiveQuery = buildEffectiveQuickPricingQuery(request.query, request.countryId, request.countries)
        if (effectiveQuery.isBlank() && request.categoryId == null) {
            return request.fallbackAll to request.fallbackAll.size.toLong()
        }
        val found =
            referenceItemsRepository
                .searchReferenceItemsPaged(
                    query = effectiveQuery,
                    limit = request.limit,
                    offset = 0L,
                    categoryId = request.categoryId,
                ).firstOrNull()
                .orEmpty()
        val count =
            referenceItemsRepository
                .searchReferenceItemsCount(query = effectiveQuery, categoryId = request.categoryId)
                .firstOrNull() ?: found.size.toLong()
        return found to count
    }

    /** Returns autocomplete value suggestions for [field] in the Quick-Pricing Search Builder dialog. */
    suspend fun fetchSuggestions(
        field: String,
        prefix: String,
    ): List<String> =
        referenceItemsRepository.getFieldSuggestions(
            field = field,
            query = prefix,
            categoryId = stateFlow.value.quickPricingCategoryId,
        )

    /** Returns live match count for [query] in the Quick-Pricing Search Builder dialog. */
    suspend fun fetchMatchCount(query: String): Long {
        val current = stateFlow.value
        val effective = buildEffectiveQuickPricingQuery(query, current.quickPricingCountryId, current.countries)
        return referenceItemsRepository
            .searchReferenceItemsCount(
                query = effective,
                categoryId = current.quickPricingCategoryId,
            ).firstOrNull() ?: 0L
    }

    /** Updates persistent Quick-Pricing Grid selections or unsaved draft values. */
    fun updateGrid(transform: (QuickPricingGridState) -> QuickPricingGridState) {
        val currentState = stateFlow.value
        val previous = currentState.quickPricingGrid
        var updated = transform(previous)
        if (updated.selectedPublisherId != previous.selectedPublisherId &&
            updated.selectedEditionYear == previous.selectedEditionYear
        ) {
            val settingsDefaultYear =
                settingsRepository
                    ?.getSetting(BaselineImportPreferences.KEY_DEFAULT_EDITION_YEAR)
                    ?.trim()
                    ?.toIntOrNull()
            val cascadeYear =
                ValuationPreferencesStore.resolveDefaultEditionYear(
                    publisherId = updated.selectedPublisherId,
                    categoryId = currentState.quickPricingCategoryId,
                    countryId = currentState.quickPricingCountryId,
                    publishers = currentState.publishers,
                    categories = currentState.categories,
                    countryDefaultCatalogs = currentState.countryDefaultCatalogs,
                    settingsDefaultYear = settingsDefaultYear,
                    fallbackYear = currentState.currentYear,
                )
            updated = updated.copy(selectedEditionYear = cascadeYear, editionYearInitialized = true)
        }
        stateFlow.update { it.copy(quickPricingGrid = updated) }
        ValuationPreferencesStore.persistQuickPricingSelections(settingsRepository, previous, updated)
    }

    /** Saves a single state-based catalog baseline in place without resetting scroll. */
    fun saveBaseline(
        referenceItemId: String,
        marketState: String,
        catalogValue: Double,
        currencyCode: String,
        catalogSource: String,
    ) {
        saveBaselinesBatch(
            listOf(
                CatalogBaselineModel(
                    referenceItemId = referenceItemId,
                    marketState = marketState,
                    catalogValue = catalogValue,
                    currencyCode = currencyCode,
                    catalogSource = catalogSource,
                ),
            ),
        )
    }

    /** Saves one or more state-based catalog baselines in place and updates previews silently. */
    fun saveBaselinesBatch(baselines: List<CatalogBaselineModel>) {
        if (baselines.isEmpty()) return
        scope.launch {
            try {
                withContext(ioDispatcher) {
                    baselines.forEach { valuationRepository.saveCatalogBaseline(it) }
                }
                val msg =
                    if (baselines.size == 1) {
                        val b = baselines.first()
                        "Saved baseline (${b.catalogSource}) for ${b.marketState}."
                    } else {
                        "Saved ${baselines.size} catalog baselines."
                    }
                onRefreshBaselinesInPlace(
                    baselines.map { quickPricingDraftKey(it.referenceItemId, it.marketState) }.toSet(),
                    msg,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("QuickPricingGridHandler", "Failed to save catalog baseline(s): ${e.message}", e)
                stateFlow.update {
                    it.copy(statusMessage = "Failed to save baseline: ${e.message ?: "Unknown error"}")
                }
            }
        }
    }

    /** Deletes a catalog baseline in place without resetting scroll or triggering a full reload. */
    fun deleteBaseline(
        baselineId: String,
        referenceItemId: String,
        marketState: String,
    ) {
        scope.launch {
            try {
                withContext(ioDispatcher) {
                    valuationRepository.deleteCatalogBaseline(baselineId)
                }
                onRefreshBaselinesInPlace(
                    setOf(quickPricingDraftKey(referenceItemId, marketState)),
                    "Deleted catalog baseline.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("QuickPricingGridHandler", "Failed to delete catalog baseline: ${e.message}", e)
                stateFlow.update {
                    it.copy(statusMessage = "Failed to delete baseline: ${e.message ?: "Unknown error"}")
                }
            }
        }
    }
}

internal fun buildEffectiveQuickPricingQuery(
    query: String,
    countryId: String?,
    countries: List<CountryModel>,
): String {
    val trimmed = query.trim()
    val countryName = countryId?.let { id -> countries.firstOrNull { it.id == id }?.name }?.trim()
    if (countryName.isNullOrBlank()) return trimmed
    val escapedCountry = countryName.replace("\"", "\\\"")
    val countryClause = "country = \"$escapedCountry\""
    return if (trimmed.isBlank()) countryClause else "$countryClause AND ($trimmed)"
}

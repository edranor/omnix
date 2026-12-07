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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.valuation.domain.BatchRulePreviewItem
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.QuickPricingSort
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * Persistent UI selections and unsaved price drafts for the Quick-Pricing Grid tab, preserved across tab switches.
 */
data class QuickPricingGridState(
    val ownedOnly: Boolean = false,
    val missingBaselineOnly: Boolean = false,
    val sortBy: QuickPricingSort = QuickPricingSort.CATALOG_CODE,
    val targetState: String = ValuationTriageEngine.DEFAULT_MARKET_STATE,
    val selectedPublisherId: String? = null,
    val selectedEditionYear: Int? = null,
    val editionYearInitialized: Boolean = false,
    val selectedCurrencyCode: String? = null,
    val draftValues: Map<String, String> = emptyMap(),
)

/**
 * Immutable UI state for the Valuation Workbench tools screen (Triage, Rules & Batch Apply, Quick-Pricing Grid).
 */
data class ValuationToolsUiState(
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val categories: List<CategoryModel> = emptyList(),
    val countries: List<CountryModel> = emptyList(),
    val publishers: List<PublisherModel> = emptyList(),
    val currencies: List<CurrencyModel> = emptyList(),
    val baseCurrency: String = "USD",
    val currentYear: Int = 2026,
    val rules: List<ValuationRuleModel> = emptyList(),
    val spotRates: List<MetalSpotRateModel> = emptyList(),
    val referenceItems: List<ReferenceItemModel> = emptyList(),
    val ownedReferenceItemIds: Set<String> = emptySet(),
    val baselinesByRefId: Map<String, List<CatalogBaselineModel>> = emptyMap(),
    val quickPricingQuery: String = "",
    val quickPricingCategoryId: String? = null,
    val quickPricingCountryId: String? = null,
    val quickPricingResults: List<ReferenceItemModel> = emptyList(),
    val quickPricingTotalCount: Long = 0L,
    val isSearchingQuickPricing: Boolean = false,
    val quickPricingGrid: QuickPricingGridState = QuickPricingGridState(),
    val triageItems: List<TriageItem> = emptyList(),
    val batchPreviewItems: List<BatchRulePreviewItem> = emptyList(),
    val protectedStorefrontCount: Int = 0,
)

/**
 * ViewModel powering `Tools > Valuation Workbench` (80/20 Triage Queue, Rules & Batch Apply, and Quick-Pricing Grid).
 */
@Suppress("LongParameterList")
class ValuationToolsViewModel(
    private val valuationRepository: ValuationRepository,
    private val inventoryRepository: InventoryRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val publishersRepository: PublishersRepository? = null,
    private val imageRepository: ImageRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ValuationToolsUiState())
    val state: StateFlow<ValuationToolsUiState> = _state.asStateFlow()

    private var cachedInventory: List<InventoryItemModel> = emptyList()
    private var cachedProtectedIds: Set<String> = emptySet()
    private var quickPricingSearchJob: Job? = null

    init {
        refresh()
    }

    /** Reloads inventory, reference items, baselines, rules, spot rates, and Storefront protections. */
    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, statusMessage = null) }
            val categories = categoriesRepository.getAllCategories().firstOrNull().orEmpty()
            val countries = countriesRepository.getAllCountries().firstOrNull().orEmpty()
            val allPublishers = publishersRepository?.getAllPublishers()?.firstOrNull().orEmpty()
            val pricingPublishers = allPublishers.filter { it.isPricingCatalog }.ifEmpty { allPublishers }
            val currencies = currenciesRepository?.getAllCurrencies()?.firstOrNull().orEmpty()
            val baseCurrency = currencies.firstOrNull { it.isBase }?.code ?: currencies.firstOrNull()?.code ?: DEFAULT_CURRENCY
            val rules = valuationRepository.getAllValuationRules().firstOrNull().orEmpty()
            val spotRates = valuationRepository.getAllMetalSpotRates().firstOrNull().orEmpty()
            val baselines = valuationRepository.getAllCatalogBaselines().firstOrNull().orEmpty()
            val inventory = inventoryRepository.getAllInventoryItems().firstOrNull().orEmpty()
            val protectedIds = valuationRepository.getProtectedStorefrontInventoryIds()

            // Load reference items across all categories (bounded for responsive UI)
            val allRefs = mutableListOf<ReferenceItemModel>()
            for (cat in categories) {
                val catItems =
                    referenceItemsRepository
                        .getReferenceItemsPaged(limit = CATEGORY_REFERENCE_LOAD_LIMIT, offset = 0L, categoryId = cat.id)
                        .firstOrNull()
                        .orEmpty()
                allRefs.addAll(catItems)
            }
            val refMap = allRefs.associateBy { it.id }
            val baselinesByRef = baselines.groupBy { it.referenceItemId }
            val ratesToBase = currencies.associate { it.code.uppercase() to it.rateToBase }

            cachedInventory = inventory
            cachedProtectedIds = protectedIds
            val ownedRefIds =
                inventory
                    .asSequence()
                    .filter { it.status in OWNED_STATUSES }
                    .mapNotNull { it.referenceItemId }
                    .toSet()

            val todayIso = valuationRepository.getCurrentUtcDate()
            val resolvedYear = todayIso.take(4).toIntOrNull() ?: DEFAULT_FALLBACK_YEAR
            val triage =
                ValuationTriageEngine.evaluateTriage(
                    inventoryItems = inventory,
                    referenceItemsById = refMap,
                    spotRates = spotRates,
                    ratesToBase = ratesToBase,
                    baseCurrency = baseCurrency,
                    todayIso = todayIso,
                )
            val preview = computeBatchPreview(refMap, baselinesByRef, rules, currencies, baseCurrency)

            val (qpResults, qpCount) =
                loadQuickPricingResults(
                    query = _state.value.quickPricingQuery,
                    categoryId = _state.value.quickPricingCategoryId,
                    countryId = _state.value.quickPricingCountryId,
                    countries = countries,
                    fallbackAll = allRefs,
                )

            val sortedPublishers = pricingPublishers.sortedBy { it.name.lowercase() }
            _state.update {
                it.copy(
                    isLoading = false,
                    categories = categories,
                    countries = countries,
                    publishers = sortedPublishers,
                    currencies = currencies,
                    baseCurrency = baseCurrency,
                    currentYear = resolvedYear,
                    rules = rules,
                    spotRates = spotRates,
                    referenceItems = allRefs,
                    ownedReferenceItemIds = ownedRefIds,
                    baselinesByRefId = baselinesByRef,
                    quickPricingResults = qpResults,
                    quickPricingTotalCount = qpCount,
                    isSearchingQuickPricing = false,
                    quickPricingGrid = resolveQuickPricingDefaults(it.quickPricingGrid, sortedPublishers, baseCurrency, resolvedYear),
                    triageItems = triage,
                    batchPreviewItems = preview,
                    protectedStorefrontCount = protectedIds.size,
                )
            }
        }
    }

    /** Executes a Catalog-style dynamic search query for the Quick-Pricing Grid. */
    fun updateQuickPricingSearch(
        query: String,
        categoryId: String? = _state.value.quickPricingCategoryId,
        countryId: String? = _state.value.quickPricingCountryId,
    ) {
        quickPricingSearchJob?.cancel()
        _state.update {
            it.copy(
                quickPricingQuery = query,
                quickPricingCategoryId = categoryId,
                quickPricingCountryId = countryId,
                isSearchingQuickPricing = true,
            )
        }
        quickPricingSearchJob =
            viewModelScope.launch {
                val (results, total) =
                    loadQuickPricingResults(
                        query = query,
                        categoryId = categoryId,
                        countryId = countryId,
                        countries = _state.value.countries,
                        fallbackAll = _state.value.referenceItems,
                    )
                _state.update {
                    it.copy(
                        quickPricingResults = results,
                        quickPricingTotalCount = total,
                        isSearchingQuickPricing = false,
                    )
                }
            }
    }

    private suspend fun loadQuickPricingResults(
        query: String,
        categoryId: String?,
        countryId: String?,
        countries: List<CountryModel>,
        fallbackAll: List<ReferenceItemModel>,
    ): Pair<List<ReferenceItemModel>, Long> {
        val effectiveQuery = buildEffectiveQuickPricingQuery(query, countryId, countries)
        if (effectiveQuery.isBlank() && categoryId == null) {
            return fallbackAll to fallbackAll.size.toLong()
        }
        val found =
            referenceItemsRepository
                .searchReferenceItemsPaged(
                    query = effectiveQuery,
                    limit = QUICK_PRICING_LIMIT,
                    offset = 0L,
                    categoryId = categoryId,
                ).firstOrNull()
                .orEmpty()
        val count =
            referenceItemsRepository
                .searchReferenceItemsCount(query = effectiveQuery, categoryId = categoryId)
                .firstOrNull() ?: found.size.toLong()
        return found to count
    }

    private fun buildEffectiveQuickPricingQuery(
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

    /** Returns autocomplete value suggestions for [field] in the Quick-Pricing Search Builder dialog. */
    suspend fun fetchQuickPricingSuggestions(
        field: String,
        prefix: String,
    ): List<String> =
        referenceItemsRepository.getFieldSuggestions(
            field = field,
            query = prefix,
            categoryId = _state.value.quickPricingCategoryId,
        )

    /** Returns live match count for [query] in the Quick-Pricing Search Builder dialog. */
    suspend fun fetchQuickPricingMatchCount(query: String): Long {
        val effective = buildEffectiveQuickPricingQuery(query, _state.value.quickPricingCountryId, _state.value.countries)
        return referenceItemsRepository
            .searchReferenceItemsCount(
                query = effective,
                categoryId = _state.value.quickPricingCategoryId,
            ).firstOrNull() ?: 0L
    }

    /** Saves or updates a realization % or bulk-floor valuation rule and recomputes previews. */
    fun saveRule(rule: ValuationRuleModel) {
        viewModelScope.launch {
            valuationRepository.saveValuationRule(rule)
            refresh()
        }
    }

    /** Deletes a valuation rule by [id] and recomputes previews. */
    fun deleteRule(id: String) {
        viewModelScope.launch {
            valuationRepository.deleteValuationRule(id)
            refresh()
        }
    }

    /** Applies all applicable previewed batch rule updates (automatically skipping locked and Storefront-protected items). */
    fun applyBatchPreview(selectedInventoryIds: Set<String>? = null) {
        viewModelScope.launch {
            val targets =
                _state.value.batchPreviewItems.filter { item ->
                    item.isApplicable && (selectedInventoryIds == null || item.inventoryItemId in selectedInventoryIds)
                }
            var applied = 0
            for (row in targets) {
                val newVal = row.newValue ?: continue
                val basis = row.basis ?: continue
                valuationRepository.applyInventoryValuation(
                    inventoryItemId = row.inventoryItemId,
                    value = newVal,
                    currencyCode = row.currencyCode,
                    basis = basis,
                    reviewedAt = "",
                    locked = false,
                    notes = "Batch rule: ${row.ruleName.orEmpty()}",
                    recordHistory = true,
                )
                applied++
            }
            _state.update { it.copy(statusMessage = "Updated $applied item(s) via valuation rules.") }
            refresh()
        }
    }

    /** Applies the calculated melt floor directly to a `BELOW_MELT` triage item, preserving its lock state. */
    fun applyMeltFloorToItem(item: TriageItem) {
        val floor = item.suggestedFloorValue ?: return
        val existingLocked = cachedInventory.firstOrNull { it.id == item.inventoryItemId }?.valuationLocked ?: false
        viewModelScope.launch {
            valuationRepository.applyInventoryValuation(
                inventoryItemId = item.inventoryItemId,
                value = floor,
                currencyCode = item.currencyCode,
                basis = ValuationBasis.MELT_FLOOR,
                reviewedAt = "",
                locked = existingLocked,
                notes = item.reason,
                recordHistory = true,
            )
            _state.update { it.copy(statusMessage = "Applied melt floor (${item.currencyCode} $floor) to ${item.title}.") }
            refresh()
        }
    }

    /** Saves a state-based catalog baseline in place without resetting scroll or triggering a full reload. */
    fun saveQuickBaseline(
        referenceItemId: String,
        marketState: String,
        catalogValue: Double,
        currencyCode: String,
        catalogSource: String,
    ) {
        saveQuickBaselinesBatch(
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

    /** Loads an image blob from local/database storage for reference item thumbnails. */
    suspend fun loadImageBlob(id: String): ByteArray? = imageRepository?.getImageBlob(id)

    /** Saves one or more state-based catalog baselines in place and updates batch previews silently. */
    fun saveQuickBaselinesBatch(baselines: List<CatalogBaselineModel>) {
        if (baselines.isEmpty()) return
        viewModelScope.launch {
            baselines.forEach { valuationRepository.saveCatalogBaseline(it) }
            val msg =
                if (baselines.size == 1) {
                    val b = baselines.first()
                    "Saved baseline (${b.catalogSource}) for ${b.marketState}."
                } else {
                    "Saved ${baselines.size} catalog baselines."
                }
            refreshBaselinesInPlace(
                clearedDraftRefIds = baselines.map { it.referenceItemId }.toSet(),
                message = msg,
            )
        }
    }

    /** Deletes a catalog baseline in place without resetting scroll or triggering a full reload. */
    fun deleteQuickBaseline(
        baselineId: String,
        referenceItemId: String,
    ) {
        viewModelScope.launch {
            valuationRepository.deleteCatalogBaseline(baselineId)
            refreshBaselinesInPlace(
                clearedDraftRefIds = setOf(referenceItemId),
                message = "Deleted catalog baseline.",
            )
        }
    }

    private suspend fun refreshBaselinesInPlace(
        clearedDraftRefIds: Set<String>,
        message: String,
    ) {
        val updatedBaselines = valuationRepository.getAllCatalogBaselines().firstOrNull().orEmpty()
        val updatedByRef = updatedBaselines.groupBy { it.referenceItemId }
        val currentState = _state.value
        val refMap = (currentState.referenceItems + currentState.quickPricingResults).associateBy { it.id }
        val updatedPreview =
            computeBatchPreview(
                referenceItemsById = refMap,
                baselinesByRefId = updatedByRef,
                rules = currentState.rules,
                currencies = currentState.currencies,
                baseCurrency = currentState.baseCurrency,
            )
        _state.update {
            it.copy(
                baselinesByRefId = updatedByRef,
                batchPreviewItems = updatedPreview,
                quickPricingGrid = it.quickPricingGrid.copy(draftValues = it.quickPricingGrid.draftValues - clearedDraftRefIds),
                statusMessage = message,
            )
        }
    }

    /** Updates persistent Quick-Pricing Grid selections or unsaved draft values. */
    fun updateQuickPricingGrid(transform: (QuickPricingGridState) -> QuickPricingGridState) {
        _state.update { it.copy(quickPricingGrid = transform(it.quickPricingGrid)) }
    }

    private fun resolveQuickPricingDefaults(
        current: QuickPricingGridState,
        publishers: List<PublisherModel>,
        baseCurrency: String,
        currentYear: Int,
    ): QuickPricingGridState =
        current.copy(
            selectedPublisherId = current.selectedPublisherId ?: publishers.firstOrNull()?.id,
            selectedEditionYear = if (current.editionYearInitialized) current.selectedEditionYear else currentYear,
            editionYearInitialized = true,
            selectedCurrencyCode = current.selectedCurrencyCode ?: baseCurrency,
        )

    /** Clears the transient status banner message. */
    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    private fun computeBatchPreview(
        referenceItemsById: Map<String, ReferenceItemModel>,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
        rules: List<ValuationRuleModel>,
        currencies: List<CurrencyModel>,
        baseCurrency: String,
    ): List<BatchRulePreviewItem> =
        ValuationTriageEngine.previewBatchRules(
            inventoryItems = cachedInventory,
            referenceItemsById = referenceItemsById,
            baselinesByRefId = baselinesByRefId,
            rules = rules,
            ratesToBase = currencies.associate { it.code.uppercase() to it.rateToBase },
            baseCurrency = baseCurrency,
            protectedStorefrontInventoryIds = cachedProtectedIds,
        )

    companion object {
        private const val QUICK_PRICING_LIMIT = 2000L
        private const val CATEGORY_REFERENCE_LOAD_LIMIT = 2000L
        private const val DEFAULT_CURRENCY = "USD"
        private const val DEFAULT_FALLBACK_YEAR = 2026
        private val OWNED_STATUSES =
            setOf(
                InventoryStatus.OWNED,
                InventoryStatus.FOR_SALE,
                InventoryStatus.IN_TRANSIT,
            )
    }
}

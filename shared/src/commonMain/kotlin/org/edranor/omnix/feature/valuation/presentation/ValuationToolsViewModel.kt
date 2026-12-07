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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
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
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * Immutable UI state for the Valuation Workbench tools screen (Triage, Rules & Batch Apply, Quick-Pricing Grid).
 */
data class ValuationToolsUiState(
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val categories: List<CategoryModel> = emptyList(),
    val countries: List<CountryModel> = emptyList(),
    val currencies: List<CurrencyModel> = emptyList(),
    val baseCurrency: String = "USD",
    val rules: List<ValuationRuleModel> = emptyList(),
    val spotRates: List<MetalSpotRateModel> = emptyList(),
    val referenceItems: List<ReferenceItemModel> = emptyList(),
    val ownedReferenceItemIds: Set<String> = emptySet(),
    val baselinesByRefId: Map<String, List<CatalogBaselineModel>> = emptyMap(),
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
) : ViewModel() {
    private val _state = MutableStateFlow(ValuationToolsUiState())
    val state: StateFlow<ValuationToolsUiState> = _state.asStateFlow()

    private var cachedInventory: List<InventoryItemModel> = emptyList()

    init {
        refresh()
    }

    /** Reloads inventory, reference items, baselines, rules, spot rates, and Storefront protections. */
    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, statusMessage = null) }
            val categories = categoriesRepository.getAllCategories().firstOrNull().orEmpty()
            val countries = countriesRepository.getAllCountries().firstOrNull().orEmpty()
            val currencies = currenciesRepository?.getAllCurrencies()?.firstOrNull().orEmpty()
            val baseCurrency = currencies.firstOrNull { it.isBase }?.code ?: currencies.firstOrNull()?.code ?: "USD"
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
                        .getReferenceItemsPaged(limit = 2000L, offset = 0L, categoryId = cat.id)
                        .firstOrNull()
                        .orEmpty()
                allRefs.addAll(catItems)
            }
            val refMap = allRefs.associateBy { it.id }
            val baselinesByRef = baselines.groupBy { it.referenceItemId }
            val ratesToBase = currencies.associate { it.code.uppercase() to it.rateToBase }

            cachedInventory = inventory
            val ownedStatuses =
                setOf(
                    org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                    org.edranor.omnix.feature.inventory.domain.InventoryStatus.IN_TRANSIT,
                )
            val ownedRefIds =
                inventory
                    .asSequence()
                    .filter { it.status in ownedStatuses }
                    .mapNotNull { it.referenceItemId }
                    .toSet()

            val todayIso = valuationRepository.getCurrentUtcDate()
            val triage =
                ValuationTriageEngine.evaluateTriage(
                    inventoryItems = inventory,
                    referenceItemsById = refMap,
                    spotRates = spotRates,
                    ratesToBase = ratesToBase,
                    baseCurrency = baseCurrency,
                    todayIso = todayIso,
                )
            val preview =
                ValuationTriageEngine.previewBatchRules(
                    inventoryItems = inventory,
                    referenceItemsById = refMap,
                    baselinesByRefId = baselinesByRef,
                    rules = rules,
                    ratesToBase = ratesToBase,
                    baseCurrency = baseCurrency,
                    protectedStorefrontInventoryIds = protectedIds,
                )

            _state.update {
                it.copy(
                    isLoading = false,
                    categories = categories,
                    countries = countries,
                    currencies = currencies,
                    baseCurrency = baseCurrency,
                    rules = rules,
                    spotRates = spotRates,
                    referenceItems = allRefs,
                    ownedReferenceItemIds = ownedRefIds,
                    baselinesByRefId = baselinesByRef,
                    triageItems = triage,
                    batchPreviewItems = preview,
                    protectedStorefrontCount = protectedIds.size,
                )
            }
        }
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

    /** Saves a state-based catalog baseline from the inline Quick-Pricing Grid. */
    fun saveQuickBaseline(
        referenceItemId: String,
        marketState: String,
        catalogValue: Double,
        currencyCode: String,
        catalogSource: String,
    ) {
        viewModelScope.launch {
            valuationRepository.saveCatalogBaseline(
                CatalogBaselineModel(
                    referenceItemId = referenceItemId,
                    marketState = marketState,
                    catalogValue = catalogValue,
                    currencyCode = currencyCode,
                    catalogSource = catalogSource,
                ),
            )
            _state.update { it.copy(statusMessage = "Saved baseline ($catalogSource) for $marketState.") }
            refresh()
        }
    }

    /** Clears the transient status banner message. */
    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }
}

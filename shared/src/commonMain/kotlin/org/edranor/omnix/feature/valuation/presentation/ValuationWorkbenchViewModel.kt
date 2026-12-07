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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.valuation.data.MetalSpotRateService
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.InventoryValuationHistoryModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * Immutable UI state for [ValuationWorkbenchViewModel].
 */
data class ValuationWorkbenchUiState(
    val referenceItemId: String? = null,
    val inventoryItemId: String? = null,
    val marketComps: List<MarketCompModel> = emptyList(),
    val catalogBaselines: List<CatalogBaselineModel> = emptyList(),
    val valuationRules: List<ValuationRuleModel> = emptyList(),
    val metalSpotRates: List<MetalSpotRateModel> = emptyList(),
    val valuationHistory: List<InventoryValuationHistoryModel> = emptyList(),
    val currencies: List<CurrencyModel> = emptyList(),
    val baseCurrency: String = "USD",
    val spotMetalRatesUrl: String = SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL,
    val isFetchingSpotRates: Boolean = false,
    val spotRateFetchMessage: String? = null,
    val spotRateFetchIsError: Boolean = false,
) {
    val ratesToBase: Map<String, Double>
        get() = currencies.associate { it.code.uppercase() to it.rateToBase }
}

/**
 * ViewModel backing the Collector-Assisted Valuation Workbench UI (both Reference Inspector
 * and Inventory Financial Editor Assisted Value Picker).
 */
class ValuationWorkbenchViewModel(
    private val valuationRepository: ValuationRepository,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val metalSpotRateService: MetalSpotRateService? = null,
    private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ValuationWorkbenchUiState())
    val state: StateFlow<ValuationWorkbenchUiState> = _state.asStateFlow()

    private var refJob: Job? = null
    private var invJob: Job? = null

    init {
        viewModelScope.launch {
            valuationRepository.getAllValuationRules().collect { rules ->
                _state.update { it.copy(valuationRules = rules) }
            }
        }
        viewModelScope.launch {
            valuationRepository.getAllMetalSpotRates().collect { rates ->
                _state.update { it.copy(metalSpotRates = rates) }
            }
        }
        if (currenciesRepository != null) {
            viewModelScope.launch {
                currenciesRepository.getAllCurrencies().collect { currencies ->
                    val base = currencies.firstOrNull { it.isBase }?.code ?: currencies.firstOrNull()?.code ?: "USD"
                    _state.update { it.copy(currencies = currencies, baseCurrency = base) }
                }
            }
        }
        if (settingsRepository != null) {
            viewModelScope.launch {
                settingsRepository.spotMetalRatesUrl.collect { url ->
                    _state.update { it.copy(spotMetalRatesUrl = url) }
                }
            }
        }
    }

    /** Binds the workbench to observe comps and baselines for [referenceItemId]. */
    fun bindReferenceItem(referenceItemId: String) {
        if (_state.value.referenceItemId == referenceItemId && refJob?.isActive == true) return
        refJob?.cancel()
        _state.update { it.copy(referenceItemId = referenceItemId, marketComps = emptyList(), catalogBaselines = emptyList()) }
        refJob =
            viewModelScope.launch {
                launch {
                    valuationRepository.getMarketComps(referenceItemId).collect { comps ->
                        _state.update { it.copy(marketComps = comps) }
                    }
                }
                launch {
                    valuationRepository.getCatalogBaselines(referenceItemId).collect { baselines ->
                        _state.update { it.copy(catalogBaselines = baselines) }
                    }
                }
            }
    }

    /** Binds the workbench to observe valuation history for [inventoryItemId]. */
    fun bindInventoryItem(inventoryItemId: String?) {
        if (_state.value.inventoryItemId == inventoryItemId && invJob?.isActive == true) return
        invJob?.cancel()
        _state.update { it.copy(inventoryItemId = inventoryItemId, valuationHistory = emptyList()) }
        if (inventoryItemId.isNullOrBlank()) return
        invJob =
            viewModelScope.launch {
                valuationRepository.getInventoryValuationHistory(inventoryItemId).collect { history ->
                    _state.update { it.copy(valuationHistory = history) }
                }
            }
    }

    /** Saves or updates a logged comparable sale. */
    fun saveComp(comp: MarketCompModel) {
        viewModelScope.launch {
            valuationRepository.saveMarketComp(comp)
        }
    }

    /** Toggles exclusion of a comparable sale from summary statistics. */
    fun toggleCompExcluded(
        id: String,
        excluded: Boolean,
    ) {
        viewModelScope.launch {
            valuationRepository.setMarketCompExcluded(id, excluded)
        }
    }

    /** Toggles pinning of a comparable sale as a highlighted reference comp. */
    fun toggleCompPinned(
        id: String,
        pinned: Boolean,
    ) {
        viewModelScope.launch {
            valuationRepository.setMarketCompPinned(id, pinned)
        }
    }

    /** Deletes a comparable sale by [id]. */
    fun deleteComp(id: String) {
        viewModelScope.launch {
            valuationRepository.deleteMarketComp(id)
        }
    }

    /** Saves or updates a state-based catalog guide baseline. */
    fun saveBaseline(baseline: CatalogBaselineModel) {
        viewModelScope.launch {
            valuationRepository.saveCatalogBaseline(baseline)
        }
    }

    /** Deletes a catalog guide baseline by [id]. */
    fun deleteBaseline(id: String) {
        viewModelScope.launch {
            valuationRepository.deleteCatalogBaseline(id)
        }
    }

    /** Applies a valuation with provenance and records a history entry for [inventoryItemId]. */
    @Suppress("LongParameterList")
    fun applyInventoryValuation(
        inventoryItemId: String,
        value: Double,
        currencyCode: String,
        basis: ValuationBasis,
        reviewedAt: String,
        locked: Boolean,
        notes: String? = null,
    ) {
        viewModelScope.launch {
            valuationRepository.applyInventoryValuation(
                inventoryItemId = inventoryItemId,
                value = value,
                currencyCode = currencyCode,
                basis = basis,
                reviewedAt = reviewedAt,
                locked = locked,
                notes = notes,
                recordHistory = true,
            )
        }
    }

    /** Sets or clears the valuation lock flag on [inventoryItemId]. */
    fun setInventoryValuationLocked(
        inventoryItemId: String,
        locked: Boolean,
    ) {
        viewModelScope.launch {
            valuationRepository.setInventoryValuationLocked(inventoryItemId, locked)
        }
    }

    /** Deletes a valuation history entry by [id]. */
    fun deleteHistoryEntry(id: String) {
        viewModelScope.launch {
            valuationRepository.deleteValuationHistoryEntry(id)
        }
    }

    /** Saves or updates a precious-metal spot rate. */
    fun saveMetalSpotRate(rate: MetalSpotRateModel) {
        viewModelScope.launch {
            valuationRepository.saveMetalSpotRate(rate)
        }
    }

    /** Deletes a cached precious-metal spot rate by [metalCode]. */
    fun deleteMetalSpotRate(metalCode: String) {
        viewModelScope.launch {
            valuationRepository.deleteMetalSpotRate(metalCode)
        }
    }

    /** Updates the configured online precious-metal spot rates API URL template. */
    fun updateSpotMetalRatesUrl(url: String) {
        settingsRepository?.updateSpotMetalRatesUrl(url)
        _state.update { it.copy(spotMetalRatesUrl = url.trim()) }
    }

    /** Resets the precious-metal spot rates API URL template to its default value. */
    fun resetSpotMetalRatesUrl() {
        settingsRepository?.resetSpotMetalRatesUrl()
        _state.update { it.copy(spotMetalRatesUrl = SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL) }
    }

    /** Fetches live spot metal rates online, converts to [targetCurrency] when possible, and persists them. */
    fun fetchSpotRatesOnline(targetCurrency: String? = null) {
        val service = metalSpotRateService ?: return
        if (_state.value.isFetchingSpotRates) return
        val resolvedTarget =
            targetCurrency?.trim()?.uppercase()?.ifBlank { null }
                ?: _state.value.baseCurrency.ifBlank { MetalSpotRateService.DEFAULT_CURRENCY }
        _state.update {
            it.copy(
                isFetchingSpotRates = true,
                spotRateFetchMessage = null,
                spotRateFetchIsError = false,
            )
        }
        viewModelScope.launch {
            val result = service.fetchSpotRates(currencyCode = resolvedTarget)
            result.fold(
                onSuccess = { fetchResult ->
                    val ratesToBase = _state.value.ratesToBase
                    val convertedRates =
                        fetchResult.rates.map { rate ->
                            MetalSpotRateService.convertToTargetCurrency(
                                rate = rate,
                                targetCurrency = resolvedTarget,
                                ratesToBase = ratesToBase,
                            )
                        }
                    convertedRates.forEach { rate ->
                        valuationRepository.saveMetalSpotRate(rate)
                    }
                    val savedCurrency = convertedRates.firstOrNull()?.currencyCode ?: resolvedTarget
                    _state.update {
                        it.copy(
                            isFetchingSpotRates = false,
                            spotRateFetchMessage = "Updated ${convertedRates.size} spot rate(s) ($savedCurrency) from ${fetchResult.sourceName}.",
                            spotRateFetchIsError = false,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isFetchingSpotRates = false,
                            spotRateFetchMessage = "Fetch failed: ${err.message ?: "Unknown error"}",
                            spotRateFetchIsError = true,
                        )
                    }
                },
            )
        }
    }

    /** Dismisses the last spot rate fetch status message. */
    fun clearSpotRateFetchMessage() {
        _state.update { it.copy(spotRateFetchMessage = null, spotRateFetchIsError = false) }
    }
}

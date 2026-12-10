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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.valuation.data.MetalSpotRateService
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.InventoryValuationHistoryModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.PartialReplacementOverrides
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import org.edranor.omnix.feature.valuation.domain.ResearchLinkBuilder
import org.edranor.omnix.feature.valuation.domain.ResearchLinkTemplate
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
    val categories: List<CategoryModel> = emptyList(),
    val publishers: List<PublisherModel> = emptyList(),
    val countryDefaultCatalogs: List<CountryDefaultCatalog> = emptyList(),
    val currencies: List<CurrencyModel> = emptyList(),
    val baseCurrency: String = "USD",
    val todayIso: String? = null,
    val currentYear: Int = ValuationWorkbenchViewModel.DEFAULT_FALLBACK_YEAR,
    val spotMetalRatesUrl: String = SettingsRepository.DEFAULT_SPOT_METAL_RATES_URL,
    val replacementValueMultiplier: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
    val replacementValueFloor: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
    val replacementUseCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
    val replacementCatalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
    val replacementApplyFloorToCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
    val valuationRoundingStep: Double = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
    val bulkLiquidationPercent: Double = ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT,
    val keyItemThreshold: Double = SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
    val appDefaultReplacementMultiplier: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
    val appDefaultReplacementFloor: Double = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
    val appDefaultReplacementUseCatalogBaseline: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
    val appDefaultReplacementCatalogPercent: Double = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
    val appDefaultReplacementApplyFloorToCatalog: Boolean = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
    val appDefaultValuationRoundingStep: Double = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
    val appDefaultKeyItemThreshold: Double = SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
    val defaultCatalogEditionYear: Int? = null,
    val researchLinkTemplates: List<ResearchLinkTemplate> = ResearchLinkBuilder.DEFAULT_TEMPLATES,
    val hasDatabaseReplacementOverride: Boolean = false,
    val categoryReplacementOverrides: Map<String, ReplacementDefaults> = emptyMap(),
    val rawCategoryReplacementOverrides: Map<String, PartialReplacementOverrides> = emptyMap(),
    val isFetchingSpotRates: Boolean = false,
    val spotRateFetchMessage: String? = null,
    val spotRateFetchIsError: Boolean = false,
) {
    val ratesToBase: Map<String, Double>
        get() = currencies.associate { it.code.uppercase() to it.rateToBase }

    /** Resolves effective replacement defaults for [categoryId], falling back to the DB/app default. */
    fun effectiveReplacementDefaults(categoryId: String? = null): ReplacementDefaults {
        val cleanId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanId != null) {
            categoryReplacementOverrides[cleanId]?.let { return it }
        }
        return ReplacementDefaults(
            multiplier = replacementValueMultiplier,
            floor = replacementValueFloor,
            useCatalogBaseline = replacementUseCatalogBaseline,
            catalogPercent = replacementCatalogPercent,
            applyFloorToCatalogBaseline = replacementApplyFloorToCatalogBaseline,
            roundingStep = valuationRoundingStep,
            bulkLiquidationPercent = bulkLiquidationPercent,
            keyItemThreshold = keyItemThreshold,
        )
    }

    /** Resolves preferred catalog names/codes for a reference item from Country+Category or Category defaults. */
    fun preferredCatalogNames(
        categoryId: String?,
        countryId: String?,
    ): List<String> =
        ValuationPreferencesStore.resolvePreferredCatalogNames(
            categoryId = categoryId,
            countryId = countryId,
            publishers = publishers,
            categories = categories,
            countryDefaultCatalogs = countryDefaultCatalogs,
        )
}

/**
 * ViewModel backing the Collector-Assisted Valuation Workbench UI (both Reference Inspector
 * and Inventory Financial Editor Assisted Value Picker).
 */
@Suppress("LongParameterList")
class ValuationWorkbenchViewModel(
    private val valuationRepository: ValuationRepository,
    private val currenciesRepository: CurrenciesRepository? = null,
    private val metalSpotRateService: MetalSpotRateService? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val databaseSettingsRepository: DatabaseSettingsRepository? = null,
    private val categoriesRepository: CategoriesRepository? = null,
    private val publishersRepository: PublishersRepository? = null,
    private val countriesRepository: CountriesRepository? = null,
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
        if (categoriesRepository != null) {
            viewModelScope.launch {
                categoriesRepository.getAllCategories().collect { categories ->
                    _state.update { it.copy(categories = categories) }
                }
            }
        }
        if (publishersRepository != null) {
            viewModelScope.launch {
                publishersRepository.getAllPublishers().collect { allPublishers ->
                    val pricingPublishers =
                        allPublishers
                            .filter { it.isPricingCatalog }
                            .ifEmpty { allPublishers }
                            .sortedBy { it.name.lowercase() }
                    _state.update { it.copy(publishers = pricingPublishers) }
                }
            }
        }
        if (countriesRepository != null) {
            viewModelScope.launch {
                countriesRepository.getAllCountries().collect {
                    val defaults = withContext(Dispatchers.IO) { countriesRepository.getAllCountryDefaultCatalogs() }
                    _state.update { it.copy(countryDefaultCatalogs = defaults) }
                }
            }
        }
        viewModelScope.launch {
            val today = valuationRepository.getCurrentUtcDate()
            val resolvedYear = today.take(4).toIntOrNull()
            _state.update {
                it.copy(
                    todayIso = today.take(10).takeIf { d -> d.length == 10 },
                    currentYear = resolvedYear ?: it.currentYear,
                )
            }
        }
        if (settingsRepository != null) {
            val savedEditionYear =
                settingsRepository
                    .getSetting(BaselineImportPreferences.KEY_DEFAULT_EDITION_YEAR)
                    .trim()
                    .toIntOrNull()
            if (savedEditionYear != null) {
                _state.update { it.copy(defaultCatalogEditionYear = savedEditionYear) }
            }
            val savedTemplates = ResearchLinkBuilder.loadTemplates(settingsRepository)
            _state.update { it.copy(researchLinkTemplates = savedTemplates) }
            viewModelScope.launch {
                settingsRepository.spotMetalRatesUrl.collect { url ->
                    _state.update { it.copy(spotMetalRatesUrl = url) }
                }
            }
        }
        observeReplacementDefaults()
    }

    private fun observeReplacementDefaults() {
        val dbSettingsFlow = databaseSettingsRepository?.getAllSettingsFlow() ?: flowOf(emptyMap())
        val appMultFlow =
            settingsRepository?.replacementValueMultiplier
                ?: flowOf(SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER)
        val appFloorFlow =
            settingsRepository?.replacementValueFloor
                ?: flowOf(SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR)
        val appUseCatFlow =
            settingsRepository?.replacementUseCatalogBaseline
                ?: flowOf(SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE)
        val appCatPctFlow =
            settingsRepository?.replacementCatalogPercent
                ?: flowOf(SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT)
        val appApplyFloorToCatFlow =
            settingsRepository?.replacementApplyFloorToCatalogBaseline
                ?: flowOf(SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG)
        val appRoundingStepFlow =
            settingsRepository?.valuationRoundingStep
                ?: flowOf(SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP)
        val appKeyItemThresholdFlow =
            settingsRepository?.keyItemThreshold
                ?: flowOf(SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD)
        val appCoreFlow =
            combine(appMultFlow, appFloorFlow, appUseCatFlow, appCatPctFlow) { mult, floor, useCat, catPct ->
                ReplacementDefaults(
                    multiplier = mult,
                    floor = floor,
                    useCatalogBaseline = useCat,
                    catalogPercent = catPct,
                )
            }
        val appExtraFlow =
            combine(appApplyFloorToCatFlow, appRoundingStepFlow, appKeyItemThresholdFlow) { applyFloor, step, keyThresh ->
                Triple(applyFloor, step, keyThresh)
            }
        viewModelScope.launch {
            combine(
                dbSettingsFlow,
                appCoreFlow,
                appExtraFlow,
            ) { dbSettings, appCore, (appApplyFloorToCat, appRoundingStep, appKeyItemThreshold) ->
                ReplacementValuationSettings.resolveAll(
                    allDatabaseSettings = dbSettings,
                    appDefaultMultiplier = appCore.multiplier,
                    appDefaultFloor = appCore.floor,
                    appDefaultUseCatalogBaseline = appCore.useCatalogBaseline,
                    appDefaultCatalogPercent = appCore.catalogPercent,
                    appDefaultApplyFloorToCatalog = appApplyFloorToCat,
                    appDefaultRoundingStep = appRoundingStep,
                    appDefaultKeyItemThreshold = appKeyItemThreshold,
                )
            }.collect { snap ->
                _state.update {
                    it.copy(
                        replacementValueMultiplier = snap.databaseDefault.multiplier,
                        replacementValueFloor = snap.databaseDefault.floor,
                        replacementUseCatalogBaseline = snap.databaseDefault.useCatalogBaseline,
                        replacementCatalogPercent = snap.databaseDefault.catalogPercent,
                        replacementApplyFloorToCatalogBaseline = snap.databaseDefault.applyFloorToCatalogBaseline,
                        valuationRoundingStep = snap.databaseDefault.roundingStep,
                        bulkLiquidationPercent = snap.databaseDefault.bulkLiquidationPercent,
                        keyItemThreshold = snap.databaseDefault.keyItemThreshold,
                        appDefaultReplacementMultiplier = snap.appDefault.multiplier,
                        appDefaultReplacementFloor = snap.appDefault.floor,
                        appDefaultReplacementUseCatalogBaseline = snap.appDefault.useCatalogBaseline,
                        appDefaultReplacementCatalogPercent = snap.appDefault.catalogPercent,
                        appDefaultReplacementApplyFloorToCatalog = snap.appDefault.applyFloorToCatalogBaseline,
                        appDefaultValuationRoundingStep = snap.appDefault.roundingStep,
                        appDefaultKeyItemThreshold = snap.appDefault.keyItemThreshold,
                        hasDatabaseReplacementOverride = snap.hasDatabaseOverride,
                        categoryReplacementOverrides = snap.categoryOverrides,
                        rawCategoryReplacementOverrides = snap.rawCategoryOverrides,
                    )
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

    /** Saves per-database replacement/insurance defaults inside the active SQLite database. */
    @Suppress("LongParameterList")
    fun updateReplacementValueDefaults(
        multiplier: Double,
        floor: Double,
        useCatalogBaseline: Boolean = _state.value.replacementUseCatalogBaseline,
        catalogPercent: Double = _state.value.replacementCatalogPercent,
        applyFloorToCatalogBaseline: Boolean = _state.value.replacementApplyFloorToCatalogBaseline,
        roundingStep: Double = _state.value.valuationRoundingStep,
        bulkLiquidationPercent: Double = _state.value.bulkLiquidationPercent,
        keyItemThreshold: Double = _state.value.keyItemThreshold,
    ) {
        val safeMult = multiplier.coerceAtLeast(0.0)
        val safeFloor = floor.coerceAtLeast(0.0)
        val safeCatPct = catalogPercent.coerceAtLeast(0.0)
        val safeRoundingStep =
            if (roundingStep > 0.0) roundingStep else SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP
        val safeBulkLiq = bulkLiquidationPercent.coerceIn(0.0, 100.0)
        val safeKeyThreshold = keyItemThreshold.coerceAtLeast(0.0)
        val dbRepo = databaseSettingsRepository
        if (dbRepo != null) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    ReplacementValuationSettings.saveDatabaseOverrides(
                        dbRepo,
                        safeMult,
                        safeFloor,
                        useCatalogBaseline,
                        safeCatPct,
                        applyFloorToCatalogBaseline,
                        safeRoundingStep,
                        safeBulkLiq,
                        safeKeyThreshold,
                    )
                }
            }
        } else {
            settingsRepository?.updateReplacementValueMultiplier(safeMult)
            settingsRepository?.updateReplacementValueFloor(safeFloor)
            settingsRepository?.updateReplacementUseCatalogBaseline(useCatalogBaseline)
            settingsRepository?.updateReplacementCatalogPercent(safeCatPct)
            settingsRepository?.updateReplacementApplyFloorToCatalogBaseline(applyFloorToCatalogBaseline)
            settingsRepository?.updateValuationRoundingStep(safeRoundingStep)
            settingsRepository?.updateKeyItemThreshold(safeKeyThreshold)
        }
        _state.update {
            it.copy(
                replacementValueMultiplier = safeMult,
                replacementValueFloor = safeFloor,
                replacementUseCatalogBaseline = useCatalogBaseline,
                replacementCatalogPercent = safeCatPct,
                replacementApplyFloorToCatalogBaseline = applyFloorToCatalogBaseline,
                valuationRoundingStep = safeRoundingStep,
                bulkLiquidationPercent = safeBulkLiq,
                keyItemThreshold = safeKeyThreshold,
                hasDatabaseReplacementOverride = dbRepo != null,
            )
        }
    }

    /** Saves the app-wide fallback replacement/insurance defaults used by databases without an override. */
    @Suppress("LongParameterList")
    fun updateAppDefaultReplacementValues(
        multiplier: Double,
        floor: Double,
        useCatalogBaseline: Boolean = _state.value.appDefaultReplacementUseCatalogBaseline,
        catalogPercent: Double = _state.value.appDefaultReplacementCatalogPercent,
        applyFloorToCatalogBaseline: Boolean = _state.value.appDefaultReplacementApplyFloorToCatalog,
        roundingStep: Double = _state.value.appDefaultValuationRoundingStep,
        keyItemThreshold: Double = _state.value.appDefaultKeyItemThreshold,
    ) {
        val safeMult = multiplier.coerceAtLeast(0.0)
        val safeFloor = floor.coerceAtLeast(0.0)
        val safeCatPct = catalogPercent.coerceAtLeast(0.0)
        val safeRoundingStep =
            if (roundingStep > 0.0) roundingStep else SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP
        val safeKeyThreshold = keyItemThreshold.coerceAtLeast(0.0)
        settingsRepository?.updateReplacementValueMultiplier(safeMult)
        settingsRepository?.updateReplacementValueFloor(safeFloor)
        settingsRepository?.updateReplacementUseCatalogBaseline(useCatalogBaseline)
        settingsRepository?.updateReplacementCatalogPercent(safeCatPct)
        settingsRepository?.updateReplacementApplyFloorToCatalogBaseline(applyFloorToCatalogBaseline)
        settingsRepository?.updateValuationRoundingStep(safeRoundingStep)
        settingsRepository?.updateKeyItemThreshold(safeKeyThreshold)
        _state.update { current ->
            current.copy(
                appDefaultReplacementMultiplier = safeMult,
                appDefaultReplacementFloor = safeFloor,
                appDefaultReplacementUseCatalogBaseline = useCatalogBaseline,
                appDefaultReplacementCatalogPercent = safeCatPct,
                appDefaultReplacementApplyFloorToCatalog = applyFloorToCatalogBaseline,
                appDefaultValuationRoundingStep = safeRoundingStep,
                appDefaultKeyItemThreshold = safeKeyThreshold,
                replacementValueMultiplier =
                    if (current.hasDatabaseReplacementOverride) current.replacementValueMultiplier else safeMult,
                replacementValueFloor =
                    if (current.hasDatabaseReplacementOverride) current.replacementValueFloor else safeFloor,
                replacementUseCatalogBaseline =
                    if (current.hasDatabaseReplacementOverride) current.replacementUseCatalogBaseline else useCatalogBaseline,
                replacementCatalogPercent =
                    if (current.hasDatabaseReplacementOverride) current.replacementCatalogPercent else safeCatPct,
                replacementApplyFloorToCatalogBaseline =
                    if (current.hasDatabaseReplacementOverride) {
                        current.replacementApplyFloorToCatalogBaseline
                    } else {
                        applyFloorToCatalogBaseline
                    },
                valuationRoundingStep =
                    if (current.hasDatabaseReplacementOverride) current.valuationRoundingStep else safeRoundingStep,
                keyItemThreshold =
                    if (current.hasDatabaseReplacementOverride) current.keyItemThreshold else safeKeyThreshold,
            )
        }
    }

    /** Updates the app-wide default catalog edition year (null = current calendar year). */
    fun updateDefaultCatalogEditionYear(year: Int?) {
        settingsRepository?.upsertSetting(
            BaselineImportPreferences.KEY_DEFAULT_EDITION_YEAR,
            year?.toString().orEmpty(),
        )
        _state.update { it.copy(defaultCatalogEditionYear = year) }
    }

    /** Saves custom marketplace research link templates used by the Smart Comps Launcher. */
    fun updateResearchLinkTemplates(templates: List<ResearchLinkTemplate>) {
        ResearchLinkBuilder.saveTemplates(settingsRepository, templates)
        _state.update { it.copy(researchLinkTemplates = templates) }
    }

    /** Resets marketplace research link templates back to built-in defaults. */
    fun resetResearchLinkTemplates() {
        ResearchLinkBuilder.resetTemplates(settingsRepository)
        _state.update { it.copy(researchLinkTemplates = ResearchLinkBuilder.DEFAULT_TEMPLATES) }
    }

    /** Resets the app-wide fallback replacement/insurance defaults back to built-in constants. */
    fun resetAppDefaultReplacementValues() {
        settingsRepository?.resetReplacementValueDefaults()
        settingsRepository?.upsertSetting(BaselineImportPreferences.KEY_DEFAULT_EDITION_YEAR, "")
        val builtInMult = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER
        val builtInFloor = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR
        val builtInUseCat = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE
        val builtInCatPct = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT
        val builtInApplyFloorToCat = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG
        val builtInRoundingStep = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP
        val builtInKeyThreshold = SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD
        _state.update { current ->
            current.copy(
                appDefaultReplacementMultiplier = builtInMult,
                appDefaultReplacementFloor = builtInFloor,
                appDefaultReplacementUseCatalogBaseline = builtInUseCat,
                appDefaultReplacementCatalogPercent = builtInCatPct,
                appDefaultReplacementApplyFloorToCatalog = builtInApplyFloorToCat,
                appDefaultValuationRoundingStep = builtInRoundingStep,
                appDefaultKeyItemThreshold = builtInKeyThreshold,
                defaultCatalogEditionYear = null,
                replacementValueMultiplier =
                    if (current.hasDatabaseReplacementOverride) current.replacementValueMultiplier else builtInMult,
                replacementValueFloor =
                    if (current.hasDatabaseReplacementOverride) current.replacementValueFloor else builtInFloor,
                replacementUseCatalogBaseline =
                    if (current.hasDatabaseReplacementOverride) current.replacementUseCatalogBaseline else builtInUseCat,
                replacementCatalogPercent =
                    if (current.hasDatabaseReplacementOverride) current.replacementCatalogPercent else builtInCatPct,
                replacementApplyFloorToCatalogBaseline =
                    if (current.hasDatabaseReplacementOverride) {
                        current.replacementApplyFloorToCatalogBaseline
                    } else {
                        builtInApplyFloorToCat
                    },
                valuationRoundingStep =
                    if (current.hasDatabaseReplacementOverride) current.valuationRoundingStep else builtInRoundingStep,
                keyItemThreshold =
                    if (current.hasDatabaseReplacementOverride) current.keyItemThreshold else builtInKeyThreshold,
            )
        }
    }

    /** Removes per-database replacement overrides so the current database inherits the app-wide defaults. */
    fun resetReplacementValueDefaults() {
        val dbRepo = databaseSettingsRepository
        if (dbRepo != null) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    ReplacementValuationSettings.clearDatabaseOverrides(dbRepo)
                }
            }
            _state.update { current ->
                current.copy(
                    replacementValueMultiplier = current.appDefaultReplacementMultiplier,
                    replacementValueFloor = current.appDefaultReplacementFloor,
                    replacementUseCatalogBaseline = current.appDefaultReplacementUseCatalogBaseline,
                    replacementCatalogPercent = current.appDefaultReplacementCatalogPercent,
                    replacementApplyFloorToCatalogBaseline = current.appDefaultReplacementApplyFloorToCatalog,
                    valuationRoundingStep = current.appDefaultValuationRoundingStep,
                    bulkLiquidationPercent = ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT,
                    keyItemThreshold = current.appDefaultKeyItemThreshold,
                    hasDatabaseReplacementOverride = false,
                )
            }
        } else {
            settingsRepository?.resetReplacementValueDefaults()
            _state.update {
                it.copy(
                    replacementValueMultiplier = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
                    replacementValueFloor = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
                    replacementUseCatalogBaseline = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
                    replacementCatalogPercent = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
                    replacementApplyFloorToCatalogBaseline = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
                    valuationRoundingStep = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
                    bulkLiquidationPercent = ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT,
                    keyItemThreshold = SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
                    appDefaultReplacementMultiplier = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
                    appDefaultReplacementFloor = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
                    appDefaultReplacementUseCatalogBaseline = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
                    appDefaultReplacementCatalogPercent = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
                    appDefaultReplacementApplyFloorToCatalog = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
                    appDefaultValuationRoundingStep = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
                    appDefaultKeyItemThreshold = SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD,
                    hasDatabaseReplacementOverride = false,
                )
            }
        }
    }

    /**
     * Saves category-specific replacement/insurance overrides inside the active SQLite database.
     * Passing `null` for any field clears that key so it inherits the database/app default.
     */
    @Suppress("LongParameterList")
    fun updateCategoryReplacementDefaults(
        categoryId: String,
        multiplier: Double?,
        floor: Double?,
        useCatalogBaseline: Boolean? = null,
        catalogPercent: Double? = null,
        applyFloorToCatalogBaseline: Boolean? = null,
        roundingStep: Double? = null,
        keyItemThreshold: Double? = null,
    ) {
        val cleanId = categoryId.trim()
        val dbRepo = databaseSettingsRepository ?: return
        if (cleanId.isEmpty()) return
        val safeMult = multiplier?.coerceAtLeast(0.0)
        val safeFloor = floor?.coerceAtLeast(0.0)
        val safeCatPct = catalogPercent?.coerceAtLeast(0.0)
        val safeRoundingStep = roundingStep?.takeIf { it > 0.0 }
        val safeKeyThreshold = keyItemThreshold?.coerceAtLeast(0.0)
        val existingBulkLiq = _state.value.rawCategoryReplacementOverrides[cleanId]?.bulkLiquidationPercent
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ReplacementValuationSettings.saveCategoryOverrides(
                    dbRepo,
                    cleanId,
                    safeMult,
                    safeFloor,
                    useCatalogBaseline,
                    safeCatPct,
                    applyFloorToCatalogBaseline,
                    safeRoundingStep,
                    existingBulkLiq,
                    safeKeyThreshold,
                )
            }
        }
        val partial =
            PartialReplacementOverrides(
                multiplier = safeMult,
                floor = safeFloor,
                useCatalogBaseline = useCatalogBaseline,
                catalogPercent = safeCatPct,
                applyFloorToCatalogBaseline = applyFloorToCatalogBaseline,
                roundingStep = safeRoundingStep,
                bulkLiquidationPercent = existingBulkLiq,
                keyItemThreshold = safeKeyThreshold,
            )
        _state.update { current ->
            if (partial.isEmpty) {
                current.copy(
                    categoryReplacementOverrides = current.categoryReplacementOverrides - cleanId,
                    rawCategoryReplacementOverrides = current.rawCategoryReplacementOverrides - cleanId,
                )
            } else {
                val resolved =
                    ReplacementDefaults(
                        multiplier = safeMult ?: current.replacementValueMultiplier,
                        floor = safeFloor ?: current.replacementValueFloor,
                        useCatalogBaseline = useCatalogBaseline ?: current.replacementUseCatalogBaseline,
                        catalogPercent = safeCatPct ?: current.replacementCatalogPercent,
                        applyFloorToCatalogBaseline =
                            applyFloorToCatalogBaseline ?: current.replacementApplyFloorToCatalogBaseline,
                        roundingStep = safeRoundingStep ?: current.valuationRoundingStep,
                        bulkLiquidationPercent = existingBulkLiq ?: current.bulkLiquidationPercent,
                        keyItemThreshold = safeKeyThreshold ?: current.keyItemThreshold,
                    )
                current.copy(
                    categoryReplacementOverrides = current.categoryReplacementOverrides + (cleanId to resolved),
                    rawCategoryReplacementOverrides = current.rawCategoryReplacementOverrides + (cleanId to partial),
                )
            }
        }
    }

    /** Removes category-specific replacement overrides so [categoryId] inherits the DB/app defaults. */
    fun resetCategoryReplacementDefaults(categoryId: String) {
        updateCategoryReplacementDefaults(
            categoryId = categoryId,
            multiplier = null,
            floor = null,
            useCatalogBaseline = null,
            catalogPercent = null,
            applyFloorToCatalogBaseline = null,
            roundingStep = null,
            keyItemThreshold = null,
        )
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

    companion object {
        internal const val DEFAULT_FALLBACK_YEAR = 2026
    }
}

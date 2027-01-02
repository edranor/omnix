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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.DefaultFileSystemManager
import org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.valuation.data.MetalSpotRateService
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse
import org.edranor.omnix.feature.valuation.domain.BaselineImportOptions
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow
import org.edranor.omnix.feature.valuation.domain.BatchRulePreviewItem
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportEngine
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportPreview
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.CompValuationDriftItem
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotTrigger
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.QuickPricingSort
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationPortfolioSummary
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/** Builds the composite draft key for a reference item and market state in Catalog Pricing. */
fun quickPricingDraftKey(
    referenceItemId: String,
    marketState: String,
): String = "$referenceItemId|${marketState.trim().lowercase()}"

/**
 * Persistent UI selections and unsaved price drafts for the Catalog Pricing tab, preserved across tab switches.
 */
data class QuickPricingGridState(
    val ownedOnly: Boolean = false,
    val missingBaselineOnly: Boolean = false,
    val sortBy: QuickPricingSort = QuickPricingSort.CATALOG_CODE,
    val targetState: String = ValuationTriageEngine.DEFAULT_MARKET_STATE,
    val sideBySideMode: Boolean = false,
    val secondaryTargetState: String = "mint_unhinged",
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
    val countryDefaultCatalogs: List<CountryDefaultCatalog> = emptyList(),
    val publishers: List<PublisherModel> = emptyList(),
    val currencies: List<CurrencyModel> = emptyList(),
    val baseCurrency: String = "USD",
    val todayIso: String? = null,
    val currentYear: Int = 2026,
    val rules: List<ValuationRuleModel> = emptyList(),
    val spotRates: List<MetalSpotRateModel> = emptyList(),
    val portfolioSnapshots: List<PortfolioValuationSnapshotModel> = emptyList(),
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
    val portfolioSummary: ValuationPortfolioSummary = ValuationPortfolioSummary(),
    val batchPreviewItems: List<BatchRulePreviewItem> = emptyList(),
    val compSummaries: List<CompValuationDriftItem> = emptyList(),
    val isFetchingSpotRates: Boolean = false,
    val canFetchSpotRatesOnline: Boolean = false,
    val protectedStorefrontCount: Int = 0,
    val defaultVisionProvider: String = "",
    val hasGeminiApiKey: Boolean = false,
    val defaultGeminiModel: String = BaselineExtractorRequest.DEFAULT_GEMINI_MODEL,
    val defaultOllamaModel: String = BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
    val defaultOllamaUrl: String = BaselineExtractorRequest.DEFAULT_OLLAMA_URL,
    val hasOpenCodeApiKey: Boolean = false,
    val opencodeApiKey: String = "",
    val defaultOpenCodeModel: String = BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL,
    val defaultOpenCodeUrl: String = BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
    val cameraBridgeUrl: String? = null,
    val defaultImportDir: String = "",
    val catalogScansDir: String = "",
    val compsDownloadsDir: String = "",
    val isGettingStartedDismissed: Boolean = false,
    val omcConverterPlugins: List<CustomTool> = emptyList(),
    val omcConverterDescriptions: Map<String, String> = emptyMap(),
    val baselineImportPrefs: BaselineImportPreferences = BaselineImportPreferences(),
    val replacementSettings: ResolvedReplacementSettings =
        ResolvedReplacementSettings(
            databaseDefault =
                ReplacementDefaults(
                    SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
                    SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
                ),
            appDefault =
                ReplacementDefaults(
                    SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
                    SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
                ),
            hasDatabaseOverride = false,
        ),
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
    private val metalSpotRateService: MetalSpotRateService? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val databaseSettingsRepository: DatabaseSettingsRepository? = null,
    private val externalToolsLauncher: ExternalToolsLauncher? = null,
    private val customToolsManager: CustomToolsManager? = null,
    private val bundledPluginsManager: BundledPluginsManager? = null,
    private val activeItemTracker: ActiveItemTracker? = null,
    private val apiServer: ApiServer? = null,
    private val conditionsRepository: org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository? = null,
    private val collectibleSetRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository? = null,
    private val processLauncher: PlatformProcessLauncher? = null,
    private val fileSystemManager: FileSystemManager? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _state = MutableStateFlow(ValuationToolsUiState(canFetchSpotRatesOnline = metalSpotRateService != null))
    val state: StateFlow<ValuationToolsUiState> = _state.asStateFlow()

    private var cachedInventory: List<InventoryItemModel> = emptyList()
    private var cachedProtectedIds: Set<String> = emptySet()
    private var cachedComps: List<MarketCompModel> = emptyList()
    private var cachedConditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel> = emptyMap()
    private var cachedSets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel> = emptyList()
    private var cachedSetMembers: Map<String, Set<String>> = emptyMap()
    private var refreshJob: Job? = null
    private var quickPricingSearchJob: Job? = null
    private var lastAppliedInitialCategoryId: String? = null

    init {
        OmcImportCoordinator.observeOmcConverters(viewModelScope, _state, customToolsManager, bundledPluginsManager)
        refresh()
    }

    override fun onCleared() {
        super.onCleared()
        refreshJob?.cancel()
        quickPricingSearchJob?.cancel()
        unbindCatalogPagePhotoBridge()
    }

    private fun computeOwnedRefIds(inventory: List<InventoryItemModel>): Set<String> = computeOwnedReferenceIds(inventory)

    private fun applyScannerSettings(
        state: ValuationToolsUiState,
        countryDefaults: List<CountryDefaultCatalog>,
    ): ValuationToolsUiState =
        applyScannerSettingsToState(
            state = state,
            countryDefaults = countryDefaults,
            settingsRepository = settingsRepository,
            cameraBridgeUrl = resolveCameraBridgeUrlForServer(apiServer),
            fallbackImportDir = externalToolsLauncher?.getImportDir().orEmpty(),
        )

    /** Persists the user's last-used Import Catalog Baselines / Scan Page Image selections. */
    fun saveBaselineImportPreferences(prefs: BaselineImportPreferences) {
        _state.update { it.copy(baselineImportPrefs = prefs) }
        ValuationPreferencesStore.saveBaselineImportPreferences(settingsRepository, prefs)
    }

    private suspend fun loadReplacementSettings(): ResolvedReplacementSettings =
        withContext(ioDispatcher) {
            ReplacementValuationSettings.load(databaseSettingsRepository, settingsRepository)
        }

    /** Reloads inventory, reference items, baselines, rules, spot rates, and Storefront protections. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob =
            viewModelScope.launch {
                _state.update { it.copy(isLoading = true, statusMessage = null) }
                try {
                    val loaded = loadRefreshInputs()
                    cachedInventory = loaded.inventory
                    cachedProtectedIds = loaded.protectedIds
                    cachedComps = loaded.allComps
                    cachedConditionsById = loaded.conditionsById
                    cachedSets = loaded.sets
                    cachedSetMembers = loaded.setMembers
                    val bundle = computeRefreshBundle(loaded)
                    _state.update { current ->
                        applyScannerSettings(
                            state = applyRefreshBundle(current, bundle),
                            countryDefaults = loaded.countryDefaultCatalogs,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    OmnixLogger.e("ValuationToolsViewModel", "Failed to refresh valuation tools: ${e.message}", e)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Failed to refresh valuation data: ${e.message ?: "Unknown error"}",
                        )
                    }
                }
            }
    }

    private suspend fun computeRefreshBundle(loaded: RefreshLoadedInputs): RefreshStateBundle {
        val (refreshQuery, refreshCategoryId, refreshCountryId) =
            Triple(_state.value.quickPricingQuery, _state.value.quickPricingCategoryId, _state.value.quickPricingCountryId)
        val computed =
            withContext(computeDispatcher) {
                computeMetricsForLoaded(loaded)
            }
        val (qpResults, qpCount) =
            withContext(ioDispatcher) {
                loadQuickPricingResultsFromRepo(
                    referenceItemsRepository,
                    refreshQuery,
                    refreshCategoryId,
                    refreshCountryId,
                    loaded.countries,
                    loaded.allRefs,
                    QUICK_PRICING_LIMIT,
                )
            }
        val snapshots =
            withContext(ioDispatcher) {
                PortfolioSnapshotRecorder.captureAndLoadSnapshots(
                    valuationRepository,
                    SnapshotCaptureInput(
                        overallSummary = computed.summary,
                        inventory = loaded.inventory,
                        refMap = computed.refMap,
                        triage = computed.triage,
                        ratesToBase = computed.ratesToBase,
                        baseCurrency = loaded.baseCurrency,
                        baselinesByRef = computed.baselinesByRef,
                        replacementSettings = loaded.replacementSettings,
                        preferredCatalogResolver = computed.prefResolver,
                        conditionsById = cachedConditionsById,
                        todayIso = loaded.todayIso,
                        rules = loaded.rules,
                    ),
                )
            }
        return RefreshStateBundle(
            loaded = loaded,
            ownedReferenceItemIds = computed.ownedReferenceItemIds,
            baselinesByRefId = computed.baselinesByRef,
            refreshQuery = refreshQuery,
            refreshCategoryId = refreshCategoryId,
            refreshCountryId = refreshCountryId,
            quickPricingResults = qpResults,
            quickPricingTotalCount = qpCount,
            triageItems = computed.triage,
            portfolioSummary = computed.summary,
            batchPreviewItems = computed.preview,
            compSummaries = computed.compSummaries,
            portfolioSnapshots = snapshots,
            replacementSettings = loaded.replacementSettings,
        )
    }

    private fun computeMetricsForLoaded(loaded: RefreshLoadedInputs): ComputedRefreshMetrics =
        buildComputedRefreshMetrics(
            loaded = loaded,
            preferredCatalogResolver = preferredCatalogResolver(loaded.pricingPublishers, loaded.categories, loaded.countryDefaultCatalogs),
            marketStateForItem = ::resolveMarketStateForItem,
            conditionsById = cachedConditionsById,
            sets = cachedSets,
            setMembers = cachedSetMembers,
        )

    private suspend fun loadRefreshInputs(): RefreshLoadedInputs =
        withContext(ioDispatcher) {
            loadRefreshInputsParallel(
                categoriesRepository = categoriesRepository,
                countriesRepository = countriesRepository,
                publishersRepository = publishersRepository,
                currenciesRepository = currenciesRepository,
                valuationRepository = valuationRepository,
                inventoryRepository = inventoryRepository,
                conditionsRepository = conditionsRepository,
                collectibleSetRepository = collectibleSetRepository,
                referenceItemsRepository = referenceItemsRepository,
                loadReplacementSettings = ::loadReplacementSettings,
                categoryReferenceLoadLimit = CATEGORY_REFERENCE_LOAD_LIMIT,
                defaultCurrency = DEFAULT_CURRENCY,
            )
        }

    /** Syncs the Quick-Pricing Grid category filter when the host's active [categoryId] changes. */
    fun applyInitialCategory(categoryId: String?) {
        val cleanId = categoryId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (lastAppliedInitialCategoryId == cleanId) return
        lastAppliedInitialCategoryId = cleanId
        if (_state.value.quickPricingCategoryId == cleanId) return
        updateQuickPricingSearch(
            query = _state.value.quickPricingQuery,
            categoryId = cleanId,
            countryId = _state.value.quickPricingCountryId,
        )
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
                try {
                    val (results, total) =
                        withContext(ioDispatcher) {
                            loadQuickPricingResultsFromRepo(
                                referenceItemsRepository = referenceItemsRepository,
                                query = query,
                                categoryId = categoryId,
                                countryId = countryId,
                                countries = _state.value.countries,
                                fallbackAll = _state.value.referenceItems,
                                limit = QUICK_PRICING_LIMIT,
                            )
                        }
                    _state.update {
                        it.copy(
                            quickPricingResults = results,
                            quickPricingTotalCount = total,
                            isSearchingQuickPricing = false,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    OmnixLogger.e("ValuationToolsViewModel", "Quick pricing search failed: ${e.message}", e)
                    _state.update {
                        it.copy(
                            isSearchingQuickPricing = false,
                            statusMessage = "Search failed: ${e.message ?: "Unknown error"}",
                        )
                    }
                }
            }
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
            val applied = executeBatchPreviewUpdates(_state.value.batchPreviewItems, selectedInventoryIds, valuationRepository)
            refreshInventoryMetricsInPlace("Updated $applied item(s) via valuation rules.", PortfolioSnapshotTrigger.BATCH_APPLY)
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
            refreshInventoryMetricsInPlace("Applied melt floor (${item.currencyCode} $floor) to ${item.title}.")
        }
    }

    /** Applies melt floors to all currently flagged `BELOW_MELT` items in one pass. */
    fun applyAllMeltFloors() {
        val meltItems =
            _state.value.triageItems.filter { it.category == TriageCategory.BELOW_MELT && it.suggestedFloorValue != null }
        if (meltItems.isEmpty()) return
        viewModelScope.launch {
            val applied = executeMeltFloors(meltItems, cachedInventory, valuationRepository)
            refreshInventoryMetricsInPlace("Applied melt floor to $applied item(s).", PortfolioSnapshotTrigger.BATCH_APPLY)
        }
    }

    /**
     * Applies a fixed [floorValue] (`ValuationBasis.BULK_FLOOR`) to all currently flagged
     * [TriageCategory.BULK_CANDIDATE] items in one pass, skipping locked items and protected
     * Storefront listings.
     */
    fun applyBulkFloorToCandidates(
        floorValue: Double,
        currencyCode: String = _state.value.baseCurrency,
        notes: String? = null,
    ) {
        if (floorValue < 0.0 || !floorValue.isFinite()) return
        val candidates = _state.value.triageItems.filter { it.category == TriageCategory.BULK_CANDIDATE }
        if (candidates.isEmpty()) return
        val effectiveCurrency = currencyCode.trim().uppercase().ifBlank { _state.value.baseCurrency }
        val effectiveNotes = notes?.trim()?.takeIf { it.isNotEmpty() } ?: "Bulk floor applied from Needs Attention"
        viewModelScope.launch {
            val message =
                executeBulkFloorCandidates(
                    candidates = candidates,
                    floorValue = floorValue,
                    effectiveCurrency = effectiveCurrency,
                    effectiveNotes = effectiveNotes,
                    protectedIds = cachedProtectedIds,
                    inventory = cachedInventory,
                    valuationRepository = valuationRepository,
                )
            refreshInventoryMetricsInPlace(message, PortfolioSnapshotTrigger.BATCH_APPLY)
        }
    }

    /** Sets a manual valuation directly from the Needs Attention tab without triggering a full reload. */
    fun setQuickInventoryValuation(
        item: TriageItem,
        value: Double,
    ) {
        if (!value.isFinite() || value < 0.0) return
        val existing = cachedInventory.firstOrNull { it.id == item.inventoryItemId }
        viewModelScope.launch {
            valuationRepository.applyInventoryValuation(
                inventoryItemId = item.inventoryItemId,
                value = value,
                currencyCode = item.currencyCode,
                basis = ValuationBasis.MANUAL,
                reviewedAt = "",
                locked = existing?.valuationLocked ?: false,
                notes = "Set via Needs Attention",
                recordHistory = true,
            )
            refreshInventoryMetricsInPlace("Saved valuation (${item.currencyCode} $value) for ${item.title}.")
        }
    }

    /** Marks a stale item's current valuation as reviewed today without changing its value or basis. */
    fun markItemValuationReviewed(item: TriageItem) {
        val existing = cachedInventory.firstOrNull { it.id == item.inventoryItemId }
        val currentVal = item.currentValue ?: existing?.currentValue ?: return
        val basis = ValuationBasis.fromCode(existing?.valuationBasis)
        viewModelScope.launch {
            valuationRepository.applyInventoryValuation(
                inventoryItemId = item.inventoryItemId,
                value = currentVal,
                currencyCode = item.currencyCode,
                basis = basis,
                reviewedAt = "",
                locked = existing?.valuationLocked ?: false,
                notes = null,
                recordHistory = false,
            )
            refreshInventoryMetricsInPlace("Marked ${item.title} as reviewed.")
        }
    }

    private suspend fun refreshInventoryMetricsInPlace(
        message: String,
        triggerSource: PortfolioSnapshotTrigger = PortfolioSnapshotTrigger.AUTO,
    ) {
        val (inventory, todayIso) =
            withContext(ioDispatcher) {
                val inv = inventoryRepository.getAllInventoryItems().firstOrNull().orEmpty()
                val date = valuationRepository.getCurrentUtcDate()
                inv to date
            }
        cachedInventory = inventory
        val s = _state.value
        val computed =
            withContext(computeDispatcher) {
                buildInPlaceInventoryMetrics(
                    state = s,
                    inventory = inventory,
                    todayIso = todayIso,
                    comps = cachedComps,
                    protectedIds = cachedProtectedIds,
                    conditionsById = cachedConditionsById,
                    sets = cachedSets,
                    setMembers = cachedSetMembers,
                    preferredCatalogResolver = preferredCatalogResolver(),
                    marketStateForItem = ::resolveMarketStateForItem,
                )
            }
        val snapshots =
            withContext(ioDispatcher) {
                PortfolioSnapshotRecorder.captureAndLoadSnapshots(
                    valuationRepository,
                    SnapshotCaptureInput(
                        overallSummary = computed.summary,
                        inventory = inventory,
                        refMap = computed.refMap,
                        triage = computed.triage,
                        ratesToBase = computed.ratesToBase,
                        baseCurrency = s.baseCurrency,
                        baselinesByRef = s.baselinesByRefId,
                        replacementSettings = s.replacementSettings,
                        preferredCatalogResolver = computed.prefResolver,
                        conditionsById = cachedConditionsById,
                        todayIso = todayIso,
                        triggerSource = triggerSource,
                        rules = s.rules,
                    ),
                )
            }
        _state.update {
            it.copy(
                todayIso = todayIso.take(10),
                triageItems = computed.triage,
                portfolioSummary = computed.summary,
                batchPreviewItems = computed.preview,
                compSummaries = computed.compSummaries,
                portfolioSnapshots = snapshots,
                statusMessage = message,
            )
        }
    }

    /** Records a manual portfolio snapshot with optional [notes]. */
    fun recordManualPortfolioSnapshot(notes: String? = null) {
        viewModelScope.launch {
            val s = _state.value
            val todayIso = valuationRepository.getCurrentUtcDate()
            val snapshots =
                captureManualSnapshotForState(
                    valuationRepository = valuationRepository,
                    state = s,
                    inventory = cachedInventory,
                    conditionsById = cachedConditionsById,
                    preferredCatalogResolver = preferredCatalogResolver(),
                    todayIso = todayIso,
                    notes = notes,
                )
            _state.update {
                it.copy(
                    todayIso = todayIso.take(10),
                    portfolioSnapshots = snapshots,
                    statusMessage = "Recorded portfolio valuation snapshot ($todayIso).",
                )
            }
        }
    }

    /** Deletes a persisted portfolio valuation snapshot by [snapshotId]. */
    fun deletePortfolioSnapshot(snapshotId: String) {
        viewModelScope.launch {
            valuationRepository.deletePortfolioSnapshot(snapshotId)
            val updated = valuationRepository.getAllPortfolioSnapshots().firstOrNull().orEmpty()
            _state.update { it.copy(portfolioSnapshots = updated, statusMessage = "Deleted portfolio snapshot.") }
        }
    }

    /** Applies a logged comparable sales median to the matching owned inventory item. */
    fun applyCompMedianToItem(item: CompValuationDriftItem) {
        val invId = item.ownedInventoryItemId ?: return
        if (item.isLockedOrProtected) return
        viewModelScope.launch {
            valuationRepository.applyInventoryValuation(
                inventoryItemId = invId,
                value = item.medianValue,
                currencyCode = item.currencyCode,
                basis = ValuationBasis.COMPS_MEDIAN,
                reviewedAt = "",
                locked = false,
                notes = "Applied median of ${item.compCount} comparable sale(s) (${item.marketState})",
                recordHistory = true,
            )
            refreshInventoryMetricsInPlace("Applied comparable sales median (${item.currencyCode} ${item.medianValue}) to ${item.title}.")
        }
    }

    /** Fetches live precious-metal spot rates online, converts to base currency, and updates melt alerts. */
    fun fetchSpotRatesOnline() {
        val service = metalSpotRateService ?: return
        if (_state.value.isFetchingSpotRates) return
        val baseCurrency = _state.value.baseCurrency.ifBlank { MetalSpotRateService.DEFAULT_CURRENCY }
        _state.update { it.copy(isFetchingSpotRates = true) }
        viewModelScope.launch {
            val result = service.fetchSpotRates(currencyCode = baseCurrency)
            result.fold(
                onSuccess = { fetchResult ->
                    val ratesToBase = _state.value.currencies.associate { it.code.uppercase() to it.rateToBase }
                    val converted =
                        fetchResult.rates.map { rate ->
                            MetalSpotRateService.convertToTargetCurrency(rate, baseCurrency, ratesToBase)
                        }
                    converted.forEach { valuationRepository.saveMetalSpotRate(it) }
                    val updatedSpot = valuationRepository.getAllMetalSpotRates().firstOrNull().orEmpty()
                    _state.update { it.copy(spotRates = updatedSpot, isFetchingSpotRates = false) }
                    refreshInventoryMetricsInPlace(
                        "Updated ${converted.size} spot rate(s) ($baseCurrency) from ${fetchResult.sourceName}.",
                        PortfolioSnapshotTrigger.SPOT_UPDATE,
                    )
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isFetchingSpotRates = false,
                            statusMessage = "Spot rate fetch failed: ${err.message ?: "Unknown error"}",
                        )
                    }
                },
            )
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

    /** Binds the transient mobile `/camera` receiver so phone photos route to the baseline import dialog. */
    fun bindCatalogPagePhotoBridge(onPhotoReceived: (bytes: ByteArray, filename: String) -> Unit) {
        activeItemTracker?.setSpecimenPhotoReceiver { bytes, filename ->
            viewModelScope.launch(Dispatchers.Main) {
                onPhotoReceived(bytes, filename)
            }
        }
        _state.update { it.copy(cameraBridgeUrl = resolveCameraBridgeUrlForServer(apiServer)) }
    }

    /** Releases the transient mobile `/camera` receiver when the baseline import dialog closes. */
    fun unbindCatalogPagePhotoBridge() {
        activeItemTracker?.setSpecimenPhotoReceiver(null)
    }

    /**
     * Executes the active [ToolHook.BASELINE_EXTRACTOR] plugin (defaulting to the bundled
     * `catalog_page_extractor.py`) on [Dispatchers.IO] to clean a catalog page photo and extract
     * structured JSON/CSV catalog baselines.
     */
    suspend fun extractBaselinesFromImage(request: BaselineExtractorRequest): BaselineExtractorResponse =
        executeBaselineExtractorPlugin(
            request = request,
            externalToolsLauncher = externalToolsLauncher,
            bundledPluginsManager = bundledPluginsManager,
            customToolsManager = customToolsManager,
            settingsRepository = settingsRepository,
            tokenizeCommandLine = ::tokenizeCommandLine,
        )

    /** Reads a UTF-8 text file from disk on [Dispatchers.IO] for CSV/JSON catalog baseline imports. */
    suspend fun readImportTextFile(fullPath: String): String? =
        withContext(Dispatchers.IO) {
            val normalized = fullPath.trim()
            if (normalized.isEmpty()) return@withContext null
            val sepIdx = maxOf(normalized.lastIndexOf('/'), normalized.lastIndexOf('\\'))
            val dir = if (sepIdx > 0) normalized.substring(0, sepIdx) else "."
            val fileName = if (sepIdx >= 0) normalized.substring(sepIdx + 1) else normalized
            externalToolsLauncher?.readTextFile(dir, fileName)
        }

    /** Parses CSV or JSON baseline content and matches rows off the main thread. */
    suspend fun previewBaselineImport(
        rawContent: String,
        options: BaselineImportOptions,
    ): CatalogBaselineImportPreview =
        withContext(Dispatchers.Default) {
            val currentState = _state.value
            val allRefs = (currentState.referenceItems + currentState.quickPricingResults).distinctBy { it.id }
            val parsed = CatalogBaselineImportEngine.parseAuto(rawContent, options)
            CatalogBaselineImportEngine.buildPreview(
                parseResult = parsed,
                referenceItems = allRefs,
                baselinesByRefId = currentState.baselinesByRefId,
                options = options,
            )
        }

    /** Commits approved [rows] from a CSV/JSON baseline import preview and refreshes in place. */
    fun commitBaselineImport(rows: List<BaselineImportPreviewRow>) {
        if (rows.isEmpty()) return
        saveQuickBaselinesBatch(mapPreviewRowsToBaselines(rows, _state.value.baselinesByRefId))
    }

    /** Delegate handling Omnix Market Comps (OMC) matching, converter plugins, and inventory apply. */
    val omcImport: OmcImportHandler by lazy {
        OmcImportHandler(
            viewModelScope, { _state.value }, { cachedInventory }, { cachedComps }, { cachedConditionsById },
            { cachedProtectedIds }, valuationRepository, collectibleSetRepository, referenceItemsRepository,
            publishersRepository, processLauncher ?: externalToolsLauncher?.let(::DefaultPlatformProcessLauncher),
            fileSystemManager ?: externalToolsLauncher?.let(::DefaultFileSystemManager), bundledPluginsManager,
            settingsRepository,
        ) { msg ->
            cachedComps = valuationRepository.getAllMarketComps().firstOrNull().orEmpty()
            refreshInventoryMetricsInPlace(msg, PortfolioSnapshotTrigger.BATCH_APPLY)
        }
    }

    /** Delegate handling multi-item eBay Sold browser searches from Valuation Assistant tabs. */
    val ebaySoldSearch: EbaySoldSearchHandler by lazy {
        EbaySoldSearchHandler(
            scope = viewModelScope,
            stateProvider = { _state.value },
            deps =
                EbaySoldSearchDeps(
                    referenceItemsRepository,
                    processLauncher ?: externalToolsLauncher?.let(::DefaultPlatformProcessLauncher),
                    fileSystemManager ?: externalToolsLauncher?.let(::DefaultFileSystemManager),
                    bundledPluginsManager,
                    settingsRepository,
                    customToolsManager,
                ),
            onStatusMessage = { msg -> _state.update { it.copy(statusMessage = msg) } },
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
                clearedDraftKeys = baselines.map { quickPricingDraftKey(it.referenceItemId, it.marketState) }.toSet(),
                message = msg,
            )
        }
    }

    /** Deletes a catalog baseline in place without resetting scroll or triggering a full reload. */
    fun deleteQuickBaseline(
        baselineId: String,
        referenceItemId: String,
        marketState: String,
    ) {
        viewModelScope.launch {
            valuationRepository.deleteCatalogBaseline(baselineId)
            refreshBaselinesInPlace(
                clearedDraftKeys = setOf(quickPricingDraftKey(referenceItemId, marketState)),
                message = "Deleted catalog baseline.",
            )
        }
    }

    private suspend fun refreshBaselinesInPlace(
        clearedDraftKeys: Set<String>,
        message: String,
    ) {
        val (updatedBaselines, todayIso) =
            withContext(ioDispatcher) {
                val baselines = valuationRepository.getAllCatalogBaselines().firstOrNull().orEmpty()
                val date = valuationRepository.getCurrentUtcDate()
                baselines to date
            }
        val currentState = _state.value
        val baselineRefresh =
            withContext(computeDispatcher) {
                buildInPlaceBaselineRefresh(
                    currentState = currentState,
                    updatedBaselines = updatedBaselines,
                    todayIso = todayIso,
                    inventory = cachedInventory,
                    comps = cachedComps,
                    protectedIds = cachedProtectedIds,
                    conditionsById = cachedConditionsById,
                    sets = cachedSets,
                    setMembers = cachedSetMembers,
                    preferredCatalogResolver = preferredCatalogResolver(),
                    marketStateForItem = ::resolveMarketStateForItem,
                )
            }
        _state.update {
            it.copy(
                todayIso = todayIso.take(10),
                baselinesByRefId = baselineRefresh.baselinesByRef,
                triageItems = baselineRefresh.triageItems,
                batchPreviewItems = baselineRefresh.batchPreviewItems,
                portfolioSummary = baselineRefresh.portfolioSummary,
                quickPricingGrid = it.quickPricingGrid.copy(draftValues = it.quickPricingGrid.draftValues - clearedDraftKeys),
                statusMessage = message,
            )
        }
    }

    /** Updates persistent Quick-Pricing Grid selections or unsaved draft values. */
    fun updateQuickPricingGrid(transform: (QuickPricingGridState) -> QuickPricingGridState) {
        val currentState = _state.value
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
        _state.update { it.copy(quickPricingGrid = updated) }
        ValuationPreferencesStore.persistQuickPricingSelections(settingsRepository, previous, updated)
    }

    /** Clears the transient status banner message. */
    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    /** Persists dismissal of the first-run getting-started card. */
    fun dismissGettingStarted() {
        ValuationPreferencesStore.setGettingStartedDismissed(settingsRepository, true)
        _state.update { it.copy(isGettingStartedDismissed = true) }
    }

    private fun resolveMarketStateForItem(item: InventoryItemModel): String? {
        val cond = item.conditionId?.let { cachedConditionsById[it] }
        return org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.resolveMarketState(
            explicitMarketState = cond?.marketState,
            conditionCode = cond?.code ?: item.conditionCode,
            conditionDescription = cond?.description,
            certService = item.certification?.service,
            certGrade = item.certification?.grade,
        )
    }

    private fun preferredCatalogResolver(
        publishers: List<PublisherModel> = _state.value.publishers,
        categories: List<CategoryModel> = _state.value.categories,
        countryDefaultCatalogs: List<CountryDefaultCatalog> = _state.value.countryDefaultCatalogs,
    ): (ReferenceItemModel) -> List<String> =
        { ref ->
            ValuationPreferencesStore.resolvePreferredCatalogNames(
                categoryId = ref.categoryId?.value,
                countryId = ref.countryId?.value,
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaultCatalogs,
            )
        }

    companion object {
        private const val QUICK_PRICING_LIMIT = 2000L
        private const val CATEGORY_REFERENCE_LOAD_LIMIT = 2000L
        private const val DEFAULT_CURRENCY = "USD"
    }
}

private suspend fun executeBatchPreviewUpdates(
    previewItems: List<BatchRulePreviewItem>,
    selectedInventoryIds: Set<String>?,
    valuationRepository: ValuationRepository,
): Int {
    val targets =
        previewItems.filter { item ->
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
    return applied
}

private suspend fun executeMeltFloors(
    meltItems: List<TriageItem>,
    inventory: List<InventoryItemModel>,
    valuationRepository: ValuationRepository,
): Int {
    var applied = 0
    val lockedIds = inventory.filter { it.valuationLocked }.map { it.id }.toSet()
    for (item in meltItems) {
        val floor = item.suggestedFloorValue ?: continue
        valuationRepository.applyInventoryValuation(
            inventoryItemId = item.inventoryItemId,
            value = floor,
            currencyCode = item.currencyCode,
            basis = ValuationBasis.MELT_FLOOR,
            reviewedAt = "",
            locked = item.inventoryItemId in lockedIds,
            notes = item.reason,
            recordHistory = true,
        )
        applied++
    }
    return applied
}

@Suppress("LongParameterList")
private suspend fun executeBulkFloorCandidates(
    candidates: List<TriageItem>,
    floorValue: Double,
    effectiveCurrency: String,
    effectiveNotes: String,
    protectedIds: Set<String>,
    inventory: List<InventoryItemModel>,
    valuationRepository: ValuationRepository,
): String {
    var applied = 0
    var skippedProtected = 0
    val lockedIds = inventory.filter { it.valuationLocked }.map { it.id }.toSet()
    for (item in candidates) {
        if (item.inventoryItemId in protectedIds || item.inventoryItemId in lockedIds) {
            skippedProtected++
            continue
        }
        valuationRepository.applyInventoryValuation(
            inventoryItemId = item.inventoryItemId,
            value = floorValue,
            currencyCode = effectiveCurrency.ifBlank { item.currencyCode },
            basis = ValuationBasis.BULK_FLOOR,
            reviewedAt = "",
            locked = false,
            notes = effectiveNotes,
            recordHistory = true,
        )
        applied++
    }
    val formattedFloor = org.edranor.omnix.core.utils.formatTwoDecimals(floorValue)
    val skipNote = if (skippedProtected > 0) " ($skippedProtected protected/locked skipped)" else ""
    return "Applied bulk floor ($effectiveCurrency $formattedFloor) to $applied item(s).$skipNote"
}

private fun mapPreviewRowsToBaselines(
    rows: List<BaselineImportPreviewRow>,
    existingByRef: Map<String, List<CatalogBaselineModel>>,
): List<CatalogBaselineModel> =
    rows.map { row ->
        val existing =
            existingByRef[row.referenceItemId].orEmpty().firstOrNull { b ->
                b.marketState.equals(row.marketState, ignoreCase = true) &&
                    b.catalogSource.equals(row.catalogSource, ignoreCase = true)
            }
        CatalogBaselineModel(
            id = existing?.id ?: "",
            referenceItemId = row.referenceItemId,
            marketState = row.marketState,
            catalogValue = row.newValue,
            currencyCode = row.currencyCode,
            catalogSource = row.catalogSource,
        )
    }

private data class RefreshLoadedInputs(
    val categories: List<CategoryModel>,
    val countries: List<CountryModel>,
    val countryDefaultCatalogs: List<CountryDefaultCatalog>,
    val pricingPublishers: List<PublisherModel>,
    val currencies: List<CurrencyModel>,
    val baseCurrency: String,
    val rules: List<ValuationRuleModel>,
    val spotRates: List<MetalSpotRateModel>,
    val baselines: List<CatalogBaselineModel>,
    val allComps: List<MarketCompModel>,
    val inventory: List<InventoryItemModel>,
    val protectedIds: Set<String>,
    val conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel>,
    val sets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel>,
    val setMembers: Map<String, Set<String>>,
    val allRefs: List<ReferenceItemModel>,
    val todayIso: String,
    val replacementSettings: ResolvedReplacementSettings,
)

private data class ComputedRefreshMetrics(
    val refMap: Map<String, ReferenceItemModel>,
    val baselinesByRef: Map<String, List<CatalogBaselineModel>>,
    val ratesToBase: Map<String, Double>,
    val prefResolver: (ReferenceItemModel) -> List<String>,
    val triage: List<TriageItem>,
    val summary: ValuationPortfolioSummary,
    val preview: List<BatchRulePreviewItem>,
    val compSummaries: List<CompValuationDriftItem>,
    val ownedReferenceItemIds: Set<String>,
)

private data class BaselineRefreshResult(
    val baselinesByRef: Map<String, List<CatalogBaselineModel>>,
    val triageItems: List<TriageItem>,
    val batchPreviewItems: List<BatchRulePreviewItem>,
    val portfolioSummary: ValuationPortfolioSummary,
)

private val OWNED_INVENTORY_STATUSES =
    setOf(
        InventoryStatus.OWNED,
        InventoryStatus.FOR_SALE,
        InventoryStatus.IN_TRANSIT,
    )

private fun computeOwnedReferenceIds(inventory: List<InventoryItemModel>): Set<String> =
    inventory.asSequence().filter { it.status in OWNED_INVENTORY_STATUSES }.mapNotNull { it.referenceItemId }.toSet()

@Suppress("LongParameterList")
private fun buildComputedRefreshMetrics(
    loaded: RefreshLoadedInputs,
    preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
    marketStateForItem: (InventoryItemModel) -> String?,
    conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel>,
    sets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel>,
    setMembers: Map<String, Set<String>>,
): ComputedRefreshMetrics {
    val refMap = loaded.allRefs.associateBy { it.id }
    val baselinesByRef = loaded.baselines.groupBy { it.referenceItemId }
    val compsByRef = loaded.allComps.groupBy { it.referenceItemId }
    val ratesToBase = loaded.currencies.associate { it.code.uppercase() to it.rateToBase }
    val replacementSettings = loaded.replacementSettings
    val triage =
        triageForLoaded(loaded, refMap, baselinesByRef, compsByRef, ratesToBase, preferredCatalogResolver, marketStateForItem)
    val summary =
        buildValuationPortfolioSummary(
            inventory = loaded.inventory,
            triage = triage,
            ratesToBase = ratesToBase,
            baseCurrency = loaded.baseCurrency,
            baselinesByRef = baselinesByRef,
            refMap = refMap,
            replacementSettings = replacementSettings,
            preferredCatalogResolver = preferredCatalogResolver,
            conditionsById = conditionsById,
            marketStateForItem = marketStateForItem,
            rules = loaded.rules,
            compsByRef = compsByRef,
            todayIso = loaded.todayIso,
            sets = sets,
            setMembers = setMembers,
        )
    val preview =
        ValuationTriageEngine.previewBatchRules(
            inventoryItems = loaded.inventory,
            referenceItemsById = refMap,
            baselinesByRefId = baselinesByRef,
            rules = loaded.rules,
            ratesToBase = ratesToBase,
            baseCurrency = loaded.baseCurrency,
            protectedStorefrontInventoryIds = loaded.protectedIds,
            replacementSettings = replacementSettings,
            preferredCatalogNamesForRef = preferredCatalogResolver,
            conditionMultiplierForItem = { item ->
                item.conditionId?.let { conditionsById[it]?.valueMultiplier }
                    ?: org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
            },
            marketStateForItem = marketStateForItem,
        )
    val compSummaries =
        ValuationTriageEngine.summarizeMarketComps(
            loaded.allComps,
            loaded.inventory,
            refMap,
            ratesToBase,
            loaded.baseCurrency,
            loaded.protectedIds,
            replacementSettings.databaseDefault.roundingStep,
            loaded.todayIso,
            marketStateForItem = marketStateForItem,
        )
    return ComputedRefreshMetrics(
        refMap = refMap,
        baselinesByRef = baselinesByRef,
        ratesToBase = ratesToBase,
        prefResolver = preferredCatalogResolver,
        triage = triage,
        summary = summary,
        preview = preview,
        compSummaries = compSummaries,
        ownedReferenceItemIds = computeOwnedReferenceIds(loaded.inventory),
    )
}

@Suppress("LongParameterList")
private fun buildInPlaceInventoryMetrics(
    state: ValuationToolsUiState,
    inventory: List<InventoryItemModel>,
    todayIso: String,
    comps: List<MarketCompModel>,
    protectedIds: Set<String>,
    conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel>,
    sets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel>,
    setMembers: Map<String, Set<String>>,
    preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
    marketStateForItem: (InventoryItemModel) -> String?,
): ComputedRefreshMetrics {
    val refMap = (state.referenceItems + state.quickPricingResults).associateBy { it.id }
    val ratesToBase = state.currencies.associate { it.code.uppercase() to it.rateToBase }
    val compsByRef = comps.groupBy { it.referenceItemId }
    val triage = triageForState(state, inventory, refMap, compsByRef, ratesToBase, todayIso, preferredCatalogResolver, marketStateForItem)
    val summary =
        buildValuationPortfolioSummary(
            inventory = inventory,
            triage = triage,
            ratesToBase = ratesToBase,
            baseCurrency = state.baseCurrency,
            baselinesByRef = state.baselinesByRefId,
            refMap = refMap,
            replacementSettings = state.replacementSettings,
            preferredCatalogResolver = preferredCatalogResolver,
            conditionsById = conditionsById,
            marketStateForItem = marketStateForItem,
            rules = state.rules,
            compsByRef = compsByRef,
            todayIso = todayIso,
            sets = sets,
            setMembers = setMembers,
        )
    val preview =
        ValuationTriageEngine.previewBatchRules(
            inventoryItems = inventory,
            referenceItemsById = refMap,
            baselinesByRefId = state.baselinesByRefId,
            rules = state.rules,
            ratesToBase = ratesToBase,
            baseCurrency = state.baseCurrency,
            protectedStorefrontInventoryIds = protectedIds,
            replacementSettings = state.replacementSettings,
            preferredCatalogNamesForRef = preferredCatalogResolver,
            conditionMultiplierForItem = { item ->
                item.conditionId?.let { conditionsById[it]?.valueMultiplier }
                    ?: org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
            },
            marketStateForItem = marketStateForItem,
        )
    val compSummaries =
        ValuationTriageEngine.summarizeMarketComps(
            comps,
            inventory,
            refMap,
            ratesToBase,
            state.baseCurrency,
            protectedIds,
            state.replacementSettings.databaseDefault.roundingStep,
            todayIso,
            marketStateForItem = marketStateForItem,
        )
    return ComputedRefreshMetrics(
        refMap = refMap,
        baselinesByRef = state.baselinesByRefId,
        ratesToBase = ratesToBase,
        prefResolver = preferredCatalogResolver,
        triage = triage,
        summary = summary,
        preview = preview,
        compSummaries = compSummaries,
        ownedReferenceItemIds = computeOwnedReferenceIds(inventory),
    )
}

@Suppress("LongParameterList")
private fun buildInPlaceBaselineRefresh(
    currentState: ValuationToolsUiState,
    updatedBaselines: List<CatalogBaselineModel>,
    todayIso: String,
    inventory: List<InventoryItemModel>,
    comps: List<MarketCompModel>,
    protectedIds: Set<String>,
    conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel>,
    sets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel>,
    setMembers: Map<String, Set<String>>,
    preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
    marketStateForItem: (InventoryItemModel) -> String?,
): BaselineRefreshResult {
    val byRef = updatedBaselines.groupBy { it.referenceItemId }
    val refMap = (currentState.referenceItems + currentState.quickPricingResults).associateBy { it.id }
    val ratesToBase = currentState.currencies.associate { it.code.uppercase() to it.rateToBase }
    val compsByRef = comps.groupBy { it.referenceItemId }
    val stateWithBaselines = currentState.copy(baselinesByRefId = byRef)
    val triage =
        triageForState(
            stateWithBaselines,
            inventory,
            refMap,
            compsByRef,
            ratesToBase,
            todayIso,
            preferredCatalogResolver,
            marketStateForItem,
        )
    val preview =
        ValuationTriageEngine.previewBatchRules(
            inventoryItems = inventory,
            referenceItemsById = refMap,
            baselinesByRefId = byRef,
            rules = currentState.rules,
            ratesToBase = ratesToBase,
            baseCurrency = currentState.baseCurrency,
            protectedStorefrontInventoryIds = protectedIds,
            replacementSettings = currentState.replacementSettings,
            preferredCatalogNamesForRef = preferredCatalogResolver,
            conditionMultiplierForItem = { item ->
                item.conditionId?.let { conditionsById[it]?.valueMultiplier }
                    ?: org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
            },
            marketStateForItem = marketStateForItem,
        )
    val summary =
        buildValuationPortfolioSummary(
            inventory = inventory,
            triage = triage,
            ratesToBase = ratesToBase,
            baseCurrency = currentState.baseCurrency,
            baselinesByRef = byRef,
            refMap = refMap,
            replacementSettings = currentState.replacementSettings,
            preferredCatalogResolver = preferredCatalogResolver,
            conditionsById = conditionsById,
            marketStateForItem = marketStateForItem,
            rules = currentState.rules,
            compsByRef = compsByRef,
            todayIso = todayIso,
            sets = sets,
            setMembers = setMembers,
        )
    return BaselineRefreshResult(byRef, triage, preview, summary)
}

@Suppress("LongParameterList")
private suspend fun loadRefreshInputsParallel(
    categoriesRepository: CategoriesRepository,
    countriesRepository: CountriesRepository,
    publishersRepository: PublishersRepository?,
    currenciesRepository: CurrenciesRepository?,
    valuationRepository: ValuationRepository,
    inventoryRepository: InventoryRepository,
    conditionsRepository: org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository?,
    collectibleSetRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository?,
    referenceItemsRepository: ReferenceItemsRepository,
    loadReplacementSettings: suspend () -> ResolvedReplacementSettings,
    categoryReferenceLoadLimit: Long,
    defaultCurrency: String,
): RefreshLoadedInputs =
    coroutineScope {
        val categoriesDeferred = async { categoriesRepository.getAllCategories().firstOrNull().orEmpty() }
        val countriesDeferred = async { countriesRepository.getAllCountries().firstOrNull().orEmpty() }
        val countryDefaultCatalogsDeferred = async { countriesRepository.getAllCountryDefaultCatalogs() }
        val publishersDeferred = async { publishersRepository?.getAllPublishers()?.firstOrNull().orEmpty() }
        val currenciesDeferred = async { currenciesRepository?.getAllCurrencies()?.firstOrNull().orEmpty() }
        val rulesDeferred = async { valuationRepository.getAllValuationRules().firstOrNull().orEmpty() }
        val spotRatesDeferred = async { valuationRepository.getAllMetalSpotRates().firstOrNull().orEmpty() }
        val baselinesDeferred = async { valuationRepository.getAllCatalogBaselines().firstOrNull().orEmpty() }
        val compsDeferred = async { valuationRepository.getAllMarketComps().firstOrNull().orEmpty() }
        val inventoryDeferred = async { inventoryRepository.getAllInventoryItems().firstOrNull().orEmpty() }
        val protectedIdsDeferred = async { valuationRepository.getProtectedStorefrontInventoryIds() }
        val conditionsDeferred =
            async { conditionsRepository?.getAllConditions()?.firstOrNull().orEmpty().associateBy { it.id } }
        val setsDeferred = async { collectibleSetRepository?.getAllSets()?.firstOrNull().orEmpty() }
        val todayIsoDeferred = async { valuationRepository.getCurrentUtcDate() }
        val replacementSettingsDeferred = async { loadReplacementSettings() }

        val categories = categoriesDeferred.await()
        val allRefsDeferred =
            async { loadAllReferenceItemsForCategories(referenceItemsRepository, categories, categoryReferenceLoadLimit) }
        val sets = setsDeferred.await()
        val setMembersDeferred =
            async {
                if (sets.any { (it.completeSetPremiumPercent ?: 0.0) > 0.0 }) {
                    valuationRepository.getAllSetMemberReferenceIds()
                } else {
                    emptyMap()
                }
            }

        val allPublishers = publishersDeferred.await()
        val pricingPublishers = allPublishers.filter { it.isPricingCatalog }.ifEmpty { allPublishers }
        val currencies = currenciesDeferred.await()
        val baseCurrency =
            currencies.firstOrNull { it.isBase }?.code ?: currencies.firstOrNull()?.code ?: defaultCurrency
        RefreshLoadedInputs(
            categories = categories,
            countries = countriesDeferred.await(),
            countryDefaultCatalogs = countryDefaultCatalogsDeferred.await(),
            pricingPublishers = pricingPublishers,
            currencies = currencies,
            baseCurrency = baseCurrency,
            rules = rulesDeferred.await(),
            spotRates = spotRatesDeferred.await(),
            baselines = baselinesDeferred.await(),
            allComps = compsDeferred.await(),
            inventory = inventoryDeferred.await(),
            protectedIds = protectedIdsDeferred.await(),
            conditionsById = conditionsDeferred.await(),
            sets = sets,
            setMembers = setMembersDeferred.await(),
            allRefs = allRefsDeferred.await(),
            todayIso = todayIsoDeferred.await(),
            replacementSettings = replacementSettingsDeferred.await(),
        )
    }

private data class RefreshStateBundle(
    val loaded: RefreshLoadedInputs,
    val ownedReferenceItemIds: Set<String>,
    val baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
    val refreshQuery: String,
    val refreshCategoryId: String?,
    val refreshCountryId: String?,
    val quickPricingResults: List<ReferenceItemModel>,
    val quickPricingTotalCount: Long,
    val triageItems: List<TriageItem>,
    val portfolioSummary: ValuationPortfolioSummary,
    val batchPreviewItems: List<BatchRulePreviewItem>,
    val compSummaries: List<CompValuationDriftItem>,
    val portfolioSnapshots: List<PortfolioValuationSnapshotModel>,
    val replacementSettings: ResolvedReplacementSettings,
)

private fun applyRefreshBundle(
    current: ValuationToolsUiState,
    b: RefreshStateBundle,
): ValuationToolsUiState {
    val loaded = b.loaded
    val filterUnchanged =
        current.quickPricingCategoryId == b.refreshCategoryId &&
            current.quickPricingQuery == b.refreshQuery &&
            current.quickPricingCountryId == b.refreshCountryId
    return current.copy(
        isLoading = false,
        categories = loaded.categories,
        countries = loaded.countries,
        publishers = loaded.pricingPublishers.sortedBy { it.name.lowercase() },
        currencies = loaded.currencies,
        baseCurrency = loaded.baseCurrency,
        todayIso = loaded.todayIso.take(10),
        currentYear = loaded.todayIso.take(4).toIntOrNull() ?: current.currentYear,
        rules = loaded.rules,
        spotRates = loaded.spotRates,
        portfolioSnapshots = b.portfolioSnapshots,
        referenceItems = loaded.allRefs,
        ownedReferenceItemIds = b.ownedReferenceItemIds,
        baselinesByRefId = b.baselinesByRefId,
        quickPricingResults = if (filterUnchanged) b.quickPricingResults else current.quickPricingResults,
        quickPricingTotalCount = if (filterUnchanged) b.quickPricingTotalCount else current.quickPricingTotalCount,
        isSearchingQuickPricing = if (filterUnchanged) false else current.isSearchingQuickPricing,
        triageItems = b.triageItems,
        portfolioSummary = b.portfolioSummary,
        batchPreviewItems = b.batchPreviewItems,
        compSummaries = b.compSummaries,
        protectedStorefrontCount = loaded.protectedIds.size,
        replacementSettings = b.replacementSettings,
    )
}

@Suppress("LongParameterList")
private fun triageForLoaded(
    loaded: RefreshLoadedInputs,
    refMap: Map<String, ReferenceItemModel>,
    baselinesByRef: Map<String, List<CatalogBaselineModel>>,
    compsByRef: Map<String, List<MarketCompModel>>,
    ratesToBase: Map<String, Double>,
    prefResolver: (ReferenceItemModel) -> List<String>,
    marketStateForItem: (InventoryItemModel) -> String?,
): List<TriageItem> =
    ValuationTriageEngine.evaluateTriage(
        inventoryItems = loaded.inventory,
        referenceItemsById = refMap,
        spotRates = loaded.spotRates,
        ratesToBase = ratesToBase,
        baseCurrency = loaded.baseCurrency,
        todayIso = loaded.todayIso,
        baselinesByRefId = baselinesByRef,
        compsByRefId = compsByRef,
        rules = loaded.rules,
        preferredCatalogNamesForRef = prefResolver,
        marketStateForItem = marketStateForItem,
        lowConfidenceValueThreshold = loaded.replacementSettings.databaseDefault.keyItemThreshold,
        categoryReplacementOverrides = loaded.replacementSettings.categoryOverrides,
    )

@Suppress("LongParameterList")
private fun triageForState(
    state: ValuationToolsUiState,
    inventory: List<InventoryItemModel>,
    refMap: Map<String, ReferenceItemModel>,
    compsByRef: Map<String, List<MarketCompModel>>,
    ratesToBase: Map<String, Double>,
    todayIso: String,
    prefResolver: (ReferenceItemModel) -> List<String>,
    marketStateForItem: (InventoryItemModel) -> String?,
): List<TriageItem> =
    ValuationTriageEngine.evaluateTriage(
        inventoryItems = inventory,
        referenceItemsById = refMap,
        spotRates = state.spotRates,
        ratesToBase = ratesToBase,
        baseCurrency = state.baseCurrency,
        todayIso = todayIso,
        baselinesByRefId = state.baselinesByRefId,
        compsByRefId = compsByRef,
        rules = state.rules,
        preferredCatalogNamesForRef = prefResolver,
        marketStateForItem = marketStateForItem,
        lowConfidenceValueThreshold = state.replacementSettings.databaseDefault.keyItemThreshold,
        categoryReplacementOverrides = state.replacementSettings.categoryOverrides,
    )

@Suppress("LongParameterList")
private suspend fun captureManualSnapshotForState(
    valuationRepository: ValuationRepository,
    state: ValuationToolsUiState,
    inventory: List<InventoryItemModel>,
    conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel>,
    preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
    todayIso: String,
    notes: String?,
): List<PortfolioValuationSnapshotModel> {
    val refMap = (state.referenceItems + state.quickPricingResults).associateBy { it.id }
    val ratesToBase = state.currencies.associate { it.code.uppercase() to it.rateToBase }
    return PortfolioSnapshotRecorder.captureAndLoadSnapshots(
        valuationRepository,
        SnapshotCaptureInput(
            overallSummary = state.portfolioSummary,
            inventory = inventory,
            refMap = refMap,
            triage = state.triageItems,
            ratesToBase = ratesToBase,
            baseCurrency = state.baseCurrency,
            baselinesByRef = state.baselinesByRefId,
            replacementSettings = state.replacementSettings,
            preferredCatalogResolver = preferredCatalogResolver,
            conditionsById = conditionsById,
            todayIso = todayIso,
            triggerSource = PortfolioSnapshotTrigger.MANUAL,
            notes = notes,
            rules = state.rules,
        ),
    )
}

private fun attachCompleteSetBonuses(
    baseSummary: ValuationPortfolioSummary,
    sets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel>,
    memberRefIdsBySetId: Map<String, Set<String>>,
    inventory: List<InventoryItemModel>,
    ratesToBase: Map<String, Double>,
    baseCurrency: String,
): ValuationPortfolioSummary {
    val setBonus =
        org.edranor.omnix.feature.valuation.domain.CompleteSetBonusEngine.computeCompleteSetBonuses(
            sets = sets,
            memberRefIdsBySetId = memberRefIdsBySetId,
            inventoryItems = inventory,
            ratesToBase = ratesToBase,
            baseCurrency = baseCurrency,
        )
    return baseSummary.copy(
        completeSetCount = setBonus.completeSetCount,
        completeSetBonusValue = setBonus.totalBonusValue,
    )
}

private fun readSettingOrDefault(
    settingsRepository: SettingsRepository?,
    key: String,
    default: String,
): String = settingsRepository?.getSetting(key, default)?.trim()?.ifEmpty { default } ?: default

private fun resolveCameraBridgeUrlForServer(apiServer: ApiServer?): String? {
    val srv = apiServer ?: return null
    if (srv.status.value != ApiServerStatus.RUNNING) return null
    val ip =
        srv.availableLanIpAddresses.firstOrNull()
            ?: srv.localIpAddress?.takeIf { it.isNotBlank() }
            ?: "127.0.0.1"
    return "http://$ip:${srv.boundPort.value}/camera?mode=clip&itemId=__catalog_page__"
}

private suspend fun loadAllReferenceItemsForCategories(
    referenceItemsRepository: ReferenceItemsRepository,
    categories: List<CategoryModel>,
    limit: Long,
): List<ReferenceItemModel> =
    buildList {
        for (cat in categories) {
            val catItems =
                referenceItemsRepository
                    .getReferenceItemsPaged(limit = limit, offset = 0L, categoryId = cat.id)
                    .firstOrNull()
                    .orEmpty()
            addAll(catItems)
        }
    }

@Suppress("LongParameterList")
private suspend fun loadQuickPricingResultsFromRepo(
    referenceItemsRepository: ReferenceItemsRepository,
    query: String,
    categoryId: String?,
    countryId: String?,
    countries: List<CountryModel>,
    fallbackAll: List<ReferenceItemModel>,
    limit: Long,
): Pair<List<ReferenceItemModel>, Long> {
    val effectiveQuery = buildEffectiveQuickPricingQuery(query, countryId, countries)
    if (effectiveQuery.isBlank() && categoryId == null) {
        return fallbackAll to fallbackAll.size.toLong()
    }
    val found =
        referenceItemsRepository
            .searchReferenceItemsPaged(
                query = effectiveQuery,
                limit = limit,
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

private fun applyScannerSettingsToState(
    state: ValuationToolsUiState,
    countryDefaults: List<CountryDefaultCatalog>,
    settingsRepository: SettingsRepository?,
    cameraBridgeUrl: String?,
    fallbackImportDir: String = "",
): ValuationToolsUiState =
    state.copy(
        countryDefaultCatalogs = countryDefaults,
        defaultVisionProvider =
            settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_DEFAULT_VISION_PROVIDER)?.trim().orEmpty(),
        hasGeminiApiKey = !settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY).isNullOrBlank(),
        defaultGeminiModel =
            readSettingOrDefault(
                settingsRepository,
                BaselineExtractorRequest.SETTING_GEMINI_VISION_MODEL,
                BaselineExtractorRequest.DEFAULT_GEMINI_MODEL,
            ),
        defaultOllamaModel =
            readSettingOrDefault(
                settingsRepository,
                BaselineExtractorRequest.SETTING_OLLAMA_VISION_MODEL,
                BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL,
            ),
        defaultOllamaUrl =
            readSettingOrDefault(
                settingsRepository,
                BaselineExtractorRequest.SETTING_OLLAMA_URL,
                BaselineExtractorRequest.DEFAULT_OLLAMA_URL,
            ),
        hasOpenCodeApiKey =
            !settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY).isNullOrBlank(),
        opencodeApiKey =
            settingsRepository?.getSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY).orEmpty(),
        defaultOpenCodeModel =
            readSettingOrDefault(
                settingsRepository,
                BaselineExtractorRequest.SETTING_OPENCODE_VISION_MODEL,
                BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL,
            ),
        defaultOpenCodeUrl =
            readSettingOrDefault(
                settingsRepository,
                BaselineExtractorRequest.SETTING_OPENCODE_URL,
                BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
            ),
        cameraBridgeUrl = cameraBridgeUrl,
        defaultImportDir =
            ValuationPreferencesStore.resolveWorkflowDirectory(
                overridePath = null,
                defaultImportPath = settingsRepository?.defaultImportLocation?.value,
                fallbackDir = fallbackImportDir,
            ),
        catalogScansDir =
            ValuationPreferencesStore.resolveWorkflowDirectory(
                overridePath = settingsRepository?.catalogScansLocation?.value,
                defaultImportPath = settingsRepository?.defaultImportLocation?.value,
                fallbackDir = fallbackImportDir,
            ),
        compsDownloadsDir =
            ValuationPreferencesStore.resolveWorkflowDirectory(
                overridePath = settingsRepository?.compsDownloadsLocation?.value,
                defaultImportPath = settingsRepository?.defaultImportLocation?.value,
                fallbackDir = fallbackImportDir,
            ),
        isGettingStartedDismissed = ValuationPreferencesStore.isGettingStartedDismissed(settingsRepository),
        baselineImportPrefs = ValuationPreferencesStore.loadBaselineImportPreferences(settingsRepository),
        quickPricingGrid =
            ValuationPreferencesStore.resolveQuickPricingDefaults(
                settingsRepository = settingsRepository,
                current = state.quickPricingGrid,
                categories = state.categories,
                activeCategoryId = state.quickPricingCategoryId,
                activeCountryId = state.quickPricingCountryId,
                publishers = state.publishers,
                countryDefaultCatalogs = countryDefaults,
                currencies = state.currencies,
                baseCurrency = state.baseCurrency,
                currentYear = state.currentYear,
            ),
    )

@Suppress("LongParameterList")
private fun buildValuationPortfolioSummary(
    inventory: List<InventoryItemModel>,
    triage: List<TriageItem>,
    ratesToBase: Map<String, Double>,
    baseCurrency: String,
    baselinesByRef: Map<String, List<CatalogBaselineModel>>,
    refMap: Map<String, ReferenceItemModel>,
    replacementSettings: ResolvedReplacementSettings,
    preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
    conditionsById: Map<Long, org.edranor.omnix.feature.referencedata.domain.ConditionModel>,
    marketStateForItem: (InventoryItemModel) -> String?,
    rules: List<ValuationRuleModel>,
    compsByRef: Map<String, List<MarketCompModel>>,
    todayIso: String?,
    sets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel>,
    setMembers: Map<String, Set<String>>,
): ValuationPortfolioSummary =
    ValuationTriageEngine.computePortfolioSummary(
        inventoryItems = inventory,
        triageItems = triage,
        ratesToBase = ratesToBase,
        baseCurrency = baseCurrency,
        baselinesByRefId = baselinesByRef,
        replacementMultiplier = replacementSettings.databaseDefault.multiplier,
        replacementFloor = replacementSettings.databaseDefault.floor,
        replacementUseCatalogBaseline = replacementSettings.databaseDefault.useCatalogBaseline,
        replacementCatalogPercent = replacementSettings.databaseDefault.catalogPercent,
        replacementApplyFloorToCatalogBaseline = replacementSettings.databaseDefault.applyFloorToCatalogBaseline,
        valuationRoundingStep = replacementSettings.databaseDefault.roundingStep,
        referenceItemsById = refMap,
        categoryReplacementOverrides = replacementSettings.categoryOverrides,
        preferredCatalogNamesForRef = preferredCatalogResolver,
        conditionMultiplierForItem = { item ->
            item.conditionId?.let { conditionsById[it]?.valueMultiplier }
                ?: org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
        },
        marketStateForItem = marketStateForItem,
        keyItemThreshold = replacementSettings.databaseDefault.keyItemThreshold,
        bulkLiquidationPercent = replacementSettings.databaseDefault.bulkLiquidationPercent,
        rules = rules,
        compsByRefId = compsByRef,
        todayIso = todayIso,
    ).let { attachCompleteSetBonuses(it, sets, setMembers, inventory, ratesToBase, baseCurrency) }

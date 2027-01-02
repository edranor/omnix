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
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.DefaultFileSystemManager
import org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.formatTwoDecimals
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.edranor.omnix.feature.valuation.data.MetalSpotRateService
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse
import org.edranor.omnix.feature.valuation.domain.BaselineImportOptions
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow
import org.edranor.omnix.feature.valuation.domain.BatchRulePreviewItem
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
import kotlin.concurrent.Volatile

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

/** Optional secondary repositories used by [ValuationToolsViewModel]. */
data class ValuationToolsOptionalRepos(
    val currenciesRepository: CurrenciesRepository? = null,
    val publishersRepository: PublishersRepository? = null,
    val imageRepository: ImageRepository? = null,
    val conditionsRepository: ConditionsRepository? = null,
    val collectibleSetRepository: CollectibleSetRepository? = null,
    val settingsRepository: SettingsRepository? = null,
    val databaseSettingsRepository: DatabaseSettingsRepository? = null,
)

/** Optional platform, plugin, and bridge dependencies used by [ValuationToolsViewModel]. */
data class ValuationToolsPlatformDeps(
    val metalSpotRateService: MetalSpotRateService? = null,
    val externalToolsLauncher: ExternalToolsLauncher? = null,
    val customToolsManager: CustomToolsManager? = null,
    val bundledPluginsManager: BundledPluginsManager? = null,
    val activeItemTracker: ActiveItemTracker? = null,
    val apiServer: ApiServer? = null,
    val processLauncher: PlatformProcessLauncher? = null,
    val fileSystemManager: FileSystemManager? = null,
)

/**
 * ViewModel powering `Tools > Valuation Workbench` (80/20 Triage Queue, Rules & Batch Apply, and Quick-Pricing Grid).
 */
class ValuationToolsViewModel(
    private val valuationRepository: ValuationRepository,
    private val inventoryRepository: InventoryRepository,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val countriesRepository: CountriesRepository,
    private val optionalRepos: ValuationToolsOptionalRepos = ValuationToolsOptionalRepos(),
    private val platformDeps: ValuationToolsPlatformDeps = ValuationToolsPlatformDeps(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _state =
        MutableStateFlow(ValuationToolsUiState(canFetchSpotRatesOnline = platformDeps.metalSpotRateService != null))
    val state: StateFlow<ValuationToolsUiState> = _state.asStateFlow()

    @Volatile
    private var cache: ValuationCacheSnapshot = ValuationCacheSnapshot()
    private var refreshJob: Job? = null

    /** Delegate handling Quick-Pricing Grid search, filter state, and in-place baseline persistence. */
    val quickPricing: QuickPricingGridHandler by lazy {
        QuickPricingGridHandler(
            scope = viewModelScope,
            stateFlow = _state,
            referenceItemsRepository = referenceItemsRepository,
            valuationRepository = valuationRepository,
            settingsRepository = optionalRepos.settingsRepository,
            ioDispatcher = ioDispatcher,
            onRefreshBaselinesInPlace = ::refreshBaselinesInPlace,
        )
    }

    /** Delegate handling CSV/JSON baseline imports, vision page extraction, photo bridge, and OpenCode models. */
    val baselineImport: BaselineImportHandler by lazy {
        BaselineImportHandler(
            scope = viewModelScope,
            stateFlow = _state,
            deps =
                BaselineImportDeps(
                    externalToolsLauncher = platformDeps.externalToolsLauncher,
                    bundledPluginsManager = platformDeps.bundledPluginsManager,
                    customToolsManager = platformDeps.customToolsManager,
                    settingsRepository = optionalRepos.settingsRepository,
                    activeItemTracker = platformDeps.activeItemTracker,
                    apiServer = platformDeps.apiServer,
                ),
            ioDispatcher = ioDispatcher,
            computeDispatcher = computeDispatcher,
            onCommitBaselines = { baselines -> quickPricing.saveBaselinesBatch(baselines) },
        )
    }

    init {
        OmcImportCoordinator.observeOmcConverters(
            viewModelScope,
            _state,
            platformDeps.customToolsManager,
            platformDeps.bundledPluginsManager,
        )
        refresh()
    }

    override fun onCleared() {
        super.onCleared()
        refreshJob?.cancel()
        quickPricing.cancel()
        baselineImport.unbindPhotoBridge()
    }

    private fun applyScannerSettings(
        state: ValuationToolsUiState,
        countryDefaults: List<CountryDefaultCatalog>,
    ): ValuationToolsUiState =
        applyScannerSettingsToState(
            state = state,
            countryDefaults = countryDefaults,
            settingsRepository = optionalRepos.settingsRepository,
            cameraBridgeUrl = resolveCameraBridgeUrlForServer(platformDeps.apiServer),
            fallbackImportDir = platformDeps.externalToolsLauncher?.getImportDir().orEmpty(),
        )

    /** Persists the user's last-used Import Catalog Baselines / Scan Page Image selections. */
    fun saveBaselineImportPreferences(prefs: BaselineImportPreferences) = baselineImport.savePreferences(prefs)

    private suspend fun loadReplacementSettings(): ResolvedReplacementSettings =
        withContext(ioDispatcher) {
            ReplacementValuationSettings.load(optionalRepos.databaseSettingsRepository, optionalRepos.settingsRepository)
        }

    /** Reloads inventory, reference items, baselines, rules, spot rates, and Storefront protections. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob =
            viewModelScope.launch {
                _state.update { it.copy(isLoading = true, statusMessage = null) }
                try {
                    val loaded = loadRefreshInputs()
                    val snapshot = loaded.toCacheSnapshot()
                    cache = snapshot
                    val bundle = computeRefreshBundle(loaded, snapshot)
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

    private suspend fun computeRefreshBundle(
        loaded: RefreshLoadedInputs,
        snapshot: ValuationCacheSnapshot,
    ): RefreshStateBundle {
        val (refreshQuery, refreshCategoryId, refreshCountryId) =
            Triple(_state.value.quickPricingQuery, _state.value.quickPricingCategoryId, _state.value.quickPricingCountryId)
        val computed =
            withContext(computeDispatcher) {
                ValuationMetricsCalculator.evaluate(loaded.toEvaluationContext(snapshot))
            }
        val (qpResults, qpCount) =
            withContext(ioDispatcher) {
                quickPricing.loadSearchResults(
                    QuickPricingSearchRequest(
                        query = refreshQuery,
                        categoryId = refreshCategoryId,
                        countryId = refreshCountryId,
                        countries = loaded.countries,
                        fallbackAll = loaded.allRefs,
                        limit = QUICK_PRICING_LIMIT,
                    ),
                )
            }
        val snapshots =
            withContext(ioDispatcher) {
                PortfolioSnapshotRecorder.captureAndLoadSnapshots(
                    valuationRepository,
                    SnapshotCaptureInput(
                        overallSummary = computed.summary,
                        inventory = snapshot.inventory,
                        refMap = computed.refMap,
                        triage = computed.triage,
                        ratesToBase = computed.ratesToBase,
                        baseCurrency = loaded.baseCurrency,
                        baselinesByRef = computed.baselinesByRef,
                        replacementSettings = loaded.replacementSettings,
                        preferredCatalogResolver = computed.prefResolver,
                        conditionsById = snapshot.conditionsById,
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

    private suspend fun loadRefreshInputs(): RefreshLoadedInputs =
        withContext(ioDispatcher) {
            coroutineScope {
                val categoriesDeferred = async { categoriesRepository.getAllCategories().firstOrNull().orEmpty() }
                val countriesDeferred = async { countriesRepository.getAllCountries().firstOrNull().orEmpty() }
                val countryDefaultCatalogsDeferred = async { countriesRepository.getAllCountryDefaultCatalogs() }
                val publishersDeferred = async { optionalRepos.publishersRepository?.getAllPublishers()?.firstOrNull().orEmpty() }
                val currenciesDeferred = async { optionalRepos.currenciesRepository?.getAllCurrencies()?.firstOrNull().orEmpty() }
                val rulesDeferred = async { valuationRepository.getAllValuationRules().firstOrNull().orEmpty() }
                val spotRatesDeferred = async { valuationRepository.getAllMetalSpotRates().firstOrNull().orEmpty() }
                val baselinesDeferred = async { valuationRepository.getAllCatalogBaselines().firstOrNull().orEmpty() }
                val compsDeferred = async { valuationRepository.getAllMarketComps().firstOrNull().orEmpty() }
                val inventoryDeferred = async { inventoryRepository.getAllInventoryItems().firstOrNull().orEmpty() }
                val protectedIdsDeferred = async { valuationRepository.getProtectedStorefrontInventoryIds() }
                val conditionsDeferred =
                    async { optionalRepos.conditionsRepository?.getAllConditions()?.firstOrNull().orEmpty().associateBy { it.id } }
                val setsDeferred = async { optionalRepos.collectibleSetRepository?.getAllSets()?.firstOrNull().orEmpty() }
                val todayIsoDeferred = async { valuationRepository.getCurrentUtcDate() }
                val replacementSettingsDeferred = async { loadReplacementSettings() }

                val categories = categoriesDeferred.await()
                val allRefsDeferred =
                    async { loadAllReferenceItemsForCategories(referenceItemsRepository, categories, CATEGORY_REFERENCE_LOAD_LIMIT) }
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
                    currencies.firstOrNull { it.isBase }?.code ?: currencies.firstOrNull()?.code ?: DEFAULT_CURRENCY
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
        }

    /** Syncs the Quick-Pricing Grid category filter when the host's active [categoryId] changes. */
    fun applyInitialCategory(categoryId: String?) = quickPricing.applyInitialCategory(categoryId)

    /** Executes a Catalog-style dynamic search query for the Quick-Pricing Grid. */
    fun updateQuickPricingSearch(
        query: String,
        categoryId: String? = _state.value.quickPricingCategoryId,
        countryId: String? = _state.value.quickPricingCountryId,
    ) = quickPricing.updateSearch(query, categoryId, countryId)

    /** Returns autocomplete value suggestions for [field] in the Quick-Pricing Search Builder dialog. */
    suspend fun fetchQuickPricingSuggestions(
        field: String,
        prefix: String,
    ): List<String> = quickPricing.fetchSuggestions(field, prefix)

    /** Returns live match count for [query] in the Quick-Pricing Search Builder dialog. */
    suspend fun fetchQuickPricingMatchCount(query: String): Long = quickPricing.fetchMatchCount(query)

    private fun launchValuationMutation(
        actionLabel: String,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("ValuationToolsViewModel", "Failed to $actionLabel: ${e.message}", e)
                _state.update {
                    it.copy(statusMessage = "Failed to $actionLabel: ${e.message ?: "Unknown error"}")
                }
            }
        }
    }

    /** Saves or updates a realization % or bulk-floor valuation rule and recomputes previews. */
    fun saveRule(rule: ValuationRuleModel) {
        launchValuationMutation("save valuation rule") {
            withContext(ioDispatcher) { valuationRepository.saveValuationRule(rule) }
            refresh()
        }
    }

    /** Deletes a valuation rule by [id] and recomputes previews. */
    fun deleteRule(id: String) {
        launchValuationMutation("delete valuation rule") {
            withContext(ioDispatcher) { valuationRepository.deleteValuationRule(id) }
            refresh()
        }
    }

    /** Applies all applicable previewed batch rule updates (automatically skipping locked and Storefront-protected items). */
    fun applyBatchPreview(selectedInventoryIds: Set<String>? = null) {
        val previewItems = _state.value.batchPreviewItems
        launchValuationMutation("apply batch valuation rules") {
            val applied =
                withContext(ioDispatcher) {
                    executeBatchPreviewUpdates(previewItems, selectedInventoryIds, valuationRepository)
                }
            refreshInventoryMetricsInPlace("Updated $applied item(s) via valuation rules.", PortfolioSnapshotTrigger.BATCH_APPLY)
        }
    }

    /** Applies the calculated melt floor directly to a `BELOW_MELT` triage item, preserving its lock state. */
    fun applyMeltFloorToItem(item: TriageItem) {
        val floor = item.suggestedFloorValue ?: return
        val existingLocked = cache.inventory.firstOrNull { it.id == item.inventoryItemId }?.valuationLocked ?: false
        launchValuationMutation("apply melt floor") {
            withContext(ioDispatcher) {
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
            }
            refreshInventoryMetricsInPlace("Applied melt floor (${item.currencyCode} $floor) to ${item.title}.")
        }
    }

    /** Applies melt floors to all currently flagged `BELOW_MELT` items in one pass. */
    fun applyAllMeltFloors() {
        val meltItems =
            _state.value.triageItems.filter { it.category == TriageCategory.BELOW_MELT && it.suggestedFloorValue != null }
        if (meltItems.isEmpty()) return
        val snapshot = cache
        launchValuationMutation("apply melt floors") {
            val applied =
                withContext(ioDispatcher) {
                    executeMeltFloors(meltItems, snapshot.inventory, valuationRepository)
                }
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
        val snapshot = cache
        launchValuationMutation("apply bulk floor") {
            val message =
                withContext(ioDispatcher) {
                    executeBulkFloorCandidates(
                        candidates = candidates,
                        floorValue = floorValue,
                        effectiveCurrency = effectiveCurrency,
                        effectiveNotes = effectiveNotes,
                        cache = snapshot,
                        valuationRepository = valuationRepository,
                    )
                }
            refreshInventoryMetricsInPlace(message, PortfolioSnapshotTrigger.BATCH_APPLY)
        }
    }

    /** Sets a manual valuation directly from the Needs Attention tab without triggering a full reload. */
    fun setQuickInventoryValuation(
        item: TriageItem,
        value: Double,
    ) {
        if (!value.isFinite() || value < 0.0) return
        val existing = cache.inventory.firstOrNull { it.id == item.inventoryItemId }
        launchValuationMutation("save valuation") {
            withContext(ioDispatcher) {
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
            }
            refreshInventoryMetricsInPlace("Saved valuation (${item.currencyCode} $value) for ${item.title}.")
        }
    }

    /** Marks a stale item's current valuation as reviewed today without changing its value or basis. */
    fun markItemValuationReviewed(item: TriageItem) {
        val existing = cache.inventory.firstOrNull { it.id == item.inventoryItemId }
        val currentVal = item.currentValue ?: existing?.currentValue ?: return
        val basis = ValuationBasis.fromCode(existing?.valuationBasis)
        launchValuationMutation("mark valuation reviewed") {
            withContext(ioDispatcher) {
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
            }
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
        val snapshot = cache.copy(inventory = inventory)
        cache = snapshot
        val currentState = _state.value
        val computed =
            withContext(computeDispatcher) {
                val context = ValuationMetricsCalculator.contextFromState(currentState, snapshot, todayIso)
                ValuationMetricsCalculator.evaluate(context)
            }
        val snapshots =
            withContext(ioDispatcher) {
                PortfolioSnapshotRecorder.captureAndLoadSnapshots(
                    valuationRepository,
                    SnapshotCaptureInput(
                        overallSummary = computed.summary,
                        inventory = snapshot.inventory,
                        refMap = computed.refMap,
                        triage = computed.triage,
                        ratesToBase = computed.ratesToBase,
                        baseCurrency = currentState.baseCurrency,
                        baselinesByRef = computed.baselinesByRef,
                        replacementSettings = currentState.replacementSettings,
                        preferredCatalogResolver = computed.prefResolver,
                        conditionsById = snapshot.conditionsById,
                        todayIso = todayIso,
                        triggerSource = triggerSource,
                        rules = currentState.rules,
                    ),
                )
            }
        _state.update {
            it.copy(
                todayIso = todayIso.take(10),
                ownedReferenceItemIds = computed.ownedReferenceItemIds,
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
        launchValuationMutation("record portfolio snapshot") {
            val currentState = _state.value
            val snapshot = cache
            val todayIso = withContext(ioDispatcher) { valuationRepository.getCurrentUtcDate() }
            val snapshots =
                withContext(ioDispatcher) {
                    captureManualSnapshotForState(
                        valuationRepository = valuationRepository,
                        state = currentState,
                        cache = snapshot,
                        todayIso = todayIso,
                        notes = notes,
                    )
                }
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
        launchValuationMutation("delete portfolio snapshot") {
            val updated =
                withContext(ioDispatcher) {
                    valuationRepository.deletePortfolioSnapshot(snapshotId)
                    valuationRepository.getAllPortfolioSnapshots().firstOrNull().orEmpty()
                }
            _state.update { it.copy(portfolioSnapshots = updated, statusMessage = "Deleted portfolio snapshot.") }
        }
    }

    /** Applies a logged comparable sales median to the matching owned inventory item. */
    fun applyCompMedianToItem(item: CompValuationDriftItem) {
        val invId = item.ownedInventoryItemId ?: return
        if (item.isLockedOrProtected) return
        launchValuationMutation("apply comparable sales median") {
            withContext(ioDispatcher) {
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
            }
            refreshInventoryMetricsInPlace("Applied comparable sales median (${item.currencyCode} ${item.medianValue}) to ${item.title}.")
        }
    }

    /** Fetches live precious-metal spot rates online, converts to base currency, and updates melt alerts. */
    fun fetchSpotRatesOnline() {
        val service = platformDeps.metalSpotRateService ?: return
        if (_state.value.isFetchingSpotRates) return
        val baseCurrency = _state.value.baseCurrency.ifBlank { MetalSpotRateService.DEFAULT_CURRENCY }
        _state.update { it.copy(isFetchingSpotRates = true) }
        viewModelScope.launch {
            val result = service.fetchSpotRates(currencyCode = baseCurrency)
            result.fold(
                onSuccess = { fetchResult ->
                    val ratesToBase = ValuationMetricsCalculator.buildRatesToBase(_state.value.currencies)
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
    ) = quickPricing.saveBaseline(referenceItemId, marketState, catalogValue, currencyCode, catalogSource)

    /** Binds the transient mobile `/camera` receiver so phone photos route to the baseline import dialog. */
    fun bindCatalogPagePhotoBridge(onPhotoReceived: (bytes: ByteArray, filename: String) -> Unit) =
        baselineImport.bindPhotoBridge(onPhotoReceived)

    /** Releases the transient mobile `/camera` receiver when the baseline import dialog closes. */
    fun unbindCatalogPagePhotoBridge() = baselineImport.unbindPhotoBridge()

    /** Executes the active baseline extractor plugin on [ioDispatcher] to extract catalog baselines from an image. */
    suspend fun extractBaselinesFromImage(request: BaselineExtractorRequest): BaselineExtractorResponse =
        baselineImport.extractFromImage(request)

    /** Fetches available OpenCode models on demand using the API key from settings. */
    suspend fun fetchOpenCodeModels(opencodeUrl: String): Result<List<String>> = baselineImport.fetchOpenCodeModels(opencodeUrl)

    /** Reads a UTF-8 text file from disk on [ioDispatcher] for CSV/JSON catalog baseline imports. */
    suspend fun readImportTextFile(fullPath: String): String? = baselineImport.readImportTextFile(fullPath)

    /** Parses CSV or JSON baseline content and matches rows off the main thread. */
    suspend fun previewBaselineImport(
        rawContent: String,
        options: BaselineImportOptions,
    ): CatalogBaselineImportPreview = baselineImport.preview(rawContent, options)

    /** Commits approved [rows] from a CSV/JSON baseline import preview and refreshes in place. */
    fun commitBaselineImport(rows: List<BaselineImportPreviewRow>) = baselineImport.commit(rows)

    /** Delegate handling Omnix Market Comps (OMC) matching, converter plugins, and inventory apply. */
    val omcImport: OmcImportHandler by lazy {
        OmcImportHandler(
            viewModelScope, { _state.value }, { cache.inventory }, { cache.comps }, { cache.conditionsById },
            { cache.protectedIds }, valuationRepository, optionalRepos.collectibleSetRepository, referenceItemsRepository,
            optionalRepos.publishersRepository,
            platformDeps.processLauncher ?: platformDeps.externalToolsLauncher?.let(::DefaultPlatformProcessLauncher),
            platformDeps.fileSystemManager ?: platformDeps.externalToolsLauncher?.let(::DefaultFileSystemManager),
            platformDeps.bundledPluginsManager, optionalRepos.settingsRepository,
        ) { msg ->
            val updatedComps = withContext(ioDispatcher) { valuationRepository.getAllMarketComps().firstOrNull().orEmpty() }
            cache = cache.copy(comps = updatedComps)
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
                    platformDeps.processLauncher ?: platformDeps.externalToolsLauncher?.let(::DefaultPlatformProcessLauncher),
                    platformDeps.fileSystemManager ?: platformDeps.externalToolsLauncher?.let(::DefaultFileSystemManager),
                    platformDeps.bundledPluginsManager,
                    optionalRepos.settingsRepository,
                    platformDeps.customToolsManager,
                ),
            onStatusMessage = { msg -> _state.update { it.copy(statusMessage = msg) } },
        )
    }

    /** Loads an image blob from local/database storage for reference item thumbnails. */
    suspend fun loadImageBlob(id: String): ByteArray? = optionalRepos.imageRepository?.getImageBlob(id)

    /** Saves one or more state-based catalog baselines in place and updates batch previews silently. */
    fun saveQuickBaselinesBatch(baselines: List<CatalogBaselineModel>) = quickPricing.saveBaselinesBatch(baselines)

    /** Deletes a catalog baseline in place without resetting scroll or triggering a full reload. */
    fun deleteQuickBaseline(
        baselineId: String,
        referenceItemId: String,
        marketState: String,
    ) = quickPricing.deleteBaseline(baselineId, referenceItemId, marketState)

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
        val snapshot = cache
        val computed =
            withContext(computeDispatcher) {
                val byRef = updatedBaselines.groupBy { it.referenceItemId }
                val context =
                    ValuationMetricsCalculator.contextFromState(
                        state = currentState,
                        cache = snapshot,
                        todayIso = todayIso,
                        baselinesByRefOverride = byRef,
                    )
                ValuationMetricsCalculator.evaluate(context, includeCompSummaries = false)
            }
        _state.update {
            it.copy(
                todayIso = todayIso.take(10),
                baselinesByRefId = computed.baselinesByRef,
                triageItems = computed.triage,
                batchPreviewItems = computed.preview,
                portfolioSummary = computed.summary,
                quickPricingGrid = it.quickPricingGrid.copy(draftValues = it.quickPricingGrid.draftValues - clearedDraftKeys),
                statusMessage = message,
            )
        }
    }

    /** Updates persistent Quick-Pricing Grid selections or unsaved draft values. */
    fun updateQuickPricingGrid(transform: (QuickPricingGridState) -> QuickPricingGridState) = quickPricing.updateGrid(transform)

    /** Clears the transient status banner message. */
    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    /** Persists dismissal of the first-run getting-started card. */
    fun dismissGettingStarted() {
        ValuationPreferencesStore.setGettingStartedDismissed(optionalRepos.settingsRepository, true)
        _state.update { it.copy(isGettingStartedDismissed = true) }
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

private suspend fun executeBulkFloorCandidates(
    candidates: List<TriageItem>,
    floorValue: Double,
    effectiveCurrency: String,
    effectiveNotes: String,
    cache: ValuationCacheSnapshot,
    valuationRepository: ValuationRepository,
): String {
    var applied = 0
    var skippedProtected = 0
    val lockedIds = cache.inventory.filter { it.valuationLocked }.map { it.id }.toSet()
    for (item in candidates) {
        if (item.inventoryItemId in cache.protectedIds || item.inventoryItemId in lockedIds) {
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
    val formattedFloor = formatTwoDecimals(floorValue)
    val skipNote = if (skippedProtected > 0) " ($skippedProtected protected/locked skipped)" else ""
    return "Applied bulk floor ($effectiveCurrency $formattedFloor) to $applied item(s).$skipNote"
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
    val conditionsById: Map<Long, ConditionModel>,
    val sets: List<CollectibleSetModel>,
    val setMembers: Map<String, Set<String>>,
    val allRefs: List<ReferenceItemModel>,
    val todayIso: String,
    val replacementSettings: ResolvedReplacementSettings,
) {
    fun toCacheSnapshot(): ValuationCacheSnapshot =
        ValuationCacheSnapshot(
            inventory = inventory,
            protectedIds = protectedIds,
            comps = allComps,
            conditionsById = conditionsById,
            sets = sets,
            setMembers = setMembers,
        )

    fun toEvaluationContext(cache: ValuationCacheSnapshot): ValuationEvaluationContext =
        ValuationEvaluationContext(
            inventory = cache.inventory,
            referenceItemsById = ValuationMetricsCalculator.buildReferenceItemMap(allRefs),
            baselinesByRefId = baselines.groupBy { it.referenceItemId },
            comps = cache.comps,
            spotRates = spotRates,
            rules = rules,
            ratesToBase = ValuationMetricsCalculator.buildRatesToBase(currencies),
            baseCurrency = baseCurrency,
            todayIso = todayIso,
            protectedIds = cache.protectedIds,
            conditionsById = cache.conditionsById,
            sets = cache.sets,
            setMembers = cache.setMembers,
            replacementSettings = replacementSettings,
            preferredCatalogResolver =
                ValuationMetricsCalculator.buildPreferredCatalogResolver(
                    publishers = pricingPublishers,
                    categories = categories,
                    countryDefaultCatalogs = countryDefaultCatalogs,
                ),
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

private suspend fun captureManualSnapshotForState(
    valuationRepository: ValuationRepository,
    state: ValuationToolsUiState,
    cache: ValuationCacheSnapshot,
    todayIso: String,
    notes: String?,
): List<PortfolioValuationSnapshotModel> {
    val refMap = ValuationMetricsCalculator.buildReferenceItemMap(state.referenceItems, state.quickPricingResults)
    val ratesToBase = ValuationMetricsCalculator.buildRatesToBase(state.currencies)
    val preferredCatalogResolver =
        ValuationMetricsCalculator.buildPreferredCatalogResolver(
            publishers = state.publishers,
            categories = state.categories,
            countryDefaultCatalogs = state.countryDefaultCatalogs,
        )
    return PortfolioSnapshotRecorder.captureAndLoadSnapshots(
        valuationRepository,
        SnapshotCaptureInput(
            overallSummary = state.portfolioSummary,
            inventory = cache.inventory,
            refMap = refMap,
            triage = state.triageItems,
            ratesToBase = ratesToBase,
            baseCurrency = state.baseCurrency,
            baselinesByRef = state.baselinesByRefId,
            replacementSettings = state.replacementSettings,
            preferredCatalogResolver = preferredCatalogResolver,
            conditionsById = cache.conditionsById,
            todayIso = todayIso,
            triggerSource = PortfolioSnapshotTrigger.MANUAL,
            notes = notes,
            rules = state.rules,
        ),
    )
}

private fun readSettingOrDefault(
    settingsRepository: SettingsRepository?,
    key: String,
    default: String,
): String = settingsRepository?.getSetting(key, default)?.trim()?.ifEmpty { default } ?: default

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

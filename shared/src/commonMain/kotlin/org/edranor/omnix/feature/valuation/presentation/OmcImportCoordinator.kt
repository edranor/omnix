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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.domain.tools.PluginResponse
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.settings.presentation.StandalonePluginRunResult
import org.edranor.omnix.feature.settings.presentation.executeStandalonePlugin
import org.edranor.omnix.feature.settings.presentation.probePluginInputFields
import org.edranor.omnix.feature.settings.presentation.resolveEffectivePluginInputFields
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.OmcApplyPreviewContext
import org.edranor.omnix.feature.valuation.domain.OmcImportEngine
import org.edranor.omnix.feature.valuation.domain.OmcImportOptions
import org.edranor.omnix.feature.valuation.domain.OmcImportPreview
import org.edranor.omnix.feature.valuation.domain.OmcInventoryApplyPreviewItem
import org.edranor.omnix.feature.valuation.domain.OmcMatchStatus
import org.edranor.omnix.feature.valuation.domain.OmcPreviewContext
import org.edranor.omnix.feature.valuation.domain.OmcSetMatchPreviewRow
import org.edranor.omnix.feature.valuation.domain.OmcSingleMatchPreviewRow
import org.edranor.omnix.feature.valuation.domain.QuickPricingFilter
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * Coordinates repository reads/writes for Omnix Market Comps (OMC) preview and commit workflows
 * on behalf of [ValuationToolsViewModel].
 */
internal object OmcImportCoordinator {
    /**
     * Observes configured [ToolHook.OMC_EXTRACTOR] plugins and loads their bundled descriptions
     * into [stateFlow] for the Valuation Assistant OMC converter menu.
     */
    fun observeOmcConverters(
        scope: CoroutineScope,
        stateFlow: MutableStateFlow<ValuationToolsUiState>,
        customToolsManager: CustomToolsManager?,
        bundledPluginsManager: BundledPluginsManager?,
    ) {
        customToolsManager?.let { manager ->
            scope.launch {
                manager.tools.collect { tools ->
                    val converters = tools.filter { it.type == CustomToolType.LOCAL_PLUGIN && it.isOmcExtractor }
                    stateFlow.update { it.copy(omcConverterPlugins = converters) }
                }
            }
        }
        bundledPluginsManager?.let { bundled ->
            scope.launch {
                val descriptions =
                    bundled
                        .getAvailablePlugins()
                        .filter { it.hook == ToolHook.OMC_EXTRACTOR }
                        .associate { it.id to it.description }
                stateFlow.update { it.copy(omcConverterDescriptions = descriptions) }
            }
        }
    }

    private const val REFERENCE_PAGE_SIZE = 5000L

    /**
     * Parses [rawJson] and matches single-item and complete-set entries against the full workspace catalog.
     */
    @Suppress("LongParameterList")
    suspend fun buildPreview(
        rawJson: String,
        options: OmcImportOptions,
        state: ValuationToolsUiState,
        existingComps: List<MarketCompModel>,
        valuationRepository: ValuationRepository,
        collectibleSetRepository: CollectibleSetRepository?,
        referenceItemsRepository: ReferenceItemsRepository? = null,
        publishersRepository: PublishersRepository? = null,
    ): OmcImportPreview =
        withContext(Dispatchers.Default) {
            val parsed = OmcImportEngine.parseOmcJson(rawJson)
            if (parsed.error != null || parsed.document == null) {
                return@withContext OmcImportEngine.buildPreview(
                    parseResult = parsed,
                    context = OmcPreviewContext(emptyList(), emptyList(), emptyList()),
                    options = options,
                )
            }
            val sets =
                if (options.includeSets && collectibleSetRepository != null) {
                    withContext(Dispatchers.IO) {
                        collectibleSetRepository.getAllSets().firstOrNull().orEmpty()
                    }
                } else {
                    emptyList()
                }
            val setMembers =
                if (sets.isNotEmpty()) {
                    withContext(Dispatchers.IO) { valuationRepository.getAllSetMemberReferenceIds() }
                } else {
                    emptyMap()
                }
            val existingSetValuations =
                if (sets.isNotEmpty() && collectibleSetRepository != null) {
                    withContext(Dispatchers.IO) {
                        sets.associate { s ->
                            s.id to collectibleSetRepository.getValuationsForSet(s.id).firstOrNull().orEmpty()
                        }
                    }
                } else {
                    emptyMap()
                }

            val allRefs =
                if (referenceItemsRepository != null) {
                    loadAllScopedReferenceItems(referenceItemsRepository, state, options.categoryId)
                } else {
                    (state.referenceItems + state.quickPricingResults).distinctBy { it.id }
                }
            val allPublishers =
                withContext(Dispatchers.IO) {
                    publishersRepository?.getAllPublishers()?.firstOrNull().orEmpty()
                }.ifEmpty { state.publishers }

            OmcImportEngine.buildPreview(
                parseResult = parsed,
                context =
                    OmcPreviewContext(
                        referenceItems = allRefs,
                        countries = state.countries,
                        publishers = allPublishers,
                        countryDefaultCatalogs = state.countryDefaultCatalogs,
                        existingCompsByRefId = existingComps.groupBy { it.referenceItemId },
                        sets = sets,
                        setMembersBySetId = setMembers,
                        existingSetValuationsBySetId = existingSetValuations,
                    ),
                options = options,
            )
        }

    private suspend fun loadAllScopedReferenceItems(
        referenceItemsRepository: ReferenceItemsRepository,
        state: ValuationToolsUiState,
        categoryId: String?,
    ): List<ReferenceItemModel> =
        withContext(Dispatchers.IO) {
            val categoryIds =
                if (!categoryId.isNullOrBlank()) {
                    listOf(categoryId)
                } else {
                    state.categories.map { it.id }
                }
            val collected = LinkedHashMap<String, ReferenceItemModel>()
            for (catId in categoryIds) {
                var offset = 0L
                while (true) {
                    val page =
                        referenceItemsRepository
                            .getReferenceItemsPaged(limit = REFERENCE_PAGE_SIZE, offset = offset, categoryId = catId)
                            .firstOrNull()
                            .orEmpty()
                    if (page.isEmpty()) break
                    page.forEach { collected[it.id] = it }
                    if (page.size < REFERENCE_PAGE_SIZE) break
                    offset += page.size
                }
            }
            if (collected.isEmpty()) {
                (state.referenceItems + state.quickPricingResults).forEach { collected[it.id] = it }
            }
            collected.values.toList()
        }

    /**
     * Computes pre-flight inventory valuation updates for [selectedSingles] and [selectedSets].
     */
    @Suppress("LongParameterList")
    suspend fun buildInventoryApplyPreview(
        selectedSingles: List<OmcSingleMatchPreviewRow>,
        selectedSets: List<OmcSetMatchPreviewRow>,
        state: ValuationToolsUiState,
        inventory: List<InventoryItemModel>,
        existingComps: List<MarketCompModel>,
        conditionsById: Map<Long, ConditionModel>,
        protectedStorefrontIds: Set<String>,
        collectibleSetRepository: CollectibleSetRepository?,
        referenceItemsRepository: ReferenceItemsRepository? = null,
    ): List<OmcInventoryApplyPreviewItem> =
        withContext(Dispatchers.Default) {
            val setIds = selectedSets.map { it.setId }.distinct()
            val setItemsBySetId =
                if (setIds.isNotEmpty() && collectibleSetRepository != null) {
                    withContext(Dispatchers.IO) {
                        setIds.associateWith { id ->
                            collectibleSetRepository.getSetItems(id).firstOrNull().orEmpty()
                        }
                    }
                } else {
                    emptyMap()
                }
            val refMap = (state.referenceItems + state.quickPricingResults).associateBy { it.id }.toMutableMap()
            if (referenceItemsRepository != null) {
                val neededIds =
                    buildSet {
                        selectedSingles.forEach { add(it.referenceItemId) }
                        setItemsBySetId.values.flatten().forEach { add(it.referenceItemId) }
                    }.filter { it !in refMap }
                if (neededIds.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        neededIds.chunked(500).forEach { chunk ->
                            referenceItemsRepository
                                .getReferenceItemsByIds(chunk)
                                .firstOrNull()
                                .orEmpty()
                                .forEach { refMap[it.id] = it }
                        }
                    }
                }
            }
            val ratesToBase = state.currencies.associate { it.code.uppercase() to it.rateToBase }
            OmcImportEngine.buildInventoryApplyPreview(
                selectedSingles = selectedSingles,
                selectedSets = selectedSets,
                context =
                    OmcApplyPreviewContext(
                        inventoryItems = inventory,
                        referenceItemsById = refMap,
                        existingCompsByRefId = existingComps.groupBy { it.referenceItemId },
                        setItemsBySetId = setItemsBySetId,
                        baselinesByRefId = state.baselinesByRefId,
                        conditionsById = conditionsById,
                        ratesToBase = ratesToBase,
                        baseCurrency = state.baseCurrency,
                        protectedStorefrontIds = protectedStorefrontIds,
                        valuationRoundingStep = state.replacementSettings.databaseDefault.roundingStep,
                        todayIso = state.todayIso,
                    ),
            )
        }

    /**
     * Commits approved OMC single comps, set valuations, and optional inventory valuation updates,
     * returning a concise user-facing summary message.
     */
    @Suppress("LongParameterList")
    suspend fun commitImportAndApply(
        selectedSingles: List<OmcSingleMatchPreviewRow>,
        selectedSets: List<OmcSetMatchPreviewRow>,
        applyItems: List<OmcInventoryApplyPreviewItem>,
        conditionsById: Map<Long, ConditionModel>,
        valuationRepository: ValuationRepository,
        collectibleSetRepository: CollectibleSetRepository?,
    ): String {
        var savedSingles = 0
        for (row in selectedSingles) {
            if (row.status == OmcMatchStatus.DUPLICATE) continue
            valuationRepository.saveMarketComp(OmcImportEngine.toMarketCompModel(row))
            savedSingles++
        }

        var savedSets = 0
        if (collectibleSetRepository != null) {
            val conditionByState =
                conditionsById.values
                    .filter { !it.marketState.isNullOrBlank() }
                    .associateBy { it.marketState!!.trim().lowercase() }
            for (setRow in selectedSets) {
                if (setRow.status == OmcMatchStatus.DUPLICATE) continue
                val cond = conditionByState[setRow.marketState.trim().lowercase()]
                collectibleSetRepository.saveValuation(
                    CollectibleSetValuationModel(
                        id = "",
                        setId = setRow.setId,
                        conditionId = cond?.id,
                        valuationDate = setRow.saleDate,
                        price = setRow.salePrice,
                        currency = setRow.currencyCode,
                        valuationType = "MARKET",
                        distributionMode = "AUTO",
                        notes = OmcImportEngine.formatSetValuationNotes(setRow),
                    ),
                )
                savedSets++
            }
        }

        var appliedInventory = 0
        for (item in applyItems) {
            if (item.isLockedOrProtected) continue
            valuationRepository.applyInventoryValuation(
                inventoryItemId = item.inventoryItemId,
                value = item.proposedValue,
                currencyCode = item.proposedCurrency,
                basis = item.basis,
                reviewedAt = "",
                locked = false,
                notes = item.explanation,
                recordHistory = true,
            )
            appliedInventory++
        }

        val parts = mutableListOf<String>()
        if (savedSingles > 0) parts.add("$savedSingles comparable sale(s)")
        if (savedSets > 0) parts.add("$savedSets set valuation(s)")
        val importPart = if (parts.isEmpty()) "No new OMC records saved" else "Imported ${parts.joinToString(" and ")}"
        return if (appliedInventory > 0) {
            "$importPart; applied valuations to $appliedInventory inventory item(s)."
        } else {
            "$importPart."
        }
    }
}

/**
 * Encapsulates Omnix Market Comps (OMC) import, matching, and inventory apply
 * operations so [ValuationToolsViewModel] stays concise and modular.
 */
@Suppress("LongParameterList")
class OmcImportHandler(
    private val scope: CoroutineScope,
    private val stateProvider: () -> ValuationToolsUiState,
    private val inventoryProvider: () -> List<InventoryItemModel>,
    private val compsProvider: () -> List<MarketCompModel>,
    private val conditionsProvider: () -> Map<Long, ConditionModel>,
    private val protectedIdsProvider: () -> Set<String>,
    private val valuationRepository: ValuationRepository,
    private val collectibleSetRepository: CollectibleSetRepository?,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
    private val publishersRepository: PublishersRepository? = null,
    private val processLauncher: PlatformProcessLauncher? = null,
    private val fileSystemManager: FileSystemManager? = null,
    private val bundledPluginsManager: BundledPluginsManager? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val customToolsManager: CustomToolsManager? = null,
    private val onCommitted: (suspend (String) -> Unit),
) {
    /**
     * Resolves [referenceItemIds] against the in-memory cache and fetches any remaining IDs beyond
     * the initial preview cap from [referenceItemsRepository] before launching `ebay_sold_search.py`.
     */
    suspend fun launchEbaySoldSearchByIds(
        referenceItemIds: List<String>,
        preferredPublisherCode: String? = null,
    ): String {
        val uniqueIds = referenceItemIds.distinct()
        if (uniqueIds.isEmpty()) return "No matching catalog items to search on eBay."
        val state = stateProvider()
        val cachedById = (state.referenceItems + state.quickPricingResults).associateBy { it.id }
        val missingIds = uniqueIds.filter { it !in cachedById }
        val fetchedById =
            if (missingIds.isNotEmpty() && referenceItemsRepository != null) {
                missingIds
                    .chunked(REF_ID_LOOKUP_CHUNK_SIZE)
                    .flatMap { chunk ->
                        referenceItemsRepository.getReferenceItemsByIds(chunk).firstOrNull().orEmpty()
                    }.associateBy { it.id }
            } else {
                emptyMap()
            }
        val resolved = uniqueIds.mapNotNull { id -> cachedById[id] ?: fetchedById[id] }
        return launchEbaySoldSearch(resolved, preferredPublisherCode)
    }

    /**
     * Launches the bundled `ebay_sold_search.py` plugin (honoring any customized flags on
     * `builtin_ebay_sold_search` in Settings > Tools) for [items] and returns a user-facing status message.
     */
    suspend fun launchEbaySoldSearch(
        items: List<ReferenceItemModel>,
        preferredPublisherCode: String? = null,
    ): String {
        if (items.isEmpty()) return "No matching catalog items to search on eBay."
        val launcher = processLauncher
        if (launcher == null || !launcher.canExecutePlugins) {
            return "Local plugins are not supported on this platform."
        }

        val configuredDir = settingsRepository?.pluginsLocation?.value?.trim()?.ifEmpty { null }
        val defaultPluginsDir = fileSystemManager?.getDefaultPluginsDir()?.trim()?.ifEmpty { null }
        val workingDir =
            when {
                configuredDir != null && fileSystemManager?.fileExists(configuredDir, EBAY_SOLD_SEARCH_SCRIPT) == true ->
                    configuredDir
                defaultPluginsDir != null -> {
                    if (fileSystemManager.fileExists(defaultPluginsDir, EBAY_SOLD_SEARCH_SCRIPT) == false) {
                        bundledPluginsManager?.extractPlugins(overwrite = false)
                    }
                    defaultPluginsDir
                }
                else -> configuredDir
            }

        val configuredTool =
            customToolsManager?.tools?.value?.firstOrNull { tool ->
                tool.type == CustomToolType.LOCAL_PLUGIN &&
                    (tool.id == EBAY_SOLD_SEARCH_PLUGIN_ID || tool.arguments.contains(EBAY_SOLD_SEARCH_SCRIPT))
            }
        val executable = configuredTool?.path?.trim()?.ifEmpty { null } ?: "python3"
        val baseArgs =
            configuredTool?.arguments?.trim()?.ifEmpty { null }?.let(::tokenizeCommandLine)
                ?: listOf(EBAY_SOLD_SEARCH_SCRIPT)
        val trimmedPub = preferredPublisherCode?.trim()?.takeIf { it.isNotEmpty() }
        val args =
            if (trimmedPub != null && baseArgs.none { it == "--publisher" || it.startsWith("--publisher=") }) {
                baseArgs + listOf("--publisher", trimmedPub)
            } else {
                baseArgs
            }

        val stdinPayload =
            ebaySearchJson.encodeToString(ListSerializer(ReferenceItemModel.serializer()), items)
        val rawOutput =
            withContext(Dispatchers.IO) {
                launcher.executePlugin(
                    executable = executable,
                    args = args,
                    stdin = stdinPayload,
                    workingDir = workingDir,
                )
            }
        if (rawOutput.isNullOrBlank()) {
            return "eBay Sold Search failed to produce output. Verify Python 3 and $EBAY_SOLD_SEARCH_SCRIPT."
        }
        val parsed =
            runCatching { ebaySearchJson.decodeFromString<PluginResponse>(rawOutput.trim()) }.getOrNull()
                ?: return "eBay Sold Search returned unexpected output: ${rawOutput.trim().take(160)}"
        return if (parsed.success == true) {
            parsed.displayMessage?.ifBlank { null }
                ?: "Opened eBay Sold search for ${items.size} item(s)."
        } else {
            "eBay Sold Search error: ${parsed.errorMessage?.ifBlank { null } ?: "Unknown error"}"
        }
    }

    /**
     * Resolves declarative [PluginInputField] definitions for an enabled OMC converter [tool],
     * falling back to bundled manifest metadata or probing `--describe`.
     */
    suspend fun resolveConverterInputFields(tool: CustomTool): List<PluginInputField> {
        val bundled = bundledPluginsManager?.getAvailablePlugins().orEmpty()
        val staticFields = resolveEffectivePluginInputFields(tool, bundled)
        if (staticFields.isNotEmpty()) return staticFields
        return probePluginInputFields(
            tool = tool,
            processLauncher = processLauncher,
            fileSystemManager = fileSystemManager,
            bundledPluginsManager = bundledPluginsManager,
            settingsRepository = settingsRepository,
            tokenizeCommandLine = ::tokenizeCommandLine,
        )
    }

    /** Executes an enabled OMC converter [tool] via JSON stdin/stdout IPC to generate an `.omc.json` file. */
    suspend fun runConverterPlugin(
        tool: CustomTool,
        fields: List<PluginInputField>,
        inputValues: Map<String, String>,
        rawJsonOverride: String? = null,
    ): StandalonePluginRunResult =
        executeStandalonePlugin(
            tool = tool,
            fields = fields,
            inputValues = inputValues,
            rawJsonOverride = rawJsonOverride,
            processLauncher = processLauncher,
            fileSystemManager = fileSystemManager,
            bundledPluginsManager = bundledPluginsManager,
            settingsRepository = settingsRepository,
            tokenizeCommandLine = ::tokenizeCommandLine,
        )

    /** Parses an OMC (`.omc.json`) payload and matches entries against workspace items and sets. */
    suspend fun previewImport(
        rawJson: String,
        options: OmcImportOptions = OmcImportOptions(),
    ): OmcImportPreview =
        OmcImportCoordinator.buildPreview(
            rawJson = rawJson,
            options = options,
            state = stateProvider(),
            existingComps = compsProvider(),
            valuationRepository = valuationRepository,
            collectibleSetRepository = collectibleSetRepository,
            referenceItemsRepository = referenceItemsRepository,
            publishersRepository = publishersRepository,
        )

    /** Computes pre-flight inventory valuation updates from approved OMC single comps and sets. */
    suspend fun previewInventoryApply(
        singles: List<OmcSingleMatchPreviewRow>,
        sets: List<OmcSetMatchPreviewRow>,
    ): List<OmcInventoryApplyPreviewItem> =
        OmcImportCoordinator.buildInventoryApplyPreview(
            selectedSingles = singles,
            selectedSets = sets,
            state = stateProvider(),
            inventory = inventoryProvider(),
            existingComps = compsProvider(),
            conditionsById = conditionsProvider(),
            protectedStorefrontIds = protectedIdsProvider(),
            collectibleSetRepository = collectibleSetRepository,
            referenceItemsRepository = referenceItemsRepository,
        )

    /** Persists approved OMC comps/sets, applies selected inventory updates, and triggers a refresh. */
    fun commitAndApply(
        singles: List<OmcSingleMatchPreviewRow>,
        sets: List<OmcSetMatchPreviewRow>,
        applyItems: List<OmcInventoryApplyPreviewItem>,
    ) {
        if (singles.isEmpty() && sets.isEmpty() && applyItems.isEmpty()) return
        scope.launch {
            val msg =
                OmcImportCoordinator.commitImportAndApply(
                    selectedSingles = singles,
                    selectedSets = sets,
                    applyItems = applyItems,
                    conditionsById = conditionsProvider(),
                    valuationRepository = valuationRepository,
                    collectibleSetRepository = collectibleSetRepository,
                )
            onCommitted(msg)
        }
    }
}

private const val EBAY_SOLD_SEARCH_PLUGIN_ID = "builtin_ebay_sold_search"
private const val EBAY_SOLD_SEARCH_SCRIPT = "ebay_sold_search.py"
private const val REF_ID_LOOKUP_CHUNK_SIZE = 500
private val ebaySearchJson = Json { ignoreUnknownKeys = true }

/**
 * Applies the active Tab 3 (`Catalog Pricing`) post-filters (`ownedOnly`, `missingBaselineOnly`,
 * `sortBy`) to `state.quickPricingResults` so Tab 4 stays in exact parity with Tab 3.
 */
internal fun resolveFilteredQuickPricingItems(state: ValuationToolsUiState): List<ReferenceItemModel> {
    val grid = state.quickPricingGrid
    val targetState = grid.targetState.ifBlank { ValuationTriageEngine.DEFAULT_MARKET_STATE }
    val selectedEditionYear = if (grid.editionYearInitialized) grid.selectedEditionYear else state.currentYear
    val selectedPublisher =
        state.publishers.firstOrNull { it.id == grid.selectedPublisherId } ?: state.publishers.firstOrNull()
    val catalogSource =
        ValuationTriageEngine.formatCatalogSource(selectedPublisher?.name, selectedEditionYear).ifBlank { null }
    return ValuationTriageEngine.filterQuickPricingItems(
        referenceItems = state.quickPricingResults,
        filter =
            QuickPricingFilter(
                ownedOnly = grid.ownedOnly,
                missingBaselineOnly = grid.missingBaselineOnly,
                targetMarketState = targetState,
                targetCatalogSource = catalogSource,
                sortBy = grid.sortBy,
            ),
        ownedReferenceItemIds = state.ownedReferenceItemIds,
        baselinesByRefId = state.baselinesByRefId,
    )
}

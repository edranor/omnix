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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.PluginResponse
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.valuation.domain.QuickPricingFilter
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine

private const val EBAY_SOLD_SEARCH_PLUGIN_ID = "builtin_ebay_sold_search"
private const val EBAY_SOLD_SEARCH_SCRIPT = "ebay_sold_search.py"
private const val REF_ID_LOOKUP_CHUNK_SIZE = 500
private val ebaySearchJson = Json { ignoreUnknownKeys = true }

/** Dependencies required to resolve and execute `ebay_sold_search.py`. */
internal data class EbaySoldSearchDeps(
    val referenceItemsRepository: ReferenceItemsRepository? = null,
    val processLauncher: PlatformProcessLauncher? = null,
    val fileSystemManager: FileSystemManager? = null,
    val bundledPluginsManager: BundledPluginsManager? = null,
    val settingsRepository: SettingsRepository? = null,
    val customToolsManager: CustomToolsManager? = null,
)

/**
 * Delegate encapsulating multi-item eBay Sold search execution for [ValuationToolsViewModel].
 */
class EbaySoldSearchHandler internal constructor(
    private val scope: CoroutineScope,
    private val stateProvider: () -> ValuationToolsUiState,
    private val deps: EbaySoldSearchDeps,
    private val onStatusMessage: (String) -> Unit,
) {
    /** Launches `ebay_sold_search.py` for [items] and reports status via [onStatusMessage]. */
    fun launch(
        items: List<ReferenceItemModel>,
        preferredPublisherCode: String? = null,
    ) {
        scope.launch {
            onStatusMessage(executeEbaySoldSearchPlugin(items, preferredPublisherCode, deps))
        }
    }

    /** Resolves [referenceItemIds] (including items beyond the preview cap) and launches `ebay_sold_search.py`. */
    fun launchByIds(
        referenceItemIds: List<String>,
        preferredPublisherCode: String? = null,
    ) {
        scope.launch {
            onStatusMessage(executeEbaySoldSearchByIds(referenceItemIds, stateProvider(), preferredPublisherCode, deps))
        }
    }
}

/**
 * Precomputed multi-item eBay Sold search scopes for Tab 4 (`Comparable Sales & Spot`).
 */
internal data class MarketCompsEbaySearchScopes(
    val filteredQuickPricingItems: List<ReferenceItemModel>,
    val ownedMissingCompIds: List<String>,
    val staleCompRefIds: List<String>,
    val activeQuickPricingPublisherCode: String?,
)

/**
 * Computes all three eBay Sold search scopes from [state] in a pure, unit-testable presentation helper.
 */
internal fun resolveMarketCompsEbaySearchScopes(state: ValuationToolsUiState): MarketCompsEbaySearchScopes {
    val compRefIds = state.compSummaries.map { it.referenceItemId }.toSet()
    val ownedMissingCompIds = state.ownedReferenceItemIds.filter { it !in compRefIds }
    val staleCompRefIds =
        state.compSummaries
            .asSequence()
            .filter { it.isStaleComps }
            .map { it.referenceItemId }
            .distinct()
            .toList()
    val activeQuickPricingPublisherCode =
        state.publishers.firstOrNull { it.id == state.quickPricingGrid.selectedPublisherId }?.code
    return MarketCompsEbaySearchScopes(
        filteredQuickPricingItems = resolveFilteredQuickPricingItems(state),
        ownedMissingCompIds = ownedMissingCompIds,
        staleCompRefIds = staleCompRefIds,
        activeQuickPricingPublisherCode = activeQuickPricingPublisherCode,
    )
}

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

/**
 * Resolves [referenceItemIds] against the in-memory cache and fetches any remaining IDs beyond
 * the initial preview cap from [referenceItemsRepository] before launching `ebay_sold_search.py`.
 */
internal suspend fun executeEbaySoldSearchByIds(
    referenceItemIds: List<String>,
    state: ValuationToolsUiState,
    preferredPublisherCode: String? = null,
    deps: EbaySoldSearchDeps = EbaySoldSearchDeps(),
): String {
    val uniqueIds = referenceItemIds.distinct()
    if (uniqueIds.isEmpty()) return "No matching catalog items to search on eBay."
    val cachedById = (state.referenceItems + state.quickPricingResults).associateBy { it.id }
    val missingIds = uniqueIds.filter { it !in cachedById }
    val fetchedById =
        if (missingIds.isNotEmpty() && deps.referenceItemsRepository != null) {
            missingIds
                .chunked(REF_ID_LOOKUP_CHUNK_SIZE)
                .flatMap { chunk ->
                    deps.referenceItemsRepository.getReferenceItemsByIds(chunk).firstOrNull().orEmpty()
                }.associateBy { it.id }
        } else {
            emptyMap()
        }
    val resolved = uniqueIds.mapNotNull { id -> cachedById[id] ?: fetchedById[id] }
    return executeEbaySoldSearchPlugin(resolved, preferredPublisherCode, deps)
}

/**
 * Launches the bundled `ebay_sold_search.py` plugin (honoring any customized flags on
 * `builtin_ebay_sold_search` in Settings > Tools) for [items] and returns a user-facing status message.
 */
internal suspend fun executeEbaySoldSearchPlugin(
    items: List<ReferenceItemModel>,
    preferredPublisherCode: String? = null,
    deps: EbaySoldSearchDeps = EbaySoldSearchDeps(),
): String {
    if (items.isEmpty()) return "No matching catalog items to search on eBay."
    val launcher = deps.processLauncher
    if (launcher == null || !launcher.canExecutePlugins) {
        return "Local plugins are not supported on this platform."
    }

    val configuredDir = deps.settingsRepository?.pluginsLocation?.value?.trim()?.ifEmpty { null }
    val defaultPluginsDir = deps.fileSystemManager?.getDefaultPluginsDir()?.trim()?.ifEmpty { null }
    val workingDir =
        when {
            configuredDir != null && deps.fileSystemManager?.fileExists(configuredDir, EBAY_SOLD_SEARCH_SCRIPT) == true ->
                configuredDir
            defaultPluginsDir != null -> {
                if (deps.fileSystemManager.fileExists(defaultPluginsDir, EBAY_SOLD_SEARCH_SCRIPT) == false) {
                    deps.bundledPluginsManager?.extractPlugins(overwrite = false)
                }
                defaultPluginsDir
            }
            else -> configuredDir
        }

    val configuredTool =
        deps.customToolsManager?.tools?.value?.firstOrNull { tool ->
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

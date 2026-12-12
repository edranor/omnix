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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.utils.supportsLocalPlugins
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.settings.presentation.StandalonePluginRunResult
import org.edranor.omnix.feature.settings.ui.RunPluginDialog
import org.edranor.omnix.feature.valuation.domain.CompValuationDriftItem
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.edranor.omnix.feature.valuation.presentation.resolveFilteredQuickPricingItems
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar

private val SPOT_METALS =
    listOf(
        "XAU" to "Gold",
        "XAG" to "Silver",
        "XPT" to "Platinum",
        "XPD" to "Palladium",
    )

/**
 * Callbacks for launching enabled [org.edranor.omnix.core.domain.tools.ToolHook.OMC_EXTRACTOR]
 * converter plugins from [MarketCompsAndSpotTab].
 */
internal data class OmcConverterCallbacks(
    val onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    val resolveInputFields: suspend (CustomTool) -> List<PluginInputField>,
    val onRunConverter: suspend (
        tool: CustomTool,
        fields: List<PluginInputField>,
        values: Map<String, String>,
        rawJsonOverride: String?,
    ) -> StandalonePluginRunResult,
    val onLaunchEbaySoldSearch: ((items: List<ReferenceItemModel>, preferredPublisherCode: String?) -> Unit)? = null,
    val onLaunchEbaySoldSearchByIds: ((referenceItemIds: List<String>, preferredPublisherCode: String?) -> Unit)? = null,
)

/**
 * Tab 4: Collection-wide Market Comps overview paired with live Precious Metal Spot Rates.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList", "LongMethod")
internal fun MarketCompsAndSpotTab(
    state: ValuationToolsUiState,
    onFetchSpotRatesOnline: () -> Unit,
    onApplyCompMedian: (CompValuationDriftItem) -> Unit,
    onOpenReferenceItem: (String) -> Unit,
    omcImportCallbacks: OmcImportDialogCallbacks? = null,
    omcConverterCallbacks: OmcConverterCallbacks? = null,
) {
    var searchQuery by remember { mutableStateOf("") }
    var driftOnly by remember { mutableStateOf(false) }
    var staleOnly by remember { mutableStateOf(false) }
    var showOmcDialog by remember { mutableStateOf(false) }
    var prefilledOmcPath by remember { mutableStateOf("") }
    var showConverterMenu by remember { mutableStateOf(false) }
    var showEbaySearchMenu by remember { mutableStateOf(false) }
    var activeConverterPlugin by remember { mutableStateOf<CustomTool?>(null) }

    val filteredQuickPricingItems =
        remember(
            state.quickPricingResults,
            state.quickPricingGrid,
            state.ownedReferenceItemIds,
            state.baselinesByRefId,
            state.publishers,
            state.currentYear,
        ) {
            resolveFilteredQuickPricingItems(state)
        }
    val ownedMissingCompIds =
        remember(state.ownedReferenceItemIds, state.compSummaries) {
            val compRefIds = state.compSummaries.map { it.referenceItemId }.toSet()
            state.ownedReferenceItemIds.filter { it !in compRefIds }
        }
    val staleCompRefIds =
        remember(state.compSummaries) {
            state.compSummaries
                .asSequence()
                .filter { it.isStaleComps }
                .map { it.referenceItemId }
                .distinct()
                .toList()
        }
    val activeQuickPricingPublisherCode =
        remember(state.publishers, state.quickPricingGrid.selectedPublisherId) {
            state.publishers.firstOrNull { it.id == state.quickPricingGrid.selectedPublisherId }?.code
        }

    val driftCount = remember(state.compSummaries) { state.compSummaries.count { it.disagreesWithValuation } }
    val staleCount = remember(state.compSummaries) { state.compSummaries.count { it.isStaleComps } }
    val filteredComps =
        remember(state.compSummaries, searchQuery, driftOnly, staleOnly) {
            val q = searchQuery.trim()
            state.compSummaries.filter { row ->
                val matchesDrift = !driftOnly || row.disagreesWithValuation
                val matchesStale = !staleOnly || row.isStaleComps
                val matchesQuery =
                    q.isBlank() ||
                        row.title.contains(q, ignoreCase = true) ||
                        row.catalogCode?.contains(q, ignoreCase = true) == true ||
                        MarketStates.displayName(row.marketState).contains(q, ignoreCase = true)
                matchesDrift && matchesStale && matchesQuery
            }
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SpotRatesSummaryCard(
            spotRates = state.spotRates,
            isFetching = state.isFetchingSpotRates,
            canFetchOnline = state.canFetchSpotRatesOnline,
            onFetchOnline = onFetchSpotRatesOnline,
        )

        HorizontalDivider()

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Logged Comparable Sales (${filteredComps.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            FilterChip(
                selected = driftOnly,
                onClick = { driftOnly = !driftOnly },
                label = { Text("Disagrees with Valuation ($driftCount)") },
            )
            FilterChip(
                selected = staleOnly,
                onClick = { staleOnly = !staleOnly },
                label = { Text("Stale (>24m) ($staleCount)") },
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Filter comparable sales...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.width(290.dp),
            )
            val launchEbaySearch = omcConverterCallbacks?.onLaunchEbaySoldSearch
            val launchEbaySearchByIds = omcConverterCallbacks?.onLaunchEbaySoldSearchByIds
            if (supportsLocalPlugins && (launchEbaySearch != null || launchEbaySearchByIds != null)) {
                Box {
                    OutlinedButton(onClick = { showEbaySearchMenu = true }) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Search eBay Sold")
                    }
                    DropdownMenu(
                        expanded = showEbaySearchMenu,
                        onDismissRequest = { showEbaySearchMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Catalog Pricing Filter (${filteredQuickPricingItems.size})") },
                            enabled = filteredQuickPricingItems.isNotEmpty() && launchEbaySearch != null,
                            onClick = {
                                showEbaySearchMenu = false
                                launchEbaySearch?.invoke(filteredQuickPricingItems, activeQuickPricingPublisherCode)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Owned Missing Comps (${ownedMissingCompIds.size})") },
                            enabled = ownedMissingCompIds.isNotEmpty() && launchEbaySearchByIds != null,
                            onClick = {
                                showEbaySearchMenu = false
                                launchEbaySearchByIds?.invoke(ownedMissingCompIds, activeQuickPricingPublisherCode)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Stale Comps >24m (${staleCompRefIds.size})") },
                            enabled = staleCompRefIds.isNotEmpty() && launchEbaySearchByIds != null,
                            onClick = {
                                showEbaySearchMenu = false
                                launchEbaySearchByIds?.invoke(staleCompRefIds, activeQuickPricingPublisherCode)
                            },
                        )
                    }
                }
            }
            if (omcImportCallbacks != null) {
                FilledTonalButton(
                    onClick = {
                        prefilledOmcPath = ""
                        showOmcDialog = true
                    },
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Market Comps (OMC)")
                }
            }
            if (supportsLocalPlugins && omcConverterCallbacks != null && state.omcConverterPlugins.isNotEmpty()) {
                Box {
                    OutlinedButton(onClick = { showConverterMenu = true }) {
                        Icon(Icons.Outlined.Extension, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run OMC Converter")
                    }
                    DropdownMenu(
                        expanded = showConverterMenu,
                        onDismissRequest = { showConverterMenu = false },
                    ) {
                        state.omcConverterPlugins.forEach { plugin ->
                            DropdownMenuItem(
                                text = { Text(plugin.name) },
                                onClick = {
                                    showConverterMenu = false
                                    activeConverterPlugin = plugin
                                },
                            )
                        }
                    }
                }
            }
        }

        if (filteredComps.isEmpty()) {
            Text(
                text =
                    if (state.compSummaries.isEmpty()) {
                        "No comparable sales logged yet. Log sales from any item's Market Data & Comparable Sales section or Inventory Specimen Valuation panel."
                    } else {
                        "No logged comparable sales match your current filter."
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val listState = rememberLazyListState()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                ) {
                    items(filteredComps, key = { "${it.referenceItemId}_${it.marketState}" }) { item ->
                        CompSummaryCard(
                            item = item,
                            onApplyMedian = { onApplyCompMedian(item) },
                            onInspect = { onOpenReferenceItem(item.referenceItemId) },
                        )
                    }
                }
                OmnixVerticalScrollbar(
                    listState = listState,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                )
            }
        }
    }

    if (showOmcDialog && omcImportCallbacks != null) {
        OmcImportDialog(
            state = state,
            callbacks = omcImportCallbacks.copy(onDismiss = { showOmcDialog = false }),
            initialOmcFilePath = prefilledOmcPath,
        )
    }

    val converterTool = activeConverterPlugin
    if (converterTool != null && omcConverterCallbacks != null) {
        RunPluginDialog(
            tool = converterTool,
            description = state.omcConverterDescriptions[converterTool.id],
            defaultDir = state.defaultImportDir,
            resolveInputFields = omcConverterCallbacks.resolveInputFields,
            onRunPlugin = omcConverterCallbacks.onRunConverter,
            onSelectFile = omcConverterCallbacks.onSelectFile,
            onSelectDirectory = omcConverterCallbacks.onSelectDirectory,
            onUseOutputPath =
                if (omcImportCallbacks != null) {
                    { generatedPath ->
                        activeConverterPlugin = null
                        prefilledOmcPath = generatedPath
                        showOmcDialog = true
                    }
                } else {
                    null
                },
            useOutputPathLabel = "Import OMC JSON",
            onDismiss = { activeConverterPlugin = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SpotRatesSummaryCard(
    spotRates: List<MetalSpotRateModel>,
    isFetching: Boolean,
    canFetchOnline: Boolean,
    onFetchOnline: () -> Unit,
) {
    val byCode = remember(spotRates) { spotRates.associateBy { it.metalCode.uppercase() } }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Precious Metal Spot Rates (per Troy Oz)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (canFetchOnline) {
                    FilledTonalButton(
                        enabled = !isFetching,
                        onClick = onFetchOnline,
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Fetching...")
                        } else {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fetch Online")
                        }
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SPOT_METALS.forEach { (code, name) ->
                    val rate = byCode[code]
                    Column {
                        Text(
                            text = "$name ($code)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text =
                                if (rate != null) {
                                    "${rate.currencyCode} ${formatTwoDecimals(rate.pricePerTroyOz)}"
                                } else {
                                    "Not set"
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun CompSummaryCard(
    item: CompValuationDriftItem,
    onApplyMedian: () -> Unit,
    onInspect: () -> Unit,
) {
    val stateLabel = MarketStates.displayName(item.marketState)
    val currentText =
        item.currentValuation?.let { "${item.currencyCode} ${formatTwoDecimals(it)}" }
            ?: if (item.ownedInventoryItemId != null) "Unvalued" else "Not owned"
    val dateSuffix = item.latestSaleDate?.let { " • Latest $it" }.orEmpty()
    val staleSuffix = if (item.isStaleComps) " • Stale (>24m)" else ""
    val salesLabel =
        if (!item.isStaleComps && item.recentCompCount < item.compCount) {
            "${item.recentCompCount} recent / ${item.compCount} total sale(s)"
        } else {
            "${item.compCount} sale(s)"
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.catalogCode?.let { "[$it] " }.orEmpty()}${item.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                val medianText = "${item.currencyCode} ${formatTwoDecimals(item.medianValue)}"
                Text(
                    text = "$stateLabel • $salesLabel • Median $medianText • Current: $currentText$dateSuffix$staleSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.isStaleComps) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.disagreesWithValuation && !item.isLockedOrProtected) {
                FilledTonalButton(onClick = onApplyMedian) {
                    Text("Apply Median")
                }
            } else if (item.isLockedOrProtected && item.disagreesWithValuation) {
                Text(
                    text = "Locked / Listed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onInspect) {
                Text("Inspect")
            }
        }
    }
}

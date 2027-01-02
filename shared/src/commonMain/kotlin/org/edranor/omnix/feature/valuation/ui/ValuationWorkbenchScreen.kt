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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.ValuationPortfolioSummary
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsViewModel
import org.edranor.omnix.ui.navigation.ValuationWorkbenchTab
import org.koin.compose.viewmodel.koinViewModel

/**
 * Top-level `Tools > Valuation Assistant` screen providing:
 * 1. Needs Attention queue with inline resolution actions
 * 2. Realization % & Bulk-Floor Rules with safe selective Batch Apply Preview
 * 3. Inline Catalog Pricing grid (single or side-by-side dual-state)
 * 4. Collection-wide Market Comps overview and live Precious Metal Spot Rates
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
fun ValuationWorkbenchScreen(
    onBack: () -> Unit,
    onOpenReferenceItem: (String) -> Unit,
    initialCategoryId: String? = null,
    initialTab: ValuationWorkbenchTab = ValuationWorkbenchTab.NEEDS_ATTENTION,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    viewModel: ValuationToolsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.tabIndex) }
    var showTrendChart by remember { mutableStateOf(false) }
    val tabs = listOf("Needs Attention", "Rules & Batch Apply", "Catalog Pricing", "Comparable Sales & Spot")
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialCategoryId) {
        viewModel.applyInitialCategory(initialCategoryId)
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short,
        )
        viewModel.clearStatusMessage()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Valuation Assistant", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            if (!state.isLoading) {
                val allScopeCount =
                    remember(state.portfolioSnapshots) {
                        state.portfolioSnapshots.count { it.scopeKey == PortfolioValuationSnapshotModel.SCOPE_ALL }
                    }
                ValuationSummaryStrip(
                    summary = state.portfolioSummary,
                    snapshotCount = allScopeCount,
                    showTrendChart = showTrendChart,
                    onToggleTrendChart = { showTrendChart = !showTrendChart },
                )
                if (showTrendChart) {
                    PortfolioValuationTrendCard(
                        snapshots = state.portfolioSnapshots,
                        categories = state.categories,
                        baseCurrency = state.baseCurrency,
                        todayIso = state.todayIso,
                        onRecordSnapshot = { notes -> viewModel.recordManualPortfolioSnapshot(notes) },
                        onDeleteSnapshot = { id -> viewModel.deletePortfolioSnapshot(id) },
                    )
                }
                if (shouldShowValuationGettingStarted(state.portfolioSummary, state.isGettingStartedDismissed)) {
                    ValuationGettingStartedCard(
                        onSelectTab = { tab -> selectedTab = tab.tabIndex },
                        onDismiss = { viewModel.dismissGettingStarted() },
                    )
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                    )
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 ->
                        ValuationTriageTab(
                            triageItems = state.triageItems,
                            baseCurrency = state.baseCurrency,
                            rules = state.rules,
                            callbacks =
                                TriageCallbacks(
                                    onApplyMeltFloor = { viewModel.applyMeltFloorToItem(it) },
                                    onApplyAllMeltFloors = { viewModel.applyAllMeltFloors() },
                                    onApplyBulkFloorToCandidates = { floor, currency, notes ->
                                        viewModel.applyBulkFloorToCandidates(floor, currency, notes)
                                    },
                                    onSetInlineValue = { item, value -> viewModel.setQuickInventoryValuation(item, value) },
                                    onMarkReviewed = { viewModel.markItemValuationReviewed(it) },
                                    onOpenRulesTab = { selectedTab = 1 },
                                    onOpenReferenceItem = onOpenReferenceItem,
                                ),
                        )
                    1 ->
                        ValuationRulesBatchTab(
                            state = state,
                            onSaveRule = { viewModel.saveRule(it) },
                            onDeleteRule = { viewModel.deleteRule(it) },
                            onApplySelected = { ids -> viewModel.applyBatchPreview(selectedInventoryIds = ids) },
                        )
                    2 ->
                        QuickPricingGridTab(
                            state = state,
                            callbacks =
                                QuickPricingGridCallbacks(
                                    onSearchChange = { query, categoryId, countryId ->
                                        viewModel.updateQuickPricingSearch(query, categoryId, countryId)
                                    },
                                    onUpdateGridState = { transform -> viewModel.updateQuickPricingGrid(transform) },
                                    fetchSuggestions = { field, prefix ->
                                        viewModel.fetchQuickPricingSuggestions(field, prefix)
                                    },
                                    fetchMatchCount = { query -> viewModel.fetchQuickPricingMatchCount(query) },
                                    onSaveBaseline = { refId, mState, value, curr, source ->
                                        viewModel.saveQuickBaseline(refId, mState, value, curr, source)
                                    },
                                    onSaveBaselinesBatch = { baselines ->
                                        viewModel.saveQuickBaselinesBatch(baselines)
                                    },
                                    onDeleteBaseline = { baselineId, refId, mState ->
                                        viewModel.deleteQuickBaseline(baselineId, refId, mState)
                                    },
                                    onLoadImageBlob = { id -> viewModel.loadImageBlob(id) },
                                    onOpenReferenceItem = onOpenReferenceItem,
                                    onSelectImportFile = onSelectFile,
                                    onReadImportFile = { path -> viewModel.readImportTextFile(path) },
                                    onExtractBaselinesFromImage = { req -> viewModel.extractBaselinesFromImage(req) },
                                    onFetchOpenCodeModels = { url -> viewModel.fetchOpenCodeModels(url) },
                                    onBindCatalogPagePhotoBridge = { cb -> viewModel.bindCatalogPagePhotoBridge(cb) },
                                    onUnbindCatalogPagePhotoBridge = { viewModel.unbindCatalogPagePhotoBridge() },
                                    onPreviewBaselineImport = { raw, opts -> viewModel.previewBaselineImport(raw, opts) },
                                    onCommitBaselineImport = { rows -> viewModel.commitBaselineImport(rows) },
                                    onSaveBaselineImportPrefs = { prefs -> viewModel.saveBaselineImportPreferences(prefs) },
                                    onLaunchEbaySoldSearch = { items, pubCode -> viewModel.ebaySoldSearch.launch(items, pubCode) },
                                ),
                        )
                    else ->
                        MarketCompsAndSpotTab(
                            state = state,
                            onFetchSpotRatesOnline = { viewModel.fetchSpotRatesOnline() },
                            onApplyCompMedian = { viewModel.applyCompMedianToItem(it) },
                            onOpenReferenceItem = onOpenReferenceItem,
                            omcImportCallbacks =
                                OmcImportDialogCallbacks(
                                    onSelectFile = onSelectFile,
                                    onReadFile = { path -> viewModel.readImportTextFile(path) },
                                    onPreviewOmc = { raw, opts -> viewModel.omcImport.previewImport(raw, opts) },
                                    onPreviewInventoryApply = { singles, sets ->
                                        viewModel.omcImport.previewInventoryApply(singles, sets)
                                    },
                                    onCommitAndApply = { singles, sets, applyItems ->
                                        viewModel.omcImport.commitAndApply(singles, sets, applyItems)
                                    },
                                    onDismiss = {},
                                ),
                            omcConverterCallbacks =
                                OmcConverterCallbacks(
                                    onSelectFile = onSelectFile,
                                    onSelectDirectory = onSelectDirectory,
                                    resolveInputFields = { tool -> viewModel.omcImport.resolveConverterInputFields(tool) },
                                    onRunConverter = { tool, fields, values, rawJson ->
                                        viewModel.omcImport.runConverterPlugin(tool, fields, values, rawJson)
                                    },
                                ),
                            ebaySoldSearchCallbacks =
                                EbaySoldSearchCallbacks(
                                    onSearchItems = { items, pubCode -> viewModel.ebaySoldSearch.launch(items, pubCode) },
                                    onSearchItemIds = { ids, pubCode -> viewModel.ebaySoldSearch.launchByIds(ids, pubCode) },
                                ),
                        )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ValuationSummaryStrip(
    summary: ValuationPortfolioSummary,
    snapshotCount: Int = 0,
    showTrendChart: Boolean = false,
    onToggleTrendChart: () -> Unit = {},
) {
    val currency = summary.baseCurrency
    val gainLoss = summary.unrealizedGainLoss
    val gainSign = if (gainLoss >= 0.0) "+" else "-"
    val gainColor =
        when {
            gainLoss > 0.0 -> MaterialTheme.colorScheme.primary
            gainLoss < 0.0 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 1.dp,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SummaryMetricChip(
                label = "Valued",
                value = "${summary.valuedCount}/${summary.ownedCount} (${summary.coveragePercent}%)",
            )
            SummaryMetricChip(
                label = "Est. Resale",
                value = "$currency ${formatTwoDecimals(summary.totalEstimatedValue)}",
            )
            if (summary.valuedCount > 0) {
                val thresholdLabel = formatTwoDecimals(summary.keyItemThreshold)
                SummaryMetricChip(
                    label = "Key (≥$thresholdLabel)",
                    value = "${summary.keyItemCount} • $currency ${formatTwoDecimals(summary.keyEstimatedValue)}",
                )
                SummaryMetricChip(
                    label = "Bulk (<$thresholdLabel)",
                    value = "${summary.bulkItemCount} • $currency ${formatTwoDecimals(summary.bulkEstimatedValue)}",
                )
                if (summary.estimatedLotLiquidationValue < summary.totalEstimatedValue - 0.005) {
                    SummaryMetricChip(
                        label = "Est. Lot Sale",
                        value = "$currency ${formatTwoDecimals(summary.estimatedLotLiquidationValue)}",
                    )
                }
            }
            if (summary.completeSetBonusValue > 0.0) {
                SummaryMetricChip(
                    label = "Complete Sets (${summary.completeSetCount})",
                    value = "+$currency ${formatTwoDecimals(summary.completeSetBonusValue)}",
                    valueColor = MaterialTheme.colorScheme.primary,
                )
            }
            SummaryMetricChip(
                label = "Est. Replacement",
                value = "$currency ${formatTwoDecimals(summary.totalReplacementValue)}",
            )
            SummaryMetricChip(
                label = "Cost Basis",
                value = "$currency ${formatTwoDecimals(summary.totalCostBasis)}",
            )
            SummaryMetricChip(
                label = "Unrealized",
                value = "$gainSign$currency ${formatTwoDecimals(kotlin.math.abs(gainLoss))}",
                valueColor = gainColor,
            )
            SummaryMetricChip(
                label = "Locked",
                value = summary.lockedCount.toString(),
            )
            if (summary.valuedCount > 0 &&
                (summary.highConfidenceCount + summary.mediumConfidenceCount + summary.lowConfidenceCount) > 0
            ) {
                SummaryMetricChip(
                    label = "Confidence (H/M/L)",
                    value = "${summary.highConfidenceCount} / ${summary.mediumConfidenceCount} / ${summary.lowConfidenceCount}",
                )
            }
            if (summary.belowMeltCount > 0) {
                SummaryMetricChip(
                    label = "Below Melt",
                    value = summary.belowMeltCount.toString(),
                    valueColor = MaterialTheme.colorScheme.error,
                )
            }
            if (summary.staleCount > 0) {
                SummaryMetricChip(
                    label = "Stale",
                    value = summary.staleCount.toString(),
                    valueColor = MaterialTheme.colorScheme.tertiary,
                )
            }
            OutlinedButton(onClick = onToggleTrendChart) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ShowChart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (snapshotCount > 0) "Trend ($snapshotCount)" else "Trend",
                    style = MaterialTheme.typography.labelMedium,
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = if (showTrendChart) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SummaryMetricChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

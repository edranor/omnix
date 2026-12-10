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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.MeltValueCalculator
import org.edranor.omnix.feature.valuation.domain.PreciousMetalSpec
import org.edranor.omnix.feature.valuation.domain.ResearchLinkBuilder
import org.edranor.omnix.feature.valuation.domain.ResearchQueryContext
import org.edranor.omnix.feature.valuation.domain.ResolvedResearchLink
import org.edranor.omnix.feature.valuation.domain.StateCompSummary
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel
import org.koin.mp.KoinPlatformTools
import kotlin.math.roundToInt

/**
 * Safely resolves [ValuationWorkbenchViewModel] from Koin when Koin is started, or returns `null`
 * in headless Compose tests and previews where Koin has not been initialized.
 */
@Composable
internal fun resolveValuationViewModel(): ValuationWorkbenchViewModel? {
    KoinPlatformTools.defaultContext().getOrNull() ?: return null
    return koinViewModel()
}

/**
 * Collector-Assisted Valuation Workbench section embedded in the Reference Catalog Inspector.
 * Provides 1-click Smart Comps research links, objective melt floor display, state-based
 * catalog baselines, and an auditable Comparable Sales ("Comps") notebook.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ValuationWorkbenchSection(
    item: ReferenceItemModel,
    currencies: List<CurrencyModel> = emptyList(),
    viewModel: ValuationWorkbenchViewModel? = resolveValuationViewModel(),
) {
    if (viewModel == null) return

    LaunchedEffect(item.id) {
        viewModel.bindReferenceItem(item.id)
    }

    val state by viewModel.state.collectAsState()
    val uriHandler = LocalUriHandler.current

    val effectiveCurrencies = currencies.ifEmpty { state.currencies }
    val baseCurrency = state.baseCurrency
    val ratesToBase =
        remember(effectiveCurrencies) {
            effectiveCurrencies.associate { it.code.uppercase() to it.rateToBase }
        }

    var showAddCompDialog by remember { mutableStateOf(false) }
    var showAddBaselineDialog by remember { mutableStateOf(false) }

    val researchLinks =
        remember(
            item.id,
            item.categoryId,
            item.categoryCode,
            item.categoryName,
            item.countryName,
            item.issueYear,
            item.catalogCode,
            item.title,
            item.faceValue,
            state.researchLinkTemplates,
        ) {
            ResearchLinkBuilder.buildLinks(
                ResearchQueryContext(
                    categoryCode = item.categoryName ?: item.categoryCode ?: item.categoryId?.value,
                    countryName = item.countryName,
                    issueYear = item.issueYear?.toInt(),
                    title = item.title,
                    catalogCode = item.catalogCode,
                    faceValue = item.faceValue,
                ),
                templates = state.researchLinkTemplates,
            )
        }

    val compSummaries =
        remember(state.marketComps, baseCurrency, ratesToBase, state.todayIso) {
            ValuationWorkbenchEngine.summarizeCompsByState(
                comps = state.marketComps,
                targetCurrency = baseCurrency,
                ratesToBase = ratesToBase,
                todayIso = state.todayIso,
            )
        }

    val metalSpec = remember(item.details) { MeltValueCalculator.extractSpecFromDetails(item.details) }
    val meltFloor =
        remember(metalSpec, state.metalSpotRates, baseCurrency, ratesToBase) {
            val spec = metalSpec ?: return@remember null
            val spot =
                state.metalSpotRates.firstOrNull { it.metalCode.equals(spec.metalCode, ignoreCase = true) }
                    ?: return@remember null
            MeltValueCalculator.calculateMeltValue(spec, spot, baseCurrency, ratesToBase)
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Market Data & Comparable Sales",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Shared reference baselines and comparable sales used to value physical copies in Inventory.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (researchLinks.isNotEmpty()) {
            ResearchLinksSection(
                researchLinks = researchLinks,
                onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
            )
        }

        if (metalSpec != null) {
            MeltFloorBanner(
                metalSpec = metalSpec,
                meltFloor = meltFloor,
                baseCurrency = baseCurrency,
            )
        }

        CatalogBaselinesSection(
            baselines = state.catalogBaselines,
            onAddBaseline = { showAddBaselineDialog = true },
            onDeleteBaseline = { viewModel.deleteBaseline(it) },
        )

        HorizontalDivider()

        ComparableSalesSection(
            compSummaries = compSummaries,
            marketComps = state.marketComps,
            onLogSale = { showAddCompDialog = true },
            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
            onTogglePinned = { id, pinned -> viewModel.toggleCompPinned(id, pinned) },
            onToggleExcluded = { id, excluded -> viewModel.toggleCompExcluded(id, excluded) },
            onDeleteComp = { viewModel.deleteComp(it) },
        )
    }

    MarketDataEntryDialogs(
        referenceItemId = item.id,
        defaultCurrency = baseCurrency,
        catalogDefaults =
            BaselineCatalogDefaultsContext(
                publishers = state.publishers,
                categories = state.categories,
                countryDefaultCatalogs = state.countryDefaultCatalogs,
                categoryId = item.categoryId?.value,
                countryId = item.countryId?.value,
                settingsDefaultEditionYear = state.defaultCatalogEditionYear,
                currentYear = state.currentYear,
            ),
        showAddCompDialog = showAddCompDialog,
        showAddBaselineDialog = showAddBaselineDialog,
        onDismissCompDialog = { showAddCompDialog = false },
        onDismissBaselineDialog = { showAddBaselineDialog = false },
        onSaveComp = { viewModel.saveComp(it) },
        onSaveBaseline = { viewModel.saveBaseline(it) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ResearchLinksSection(
    researchLinks: List<ResolvedResearchLink>,
    onOpenUrl: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall)) {
        Text(
            text = "Research Live Sales",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            researchLinks.forEach { link ->
                AssistChip(
                    onClick = { onOpenUrl(link.url) },
                    label = { Text(link.name) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun MeltFloorBanner(
    metalSpec: PreciousMetalSpec,
    meltFloor: Double?,
    baseCurrency: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.paddingMedium),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Precious Metal Melt Floor (${metalSpec.metalCode})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${metalSpec.weightGrams}g × ${(metalSpec.fineness * 1000).roundToInt()}/1000 (${((metalSpec.fineTroyOz * 10000).roundToInt() / 10000.0)} oz fine)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text =
                    if (meltFloor != null) {
                        "$baseCurrency ${formatTwoDecimals(meltFloor)}"
                    } else {
                        "Set ${metalSpec.metalCode} spot rate"
                    },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun CatalogBaselinesSection(
    baselines: List<CatalogBaselineModel>,
    onAddBaseline: () -> Unit,
    onDeleteBaseline: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "State Catalog Baselines",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        FilledTonalButton(onClick = onAddBaseline) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Baseline")
        }
    }

    if (baselines.isEmpty()) {
        Text(
            text = "No state baselines logged (e.g., Used, MH, MNH, UNC).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            baselines.forEach { baseline ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = MarketStates.displayName(baseline.marketState),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = baseline.catalogSource,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${baseline.currencyCode} ${formatTwoDecimals(baseline.catalogValue)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { onDeleteBaseline(baseline.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete baseline", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ComparableSalesSection(
    compSummaries: List<StateCompSummary>,
    marketComps: List<MarketCompModel>,
    onLogSale: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onTogglePinned: (String, Boolean) -> Unit,
    onToggleExcluded: (String, Boolean) -> Unit,
    onDeleteComp: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Comparable Sales",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        FilledTonalButton(onClick = onLogSale) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Log Sale")
        }
    }

    if (compSummaries.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            compSummaries.forEach { summary ->
                val countLabel =
                    when {
                        summary.isStale -> "${summary.includedCount} • Stale >24m"
                        summary.recentCount < summary.includedCount -> "${summary.recentCount} recent / ${summary.includedCount}"
                        else -> "${summary.includedCount}"
                    }
                Surface(
                    color =
                        if (summary.isStale) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "${MarketStates.displayName(
                            summary.marketState,
                        )}: ${summary.currencyCode} ${formatTwoDecimals(summary.median)} median ($countLabel)",
                        style = MaterialTheme.typography.labelMedium,
                        color =
                            if (summary.isStale) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (marketComps.isEmpty()) {
        Text(
            text = "No comparable sales logged yet. Use Research Live Sales above and log realized prices you trust.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            marketComps.forEach { comp ->
                ComparableSaleCard(
                    comp = comp,
                    onOpenUrl = onOpenUrl,
                    onTogglePinned = onTogglePinned,
                    onToggleExcluded = onToggleExcluded,
                    onDeleteComp = onDeleteComp,
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ComparableSaleCard(
    comp: MarketCompModel,
    onOpenUrl: (String) -> Unit,
    onTogglePinned: (String, Boolean) -> Unit,
    onToggleExcluded: (String, Boolean) -> Unit,
    onDeleteComp: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (comp.isExcluded) {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${MarketStates.displayName(
                        comp.marketState,
                    )}${comp.gradeLabel?.let { " • $it" }.orEmpty()} — ${comp.currencyCode} ${formatTwoDecimals(
                        comp.totalPrice,
                    )}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (comp.isPinned) FontWeight.Bold else FontWeight.Medium,
                    textDecoration = if (comp.isExcluded) TextDecoration.LineThrough else TextDecoration.None,
                )
                Text(
                    text = "${comp.saleDate} • ${comp.sourceName}${if (comp.shippingCost > 0) {
                        " (incl. ${formatTwoDecimals(comp.shippingCost)} ship)"
                    } else {
                        ""
                    }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                comp.notes?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                comp.sourceUrl?.let { url ->
                    IconButton(onClick = { onOpenUrl(url) }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Open sale URL",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(onClick = { onTogglePinned(comp.id, !comp.isPinned) }) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = if (comp.isPinned) "Unpin sale" else "Pin sale",
                        tint = if (comp.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { onToggleExcluded(comp.id, !comp.isExcluded) }) {
                    Icon(
                        imageVector = if (comp.isExcluded) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (comp.isExcluded) "Include sale" else "Exclude sale",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { onDeleteComp(comp.id) }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete sale", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

internal fun formatTwoDecimals(value: Double): String = org.edranor.omnix.core.utils.formatTwoDecimals(value)

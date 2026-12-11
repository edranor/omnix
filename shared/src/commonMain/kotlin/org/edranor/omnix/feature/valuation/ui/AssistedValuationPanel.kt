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
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.valuation.domain.CrossStateReplacementResolver
import org.edranor.omnix.feature.valuation.domain.FaceValueResolver
import org.edranor.omnix.feature.valuation.domain.InventoryValuationHistoryModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MarketStateResolver
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.MeltValueCalculator
import org.edranor.omnix.feature.valuation.domain.ResearchQueryContext
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationConfidence
import org.edranor.omnix.feature.valuation.domain.ValuationConfidenceAssessment
import org.edranor.omnix.feature.valuation.domain.ValuationConfidenceEvaluator
import org.edranor.omnix.feature.valuation.domain.ValuationSuggestion
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens

/**
 * Assisted Value Picker, Valuation Lock, and History panel embedded in the Inventory Financial Editor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun AssistedValuationPanel(
    referenceItem: ReferenceItemModel?,
    referenceItemId: String,
    inventoryItemId: String?,
    conditionCode: String?,
    conditionDescription: String? = null,
    explicitMarketState: String? = null,
    certService: String? = null,
    certGrade: String? = null,
    conditionMultiplier: Double = ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER,
    unitsPerSpecimen: Int = 1,
    formatMultiplier: Double = 1.0,
    currency: String,
    purchasePrice: Double?,
    currentValue: Double? = null,
    initialValuationBasis: String = "MANUAL",
    initialReviewedAt: String? = null,
    initialLocked: Boolean = false,
    onApplySuggestion: (ValuationSuggestion) -> Unit,
    onLockChanged: ((Boolean) -> Unit)? = null,
    onOpenValuationAssistant: (() -> Unit)? = null,
    viewModel: ValuationWorkbenchViewModel? = resolveValuationViewModel(),
) {
    if (viewModel == null) return

    LaunchedEffect(referenceItemId) {
        viewModel.bindReferenceItem(referenceItemId)
    }
    LaunchedEffect(inventoryItemId) {
        viewModel.bindInventoryItem(inventoryItemId)
    }

    val state by viewModel.state.collectAsState()
    val uriHandler = LocalUriHandler.current

    var valuationLocked by remember(inventoryItemId, initialLocked) { mutableStateOf(initialLocked) }
    var activeBasis by remember(inventoryItemId, initialValuationBasis) {
        mutableStateOf(ValuationBasis.fromCode(initialValuationBasis))
    }
    var showAddCompDialog by remember { mutableStateOf(false) }
    var showAddBaselineDialog by remember { mutableStateOf(false) }
    var showQuickLogPrices by remember(referenceItemId, inventoryItemId) { mutableStateOf(false) }
    var lastResearchSource by remember(referenceItemId, inventoryItemId) { mutableStateOf("eBay Sold") }
    var researchExpandedOverride by remember(referenceItemId, inventoryItemId) { mutableStateOf<Boolean?>(null) }

    val inferredState =
        remember(explicitMarketState, conditionCode, conditionDescription, certService, certGrade) {
            ValuationWorkbenchEngine.resolveMarketState(
                explicitMarketState = explicitMarketState,
                conditionCode = conditionCode,
                conditionDescription = conditionDescription,
                certService = certService,
                certGrade = certGrade,
            )
        }
    val effectiveMarketState = inferredState ?: ValuationTriageEngine.DEFAULT_MARKET_STATE
    val effectiveCurrency = currency.ifBlank { state.baseCurrency }
    val initialGradeLabel = MarketStateResolver.formatCertifiedGradeLabel(certService, certGrade).orEmpty()

    val metalSpec =
        remember(referenceItem?.details) {
            val map = referenceItem?.details ?: emptyMap()
            MeltValueCalculator.extractSpecFromDetails(map)
        }
    val resolvedFaceValue =
        remember(referenceItem) {
            referenceItem?.let(FaceValueResolver::resolve)
        }

    val effectiveDefaults = state.effectiveReplacementDefaults(referenceItem?.categoryId?.value)
    val preferredCatalogNames =
        remember(
            referenceItem?.categoryId?.value,
            referenceItem?.countryId?.value,
            state.publishers,
            state.categories,
            state.countryDefaultCatalogs,
        ) {
            state.preferredCatalogNames(referenceItem?.categoryId?.value, referenceItem?.countryId?.value)
        }
    val researchQueryContext =
        remember(referenceItem, inferredState, certService, certGrade, preferredCatalogNames) {
            referenceItem?.let { item ->
                ResearchQueryContext.fromReferenceItem(
                    item = item,
                    marketState = inferredState,
                    certService = certService,
                    certGrade = certGrade,
                    preferredCatalogNames = preferredCatalogNames,
                )
            }
        }
    val suggestions =
        remember(
            currency,
            state.ratesToBase,
            inferredState,
            referenceItem,
            purchasePrice,
            metalSpec,
            state.metalSpotRates,
            state.marketComps,
            state.catalogBaselines,
            state.valuationRules,
            effectiveDefaults.roundingStep,
            preferredCatalogNames,
            conditionMultiplier,
            state.todayIso,
            unitsPerSpecimen,
            formatMultiplier,
            certService,
            certGrade,
        ) {
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = currency,
                ratesToBase = state.ratesToBase,
                marketState = inferredState,
                categoryId = referenceItem?.categoryId?.value,
                countryId = referenceItem?.countryId?.value,
                issueYear = referenceItem?.issueYear?.toInt(),
                purchasePrice = purchasePrice,
                faceValueNum = resolvedFaceValue?.amount,
                faceValueCurrency = resolvedFaceValue?.currencyCode,
                metalSpec = metalSpec,
                spotRates = state.metalSpotRates,
                comps = state.marketComps,
                baselines = state.catalogBaselines,
                rules = state.valuationRules,
                roundingStep = effectiveDefaults.roundingStep,
                preferredCatalogNames = preferredCatalogNames,
                conditionMultiplier = conditionMultiplier,
                todayIso = state.todayIso,
                unitsPerSpecimen = unitsPerSpecimen,
                formatMultiplier = formatMultiplier,
                certService = certService,
                certGrade = certGrade,
                faceValueText = referenceItem?.faceValue,
                denominationName = referenceItem?.denominationName,
                itemDetails = referenceItem?.details.orEmpty(),
            )
        }

    val confidence =
        remember(
            currentValue,
            activeBasis,
            valuationLocked,
            initialReviewedAt,
            inferredState,
            state.marketComps,
            state.catalogBaselines,
            state.valuationRules,
            state.ratesToBase,
            state.baseCurrency,
            preferredCatalogNames,
            state.todayIso,
            effectiveCurrency,
            referenceItem,
            certService,
            certGrade,
            effectiveDefaults.keyItemThreshold,
        ) {
            val crossStateBaseline =
                if (activeBasis == ValuationBasis.CATALOG_RULE) {
                    CrossStateReplacementResolver
                        .resolveFallbackIfNeeded(
                            useCatalogBaseline = true,
                            rules = state.valuationRules,
                            baselines = state.catalogBaselines,
                            categoryId = referenceItem?.categoryId?.value,
                            countryId = referenceItem?.countryId?.value,
                            issueYear = referenceItem?.issueYear?.toInt(),
                            marketState = inferredState,
                            targetCurrency = effectiveCurrency,
                            ratesToBase = state.ratesToBase,
                            preferredCatalogNames = preferredCatalogNames,
                        )?.baseline
                } else {
                    null
                }
            val currentValueInBase =
                currentValue?.let { value ->
                    ValuationWorkbenchEngine.convertCurrency(value, effectiveCurrency, state.baseCurrency, state.ratesToBase) ?: value
                }
            ValuationConfidenceEvaluator.evaluate(
                currentValue = currentValue,
                basis = activeBasis,
                valuationLocked = valuationLocked,
                valuationReviewedAt = initialReviewedAt,
                marketState = inferredState,
                comps = state.marketComps,
                baselines = state.catalogBaselines,
                preferredCatalogNames = preferredCatalogNames,
                todayIso = state.todayIso,
                fallbackBaseline = crossStateBaseline,
                isCertified = !certService.isNullOrBlank() || !certGrade.isNullOrBlank(),
                lowValueThreshold = effectiveDefaults.keyItemThreshold,
                currentValueInBase = currentValueInBase,
            )
        }

    val defaultResearchExpanded =
        suggestions.isEmpty() ||
            confidence.level == ValuationConfidence.LOW ||
            confidence.level == ValuationConfidence.UNVALUED
    val researchExpanded = researchExpandedOverride ?: defaultResearchExpanded

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            AssistedValuationHeader(
                activeBasis = activeBasis,
                initialReviewedAt = initialReviewedAt,
                confidence = confidence,
                showLockToggle = inventoryItemId != null,
                valuationLocked = valuationLocked,
                onLockChanged = { locked ->
                    valuationLocked = locked
                    onLockChanged?.invoke(locked)
                },
            )

            AssistedValuationSuggestionsList(
                suggestions = suggestions,
                onApplySuggestion = { suggestion ->
                    activeBasis = suggestion.basis
                    onApplySuggestion(suggestion)
                },
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(onClick = { showQuickLogPrices = !showQuickLogPrices }) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Quick Prices", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = { showAddCompDialog = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log Sale", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = { showAddBaselineDialog = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Baseline", style = MaterialTheme.typography.labelMedium)
                }
                if (onOpenValuationAssistant != null) {
                    OutlinedButton(onClick = onOpenValuationAssistant) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Valuation Assistant", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (researchQueryContext != null) {
                    TextButton(onClick = { researchExpandedOverride = !researchExpanded }) {
                        Icon(
                            imageVector = Icons.Outlined.TravelExplore,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Research Live Sales", style = MaterialTheme.typography.labelMedium)
                        Icon(
                            imageVector =
                                if (researchExpanded) {
                                    Icons.Outlined.ExpandLess
                                } else {
                                    Icons.Outlined.ExpandMore
                                },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (showQuickLogPrices) {
                QuickLogPricesBar(
                    currency = effectiveCurrency,
                    sourceName = lastResearchSource,
                    marketStateLabel = MarketStates.displayName(effectiveMarketState),
                    onSourceNameChanged = { lastResearchSource = it },
                    onLogPrices = { prices, source ->
                        val saleDate = state.todayIso ?: "${state.currentYear}-01-01"
                        prices.forEach { price ->
                            viewModel.saveComp(
                                MarketCompModel(
                                    referenceItemId = referenceItemId,
                                    marketState = effectiveMarketState,
                                    gradeLabel = initialGradeLabel.ifBlank { null },
                                    salePrice = price,
                                    currencyCode = effectiveCurrency,
                                    saleDate = saleDate,
                                    sourceName = source,
                                ),
                            )
                        }
                        showQuickLogPrices = false
                    },
                    onClose = { showQuickLogPrices = false },
                )
            }

            if (researchQueryContext != null && researchExpanded) {
                ResearchQueryLauncher(
                    queryContext = researchQueryContext,
                    templates = state.researchLinkTemplates,
                    baseCurrency = effectiveCurrency,
                    onOpenLink = { link ->
                        lastResearchSource = link.name
                        runCatching { uriHandler.openUri(link.url) }
                    },
                )
            }

            if (state.valuationHistory.isNotEmpty()) {
                ValuationHistorySection(
                    history = state.valuationHistory,
                    onDeleteEntry = { viewModel.deleteHistoryEntry(it) },
                )
            }
        }
    }

    MarketDataEntryDialogs(
        referenceItemId = referenceItemId,
        defaultCurrency = effectiveCurrency,
        initialMarketState = effectiveMarketState,
        initialGradeLabel = initialGradeLabel,
        initialSaleDate = state.todayIso.orEmpty(),
        initialSourceName = lastResearchSource,
        catalogDefaults =
            BaselineCatalogDefaultsContext(
                publishers = state.publishers,
                categories = state.categories,
                countryDefaultCatalogs = state.countryDefaultCatalogs,
                categoryId = referenceItem?.categoryId?.value,
                countryId = referenceItem?.countryId?.value,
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

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun AssistedValuationHeader(
    activeBasis: ValuationBasis,
    initialReviewedAt: String?,
    confidence: ValuationConfidenceAssessment,
    showLockToggle: Boolean,
    valuationLocked: Boolean,
    onLockChanged: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Specimen Valuation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (confidence.level != ValuationConfidence.UNVALUED) {
                    val (badgeBg, badgeFg) =
                        when (confidence.level) {
                            ValuationConfidence.HIGH ->
                                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                            ValuationConfidence.MEDIUM ->
                                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                            ValuationConfidence.LOW ->
                                MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                            ValuationConfidence.UNVALUED ->
                                MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = "${confidence.level.displayLabel} confidence",
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            val reviewedPart = initialReviewedAt?.take(10)?.let { " • Reviewed $it" }.orEmpty()
            val reasonPart =
                if (confidence.level != ValuationConfidence.UNVALUED) " • ${confidence.reason}" else ""
            Text(
                text = "Basis: ${activeBasis.displayLabel}$reviewedPart$reasonPart",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showLockToggle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (valuationLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (valuationLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Lock", style = MaterialTheme.typography.labelMedium)
                Switch(
                    checked = valuationLocked,
                    onCheckedChange = onLockChanged,
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun AssistedValuationSuggestionsList(
    suggestions: List<ValuationSuggestion>,
    onApplySuggestion: (ValuationSuggestion) -> Unit,
) {
    if (suggestions.isEmpty()) {
        Text(
            text = "No valuation signals yet. Use Quick Prices, Log Sale, Add Baseline, or Research Live Sales below to populate suggestions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        suggestions.forEach { suggestion ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = suggestion.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (suggestion.isStale) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(4.dp),
                                ) {
                                    Text(
                                        text = "Stale (>24m)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = suggestion.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${suggestion.currencyCode} ${formatTwoDecimals(suggestion.amount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        FilledTonalButton(onClick = { onApplySuggestion(suggestion) }) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ValuationHistorySection(
    history: List<InventoryValuationHistoryModel>,
    onDeleteEntry: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "Valuation History (${history.size})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        history.take(5).forEach { entry ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.valuationDate} • ${entry.valuationBasis.displayLabel} • ${entry.currency} ${formatTwoDecimals(
                        entry.value,
                    )}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onDeleteEntry(entry.id) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete history entry", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

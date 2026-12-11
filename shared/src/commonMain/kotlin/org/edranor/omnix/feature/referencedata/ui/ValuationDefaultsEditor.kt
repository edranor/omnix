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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.formatTwoDecimals
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchUiState
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField

/**
 * Reference Data editor for the database-wide Replacement / Insurance valuation default override
 * stored directly inside the active SQLite database. Per-category overrides are configured in
 * Reference Data -> Categories.
 */
@Composable
fun ValuationDefaultsEditor(
    viewModel: ValuationWorkbenchViewModel,
    onEditCategory: ((CategoryModel) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val valState by viewModel.state.collectAsState()
    val currency = valState.baseCurrency.ifBlank { "USD" }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingMedium),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Database Valuation Defaults",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Configure the database-wide replacement/insurance valuation defaults: uses the higher of a percentage of the matching state catalog baseline (e.g. 30%) and resale × multiplier (with minimum floor), or resale × multiplier only when catalog baseline is disabled. When unset, this database inherits the app-wide default from Settings > Valuation. For category-specific overrides, edit individual categories in Reference Data → Categories.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DatabaseReplacementDefaultCard(
            valState = valState,
            currency = currency,
            onSave = { mult, floor, useCat, catPct, applyFloorToCat, step, bulkLiq, keyThreshold ->
                viewModel.updateReplacementValueDefaults(
                    mult,
                    floor,
                    useCat,
                    catPct,
                    applyFloorToCat,
                    step,
                    bulkLiq,
                    keyThreshold,
                )
            },
            onReset = viewModel::resetReplacementValueDefaults,
        )

        CategoryOverridesSummaryCard(
            valState = valState,
            currency = currency,
            onEditCategory = onEditCategory,
        )
    }
}

@Composable
private fun CategoryOverridesSummaryCard(
    valState: ValuationWorkbenchUiState,
    currency: String,
    onEditCategory: ((CategoryModel) -> Unit)?,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Category Overrides",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Overview of per-category replacement valuation settings in this database. Edit any category to add or clear its override.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (valState.categories.isEmpty()) {
                Text(
                    text = "No categories defined in this database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                valState.categories.forEachIndexed { index, category ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    val override = valState.categoryReplacementOverrides[category.id]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text =
                                    if (override != null) {
                                        val summary = override.formatSummary(currency, formatTwoDecimals(override.floor))
                                        "Custom override: $summary"
                                    } else {
                                        val dbDef = valState.effectiveReplacementDefaults()
                                        val summary = dbDef.formatSummary(currency, formatTwoDecimals(dbDef.floor))
                                        "Inheriting DB default ($summary)"
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    if (override != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                        if (onEditCategory != null) {
                            TextButton(onClick = { onEditCategory(category) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit ${category.name}",
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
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
@Suppress("LongMethod")
private fun DatabaseReplacementDefaultCard(
    valState: ValuationWorkbenchUiState,
    currency: String,
    onSave: (Double, Double, Boolean, Double, Boolean, Double, Double, Double) -> Unit,
    onReset: () -> Unit,
) {
    var useCatalogBaseline by remember(valState.replacementUseCatalogBaseline) {
        mutableStateOf(valState.replacementUseCatalogBaseline)
    }
    var catalogPercentText by remember(valState.replacementCatalogPercent) {
        val pct = valState.replacementCatalogPercent
        mutableStateOf(if (pct % 1.0 == 0.0) pct.toLong().toString() else pct.toString())
    }
    var applyFloorToCatalog by remember(valState.replacementApplyFloorToCatalogBaseline) {
        mutableStateOf(valState.replacementApplyFloorToCatalogBaseline)
    }
    var roundingStep by remember(valState.valuationRoundingStep) {
        mutableStateOf(valState.valuationRoundingStep)
    }
    var bulkLiquidationText by remember(valState.bulkLiquidationPercent) {
        val pct = valState.bulkLiquidationPercent
        mutableStateOf(if (pct % 1.0 == 0.0) pct.toLong().toString() else pct.toString())
    }
    var keyItemThresholdText by remember(valState.keyItemThreshold) {
        mutableStateOf(formatTwoDecimals(valState.keyItemThreshold))
    }
    var multiplierText by remember(valState.replacementValueMultiplier) {
        mutableStateOf(valState.replacementValueMultiplier.toString())
    }
    var floorText by remember(valState.replacementValueFloor) {
        mutableStateOf(formatTwoDecimals(valState.replacementValueFloor))
    }
    val parsedCatalogPercent = ReplacementValuationSettings.parseNonNegativeDouble(catalogPercentText)
    val parsedMult = ReplacementValuationSettings.parseNonNegativeDouble(multiplierText)
    val parsedFloor = ReplacementValuationSettings.parseNonNegativeDouble(floorText)
    val parsedBulkLiq = ReplacementValuationSettings.parsePercent0To100(bulkLiquidationText)
    val parsedKeyThreshold = ReplacementValuationSettings.parseNonNegativeDouble(keyItemThresholdText)
    val isValid =
        parsedMult != null &&
            parsedFloor != null &&
            parsedBulkLiq != null &&
            parsedKeyThreshold != null &&
            (!useCatalogBaseline || parsedCatalogPercent != null)
    val effectiveCatPct = parsedCatalogPercent ?: valState.replacementCatalogPercent
    val effectiveBulkLiq = parsedBulkLiq ?: valState.bulkLiquidationPercent
    val effectiveKeyThreshold = parsedKeyThreshold ?: valState.keyItemThreshold
    val hasChanges =
        parsedMult != valState.replacementValueMultiplier ||
            parsedFloor != valState.replacementValueFloor ||
            useCatalogBaseline != valState.replacementUseCatalogBaseline ||
            effectiveCatPct != valState.replacementCatalogPercent ||
            applyFloorToCatalog != valState.replacementApplyFloorToCatalogBaseline ||
            roundingStep != valState.valuationRoundingStep ||
            effectiveBulkLiq != valState.bulkLiquidationPercent ||
            effectiveKeyThreshold != valState.keyItemThreshold

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Database Default",
                    style = MaterialTheme.typography.titleMedium,
                )
                val appDef =
                    org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(
                        multiplier = valState.appDefaultReplacementMultiplier,
                        floor = valState.appDefaultReplacementFloor,
                        useCatalogBaseline = valState.appDefaultReplacementUseCatalogBaseline,
                        catalogPercent = valState.appDefaultReplacementCatalogPercent,
                        applyFloorToCatalogBaseline = valState.appDefaultReplacementApplyFloorToCatalog,
                        roundingStep = valState.appDefaultValuationRoundingStep,
                        keyItemThreshold = valState.appDefaultKeyItemThreshold,
                    )
                val appSummary = appDef.formatSummary(currency, formatTwoDecimals(appDef.floor))
                val statusText =
                    if (valState.hasDatabaseReplacementOverride) {
                        "Active source: Database override (app-wide default: $appSummary)"
                    } else {
                        "Active source: Inheriting app-wide default ($appSummary)"
                    }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Use % of Catalog Baseline when available",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                    Text(
                        text = "When enabled, Replacement takes the higher of the configured % of a matching catalog baseline and Resale × Multiplier. Disable to always derive from Resale × Multiplier only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = useCatalogBaseline,
                    onCheckedChange = { useCatalogBaseline = it },
                )
            }

            if (useCatalogBaseline) {
                DesktopFormField(
                    label = "Catalog Replacement % (e.g. 30 or 100)",
                    value = catalogPercentText,
                    onValueChange = { catalogPercentText = it },
                    isError = catalogPercentText.isNotBlank() && parsedCatalogPercent == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(0.5f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Apply minimum retail floor to Catalog %",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Text(
                            text = "Ensures catalog-based replacement values never drop below the minimum retail floor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = applyFloorToCatalog,
                        onCheckedChange = { applyFloorToCatalog = it },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                DesktopFormField(
                    label = "Resale Multiplier (e.g. 1.5)",
                    value = multiplierText,
                    onValueChange = { multiplierText = it },
                    isError = multiplierText.isNotBlank() && parsedMult == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Minimum Retail Floor ($currency)",
                    value = floorText,
                    onValueChange = { floorText = it },
                    isError = floorText.isNotBlank() && parsedFloor == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Calculated Price Rounding Step",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                )
                Text(
                    text = "Rounds auto-calculated valuations (rules, comps median, melt, replacement) to this increment. Manual overrides and fixed bulk floors stay exact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.ALLOWED_ROUNDING_STEPS.forEach { step ->
                        val stepLabel = if (step == 0.01) "0.01 (Exact)" else formatTwoDecimals(step)
                        FilterChip(
                            selected = roundingStep == step,
                            onClick = { roundingStep = step },
                            label = { Text(stepLabel) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    DesktopFormField(
                        label = "Low-Value / Key Item Threshold ($currency)",
                        value = keyItemThresholdText,
                        onValueChange = { keyItemThresholdText = it },
                        isError = keyItemThresholdText.isNotBlank() && parsedKeyThreshold == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    DesktopFormField(
                        label = "Bulk Lot Liquidation % (0–100, default 100)",
                        value = bulkLiquidationText,
                        onValueChange = { bulkLiquidationText = it },
                        isError = bulkLiquidationText.isNotBlank() && parsedBulkLiq == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                val thresholdDisplay = formatTwoDecimals(effectiveKeyThreshold)
                Text(
                    text = "Uncertified items below $thresholdDisplay $currency are treated as low-value/bulk items (Bulk Floor & older catalog rules show Medium confidence instead of Low, stay out of Low-Confidence triage, keep Marketplace Research collapsed, and receive the Bulk Lot Liquidation % discount in Estate/Lot views; set to 0.00 to disable).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = valState.hasDatabaseReplacementOverride,
                    onClick = onReset,
                ) {
                    Text("Use App Default")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = isValid && (hasChanges || !valState.hasDatabaseReplacementOverride),
                    onClick = {
                        val mult = parsedMult ?: return@Button
                        val floor = parsedFloor ?: return@Button
                        val bulkLiq = parsedBulkLiq ?: return@Button
                        val keyThreshold = parsedKeyThreshold ?: return@Button
                        onSave(
                            mult,
                            floor,
                            useCatalogBaseline,
                            effectiveCatPct,
                            applyFloorToCatalog,
                            roundingStep,
                            bulkLiq,
                            keyThreshold,
                        )
                    },
                ) {
                    Text("Save DB Default")
                }
            }
        }
    }
}

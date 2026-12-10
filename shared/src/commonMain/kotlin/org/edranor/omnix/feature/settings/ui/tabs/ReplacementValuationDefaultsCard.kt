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

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField

/**
 * Settings card for configuring the application-wide fallback Replacement / Insurance valuation
 * defaults (`max(resale * multiplier, floor)`). Per-database and per-category overrides are
 * managed in Reference Data -> Valuation Defaults.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongMethod")
internal fun ReplacementValuationDefaultsCard(
    defaultCurrency: String,
    viewModel: ValuationWorkbenchViewModel,
) {
    val valState by viewModel.state.collectAsState()
    var useCatalogBaseline by remember(valState.appDefaultReplacementUseCatalogBaseline) {
        mutableStateOf(valState.appDefaultReplacementUseCatalogBaseline)
    }
    var catalogPercentText by remember(valState.appDefaultReplacementCatalogPercent) {
        val pct = valState.appDefaultReplacementCatalogPercent
        mutableStateOf(if (pct % 1.0 == 0.0) pct.toLong().toString() else pct.toString())
    }
    var applyFloorToCatalog by remember(valState.appDefaultReplacementApplyFloorToCatalog) {
        mutableStateOf(valState.appDefaultReplacementApplyFloorToCatalog)
    }
    var roundingStep by remember(valState.appDefaultValuationRoundingStep) {
        mutableStateOf(valState.appDefaultValuationRoundingStep)
    }
    var multiplierText by remember(valState.appDefaultReplacementMultiplier) {
        mutableStateOf(valState.appDefaultReplacementMultiplier.toString())
    }
    var floorText by remember(valState.appDefaultReplacementFloor) {
        mutableStateOf(org.edranor.omnix.core.utils.formatTwoDecimals(valState.appDefaultReplacementFloor))
    }
    var keyItemThresholdText by remember(valState.appDefaultKeyItemThreshold) {
        mutableStateOf(org.edranor.omnix.core.utils.formatTwoDecimals(valState.appDefaultKeyItemThreshold))
    }
    var editionYearText by remember(valState.defaultCatalogEditionYear) {
        mutableStateOf(valState.defaultCatalogEditionYear?.toString().orEmpty())
    }
    val parsedCatalogPercent = ReplacementValuationSettings.parseNonNegativeDouble(catalogPercentText)
    val parsedMult = ReplacementValuationSettings.parseNonNegativeDouble(multiplierText)
    val parsedFloor = ReplacementValuationSettings.parseNonNegativeDouble(floorText)
    val parsedKeyThreshold = ReplacementValuationSettings.parseNonNegativeDouble(keyItemThresholdText)
    val trimmedYear = editionYearText.trim()
    val parsedYear = trimmedYear.toIntOrNull()?.takeIf { it in 1900..2100 }
    val yearValid = trimmedYear.isEmpty() || parsedYear != null
    val isValid =
        parsedMult != null &&
            parsedFloor != null &&
            parsedKeyThreshold != null &&
            yearValid &&
            (!useCatalogBaseline || parsedCatalogPercent != null)
    val effectiveCatPct = parsedCatalogPercent ?: valState.appDefaultReplacementCatalogPercent
    val effectiveKeyThreshold = parsedKeyThreshold ?: valState.appDefaultKeyItemThreshold
    val hasChanges =
        parsedMult != valState.appDefaultReplacementMultiplier ||
            parsedFloor != valState.appDefaultReplacementFloor ||
            useCatalogBaseline != valState.appDefaultReplacementUseCatalogBaseline ||
            effectiveCatPct != valState.appDefaultReplacementCatalogPercent ||
            applyFloorToCatalog != valState.appDefaultReplacementApplyFloorToCatalog ||
            roundingStep != valState.appDefaultValuationRoundingStep ||
            effectiveKeyThreshold != valState.appDefaultKeyItemThreshold ||
            parsedYear != valState.defaultCatalogEditionYear
    val isCustomAppDefault =
        valState.appDefaultReplacementMultiplier != SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER ||
            valState.appDefaultReplacementFloor != SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR ||
            valState.appDefaultReplacementUseCatalogBaseline != SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE ||
            valState.appDefaultReplacementCatalogPercent != SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT ||
            valState.appDefaultReplacementApplyFloorToCatalog != SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG ||
            valState.appDefaultValuationRoundingStep != SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP ||
            valState.appDefaultKeyItemThreshold != SettingsRepository.DEFAULT_KEY_ITEM_THRESHOLD ||
            valState.defaultCatalogEditionYear != null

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
                    text = "Replacement / Insurance Valuation Defaults (App-Wide)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "App-wide fallback used when deriving Replacement / Insurance value for items without a manual override: uses the higher of % of a matching state catalog baseline (e.g. 30%) and resale × multiplier (with minimum floor), or resale × multiplier only when catalog baseline is disabled. Configure database-wide overrides in Reference Data → Valuation Defaults and per-category overrides in Reference Data → Categories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Disable to always derive Replacement / Insurance value from Resale × Multiplier.",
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
                    label = "Default Catalog Replacement % (e.g. 30 or 100)",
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
                            style = MaterialTheme.typography.bodyMedium,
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
                    label = "Default Resale Multiplier (e.g. 1.5)",
                    value = multiplierText,
                    onValueChange = { multiplierText = it },
                    isError = multiplierText.isNotBlank() && parsedMult == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Default Minimum Retail Floor ($defaultCurrency)",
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
                    style = MaterialTheme.typography.bodyMedium,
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
                        val stepLabel =
                            if (step == 0.01) {
                                "0.01 (Exact)"
                            } else {
                                org.edranor.omnix.core.utils.formatTwoDecimals(step)
                            }
                        FilterChip(
                            selected = roundingStep == step,
                            onClick = { roundingStep = step },
                            label = { Text(stepLabel) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                DesktopFormField(
                    label = "Default Low-Value / Key Item Threshold ($defaultCurrency)",
                    value = keyItemThresholdText,
                    onValueChange = { keyItemThresholdText = it },
                    isError = keyItemThresholdText.isNotBlank() && parsedKeyThreshold == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Default Catalog Edition Year (blank = current year)",
                    value = editionYearText,
                    onValueChange = { editionYearText = it.filter(Char::isDigit).take(4) },
                    placeholder = "e.g. 2026",
                    isError = !yearValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Uncertified items below this threshold are treated as low-value/bulk items (Medium confidence instead of red Low confidence on Bulk Floor or older catalog rules, Marketplace Research collapsed by default, and excluded from Low-Confidence triage; set to 0.00 to disable).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = isCustomAppDefault,
                    onClick = { viewModel.resetAppDefaultReplacementValues() },
                ) {
                    Text("Reset to Built-in")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = isValid && hasChanges,
                    onClick = {
                        val mult = parsedMult ?: return@Button
                        val floor = parsedFloor ?: return@Button
                        val keyThreshold = parsedKeyThreshold ?: return@Button
                        if (!yearValid) return@Button
                        viewModel.updateAppDefaultReplacementValues(
                            multiplier = mult,
                            floor = floor,
                            useCatalogBaseline = useCatalogBaseline,
                            catalogPercent = effectiveCatPct,
                            applyFloorToCatalogBaseline = applyFloorToCatalog,
                            roundingStep = roundingStep,
                            keyItemThreshold = keyThreshold,
                        )
                        viewModel.updateDefaultCatalogEditionYear(parsedYear)
                    },
                ) {
                    Text("Save App Defaults")
                }
            }
        }
    }
}

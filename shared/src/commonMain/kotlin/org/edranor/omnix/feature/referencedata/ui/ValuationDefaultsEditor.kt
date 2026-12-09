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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
                text = "Configure the database-wide override for derived replacement values: max(resale × multiplier, minimum floor). When unset, this database inherits the app-wide default from Settings > Financial. For category-specific overrides, edit individual categories in Reference Data → Categories.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DatabaseReplacementDefaultCard(
            valState = valState,
            currency = currency,
            onSave = viewModel::updateReplacementValueDefaults,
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
                                        "Custom override: ${override.multiplier}× / ${override.floor} $currency"
                                    } else {
                                        "Inheriting DB default (${valState.replacementValueMultiplier}× / ${valState.replacementValueFloor} $currency)"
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

@Composable
private fun DatabaseReplacementDefaultCard(
    valState: ValuationWorkbenchUiState,
    currency: String,
    onSave: (Double, Double) -> Unit,
    onReset: () -> Unit,
) {
    var multiplierText by remember(valState.replacementValueMultiplier) {
        mutableStateOf(valState.replacementValueMultiplier.toString())
    }
    var floorText by remember(valState.replacementValueFloor) {
        mutableStateOf(valState.replacementValueFloor.toString())
    }
    val parsedMult = ReplacementValuationSettings.parseNonNegativeDouble(multiplierText)
    val parsedFloor = ReplacementValuationSettings.parseNonNegativeDouble(floorText)
    val isValid = parsedMult != null && parsedFloor != null
    val hasChanges =
        parsedMult != valState.replacementValueMultiplier ||
            parsedFloor != valState.replacementValueFloor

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
                val statusText =
                    if (valState.hasDatabaseReplacementOverride) {
                        "Active source: Database override (app-wide default: ${valState.appDefaultReplacementMultiplier}× / ${valState.appDefaultReplacementFloor} $currency)"
                    } else {
                        "Active source: Inheriting app-wide default (${valState.appDefaultReplacementMultiplier}× / ${valState.appDefaultReplacementFloor} $currency)"
                    }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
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
                        if (parsedMult != null && parsedFloor != null) {
                            onSave(parsedMult, parsedFloor)
                        }
                    },
                ) {
                    Text("Save DB Default")
                }
            }
        }
    }
}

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchUiState
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField

/**
 * Settings card for configuring per-category, per-database, and app-wide fallback
 * Replacement / Insurance valuation defaults (`max(resale * multiplier, floor)`).
 */
@Composable
internal fun ReplacementValuationDefaultsCard(
    defaultCurrency: String,
    viewModel: ValuationWorkbenchViewModel,
) {
    val valState by viewModel.state.collectAsState()
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var scopeMenuExpanded by remember { mutableStateOf(false) }

    val selectedCategory = valState.categories.firstOrNull { it.id == selectedCategoryId }
    val activeCategoryId = selectedCategory?.id
    val activeDefaults = valState.effectiveReplacementDefaults(activeCategoryId)
    val hasCategoryOverride = activeCategoryId != null && activeCategoryId in valState.categoryReplacementOverrides

    var multiplierText by remember(activeCategoryId, activeDefaults.multiplier) {
        mutableStateOf(activeDefaults.multiplier.toString())
    }
    var floorText by remember(activeCategoryId, activeDefaults.floor) {
        mutableStateOf(activeDefaults.floor.toString())
    }
    val parsedMult = multiplierText.toDoubleOrNull()
    val parsedFloor = floorText.toDoubleOrNull()
    val isValid = parsedMult != null && parsedMult >= 0.0 && parsedFloor != null && parsedFloor >= 0.0
    val hasChanges = parsedMult != activeDefaults.multiplier || parsedFloor != activeDefaults.floor
    val differsFromAppDefault =
        parsedMult != valState.appDefaultReplacementMultiplier ||
            parsedFloor != valState.appDefaultReplacementFloor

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
                    text = "Replacement / Insurance Valuation Defaults",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Stored in the current database per category or as a database-wide default (falling back to the app-wide default). Formula: max(resale × multiplier, minimum floor).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = replacementDefaultsStatusText(valState, selectedCategory, hasCategoryOverride, defaultCurrency),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (valState.categories.isNotEmpty()) {
                ReplacementDefaultsScopeSelector(
                    valState = valState,
                    selectedCategory = selectedCategory,
                    hasCategoryOverride = hasCategoryOverride,
                    expanded = scopeMenuExpanded,
                    onExpandedChange = { scopeMenuExpanded = it },
                    onSelectCategory = { selectedCategoryId = it },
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
                    isError = multiplierText.isNotBlank() && (parsedMult == null || parsedMult < 0.0),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Minimum Retail Floor ($defaultCurrency)",
                    value = floorText,
                    onValueChange = { floorText = it },
                    isError = floorText.isNotBlank() && (parsedFloor == null || parsedFloor < 0.0),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            ReplacementDefaultsActionRow(
                selectedCategory = selectedCategory,
                hasCategoryOverride = hasCategoryOverride,
                hasDatabaseOverride = valState.hasDatabaseReplacementOverride,
                formState = ReplacementDefaultsFormState(isValid, hasChanges, differsFromAppDefault, parsedMult, parsedFloor),
                viewModel = viewModel,
            )
        }
    }
}

private data class ReplacementDefaultsFormState(
    val isValid: Boolean,
    val hasChanges: Boolean,
    val differsFromAppDefault: Boolean,
    val multiplier: Double?,
    val floor: Double?,
)

@Composable
private fun ReplacementDefaultsScopeSelector(
    valState: ValuationWorkbenchUiState,
    selectedCategory: CategoryModel?,
    hasCategoryOverride: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectCategory: (String?) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Scope:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            OutlinedButton(
                onClick = { onExpandedChange(true) },
                shape = RoundedCornerShape(8.dp),
            ) {
                val label =
                    when {
                        selectedCategory == null -> "Database Default (all categories)"
                        hasCategoryOverride -> "${selectedCategory.name} (custom)"
                        else -> "${selectedCategory.name} (inheriting)"
                    }
                Text(label)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
            ) {
                DropdownMenuItem(
                    text = { Text("Database Default (all categories)") },
                    onClick = {
                        onSelectCategory(null)
                        onExpandedChange(false)
                    },
                )
                valState.categories.forEach { cat ->
                    val isOverridden = cat.id in valState.categoryReplacementOverrides
                    DropdownMenuItem(
                        text = { Text(if (isOverridden) "${cat.name} (custom)" else cat.name) },
                        onClick = {
                            onSelectCategory(cat.id)
                            onExpandedChange(false)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplacementDefaultsActionRow(
    selectedCategory: CategoryModel?,
    hasCategoryOverride: Boolean,
    hasDatabaseOverride: Boolean,
    formState: ReplacementDefaultsFormState,
    viewModel: ValuationWorkbenchViewModel,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectedCategory != null) {
            TextButton(
                enabled = hasCategoryOverride,
                onClick = { viewModel.resetCategoryReplacementDefaults(selectedCategory.id) },
            ) {
                Text("Inherit DB Default")
            }
            Spacer(Modifier.width(8.dp))
            Button(
                enabled = formState.isValid && (formState.hasChanges || !hasCategoryOverride),
                onClick = {
                    val mult = formState.multiplier
                    val floor = formState.floor
                    if (mult != null && floor != null) {
                        viewModel.updateCategoryReplacementDefaults(selectedCategory.id, mult, floor)
                    }
                },
            ) {
                Text("Save for ${selectedCategory.name}")
            }
        } else {
            TextButton(
                enabled = hasDatabaseOverride,
                onClick = { viewModel.resetReplacementValueDefaults() },
            ) {
                Text("Use App Default")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                enabled = formState.isValid && formState.differsFromAppDefault,
                onClick = {
                    val mult = formState.multiplier
                    val floor = formState.floor
                    if (mult != null && floor != null) {
                        viewModel.updateAppDefaultReplacementValues(mult, floor)
                    }
                },
            ) {
                Text("Set as App Default")
            }
            Spacer(Modifier.width(8.dp))
            Button(
                enabled = formState.isValid && (formState.hasChanges || !hasDatabaseOverride),
                onClick = {
                    val mult = formState.multiplier
                    val floor = formState.floor
                    if (mult != null && floor != null) {
                        viewModel.updateReplacementValueDefaults(mult, floor)
                    }
                },
            ) {
                Text("Save DB Default")
            }
        }
    }
}

private fun replacementDefaultsStatusText(
    valState: ValuationWorkbenchUiState,
    selectedCategory: CategoryModel?,
    hasCategoryOverride: Boolean,
    defaultCurrency: String,
): String {
    val dbMult = valState.replacementValueMultiplier
    val dbFloor = valState.replacementValueFloor
    val appMult = valState.appDefaultReplacementMultiplier
    val appFloor = valState.appDefaultReplacementFloor
    return when {
        selectedCategory != null && hasCategoryOverride ->
            "Active source: Category override for ${selectedCategory.name} (DB default: $dbMult× / $dbFloor $defaultCurrency)"
        selectedCategory != null ->
            "Active source: Inheriting DB default ($dbMult× / $dbFloor $defaultCurrency)"
        valState.hasDatabaseReplacementOverride ->
            "Active source: Database override (app-wide default: $appMult× / $appFloor $defaultCurrency)"
        else ->
            "Active source: App-wide default ($appMult× / $appFloor $defaultCurrency)"
    }
}

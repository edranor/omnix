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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
import org.jetbrains.compose.resources.stringResource

/**
 * A Composable that provides a UI for managing item conditions.
 *
 * It uses a [CrudListEditor] to display a list of conditions and handles
 * adding, editing, and deleting them through various callback functions.
 *
 * @param conditions The list of conditions to display.
 * @param categories The list of categories to choose from.
 * @param editingCondition The condition currently being edited, or null if none.
 * @param deletingCondition The condition currently staged for deletion, or null if none.
 * @param isAdding Whether the user is currently adding a new condition.
 * @param appError An optional error message to display in a dialog.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the condition being edited.
 * @param onAttemptDelete Callback when the user initiates a deletion of a condition.
 * @param onConfirmDelete Callback when the user confirms the deletion.
 * @param onCancelDelete Callback to cancel an ongoing deletion.
 * @param onSave Callback to save a condition with its code, description, and category.
 * @param onClearError Callback to dismiss the error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ConditionEditor(
    conditions: List<ConditionModel>,
    categories: List<CategoryModel>,
    editingCondition: ConditionModel?,
    deletingCondition: ConditionModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (ConditionModel?) -> Unit,
    onAttemptDelete: (ConditionModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (code: String, description: String, categoryId: String?, valueMultiplier: Double, marketState: String?) -> Unit,
    onClearError: () -> Unit,
) {
    var selectedCategoryFilter by remember(categories) { mutableStateOf<String?>(categories.firstOrNull()?.id) }
    val filteredConditions =
        remember(conditions, selectedCategoryFilter) {
            if (selectedCategoryFilter == null) {
                conditions
            } else {
                conditions.filter { it.categoryId == selectedCategoryFilter }
            }
        }

    val columns =
        listOf(
            CrudColumn<ConditionModel>("Code", 0.9f) { Text(it.code) },
            CrudColumn<ConditionModel>("Description", 1.8f) { Text(it.description ?: "-") },
            CrudColumn<ConditionModel>("Market State", 1.3f) { condition ->
                val explicit = condition.marketState?.trim()?.takeIf { s -> s.isNotEmpty() }
                val inferred =
                    if (explicit == null) {
                        ValuationWorkbenchEngine.inferMarketStateFromCondition(condition.code, condition.description)
                    } else {
                        null
                    }
                when {
                    explicit != null -> Text(MarketStates.displayName(explicit))
                    inferred != null ->
                        Text(
                            text = "${MarketStates.displayName(inferred)} (auto)",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    else ->
                        Text(
                            text = "Unmapped",
                            color = MaterialTheme.colorScheme.error,
                        )
                }
            },
            CrudColumn<ConditionModel>("Multiplier", 0.8f) {
                Text("${it.valueMultiplier}×")
            },
            CrudColumn<ConditionModel>("Category", 1.2f) {
                Text(categories.find { cat -> cat.id == it.categoryId }?.name ?: "-")
            },
        )

    CrudListEditor(
        title = "Conditions",
        items = filteredConditions,
        columns = columns,
        headerContent = {
            var filterExpanded by remember { mutableStateOf(false) }
            val currentFilterName = categories.find { it.id == selectedCategoryFilter }?.name ?: "All Categories"
            DesktopDropdownField(
                label = "Category Filter",
                value = currentFilterName,
                expanded = filterExpanded,
                onExpandedChange = { filterExpanded = it },
                modifier = Modifier.width(200.dp),
            ) {
                categories.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat.name) },
                        onClick = {
                            selectedCategoryFilter = cat.id
                            filterExpanded = false
                        },
                    )
                }
            }
        },
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingCondition,
        onRowClick = { onSetEditing(it) },
        inspectorContent =
            if (isAdding || editingCondition != null) {
                {
                    ConditionInspectorPane(
                        isAdding = isAdding,
                        editingCondition = editingCondition,
                        categories = categories,
                        defaultCategoryId = selectedCategoryFilter,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingCondition != null) {
                                { onAttemptDelete(editingCondition) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            if (deletingCondition != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text(stringResource(Res.string.delete_condition)) },
                    text = { Text("Are you sure you want to delete '${deletingCondition.code}'?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text(stringResource(Res.string.delete)) }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text(stringResource(Res.string.error)) },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text(stringResource(Res.string.ok)) }
                    },
                )
            }
        },
    )
}

@Composable
private fun ConditionInspectorPane(
    isAdding: Boolean,
    editingCondition: ConditionModel?,
    categories: List<CategoryModel>,
    defaultCategoryId: String?,
    onClose: () -> Unit,
    onSave: (code: String, description: String, categoryId: String?, valueMultiplier: Double, marketState: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var code by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.code ?: "") }
    var description by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.description ?: "") }
    var multiplierText by remember(isAdding, editingCondition) {
        val mult = editingCondition?.valueMultiplier ?: ConditionModel.DEFAULT_VALUE_MULTIPLIER
        mutableStateOf(mult.toString())
    }
    var selectedMarketState by remember(isAdding, editingCondition) {
        mutableStateOf(editingCondition?.marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() })
    }
    var marketStateExpanded by remember { mutableStateOf(false) }
    val parsedMultiplier = multiplierText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
    val isMultiplierError = multiplierText.isNotBlank() && parsedMultiplier == null
    var selectedCategoryId by remember(isAdding, editingCondition, defaultCategoryId) {
        mutableStateOf(editingCondition?.categoryId ?: defaultCategoryId)
    }
    var categoryExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Conditions",
            title = if (isAdding) "New Condition" else (editingCondition?.description ?: editingCondition?.code ?: "Edit Condition"),
            subtitle = if (isAdding) "Define a condition grade" else "Condition: ${editingCondition?.code}",
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            val selectedCatName = categories.find { it.id == selectedCategoryId }?.name ?: "None"
            DesktopDropdownField(
                label = "Category",
                value = selectedCatName,
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it },
            ) {
                DropdownMenuItem(
                    text = { Text("None") },
                    onClick = {
                        selectedCategoryId = null
                        categoryExpanded = false
                    },
                )
                categories.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat.name) },
                        onClick = {
                            selectedCategoryId = cat.id
                            categoryExpanded = false
                        },
                    )
                }
            }

            DesktopFormField(
                label = stringResource(Res.string.code_e_g_mnh),
                value = code,
                onValueChange = { code = it },
                placeholder = "e.g. MNH",
                focusRequester = focusRequester,
            )

            DesktopFormField(
                label = stringResource(Res.string.description_e_g_mint_never_hin),
                value = description,
                onValueChange = { description = it },
                placeholder = "e.g. Mint Never Hinged",
            )

            val inferredPreview =
                remember(code, description) {
                    ValuationWorkbenchEngine.inferMarketStateFromCondition(code, description)
                }
            val autoOptionLabel =
                if (inferredPreview != null) {
                    "Auto (${MarketStates.displayName(inferredPreview)})"
                } else {
                    "Auto (unmapped)"
                }
            DesktopDropdownField(
                label = "Valuation Market State",
                value = selectedMarketState?.let { MarketStates.displayName(it) } ?: autoOptionLabel,
                expanded = marketStateExpanded,
                onExpandedChange = { marketStateExpanded = it },
            ) {
                DropdownMenuItem(
                    text = { Text(autoOptionLabel) },
                    onClick = {
                        selectedMarketState = null
                        marketStateExpanded = false
                    },
                )
                MarketStates.ALL_PRESETS.forEach { (stateCode, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            selectedMarketState = stateCode
                            marketStateExpanded = false
                        },
                    )
                }
            }
            Text(
                text = "Maps this condition grade to a canonical market state for catalog baselines, valuation rules, and comparable sales. Leave on Auto or pick an explicit state for custom grades.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            DesktopFormField(
                label = "Valuation Quality Multiplier (1.0 = 100%)",
                value = multiplierText,
                onValueChange = { multiplierText = it },
                placeholder = "1.0",
                isError = isMultiplierError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Text(
                text = "Scales catalog-based resale rules and catalog-% replacement values for this condition grade (e.g. 1.25 for Superb, 1.0 for standard VF, 0.5 for Average, 0.15 for Faulty).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = {
                onSave(
                    code,
                    description,
                    selectedCategoryId,
                    parsedMultiplier ?: ConditionModel.DEFAULT_VALUE_MULTIPLIER,
                    selectedMarketState,
                )
            },
            onDelete = onDelete,
            saveEnabled = code.isNotBlank() && !isMultiplierError,
            saveText = if (isAdding) "Create Condition" else "Save Changes",
        )
    }
}

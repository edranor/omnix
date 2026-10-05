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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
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
@OptIn(ExperimentalMaterial3Api::class)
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
    onSave: (code: String, description: String, categoryId: String?) -> Unit,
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
            CrudColumn<ConditionModel>("Code", 1f) { Text(it.code) },
            CrudColumn<ConditionModel>("Description", 2f) { Text(it.description ?: "-") },
            CrudColumn<ConditionModel>("Category", 1.5f) {
                Text(categories.find { cat -> cat.id == it.categoryId }?.name ?: "-")
            },
        )

    CrudListEditor(
        title = "Manage Conditions",
        items = filteredConditions,
        columns = columns,
        headerContent = {
            var filterExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = filterExpanded,
                onExpandedChange = { filterExpanded = !filterExpanded },
            ) {
                OutlinedTextField(
                    value = categories.find { it.id == selectedCategoryFilter }?.name ?: "Select Category",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = filterExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(0.5f),
                )
                ExposedDropdownMenu(
                    expanded = filterExpanded,
                    onDismissRequest = { filterExpanded = false },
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
            }
        },
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCondition != null) {
                var code by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.code ?: "") }
                var description by remember(isAdding, editingCondition) { mutableStateOf(editingCondition?.description ?: "") }
                var selectedCategoryId by remember(isAdding, editingCondition, selectedCategoryFilter) {
                    mutableStateOf(editingCondition?.categoryId ?: selectedCategoryFilter)
                }
                var categoryExpanded by remember { mutableStateOf(false) }

                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Condition" else "Edit Condition") },
                    text = {
                        Column {
                            ExposedDropdownMenuBox(
                                expanded = categoryExpanded,
                                onExpandedChange = { categoryExpanded = !categoryExpanded },
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                OutlinedTextField(
                                    value = categories.find { it.id == selectedCategoryId }?.name ?: "Select Category (Optional)",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Category") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                                )
                                ExposedDropdownMenu(
                                    expanded = categoryExpanded,
                                    onDismissRequest = { categoryExpanded = false },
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
                            }
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text(stringResource(Res.string.code_e_g_mnh)) },
                                singleLine = true,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = Dimens.paddingSmall)
                                        .focusRequester(focusRequester),
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text(stringResource(Res.string.description_e_g_mint_never_hin)) },
                                singleLine = true,
                                modifier =
                                    Modifier.fillMaxWidth().onKeyEvent {
                                        if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                            onSave(code, description, selectedCategoryId)
                                            true
                                        } else {
                                            false
                                        }
                                    },
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { onSave(code, description, selectedCategoryId) }) { Text(stringResource(Res.string.save)) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            onSetAdding(false)
                            onSetEditing(null)
                        }) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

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

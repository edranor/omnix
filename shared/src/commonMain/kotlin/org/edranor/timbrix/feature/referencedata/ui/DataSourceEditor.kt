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

package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import org.edranor.timbrix.feature.referencedata.domain.DataSourceModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CrudColumn
import org.edranor.timbrix.ui.components.CrudListEditor
import org.jetbrains.compose.resources.stringResource
import timbrix_kmp.shared.generated.resources.*

/**
 * A Composable that provides a UI for managing data sources.
 *
 * @param dataSources The list of data sources to display.
 * @param editingDataSource The data source currently being edited, or null if none.
 * @param deletingDataSource The data source currently staged for deletion, or null if none.
 * @param isAdding Whether the user is currently adding a new data source.
 * @param appError An optional error message to display in a dialog.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the data source being edited.
 * @param onAttemptDelete Callback when the user initiates a deletion of a data source.
 * @param onConfirmDelete Callback when the user confirms the deletion.
 * @param onCancelDelete Callback to cancel an ongoing deletion.
 * @param onSave Callback to save a data source.
 * @param onClearError Callback to dismiss the error dialog.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun DataSourceEditor(
    dataSources: List<DataSourceModel>,
    editingDataSource: DataSourceModel?,
    deletingDataSource: DataSourceModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (DataSourceModel?) -> Unit,
    onAttemptDelete: (DataSourceModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (id: String, name: String, code: String?, baseUrl: String?) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<DataSourceModel>("ID", 1f) { Text(it.id) },
            CrudColumn<DataSourceModel>("Name", 1f) { Text(it.name) },
            CrudColumn<DataSourceModel>("Code", 1f) { Text(it.code ?: "-") },
            CrudColumn<DataSourceModel>("Base URL", 2f) { Text(it.baseUrl ?: "-") },
        )

    CrudListEditor(
        title = "Manage Data Sources",
        items = dataSources,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingDataSource != null) {
                var id by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.id ?: "") }
                var name by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.name ?: "") }
                var code by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.code ?: "") }
                var baseUrl by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.baseUrl ?: "") }

                val isValid = id.isNotBlank() && name.isNotBlank()
                val isEditing = editingDataSource != null

                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Data Source" else "Edit Data Source") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = id,
                                onValueChange = { id = it },
                                label = { Text("ID (e.g. src_custom)") },
                                singleLine = true,
                                enabled = !isEditing,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = Dimens.paddingSmall)
                                        .focusRequester(focusRequester),
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text("Code (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = baseUrl,
                                onValueChange = { baseUrl = it },
                                label = { Text("Base URL (optional)") },
                                singleLine = true,
                                modifier =
                                    Modifier.fillMaxWidth().onKeyEvent {
                                        if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                            if (isValid) {
                                                onSave(id, name, code.takeIf { it.isNotBlank() }, baseUrl.takeIf { it.isNotBlank() })
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    },
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { onSave(id, name, code.takeIf { it.isNotBlank() }, baseUrl.takeIf { it.isNotBlank() }) },
                            enabled = isValid,
                        ) {
                            Text(stringResource(Res.string.save))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            onSetAdding(false)
                            onSetEditing(null)
                        }) {
                            Text(stringResource(Res.string.cancel))
                        }
                    },
                )
            }

            if (deletingDataSource != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Confirm Delete") },
                    text = { Text("Are you sure you want to delete '${deletingDataSource.name}'?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text("Cancel") }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text("Error") },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text("OK") }
                    },
                )
            }
        },
    )
}

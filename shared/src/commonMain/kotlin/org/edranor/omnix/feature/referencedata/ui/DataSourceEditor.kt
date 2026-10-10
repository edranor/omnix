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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
import org.jetbrains.compose.resources.stringResource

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
    onSave: (id: String, name: String, code: String?) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<DataSourceModel>("ID", 1f) { Text(it.id) },
            CrudColumn<DataSourceModel>("Name", 1f) { Text(it.name) },
            CrudColumn<DataSourceModel>("Code", 1f) { Text(it.code ?: "-") },
        )

    CrudListEditor(
        title = "Data Sources",
        items = dataSources,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingDataSource,
        onRowClick = { onSetEditing(it) },
        inspectorContent =
            if (isAdding || editingDataSource != null) {
                {
                    DataSourceInspectorPane(
                        isAdding = isAdding,
                        editingDataSource = editingDataSource,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingDataSource != null) {
                                { onAttemptDelete(editingDataSource) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            if (deletingDataSource != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Data Source") },
                    text = { Text("Are you sure you want to delete '${deletingDataSource.name}'?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) {
                            Text(stringResource(Res.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) {
                            Text(stringResource(Res.string.cancel))
                        }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text(stringResource(Res.string.error)) },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) {
                            Text(stringResource(Res.string.ok))
                        }
                    },
                )
            }
        },
    )
}

@Composable
private fun DataSourceInspectorPane(
    isAdding: Boolean,
    editingDataSource: DataSourceModel?,
    onClose: () -> Unit,
    onSave: (id: String, name: String, code: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var id by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.id ?: "") }
    var name by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.name ?: "") }
    var code by remember(isAdding, editingDataSource) { mutableStateOf(editingDataSource?.code ?: "") }

    val isValid = id.isNotBlank() && name.isNotBlank()
    val isEditing = editingDataSource != null

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Data Sources",
            title = if (isAdding) "New Data Source" else (editingDataSource?.name ?: "Edit Data Source"),
            subtitle = if (isAdding) "Register a new external data source" else "Data Source: ${editingDataSource?.name}",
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
            DesktopFormField(
                label = "ID",
                value = id,
                onValueChange = { id = it },
                placeholder = "e.g. src_custom",
                readOnly = isEditing,
                focusRequester = focusRequester,
            )

            DesktopFormField(
                label = "Name",
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. Colnect Online",
            )

            DesktopFormField(
                label = "Code (optional)",
                value = code,
                onValueChange = { code = it },
                placeholder = "e.g. CLN",
            )
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = { onSave(id, name, code.takeIf { it.isNotBlank() }) },
            onDelete = onDelete,
            saveText = if (isAdding) "Add Data Source" else "Save Changes",
            saveEnabled = isValid,
        )
    }
}

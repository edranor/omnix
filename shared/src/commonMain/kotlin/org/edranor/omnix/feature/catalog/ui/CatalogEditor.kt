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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.jetbrains.compose.resources.stringResource

/**
 * A composable that provides a CRUD interface for managing catalog models.
 *
 * @param catalogs The list of catalogs currently available.
 * @param editingCatalog The catalog currently being edited, or null if none.
 * @param deletingCatalog The catalog currently pending deletion, or null if none.
 * @param isAdding Indicates whether a new catalog is currently being added.
 * @param appError An optional error message to display in a dialog.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set the currently editing catalog.
 * @param onAttemptDelete Callback to initiate the deletion process for a catalog.
 * @param onConfirmDelete Callback to confirm the deletion of the pending catalog.
 * @param onCancelDelete Callback to cancel the deletion process.
 * @param onSave Callback to save a new or edited catalog.
 * @param onClearError Callback to clear the current application error.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogEditor(
    catalogs: List<PublisherModel>,
    editingCatalog: PublisherModel?,
    deletingCatalog: PublisherModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (PublisherModel?) -> Unit,
    onAttemptDelete: (PublisherModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (code: String, name: String, isPricingCatalog: Boolean) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<PublisherModel>("Code", 1f) { Text(it.code) },
            CrudColumn<PublisherModel>("Name", 2f) { Text(it.name) },
            CrudColumn<PublisherModel>("Pricing", 1f) {
                Text(if (it.isPricingCatalog) "Yes" else "No")
            },
        )

    CrudListEditor(
        title = "Manage Publishers",
        items = catalogs,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCatalog != null) {
                var code by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.code ?: "") }
                var name by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.name ?: "") }
                var isPricingCatalog by remember(isAdding, editingCatalog) {
                    mutableStateOf(editingCatalog?.isPricingCatalog ?: true)
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Publisher" else "Edit Publisher") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text(stringResource(Res.string.code_e_g_sg)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(Res.string.name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            androidx.compose.foundation.layout.Row(
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = isPricingCatalog,
                                    onCheckedChange = { isPricingCatalog = it },
                                )
                                Text(
                                    text = "Valuation / Pricing Catalog",
                                    modifier = Modifier.padding(start = Dimens.paddingSmall),
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = { onSave(code, name, isPricingCatalog) }) { Text(stringResource(Res.string.save)) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            onSetAdding(false)
                            onSetEditing(null)
                        }) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (deletingCatalog != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Publisher") },
                    text = { Text("Are you sure you want to delete '${deletingCatalog.name}'?") },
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

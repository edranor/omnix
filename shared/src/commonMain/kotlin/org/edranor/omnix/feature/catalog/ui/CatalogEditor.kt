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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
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
    onSave: (code: String, name: String, isPricingCatalog: Boolean, defaultEditionYear: Int?) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<PublisherModel>("Code", 1f) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                ) {
                    Text(
                        text = it.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            },
            CrudColumn<PublisherModel>("Name", 2f) {
                Text(it.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            CrudColumn<PublisherModel>("Pricing", 0.8f) {
                Text(if (it.isPricingCatalog) "Yes" else "No", maxLines = 1)
            },
            CrudColumn<PublisherModel>("Edition", 0.8f) {
                Text(
                    text = it.defaultEditionYear?.toString() ?: "—",
                    color =
                        if (it.defaultEditionYear != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                    maxLines = 1,
                )
            },
        )

    CrudListEditor(
        title = "Publishers",
        items = catalogs,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingCatalog,
        onRowClick = { onSetEditing(it) },
        inspectorContent =
            if (isAdding || editingCatalog != null) {
                {
                    CatalogInspectorPane(
                        isAdding = isAdding,
                        editingCatalog = editingCatalog,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingCatalog != null) {
                                { onAttemptDelete(editingCatalog) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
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

@Composable
private fun CatalogInspectorPane(
    isAdding: Boolean,
    editingCatalog: PublisherModel?,
    onClose: () -> Unit,
    onSave: (code: String, name: String, isPricingCatalog: Boolean, defaultEditionYear: Int?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var code by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.code ?: "") }
    var name by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.name ?: "") }
    var isPricingCatalog by remember(isAdding, editingCatalog) {
        mutableStateOf(editingCatalog?.isPricingCatalog ?: true)
    }
    var editionYearText by remember(isAdding, editingCatalog) {
        mutableStateOf(editingCatalog?.defaultEditionYear?.toString().orEmpty())
    }
    val trimmedYear = editionYearText.trim()
    val parsedYear = trimmedYear.toIntOrNull()?.takeIf { it in 1900..2100 }
    val yearValid = trimmedYear.isEmpty() || parsedYear != null

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Publishers",
            title = if (isAdding) "New Publisher" else (editingCatalog?.name ?: "Edit Publisher"),
            subtitle = if (isAdding) "Add a stamp/coin catalog publisher" else "Publisher: ${editingCatalog?.name}",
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
                label = stringResource(Res.string.code_e_g_sg),
                value = code,
                onValueChange = { code = it },
                placeholder = "e.g. SG",
            )

            DesktopFormField(
                label = stringResource(Res.string.name),
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. Stanley Gibbons",
            )

            DesktopFormField(
                label = "Default Edition Year (optional)",
                value = editionYearText,
                onValueChange = { editionYearText = it.filter(Char::isDigit).take(4) },
                placeholder = "e.g. 2026 (blank = Settings default)",
                isError = !yearValid,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable { isPricingCatalog = !isPricingCatalog }
                        .padding(vertical = Dimens.paddingSmall),
            ) {
                Checkbox(
                    checked = isPricingCatalog,
                    onCheckedChange = { isPricingCatalog = it },
                )
                Column(modifier = Modifier.padding(start = Dimens.paddingSmall)) {
                    Text(
                        text = "Valuation / Pricing Catalog",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Used for item market valuation and catalog pricing lookups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = { onSave(code, name, isPricingCatalog, parsedYear) },
            onDelete = onDelete,
            saveEnabled = code.isNotBlank() && name.isNotBlank() && yearValid,
            saveText = if (isAdding) "Create Publisher" else "Save Changes",
        )
    }
}

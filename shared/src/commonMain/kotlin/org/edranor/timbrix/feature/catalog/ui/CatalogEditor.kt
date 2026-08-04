package org.edranor.timbrix.feature.catalog.ui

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
import org.edranor.timbrix.feature.catalog.domain.CatalogModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CrudColumn
import org.edranor.timbrix.ui.components.CrudListEditor
import org.jetbrains.compose.resources.stringResource
import timbrix_kmp.shared.generated.resources.*

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogEditor(
    catalogs: List<CatalogModel>,
    editingCatalog: CatalogModel?,
    deletingCatalog: CatalogModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CatalogModel?) -> Unit,
    onAttemptDelete: (CatalogModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (code: String, name: String) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CatalogModel>("Code", 1f) { Text(it.code) },
            CrudColumn<CatalogModel>("Name", 2f) { Text(it.name) },
        )

    CrudListEditor(
        title = "Manage Catalogs",
        items = catalogs,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCatalog != null) {
                var code by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.code ?: "") }
                var name by remember(isAdding, editingCatalog) { mutableStateOf(editingCatalog?.name ?: "") }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Catalog" else "Edit Catalog") },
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
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { onSave(code, name) }) { Text(stringResource(Res.string.save)) }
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
                    title = { Text(stringResource(Res.string.delete_catalog)) },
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

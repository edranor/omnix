package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.foundation.layout.Box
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
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.edranor.timbrix.feature.catalog.domain.PublisherModel
import org.edranor.timbrix.feature.referencedata.domain.CategoryModel
import org.edranor.timbrix.theme.Dimens
import org.edranor.timbrix.ui.components.CrudColumn
import org.edranor.timbrix.ui.components.CrudListEditor
import org.jetbrains.compose.resources.stringResource
import timbrix_kmp.shared.generated.resources.*

/**
 * A Composable that provides a UI for managing categories.
 *
 * It uses a [CrudListEditor] to display a list of categories and handles
 * adding, editing, and deleting them through various callback functions.
 *
 * @param categories The list of categories to display.
 * @param catalogs The list of available catalogs, used for the default catalog selection.
 * @param editingCategory The category currently being edited, or null if none.
 * @param deletingCategory The category currently staged for deletion, or null if none.
 * @param isAdding Whether the user is currently adding a new category.
 * @param appError An optional error message to display in a dialog.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the category being edited.
 * @param onAttemptDelete Callback when the user initiates a deletion of a category.
 * @param onConfirmDelete Callback when the user confirms the deletion.
 * @param onCancelDelete Callback to cancel an ongoing deletion.
 * @param onSave Callback to save a category with its name, UI schema, validation schema, and default catalog ID.
 * @param onClearError Callback to dismiss the error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CategoryEditor(
    categories: List<CategoryModel>,
    catalogs: List<PublisherModel>,
    editingCategory: CategoryModel?,
    deletingCategory: CategoryModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CategoryModel?) -> Unit,
    onAttemptDelete: (CategoryModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (
        name: String,
        uiSchema: String,
        validationSchema: String,
        defaultCatalogId: String?,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CategoryModel>("Name", 2f) { Text(it.name) },
            CrudColumn<CategoryModel>("UI Schema", 1f) {
                val text = if (it.uiSchema.isNullOrBlank() || it.uiSchema == "{}") "{}" else "{...}"
                Text(text)
            },
            CrudColumn<CategoryModel>("Val Schema", 1f) {
                val text = if (it.validationSchema.isNullOrBlank() || it.validationSchema == "{}") "{}" else "{...}"
                Text(text)
            },
            CrudColumn<CategoryModel>("Def Catalog", 1f) {
                Text(catalogs.find { cat -> cat.id == it.defaultCatalogId }?.code ?: "-")
            },
        )

    CrudListEditor(
        title = "Manage Categories",
        items = categories,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCategory != null) {
                var name by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
                var uiSchema by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.uiSchema ?: "") }
                var validationSchema by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.validationSchema ?: "") }
                var defaultCatalogId by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.defaultCatalogId) }
                var dropdownExpanded by remember { mutableStateOf(false) }
                var jsonError by remember { mutableStateOf<String?>(null) }
                var showSchemaEditor by remember { mutableStateOf(false) }

                if (showSchemaEditor) {
                    SchemaEditorDialog(
                        initialUiSchema = uiSchema,
                        initialValidationSchema = validationSchema,
                        onDismiss = { showSchemaEditor = false },
                        onSave = { newUi, newVal ->
                            uiSchema = newUi
                            validationSchema = newVal
                            showSchemaEditor = false
                        },
                    )
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Category" else "Edit Category") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(Res.string.name_e_g_stamps)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            Button(
                                onClick = { showSchemaEditor = true },
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                Text("Manage Schema")
                            }

                            Box {
                                val selectedCode = catalogs.find { it.id == defaultCatalogId }?.code ?: "None"
                                Button(onClick = { dropdownExpanded = true }) {
                                    Text("Global Default Catalog: $selectedCode")
                                }
                                androidx.compose.material3.DropdownMenu(
                                    expanded = dropdownExpanded,
                                    onDismissRequest = { dropdownExpanded = false },
                                ) {
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.none)) },
                                        onClick = {
                                            defaultCatalogId = null
                                            dropdownExpanded = false
                                        },
                                    )
                                    catalogs.forEach { cat ->
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("${cat.code} - ${cat.name}") },
                                            onClick = {
                                                defaultCatalogId = cat.id
                                                dropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                            if (jsonError != null) {
                                Text(
                                    text = jsonError!!,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = Dimens.paddingSmall),
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                jsonError = null
                                try {
                                    if (uiSchema.isNotBlank() && uiSchema != "{}") {
                                        Json.parseToJsonElement(uiSchema)
                                    }
                                    if (validationSchema.isNotBlank() && validationSchema != "{}") {
                                        Json.parseToJsonElement(validationSchema)
                                    }
                                    onSave(name, uiSchema, validationSchema, defaultCatalogId)
                                } catch (e: SerializationException) {
                                    jsonError = "Invalid JSON: ${e.message}"
                                }
                            },
                        ) { Text(stringResource(Res.string.save)) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            onSetAdding(false)
                            onSetEditing(null)
                        }) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (deletingCategory != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text(stringResource(Res.string.delete_category)) },
                    text = { Text("Are you sure you want to delete '${deletingCategory.name}'?") },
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

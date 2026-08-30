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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.jetbrains.compose.resources.stringResource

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
 * @param onSave Callback to save a category with its name, schema definition, default catalog ID, and reapply flag.
 * @param onInferSchema Callback to infer schema fields from existing category data.
 * @param onClearError Callback to dismiss the error dialog.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")

@Composable
fun SchemaEditorWrapper(
    initialSchema: String,
    onClose: () -> Unit,
    onSave: (String) -> Unit
) {
    var schemaList by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
            try {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                    if (initialSchema.isBlank()) "[]" else initialSchema
                )
            } catch(e: Exception) { emptyList() }
        )
    }

    org.edranor.omnix.feature.catalog.ui.SchemaEditorView(
        schema = schemaList,
        onUpdateSchema = { newList -> schemaList = newList },
        onClose = {
            try {
                val jsonStr = kotlinx.serialization.json.Json.encodeToString(
                    kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                    schemaList
                )
                onSave(jsonStr)
            } catch(e: Exception) {}
            onClose()
        }
    )
}

@androidx.compose.material3.ExperimentalMaterial3Api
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
        code: String,
        name: String,
        schemaDefinition: String,
        defaultCatalogId: String?,
        reapplySchema: Boolean,
    ) -> Unit,
    onInferSchema: suspend (categoryId: String, currentSchema: String) -> String,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CategoryModel>("Code", 1.5f) { Text(it.code ?: "-") },
            CrudColumn<CategoryModel>("Name", 2f) { Text(it.name) },
            CrudColumn<CategoryModel>("Schema", 1f) {
                val text = if (it.schemaDefinition.isBlank() || it.schemaDefinition == "[]") "[]" else "[...]"
                Text(text)
            },
            CrudColumn<CategoryModel>("Default Catalog", 1f) {
                val c = catalogs.find { cat -> cat.id == it.defaultCatalogId }
                Text(if (c != null) "${c.name} (${c.code})" else "-")
            },
        )

    var directSchemaEditCategory by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<CategoryModel?>(null) }

    CrudListEditor(
        title = "Manage Categories",
        items = categories,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        customActions = { category ->
            org.edranor.omnix.ui.components.TooltipIconButton(
                text = "Manage Schema",
                onClick = { directSchemaEditCategory = category },
            ) {
                androidx.compose.material3.Icon(
                    Icons.Outlined.Code,
                    contentDescription = "Manage Schema",
                )
            }
        },
        dialogContent = {
            directSchemaEditCategory?.let { cat ->
                SchemaEditorWrapper(
                    initialSchema = cat.schemaDefinition,
                    onClose = { directSchemaEditCategory = null },
                    onSave = { newSchema ->
                        onSetEditing(cat)
                        onSave(cat.code ?: "", cat.name, newSchema, cat.defaultCatalogId, false)
                        directSchemaEditCategory = null
                    }
                )
            }

            if (isAdding || editingCategory != null) {
                var code by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.code ?: "") }
                var name by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
                var schemaDefinition by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.schemaDefinition ?: "[]") }
                var defaultCatalogId by remember(isAdding, editingCategory) { mutableStateOf(editingCategory?.defaultCatalogId) }
                var dropdownExpanded by remember { mutableStateOf(false) }
                var jsonError by remember { mutableStateOf<String?>(null) }
                var showSchemaEditor by remember { mutableStateOf(false) }
                var reapplySchema by remember { mutableStateOf(false) }

                if (showSchemaEditor) {
                    SchemaEditorDialog(
                        initialSchema = schemaDefinition,
                        categoryName = name,
                        onDismiss = { showSchemaEditor = false },
                        onSave = { newSchema ->
                            schemaDefinition = newSchema
                            showSchemaEditor = false
                        },
                        onDiscoverFields =
                            if (!isAdding && editingCategory != null) {
                                { currentSchema -> onInferSchema(editingCategory.id, currentSchema) }
                            } else {
                                null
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
                        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Dimens.paddingMedium)) {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text("Code (e.g. stamps)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(Res.string.name_e_g_stamps)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val coroutineScope = rememberCoroutineScope()

                            androidx.compose.material3.OutlinedButton(
                                onClick = { showSchemaEditor = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                androidx.compose.material3.Icon(
                                    Icons.Outlined.Code,
                                    contentDescription = "Manage Schema",
                                    modifier = Modifier.padding(end = Dimens.paddingSmall),
                                )
                                Text("Manage Schema")
                            }

                            androidx.compose.material3.ExposedDropdownMenuBox(
                                expanded = dropdownExpanded,
                                onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                            ) {
                                val c = catalogs.find { it.id == defaultCatalogId }
                                val selectedCode = if (c != null) "${c.name} (${c.code})" else "None"
                                OutlinedTextField(
                                    value = selectedCode,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Default Catalog") },
                                    trailingIcon = {
                                        androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(
                                            expanded = dropdownExpanded,
                                        )
                                    },
                                    colors = androidx.compose.material3.ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                    modifier =
                                        Modifier.fillMaxWidth().menuAnchor(
                                            type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        ),
                                )
                                ExposedDropdownMenu(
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
                                            text = { Text("${cat.name} (${cat.code})") },
                                            onClick = {
                                                defaultCatalogId = cat.id
                                                dropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                            if (!isAdding) {
                                androidx.compose.foundation.layout.Row(
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    modifier =
                                        Modifier.fillMaxWidth().clickable {
                                            reapplySchema = !reapplySchema
                                        },
                                ) {
                                    androidx.compose.material3.Checkbox(checked = reapplySchema, onCheckedChange = { reapplySchema = it })
                                    Text("Re-apply schema to all items", modifier = Modifier.padding(start = Dimens.paddingSmall))
                                }
                            }
                            jsonError?.let { error ->
                                Text(
                                    text = error,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                jsonError = null
                                try {
                                    if (schemaDefinition.isNotBlank() && schemaDefinition != "[]") {
                                        Json.parseToJsonElement(schemaDefinition)
                                    }
                                    onSave(code, name, schemaDefinition, defaultCatalogId, reapplySchema)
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

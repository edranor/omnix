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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.jetbrains.compose.resources.stringResource

private val categoryJson = Json { ignoreUnknownKeys = true }

/**
 * Wrapper dialog/sheet component around [org.edranor.omnix.feature.catalog.ui.SchemaEditorView].
 *
 * @param initialSchema The raw JSON string of the catalog schema.
 * @param initialInventorySchema The raw JSON string of the inventory schema.
 * @param categoryId The ID of the category being edited.
 * @param onFetchOrphanKeys Optional callback to fetch orphan/suggested keys for the category.
 * @param initialTab The initially active tab in the editor.
 * @param onClose Callback invoked when the editor is closed without saving.
 * @param onSave Callback invoked with the updated catalog and inventory schemas and reapply flag.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun SchemaEditorWrapper(
    initialSchema: String,
    initialInventorySchema: String = "[]",
    categoryId: String,
    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,
    initialTab: org.edranor.omnix.feature.catalog.ui.SchemaEditorTab = org.edranor.omnix.feature.catalog.ui.SchemaEditorTab.CATALOG,
    onClose: () -> Unit,
    onSave: (catalogSchema: String, inventorySchema: String, reapply: Boolean) -> Unit,
) {
    var schemaList by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
            try {
                categoryJson.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                    if (initialSchema.isBlank()) "[]" else initialSchema,
                )
            } catch (e: Exception) {
                emptyList()
            },
        )
    }

    var inventorySchemaList by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
            try {
                categoryJson.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer()),
                    if (initialInventorySchema.isBlank()) "[]" else initialInventorySchema,
                )
            } catch (e: Exception) {
                emptyList()
            },
        )
    }

    var suggestedFields by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<String>>(emptyList()) }
    androidx.compose.runtime.LaunchedEffect(categoryId) {
        if (onFetchOrphanKeys != null) {
            suggestedFields = onFetchOrphanKeys(categoryId)
        }
    }

    fun saveAndClose(reapply: Boolean) {
        try {
            val jsonStr =
                kotlinx.serialization.json.Json.encodeToString(
                    kotlinx.serialization.builtins.ListSerializer(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                    ),
                    schemaList,
                )
            val invJsonStr =
                kotlinx.serialization.json.Json.encodeToString(
                    kotlinx.serialization.builtins.ListSerializer(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                    ),
                    inventorySchemaList,
                )
            onSave(jsonStr, invJsonStr, reapply)
        } catch (e: Exception) {
        }
        onClose()
    }

    org.edranor.omnix.feature.catalog.ui.SchemaEditorView(
        schema = schemaList,
        suggestedFields = suggestedFields,
        onUpdateSchema = { newList -> schemaList = newList },
        inventorySchema = inventorySchemaList,
        onUpdateInventorySchema = { newList -> inventorySchemaList = newList },
        initialTab = initialTab,
        onClose = { saveAndClose(false) },
        onReapplySchema = { saveAndClose(true) },
    )
}

/**
 * Convenience overload of [SchemaEditorWrapper] for editing only the catalog schema.
 *
 * @param initialSchema The raw JSON string of the catalog schema.
 * @param categoryId The ID of the category being edited.
 * @param onFetchOrphanKeys Optional callback to fetch orphan/suggested keys for the category.
 * @param onClose Callback invoked when the editor is closed without saving.
 * @param onSave Callback invoked with the updated catalog schema and reapply flag.
 */
@Composable
fun SchemaEditorWrapper(
    initialSchema: String,
    categoryId: String,
    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,
    onClose: () -> Unit,
    onSave: (String, Boolean) -> Unit,
) {
    SchemaEditorWrapper(
        initialSchema = initialSchema,
        initialInventorySchema = "[]",
        categoryId = categoryId,
        onFetchOrphanKeys = onFetchOrphanKeys,
        onClose = onClose,
        onSave = { catSchema, _, reapply -> onSave(catSchema, reapply) },
    )
}

/**
 * A Composable that provides a Master-Detail UI for managing categories.
 *
 * Displays a secondary sidebar with a list of categories on the left and the full
 * Category Editor in the main body on the right.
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
 * @param onSave Callback to save a category with its code, name, schema definition, default catalog ID, reapply flag, inventory schema definition, and display name.
 * @param onInferSchema Callback to infer schema fields from existing category data.
 * @param onClearError Callback to dismiss the error dialog.
 * @param onFetchOrphanKeys Callback to fetch orphan/suggested keys for the category.
 * @param onValidateSchema Callback to validate a schema JSON string.
 */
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
        inventorySchemaDefinition: String?,
        displayName: String?,
    ) -> Unit,
    onInferSchema: suspend (categoryId: String, currentSchema: String) -> String,
    onClearError: () -> Unit,
    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,
    onValidateSchema: (String) -> Boolean,
) {
    var directSchemaEditCategory by remember { mutableStateOf<CategoryModel?>(null) }
    var filterText by remember { mutableStateOf("") }

    val activeCategory =
        remember(editingCategory, isAdding, categories) {
            when {
                isAdding -> null
                editingCategory != null -> editingCategory
                categories.isNotEmpty() -> categories.first()
                else -> null
            }
        }

    val filteredCategories =
        remember(categories, filterText) {
            if (filterText.isBlank()) {
                categories
            } else {
                val q = filterText.trim().lowercase()
                categories.filter {
                    it.name.lowercase().contains(q) ||
                        (it.code?.lowercase()?.contains(q) == true) ||
                        (it.displayName?.lowercase()?.contains(q) == true)
                }
            }
        }

    Row(modifier = Modifier.fillMaxSize()) {
        // Master Pane: Category sidebar
        Surface(
            modifier = Modifier.width(260.dp).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sidebar Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Categories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "${categories.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onSetAdding(true)
                            onSetEditing(null)
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add Category",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Quick search filter if multiple categories
                if (categories.size > 4) {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                        OutlinedTextField(
                            value = filterText,
                            onValueChange = { filterText = it },
                            placeholder = { Text("Filter...", style = MaterialTheme.typography.bodySmall) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingIcon = {
                                if (filterText.isNotEmpty()) {
                                    IconButton(onClick = { filterText = "" }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Outlined.Clear, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                        )
                    }
                }

                // Category List
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isAdding) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "New Category",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    items(filteredCategories, key = { it.id }) { cat ->
                        val isSelected = !isAdding && activeCategory?.id == cat.id
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    Color.Transparent
                                },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetAdding(false)
                                        onSetEditing(cat)
                                    },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color =
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subtitle =
                                        cat.displayName?.takeIf { it.isNotBlank() && it != cat.name }
                                            ?: cat.code?.takeIf { it.isNotBlank() }
                                    if (subtitle != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        VerticalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            thickness = 1.dp,
        )

        // Detail Pane: Full Category Editor in main body
        CategoryDetailContent(
            category = activeCategory,
            isAdding = isAdding,
            catalogs = catalogs,
            onSave = onSave,
            onAttemptDelete = onAttemptDelete,
            onCancelAdd = {
                onSetAdding(false)
                onSetEditing(categories.firstOrNull())
            },
            onOpenSchema = { cat -> directSchemaEditCategory = cat },
            onValidateSchema = onValidateSchema,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }

    // Modal Schema Editor (opened via button)
    directSchemaEditCategory?.let { cat ->
        SchemaEditorWrapper(
            initialSchema = cat.schemaDefinition,
            initialInventorySchema = cat.inventorySchemaDefinition,
            categoryId = cat.id,
            onFetchOrphanKeys = onFetchOrphanKeys,
            onClose = { directSchemaEditCategory = null },
            onSave = { newSchema, newInventorySchema, reapply ->
                onSetEditing(cat)
                onSave(
                    cat.code ?: "",
                    cat.name,
                    newSchema,
                    cat.defaultCatalogId,
                    reapply,
                    newInventorySchema,
                    cat.displayName,
                )
                directSchemaEditCategory = null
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
}

/**
 * Main body detail pane for editing category attributes and launching schema management.
 */
@Composable
private fun CategoryDetailContent(
    category: CategoryModel?,
    isAdding: Boolean,
    catalogs: List<PublisherModel>,
    onSave: (
        code: String,
        name: String,
        schemaDefinition: String,
        defaultCatalogId: String?,
        reapplySchema: Boolean,
        inventorySchemaDefinition: String?,
        displayName: String?,
    ) -> Unit,
    onAttemptDelete: (CategoryModel) -> Unit,
    onCancelAdd: () -> Unit,
    onOpenSchema: (CategoryModel) -> Unit,
    onValidateSchema: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    if (category == null && !isAdding) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Category,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
                Text(
                    text = "No category selected",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Select a category from the list or click + to add a new category.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
        return
    }

    var code by remember(category, isAdding) { mutableStateOf(category?.code ?: "") }
    var name by remember(category, isAdding) { mutableStateOf(category?.name ?: "") }
    var displayName by remember(category, isAdding) { mutableStateOf(category?.displayName ?: "") }
    var defaultCatalogId by remember(category, isAdding) { mutableStateOf(category?.defaultCatalogId) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(category, isAdding) {
        if (isAdding) {
            focusRequester.requestFocus()
        }
    }

    val catalogFieldsCount =
        remember(category?.schemaDefinition) {
            try {
                val def = category?.schemaDefinition
                if (def.isNullOrBlank() || def == "[]") {
                    0
                } else {
                    categoryJson.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(def).size
                }
            } catch (_: Exception) {
                0
            }
        }

    val inventoryFieldsCount =
        remember(category?.inventorySchemaDefinition) {
            try {
                val def = category?.inventorySchemaDefinition
                if (def.isNullOrBlank() || def == "[]") {
                    0
                } else {
                    categoryJson.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(def).size
                }
            } catch (_: Exception) {
                0
            }
        }

    val isSaveEnabled = code.isNotBlank() && name.isNotBlank()

    val saveAction = {
        onSave(
            code.trim(),
            name.trim(),
            category?.schemaDefinition ?: "[]",
            defaultCatalogId,
            false,
            category?.inventorySchemaDefinition,
            displayName.trim().takeIf { it.isNotBlank() },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Detail Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAdding) "New Category" else category?.name.orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text =
                        if (isAdding) {
                            "Define a new catalog category"
                        } else {
                            "Code: ${category?.code ?: "-"}   •   ID: ${category?.id ?: ""}"
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isAdding && category != null) {
                    OutlinedButton(
                        onClick = { onAttemptDelete(category) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (isAdding) {
                    OutlinedButton(
                        onClick = onCancelAdd,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Button(
                    onClick = saveAction,
                    enabled = isSaveEnabled,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isAdding) "Create Category" else "Save Changes",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Detail Body
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // General Information Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "General Information",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        DesktopFormField(
                            label = "Code *",
                            value = code,
                            onValueChange = { code = it },
                            placeholder = "e.g. stamps",
                            focusRequester = focusRequester,
                            modifier = Modifier.weight(1f),
                        )
                        DesktopFormField(
                            label = stringResource(Res.string.name_e_g_stamps),
                            value = name,
                            onValueChange = { name = it },
                            placeholder = "e.g. Stamps",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        DesktopFormField(
                            label = "Display Name (optional)",
                            value = displayName,
                            onValueChange = { displayName = it },
                            placeholder = "e.g. Postage Stamps",
                            modifier = Modifier.weight(1f),
                        )

                        val selectedCatalog = catalogs.find { it.id == defaultCatalogId }
                        val selectedCatalogName =
                            if (selectedCatalog != null) {
                                "${selectedCatalog.name} (${selectedCatalog.code})"
                            } else {
                                "None"
                            }
                        DesktopDropdownField(
                            label = "Default Catalog",
                            value = selectedCatalogName,
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it },
                            modifier = Modifier.weight(1f),
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.none)) },
                                onClick = {
                                    defaultCatalogId = null
                                    dropdownExpanded = false
                                },
                            )
                            catalogs.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text("${cat.name} (${cat.code})") },
                                    onClick = {
                                        defaultCatalogId = cat.id
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Schema & Custom Fields Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Schema & Custom Attributes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Configure custom fields, data types, and attribute blueprints for catalog items and inventory specimens.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (!isAdding && category != null) {
                            Button(
                                onClick = { onOpenSchema(category) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Schema Definition", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (isAdding) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Save this category first to configure its catalog and inventory schema fields.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "$catalogFieldsCount",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Catalog Schema Fields",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "$inventoryFieldsCount",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = "Inventory Specimen Attributes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

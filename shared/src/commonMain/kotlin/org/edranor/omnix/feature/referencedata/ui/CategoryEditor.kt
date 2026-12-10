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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
import org.edranor.omnix.ui.components.TooltipIconButton
import org.jetbrains.compose.resources.stringResource

private val categoryJson = org.edranor.omnix.core.serialization.AppJson

private fun parseSchemaFieldCount(schemaDef: String?): Int {
    if (schemaDef.isNullOrBlank() || schemaDef == "[]") return 0
    return try {
        categoryJson.decodeFromString<List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>(schemaDef).size
    } catch (_: Exception) {
        0
    }
}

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
 * A Composable that provides a focused Breadcrumb Drill-Down UI for managing categories.
 *
 * In list mode, displays an airy, full-width table of all categories with quick filtering and creation.
 * Selecting a category or clicking New Category drills down into a dedicated, focused detail editor
 * with breadcrumb navigation.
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
 * @param valuationViewModel Optional [org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel] for per-category replacement valuation overrides.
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
        closeOnSave: Boolean,
        defaultEditionYear: Int?,
    ) -> Unit,
    onInferSchema: suspend (categoryId: String, currentSchema: String) -> String,
    onClearError: () -> Unit,
    onFetchOrphanKeys: (suspend (String) -> List<String>)? = null,
    onValidateSchema: (String) -> Boolean,
    valuationViewModel: org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel? = null,
) {
    var directSchemaEditCategory by remember { mutableStateOf<CategoryModel?>(null) }
    var filterText by remember { mutableStateOf("") }

    val isDetailMode = isAdding || editingCategory != null

    if (isDetailMode) {
        CategoryDetailView(
            category = editingCategory,
            isAdding = isAdding,
            catalogs = catalogs,
            valuationViewModel = valuationViewModel,
            onBack = {
                onSetAdding(false)
                onSetEditing(null)
            },
            onSave = onSave,
            onAttemptDelete = onAttemptDelete,
            onOpenSchema = { cat -> directSchemaEditCategory = cat },
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        CategoryListView(
            categories = categories,
            catalogs = catalogs,
            filterText = filterText,
            onFilterChange = { filterText = it },
            onAddCategory = { onSetAdding(true) },
            onEditCategory = { onSetEditing(it) },
            onAttemptDelete = onAttemptDelete,
            modifier = Modifier.fillMaxSize(),
        )
    }

    // Modal Schema Editor (opened via blueprint edit button)
    directSchemaEditCategory?.let { cat ->
        SchemaEditorWrapper(
            initialSchema = cat.schemaDefinition,
            initialInventorySchema = cat.inventorySchemaDefinition,
            categoryId = cat.id,
            onFetchOrphanKeys = onFetchOrphanKeys,
            onClose = { directSchemaEditCategory = null },
            onSave = { newSchema, newInventorySchema, reapply ->
                onSave(
                    cat.code ?: "",
                    cat.name,
                    newSchema,
                    cat.defaultCatalogId,
                    reapply,
                    newInventorySchema,
                    cat.displayName,
                    false,
                    cat.defaultEditionYear,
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
 * Full-width list view for browsing, filtering, and managing categories.
 */
@Composable
private fun CategoryListView(
    categories: List<CategoryModel>,
    catalogs: List<PublisherModel>,
    filterText: String,
    onFilterChange: (String) -> Unit,
    onAddCategory: () -> Unit,
    onEditCategory: (CategoryModel) -> Unit,
    onAttemptDelete: (CategoryModel) -> Unit,
    modifier: Modifier = Modifier,
) {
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

    Column(modifier = modifier.fillMaxSize()) {
        // List Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "${categories.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (categories.size > 3) {
                    OutlinedTextField(
                        value = filterText,
                        onValueChange = onFilterChange,
                        placeholder = { Text("Search categories...", style = MaterialTheme.typography.bodySmall) },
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
                                TooltipIconButton(
                                    text = "Clear",
                                    onClick = { onFilterChange("") },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Clear,
                                        contentDescription = "Clear",
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.width(240.dp).height(40.dp),
                    )
                }

                FilledTonalButton(
                    onClick = onAddCategory,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Category", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        if (categories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                    Text(
                        text = "No categories yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Create your first category to classify items and define custom schema attributes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FilledTonalButton(onClick = onAddCategory, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Category")
                    }
                }
            }
        } else if (filteredCategories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "No categories match \"$filterText\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(onClick = { onFilterChange("") }) {
                        Text("Clear filter")
                    }
                }
            }
        } else {
            // Table Header Row
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "NAME & CODE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(2f),
                )
                Text(
                    text = "DISPLAY NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.5f),
                )
                Text(
                    text = "DEFAULT CATALOG",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.5f),
                )
                Text(
                    text = "CUSTOM ATTRIBUTES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.5f),
                )
                Text(
                    text = "ACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(88.dp),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredCategories, key = { it.id }) { cat ->
                    Surface(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onEditCategory(cat) },
                        color = Color.Transparent,
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                cat.code?.takeIf { it.isNotBlank() }?.let { c ->
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    ) {
                                        Text(
                                            text = c,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = cat.displayName?.takeIf { it.isNotBlank() } ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    if (cat.displayName.isNullOrBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.5f),
                            )

                            val catalog = catalogs.find { it.id == cat.defaultCatalogId }
                            val yearSuffix = cat.defaultEditionYear?.let { " · $it" } ?: ""
                            Text(
                                text = catalog?.let { "${it.name} (${it.code})$yearSuffix" } ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    if (catalog == null) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.5f),
                            )

                            val catCount = parseSchemaFieldCount(cat.schemaDefinition)
                            val invCount = parseSchemaFieldCount(cat.inventorySchemaDefinition)
                            if (catCount == 0 && invCount == 0) {
                                Text(
                                    text = "Standard",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.weight(1.5f),
                                )
                            } else {
                                Text(
                                    text = "$catCount catalog • $invCount inv",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1.5f),
                                )
                            }

                            Row(
                                modifier = Modifier.width(88.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TooltipIconButton(
                                    text = "Edit",
                                    onClick = { onEditCategory(cat) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "Edit",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                TooltipIconButton(
                                    text = "Delete",
                                    onClick = { onAttemptDelete(cat) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
            }
        }
    }
}

/**
 * Focused detail view for creating or editing a single category with breadcrumb navigation.
 */
@Composable
private fun CategoryDetailView(
    category: CategoryModel?,
    isAdding: Boolean,
    catalogs: List<PublisherModel>,
    valuationViewModel: org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel?,
    onBack: () -> Unit,
    onSave: (
        code: String,
        name: String,
        schemaDefinition: String,
        defaultCatalogId: String?,
        reapplySchema: Boolean,
        inventorySchemaDefinition: String?,
        displayName: String?,
        closeOnSave: Boolean,
        defaultEditionYear: Int?,
    ) -> Unit,
    onAttemptDelete: (CategoryModel) -> Unit,
    onOpenSchema: (CategoryModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    var code by remember(category?.id, isAdding) { mutableStateOf(category?.code ?: "") }
    var name by remember(category?.id, isAdding) { mutableStateOf(category?.name ?: "") }
    var displayName by remember(category?.id, isAdding) { mutableStateOf(category?.displayName ?: "") }
    var defaultCatalogId by remember(category?.id, isAdding) { mutableStateOf(category?.defaultCatalogId) }
    var defaultEditionYearText by remember(category?.id, isAdding) {
        mutableStateOf(category?.defaultEditionYear?.toString().orEmpty())
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(category, isAdding) {
        if (isAdding) {
            focusRequester.requestFocus()
        }
    }

    val catalogFieldsCount =
        remember(category?.schemaDefinition) {
            parseSchemaFieldCount(category?.schemaDefinition)
        }

    val inventoryFieldsCount =
        remember(category?.inventorySchemaDefinition) {
            parseSchemaFieldCount(category?.inventorySchemaDefinition)
        }

    val valState = valuationViewModel?.state?.collectAsState()?.value
    val existingCatOverride = category?.id?.let { valState?.rawCategoryReplacementOverrides?.get(it) }
    var replacementMultText by remember(category?.id, isAdding, existingCatOverride?.multiplier) {
        mutableStateOf(existingCatOverride?.multiplier?.toString().orEmpty())
    }
    var replacementFloorText by remember(category?.id, isAdding, existingCatOverride?.floor) {
        mutableStateOf(existingCatOverride?.floor?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) }.orEmpty())
    }
    var replacementUseCatalogOverride by remember(category?.id, isAdding, existingCatOverride?.useCatalogBaseline) {
        mutableStateOf(existingCatOverride?.useCatalogBaseline)
    }
    var replacementApplyFloorToCatalogOverride by remember(
        category?.id,
        isAdding,
        existingCatOverride?.applyFloorToCatalogBaseline,
    ) {
        mutableStateOf(existingCatOverride?.applyFloorToCatalogBaseline)
    }
    var replacementRoundingStepOverride by remember(category?.id, isAdding, existingCatOverride?.roundingStep) {
        mutableStateOf(existingCatOverride?.roundingStep)
    }
    var replacementKeyThresholdText by remember(category?.id, isAdding, existingCatOverride?.keyItemThreshold) {
        mutableStateOf(existingCatOverride?.keyItemThreshold?.let { org.edranor.omnix.core.utils.formatTwoDecimals(it) }.orEmpty())
    }
    var replacementCatalogPctText by remember(category?.id, isAdding, existingCatOverride?.catalogPercent) {
        val pct = existingCatOverride?.catalogPercent
        mutableStateOf(
            when {
                pct == null -> ""
                pct % 1.0 == 0.0 -> pct.toLong().toString()
                else -> pct.toString()
            },
        )
    }
    val parsedReplacementMult =
        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(
            replacementMultText,
        )
    val parsedReplacementFloor =
        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(
            replacementFloorText,
        )
    val parsedReplacementCatalogPct =
        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(
            replacementCatalogPctText,
        )
    val parsedReplacementKeyThreshold =
        org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings.parseNonNegativeDouble(
            replacementKeyThresholdText,
        )
    val isReplacementMultError = replacementMultText.isNotBlank() && parsedReplacementMult == null
    val isReplacementFloorError = replacementFloorText.isNotBlank() && parsedReplacementFloor == null
    val isReplacementCatalogPctError = replacementCatalogPctText.isNotBlank() && parsedReplacementCatalogPct == null
    val isReplacementKeyThresholdError = replacementKeyThresholdText.isNotBlank() && parsedReplacementKeyThreshold == null

    val trimmedCatYear = defaultEditionYearText.trim()
    val parsedCatYear = trimmedCatYear.toIntOrNull()?.takeIf { it in 1900..2100 }
    val isCatYearError = defaultCatalogId != null && trimmedCatYear.isNotEmpty() && parsedCatYear == null

    val isSaveEnabled =
        code.isNotBlank() &&
            name.isNotBlank() &&
            !isReplacementMultError &&
            !isReplacementFloorError &&
            !isReplacementCatalogPctError &&
            !isReplacementKeyThresholdError &&
            !isCatYearError

    val saveAction = {
        if (!isAdding && category != null && valuationViewModel != null) {
            val pendingOverride =
                org.edranor.omnix.feature.valuation.domain.PartialReplacementOverrides(
                    multiplier = parsedReplacementMult,
                    floor = parsedReplacementFloor,
                    useCatalogBaseline = replacementUseCatalogOverride,
                    catalogPercent = parsedReplacementCatalogPct,
                    applyFloorToCatalogBaseline = replacementApplyFloorToCatalogOverride,
                    roundingStep = replacementRoundingStepOverride,
                    bulkLiquidationPercent = existingCatOverride?.bulkLiquidationPercent,
                    keyItemThreshold = parsedReplacementKeyThreshold,
                )
            if (pendingOverride.isEmpty) {
                if (existingCatOverride != null) {
                    valuationViewModel.resetCategoryReplacementDefaults(category.id)
                }
            } else {
                valuationViewModel.updateCategoryReplacementDefaults(
                    categoryId = category.id,
                    multiplier = parsedReplacementMult,
                    floor = parsedReplacementFloor,
                    useCatalogBaseline = replacementUseCatalogOverride,
                    catalogPercent = parsedReplacementCatalogPct,
                    applyFloorToCatalogBaseline = replacementApplyFloorToCatalogOverride,
                    roundingStep = replacementRoundingStepOverride,
                    keyItemThreshold = parsedReplacementKeyThreshold,
                )
            }
        }
        onSave(
            code.trim(),
            name.trim(),
            category?.schemaDefinition ?: "[]",
            defaultCatalogId,
            false,
            category?.inventorySchemaDefinition,
            displayName.trim().takeIf { it.isNotBlank() },
            true,
            if (defaultCatalogId != null) parsedCatYear else null,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            title = if (isAdding) "New Category" else (category?.name ?: "Edit Category"),
            subtitle = if (isAdding) "Create a new collectible category" else "Category: ${category?.name}",
        )

        // Detail Content Body
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopStart,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 24.dp),
            ) {
                // General Information
                Text(
                    text = "General Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Basic identification and default catalog mapping for this category.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    DesktopFormField(
                        label = stringResource(Res.string.name_e_g_stamps),
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "e.g. Stamps",
                        focusRequester = focusRequester,
                        modifier = Modifier.weight(1f),
                    )
                    DesktopFormField(
                        label = "Code *",
                        value = code,
                        onValueChange = { code = it },
                        placeholder = "e.g. stamps",
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                    val selectedCatalogName = selectedCatalog?.let { "${it.name} (${it.code})" } ?: "None"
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
                                defaultEditionYearText = ""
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
                    DesktopFormField(
                        label = "Edition Year (optional)",
                        value = defaultEditionYearText,
                        onValueChange = { defaultEditionYearText = it.filter(Char::isDigit).take(4) },
                        placeholder =
                            selectedCatalog?.defaultEditionYear?.let { "Inherit ($it)" }
                                ?: "e.g. 2026",
                        enabled = defaultCatalogId != null,
                        isError = isCatYearError,
                        modifier = Modifier.width(160.dp),
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(24.dp))

                // Custom Attributes & Schema Blueprint
                Text(
                    text = "Custom Attributes & Schema Blueprint",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Define custom attributes and field blueprints for catalog items and inventory specimens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (isAdding) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Save this category first to configure its catalog and inventory schema blueprint.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else if (category != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Outlined.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Column {
                                    Text(
                                        text = "$catalogFieldsCount catalog fields  •  $inventoryFieldsCount inventory attributes",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Open the visual blueprint editor to manage custom field definitions.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onOpenSchema(category) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Schema Blueprint", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (!isAdding && category != null && valState != null) {
                    Spacer(modifier = Modifier.height(28.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(24.dp))

                    CategoryReplacementOverrideSection(
                        valState = valState,
                        state =
                            CategoryReplacementOverrideUiState(
                                hasOverride = existingCatOverride != null,
                                multiplierText = replacementMultText,
                                isMultiplierError = isReplacementMultError,
                                floorText = replacementFloorText,
                                isFloorError = isReplacementFloorError,
                                useCatalogBaseline = replacementUseCatalogOverride,
                                catalogPercentText = replacementCatalogPctText,
                                isCatalogPercentError = isReplacementCatalogPctError,
                                applyFloorToCatalogBaseline = replacementApplyFloorToCatalogOverride,
                                roundingStep = replacementRoundingStepOverride,
                                keyItemThresholdText = replacementKeyThresholdText,
                                isKeyItemThresholdError = isReplacementKeyThresholdError,
                            ),
                        onMultiplierChange = { replacementMultText = it },
                        onFloorChange = { replacementFloorText = it },
                        onUseCatalogBaselineChange = { replacementUseCatalogOverride = it },
                        onCatalogPercentChange = { replacementCatalogPctText = it },
                        onApplyFloorToCatalogChange = { replacementApplyFloorToCatalogOverride = it },
                        onRoundingStepChange = { replacementRoundingStepOverride = it },
                        onKeyItemThresholdChange = { replacementKeyThresholdText = it },
                        onClearToInherit = {
                            replacementMultText = ""
                            replacementFloorText = ""
                            replacementUseCatalogOverride = null
                            replacementCatalogPctText = ""
                            replacementApplyFloorToCatalogOverride = null
                            replacementRoundingStepOverride = null
                            replacementKeyThresholdText = ""
                        },
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        DesktopInspectorFooter(
            onCancel = onBack,
            onSave = saveAction,
            onDelete =
                if (!isAdding && category != null) {
                    { onAttemptDelete(category) }
                } else {
                    null
                },
            saveEnabled = isSaveEnabled,
            saveText = if (isAdding) "Create Category" else "Save Changes",
        )
    }
}

private data class CategoryReplacementOverrideUiState(
    val hasOverride: Boolean,
    val multiplierText: String,
    val isMultiplierError: Boolean,
    val floorText: String,
    val isFloorError: Boolean,
    val useCatalogBaseline: Boolean?,
    val catalogPercentText: String,
    val isCatalogPercentError: Boolean,
    val applyFloorToCatalogBaseline: Boolean?,
    val roundingStep: Double?,
    val keyItemThresholdText: String,
    val isKeyItemThresholdError: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongParameterList", "LongMethod")
private fun CategoryReplacementOverrideSection(
    valState: org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchUiState,
    state: CategoryReplacementOverrideUiState,
    onMultiplierChange: (String) -> Unit,
    onFloorChange: (String) -> Unit,
    onUseCatalogBaselineChange: (Boolean?) -> Unit,
    onCatalogPercentChange: (String) -> Unit,
    onApplyFloorToCatalogChange: (Boolean?) -> Unit,
    onRoundingStepChange: (Double?) -> Unit,
    onKeyItemThresholdChange: (String) -> Unit,
    onClearToInherit: () -> Unit,
) {
    val currency = valState.baseCurrency.ifBlank { "USD" }
    val dbDef = valState.effectiveReplacementDefaults()
    val dbFloorStr = org.edranor.omnix.core.utils.formatTwoDecimals(dbDef.floor)
    val dbStepStr = org.edranor.omnix.core.utils.formatTwoDecimals(dbDef.roundingStep)
    val dbKeyThresholdStr = org.edranor.omnix.core.utils.formatTwoDecimals(dbDef.keyItemThreshold)
    val dbSummary = dbDef.formatSummary(currency, dbFloorStr)
    val dbCatPctStr =
        if (dbDef.catalogPercent % 1.0 == 0.0) "${dbDef.catalogPercent.toLong()}%" else "${dbDef.catalogPercent}%"
    val effectiveUseCatalog = state.useCatalogBaseline ?: dbDef.useCatalogBaseline
    val hasAnyFieldSet =
        state.multiplierText.isNotBlank() ||
            state.floorText.isNotBlank() ||
            state.useCatalogBaseline != null ||
            state.catalogPercentText.isNotBlank() ||
            state.applyFloorToCatalogBaseline != null ||
            state.roundingStep != null ||
            state.keyItemThresholdText.isNotBlank()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Replacement / Insurance Valuation Override",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text =
                    if (state.hasOverride) {
                        "Custom override active for this category. Clear all fields to inherit DB default ($dbSummary)."
                    } else {
                        "Inheriting database default ($dbSummary). Configure fields below to override for this category only."
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (hasAnyFieldSet) {
            TextButton(onClick = onClearToInherit) {
                Text("Inherit DB Default")
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Source:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.material3.FilterChip(
            selected = state.useCatalogBaseline == null,
            onClick = { onUseCatalogBaselineChange(null) },
            label = { Text("Inherit (${if (dbDef.useCatalogBaseline) "% Catalog" else "Resale"})") },
        )
        androidx.compose.material3.FilterChip(
            selected = state.useCatalogBaseline == true,
            onClick = { onUseCatalogBaselineChange(true) },
            label = { Text("% of Catalog Baseline") },
        )
        androidx.compose.material3.FilterChip(
            selected = state.useCatalogBaseline == false,
            onClick = { onUseCatalogBaselineChange(false) },
            label = { Text("Resale × Multiplier Only") },
        )
    }

    if (effectiveUseCatalog) {
        Spacer(modifier = Modifier.height(12.dp))
        DesktopFormField(
            label = "Catalog Replacement % (optional)",
            value = state.catalogPercentText,
            onValueChange = onCatalogPercentChange,
            placeholder = "Inherit ($dbCatPctStr)",
            isError = state.isCatalogPercentError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(0.5f),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Catalog % Floor:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            androidx.compose.material3.FilterChip(
                selected = state.applyFloorToCatalogBaseline == null,
                onClick = { onApplyFloorToCatalogChange(null) },
                label = { Text("Inherit (${if (dbDef.applyFloorToCatalogBaseline) "Apply Floor" else "No Floor"})") },
            )
            androidx.compose.material3.FilterChip(
                selected = state.applyFloorToCatalogBaseline == true,
                onClick = { onApplyFloorToCatalogChange(true) },
                label = { Text("Apply Floor") },
            )
            androidx.compose.material3.FilterChip(
                selected = state.applyFloorToCatalogBaseline == false,
                onClick = { onApplyFloorToCatalogChange(false) },
                label = { Text("No Floor") },
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DesktopFormField(
            label = "Resale Multiplier (optional)",
            value = state.multiplierText,
            onValueChange = onMultiplierChange,
            placeholder = "Inherit (${dbDef.multiplier})",
            isError = state.isMultiplierError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        DesktopFormField(
            label = "Minimum Retail Floor ($currency, optional)",
            value = state.floorText,
            onValueChange = onFloorChange,
            placeholder = "Inherit ($dbFloorStr)",
            isError = state.isFloorError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Calculated Price Rounding Step (optional)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            androidx.compose.material3.FilterChip(
                selected = state.roundingStep == null,
                onClick = { onRoundingStepChange(null) },
                label = { Text("Inherit ($dbStepStr)") },
            )
            org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine.ALLOWED_ROUNDING_STEPS.forEach { step ->
                val stepLabel =
                    if (step == 0.01) {
                        "0.01 (Exact)"
                    } else {
                        org.edranor.omnix.core.utils.formatTwoDecimals(step)
                    }
                androidx.compose.material3.FilterChip(
                    selected = state.roundingStep == step,
                    onClick = { onRoundingStepChange(step) },
                    label = { Text(stepLabel) },
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    DesktopFormField(
        label = "Low-Value / Key Item Threshold ($currency, optional)",
        value = state.keyItemThresholdText,
        onValueChange = onKeyItemThresholdChange,
        placeholder = "Inherit ($dbKeyThresholdStr)",
        isError = state.isKeyItemThresholdError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(0.5f),
    )
}

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.schema.AddSchemaFieldDialog
import org.edranor.omnix.feature.catalog.ui.schema.SchemaFieldsList
import org.edranor.omnix.feature.catalog.ui.schema.SchemaHeaderBar
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.ConfirmationDialog

/**
 * Wrapper for a schema field item in the editor with a unique identifier.
 */
data class EditorField(val id: String = field.name, val field: FieldDefinition)

/**
 * Tabs available in the schema editor.
 */
enum class SchemaEditorTab {
    CATALOG,
    INVENTORY,
}

/**
 * View allowing users to edit and customize catalog and inventory schemas.
 *
 * @param schema The current list of catalog [FieldDefinition] entries.
 * @param suggestedFields Suggested field names that can be added to the catalog schema.
 * @param onUpdateSchema Callback invoked when the catalog schema is updated.
 * @param inventorySchema The current list of inventory [FieldDefinition] entries.
 * @param suggestedInventoryFields Suggested field names that can be added to the inventory schema.
 * @param onUpdateInventorySchema Callback invoked when the inventory schema is updated.
 * @param initialTab The initially active [SchemaEditorTab].
 * @param showCatalogsAsTab Flag controlling whether Catalogs is shown as a tab.
 * @param onUpdateShowCatalogsAsTab Callback invoked when toggling the Catalogs tab visibility.
 * @param showTagsAsTab Flag controlling whether Tags is shown as a tab.
 * @param onUpdateShowTagsAsTab Callback invoked when toggling the Tags tab visibility.
 * @param onToggleSide Callback invoked to toggle which side of the screen the editor is docked to.
 * @param onClose Callback invoked to close the schema editor.
 * @param onSaveAsBlueprint Callback invoked to save the current catalog schema as a blueprint.
 * @param onSaveInventorySchemaAsBlueprint Callback invoked to save the current inventory schema as a blueprint.
 * @param onReapplySchema Callback invoked to reapply schemas across the database.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaEditorView(
    schema: List<FieldDefinition>,
    suggestedFields: List<String> = emptyList(),
    onUpdateSchema: (List<FieldDefinition>) -> Unit,
    inventorySchema: List<FieldDefinition> = emptyList(),
    suggestedInventoryFields: List<String> = emptyList(),
    onUpdateInventorySchema: ((List<FieldDefinition>) -> Unit)? = null,
    initialTab: SchemaEditorTab = SchemaEditorTab.CATALOG,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
    onToggleSide: (() -> Unit)? = null,
    onClose: () -> Unit,
    onSaveAsBlueprint: ((List<FieldDefinition>, () -> Unit) -> Unit)? = null,
    onSaveInventorySchemaAsBlueprint: ((List<FieldDefinition>, () -> Unit) -> Unit)? = null,
    onReapplySchema: (() -> Unit)? = null,
) {
    var activeTab by remember { mutableStateOf(initialTab) }
    val originalLayoutElements = remember(schema) { schema.filter { false } }

    var lastDispatchedCatalogSchema by remember { mutableStateOf<List<FieldDefinition>?>(null) }
    var lastDispatchedInventorySchema by remember { mutableStateOf<List<FieldDefinition>?>(null) }

    val currentCatalogSchema =
        remember {
            mutableStateListOf(
                *schema
                    .sortedWith(
                        compareBy({ it.ignored }, {
                            (it.label.takeIf { l -> !l.isNullOrBlank() } ?: it.name).lowercase()
                        }),
                    )
                    .map { EditorField(field = it) }.toTypedArray(),
            )
        }

    val currentInventorySchema =
        remember {
            val baseInv =
                if (inventorySchema.isEmpty()) {
                    CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA
                } else {
                    inventorySchema
                }
            mutableStateListOf(
                *baseInv
                    .sortedWith(
                        compareBy({ it.ignored }, {
                            (it.label.takeIf { l -> !l.isNullOrBlank() } ?: it.name).lowercase()
                        }),
                    )
                    .map { EditorField(field = it) }.toTypedArray(),
            )
        }

    LaunchedEffect(schema) {
        if (schema !== lastDispatchedCatalogSchema && schema != currentCatalogSchema.map { it.field }) {
            val existingById = currentCatalogSchema.associateBy { it.id }
            val newItems =
                schema.map { def ->
                    existingById[def.name]?.copy(field = def) ?: EditorField(field = def)
                }
            currentCatalogSchema.clear()
            currentCatalogSchema.addAll(newItems)
        }
    }

    LaunchedEffect(inventorySchema) {
        val targetInv = if (inventorySchema.isEmpty()) CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA else inventorySchema
        if (targetInv !== lastDispatchedInventorySchema && targetInv != currentInventorySchema.map { it.field }) {
            val existingById = currentInventorySchema.associateBy { it.id }
            val newItems =
                targetInv.map { def ->
                    existingById[def.name]?.copy(field = def) ?: EditorField(field = def)
                }
            currentInventorySchema.clear()
            currentInventorySchema.addAll(newItems)
        }
    }

    val currentSchema = if (activeTab == SchemaEditorTab.CATALOG) currentCatalogSchema else currentInventorySchema

    val allSuggestedCatalogFields =
        remember(suggestedFields, currentCatalogSchema.size) {
            val currentKeys = currentCatalogSchema.map { it.field.name.lowercase() }
            val stdFields =
                CoreSchemaManager.DEFAULT_SCHEMA
                    .map { it.name }
                    .filter { it.lowercase() !in currentKeys && it !in suggestedFields }
            (stdFields + suggestedFields).sortedBy { it.lowercase() }
        }

    val defaultInventorySuggestions =
        remember {
            listOf(
                "Gum", "Centering", "Faults", "Strike", "Luster",
                "Eye Appeal", "Certification Number", "Grading Company", "Provenance", "Comments",
            )
        }

    val allSuggestedInventoryFields =
        remember(suggestedInventoryFields, currentInventorySchema.size) {
            val currentKeys = currentInventorySchema.map { it.field.name.lowercase() }
            val stdFields =
                (CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA.map { it.name } + defaultInventorySuggestions)
                    .filter { it.lowercase() !in currentKeys && it !in suggestedInventoryFields }
            (stdFields + suggestedInventoryFields).distinct().sortedBy { it.lowercase() }
        }

    val allSuggestedFields =
        if (activeTab == SchemaEditorTab.CATALOG) allSuggestedCatalogFields else allSuggestedInventoryFields

    fun sortSchema() {
        currentSchema.sortWith(
            compareBy({ it.field.ignored }, {
                (it.field.label.takeIf { l -> !l.isNullOrBlank() } ?: it.field.name).lowercase()
            }),
        )
    }

    var expandedFieldId by remember { mutableStateOf<String?>(null) }
    var formulaEditorFieldId by remember { mutableStateOf<String?>(null) }
    var fieldToDelete by remember { mutableStateOf<String?>(null) }
    var showAddCustom by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    fun dispatchUpdate() {
        if (activeTab == SchemaEditorTab.CATALOG) {
            val finalSchema = originalLayoutElements + currentCatalogSchema.map { it.field }
            lastDispatchedCatalogSchema = finalSchema
            onUpdateSchema(finalSchema)
        } else {
            val finalSchema = currentInventorySchema.map { it.field }
            lastDispatchedInventorySchema = finalSchema
            onUpdateInventorySchema?.invoke(finalSchema)
        }
    }

    if (fieldToDelete != null) {
        ConfirmationDialog(
            title = "Delete Field",
            text = "Are you sure you want to delete this field from the schema?",
            confirmText = "Delete",
            cancelText = "Cancel",
            onConfirm = {
                val idx = currentSchema.indexOfFirst { it.id == fieldToDelete }
                if (idx != -1) {
                    currentSchema.removeAt(idx)
                    dispatchUpdate()
                }
                fieldToDelete = null
            },
            onDismiss = { fieldToDelete = null },
        )
    }

    if (formulaEditorFieldId != null) {
        val editorField = currentSchema.find { it.id == formulaEditorFieldId }
        if (editorField != null) {
            FormulaEditorDialog(
                initialTemplate = editorField.field.template ?: "",
                availableFields = currentSchema.map { it.field.name }.sortedBy { it.lowercase() },
                onDismissRequest = { formulaEditorFieldId = null },
                onSave = { newFormula ->
                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                    if (idx != -1) {
                        currentSchema[idx] = editorField.copy(field = editorField.field.copy(template = newFormula))
                        dispatchUpdate()
                    }
                    formulaEditorFieldId = null
                },
                tokenFormatter = { "\${$it}" },
            )
        }
    }

    if (showAddCustom) {
        AddSchemaFieldDialog(
            allSuggestedFields = allSuggestedFields,
            activeTab = activeTab,
            onDismissRequest = { showAddCustom = false },
            onAddField = { newField ->
                currentSchema.add(EditorField(field = newField))
                sortSchema()
                dispatchUpdate()
            },
        )
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier.width(620.dp).fillMaxHeight(0.9f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            shadowElevation = 8.dp,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                val activeSaveBlueprint =
                    if (activeTab == SchemaEditorTab.CATALOG) {
                        onSaveAsBlueprint
                    } else {
                        onSaveInventorySchemaAsBlueprint
                    }
                SchemaHeaderBar(
                    activeTab = activeTab,
                    onClose = onClose,
                    onReapplySchema = onReapplySchema,
                    onSaveAsBlueprint =
                        activeSaveBlueprint?.let { saveBlueprint ->
                            { onSuccess ->
                                saveBlueprint(currentSchema.map { it.field }, onSuccess)
                            }
                        },
                )

                HorizontalDivider()

                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = activeTab == SchemaEditorTab.CATALOG,
                        onClick = {
                            activeTab = SchemaEditorTab.CATALOG
                            expandedFieldId = null
                        },
                        text = { Text("Catalog Schema") },
                    )
                    Tab(
                        selected = activeTab == SchemaEditorTab.INVENTORY,
                        onClick = {
                            activeTab = SchemaEditorTab.INVENTORY
                            expandedFieldId = null
                        },
                        text = { Text("Inventory Schema") },
                    )
                }

                Column(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Sort Alphabetically") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { sortSchema() }) {
                                Icon(Icons.Outlined.SortByAlpha, contentDescription = "Sort AZ")
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Add Field") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showAddCustom = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add Field")
                            }
                        }
                    }

                    SchemaFieldsList(
                        fields = currentSchema,
                        expandedFieldId = expandedFieldId,
                        activeTab = activeTab,
                        listState = listState,
                        onToggleExpand = { id ->
                            expandedFieldId = if (expandedFieldId == id) null else id
                        },
                        onToggleVisibility = { item ->
                            val idx = currentSchema.indexOfFirst { it.id == item.id }
                            if (idx != -1) {
                                currentSchema[idx] = item.copy(field = item.field.copy(ignored = !item.field.ignored))
                                sortSchema()
                                dispatchUpdate()
                            }
                        },
                        onUpdateField = { item, updatedDef ->
                            val idx = currentSchema.indexOfFirst { it.id == item.id }
                            if (idx != -1) {
                                currentSchema[idx] = item.copy(field = updatedDef)
                                dispatchUpdate()
                            }
                        },
                        onRequestDeleteField = { id ->
                            fieldToDelete = id
                        },
                        onOpenFormulaEditor = { id ->
                            formulaEditorFieldId = id
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

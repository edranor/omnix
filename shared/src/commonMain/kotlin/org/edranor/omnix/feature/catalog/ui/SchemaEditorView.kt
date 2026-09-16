/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.ConfirmationDialog

data class EditorField(val id: String = generateUuidString(), val field: FieldDefinition)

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

    val currentCatalogSchema =
        remember(schema) {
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
        remember(inventorySchema) {
            val baseInv =
                if (inventorySchema.isEmpty()) {
                    org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA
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

    val currentSchema = if (activeTab == SchemaEditorTab.CATALOG) currentCatalogSchema else currentInventorySchema

    val allSuggestedCatalogFields =
        remember(suggestedFields, currentCatalogSchema.size) {
            val currentKeys = currentCatalogSchema.map { it.field.name.lowercase() }
            val stdFields =
                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA
                    .map { it.name }
                    .filter { it.lowercase() !in currentKeys && it !in suggestedFields }
            (stdFields + suggestedFields).sortedBy { it.lowercase() }
        }

    val defaultInventorySuggestions =
        remember {
            listOf(
                "Gum",
                "Centering",
                "Faults",
                "Strike",
                "Luster",
                "Eye Appeal",
                "Certification Number",
                "Grading Company",
                "Provenance",
                "Comments",
            )
        }

    val allSuggestedInventoryFields =
        remember(suggestedInventoryFields, currentInventorySchema.size) {
            val currentKeys = currentInventorySchema.map { it.field.name.lowercase() }
            val stdFields =
                (org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA.map { it.name } + defaultInventorySuggestions)
                    .filter { it.lowercase() !in currentKeys && it !in suggestedInventoryFields }
            (stdFields + suggestedInventoryFields).distinct().sortedBy { it.lowercase() }
        }

    val allSuggestedFields =
        if (activeTab == SchemaEditorTab.CATALOG) allSuggestedCatalogFields else allSuggestedInventoryFields

    fun sortSchema() {
        currentSchema.sortWith(
            compareBy({ it.field.ignored }, {
                (
                    it.field.label.takeIf { l ->
                        !l.isNullOrBlank()
                    } ?: it.field.name
                ).lowercase()
            }),
        )
    }

    var expandedFieldId by remember { mutableStateOf<String?>(null) }
    var formulaEditorFieldId by remember { mutableStateOf<String?>(null) }
    var fieldToDelete by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    fun dispatchUpdate() {
        if (activeTab == SchemaEditorTab.CATALOG) {
            val finalSchema = originalLayoutElements + currentCatalogSchema.map { it.field }
            onUpdateSchema(finalSchema)
        } else {
            val finalSchema = currentInventorySchema.map { it.field }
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
                availableFields =
                    currentSchema.filter {
                        true
                    }.map { it.field.name }.sortedBy { it.lowercase() },
                onDismissRequest = { formulaEditorFieldId = null },
                onSave = { newFormula ->
                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                    if (idx != -1) {
                        currentSchema[idx] = editorField.copy(field = editorField.field.copy(template = newFormula))
                        dispatchUpdate()
                    }
                    formulaEditorFieldId = null
                },
            )
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier.width(600.dp).fillMaxHeight(0.9f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingMedium),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Category Schema Editor", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activeTab == SchemaEditorTab.CATALOG && onReapplySchema != null) {
                            var showReapplyConfirm by remember { mutableStateOf(false) }

                            org.edranor.omnix.ui.components.TooltipIconButton(
                                text = "Re-apply Schema to All Items",
                                onClick = { showReapplyConfirm = true },
                            ) {
                                Icon(
                                    Icons.Outlined.Sync,
                                    contentDescription = "Re-apply Schema to All Items",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            if (showReapplyConfirm) {
                                AlertDialog(
                                    onDismissRequest = { showReapplyConfirm = false },
                                    title = { Text("Re-apply Schema") },
                                    text = {
                                        Text(
                                            "" +
                                                "Are you sure you want to re-apply this schema to all items in the database? " +
                                                "This will update item fields to match the schema defaults.",
                                        )
                                    },
                                    confirmButton = {
                                        Button(onClick = {
                                            showReapplyConfirm = false
                                            onReapplySchema()
                                        }) { Text("Re-apply") }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showReapplyConfirm = false }) { Text("Cancel") }
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        }
                        val activeSaveBlueprint =
                            if (activeTab == SchemaEditorTab.CATALOG) {
                                onSaveAsBlueprint
                            } else {
                                onSaveInventorySchemaAsBlueprint
                            }
                        if (activeSaveBlueprint != null) {
                            var showBlueprintSavedFeedback by remember { mutableStateOf(false) }
                            val coroutineScope = rememberCoroutineScope()

                            org.edranor.omnix.ui.components.TooltipIconButton(
                                text = if (showBlueprintSavedFeedback) "Saved as Blueprint" else "Save as Blueprint",
                                onClick = {
                                    activeSaveBlueprint(currentSchema.map { it.field }) {
                                        coroutineScope.launch {
                                            showBlueprintSavedFeedback = true
                                            delay(2000)
                                            showBlueprintSavedFeedback = false
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (showBlueprintSavedFeedback) Icons.Outlined.Check else Icons.Outlined.Save,
                                    contentDescription = "Save as Blueprint",
                                    tint = if (showBlueprintSavedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close Schema")
                        }
                    }
                }

                HorizontalDivider()

                TabRow(
                    selectedTabIndex = activeTab.ordinal,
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
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.End) {
                        var showAddCustom by remember { mutableStateOf(false) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                            tooltip = { PlainTooltip { Text("Sort Alphabetically") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { sortSchema() }) {
                                Icon(Icons.Outlined.SortByAlpha, contentDescription = "Sort AZ")
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                            tooltip = { PlainTooltip { Text("Add Field") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showAddCustom = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add Field")
                            }
                        }
                        if (showAddCustom) {
                            var newFieldName by remember { mutableStateOf("") }
                            AlertDialog(
                                onDismissRequest = { showAddCustom = false },
                                title = { Text("New Custom Field") },
                                text = {
                                    Column {
                                        OutlinedTextField(
                                            value = newFieldName,
                                            onValueChange = { newFieldName = it },
                                            label = { Text("Field Name") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        if (allSuggestedFields.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text("Suggested Fields:", style = MaterialTheme.typography.labelMedium)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            @OptIn(ExperimentalLayoutApi::class)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                allSuggestedFields.forEach { field ->
                                                    SuggestionChip(
                                                        onClick = { newFieldName = field },
                                                        label = { Text(field) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                confirmButton = {
                                    Button(onClick = {
                                        if (newFieldName.isNotBlank()) {
                                            val fieldName = newFieldName.trim()
                                            val defaultMatch =
                                                if (activeTab == SchemaEditorTab.CATALOG) {
                                                    org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
                                                        .DEFAULT_SCHEMA
                                                        .find { it.name.equals(fieldName, ignoreCase = true) }
                                                } else {
                                                    org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
                                                        .DEFAULT_INVENTORY_SCHEMA
                                                        .find { it.name.equals(fieldName, ignoreCase = true) }
                                                        ?: when (fieldName.lowercase()) {
                                                            "gum", "centering" ->
                                                                FieldDefinition(
                                                                    name = fieldName,
                                                                    label = fieldName,
                                                                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                                                                    allowed_values = listOf("Superb", "XF (Extremely Fine)", "VF (Very Fine)", "F (Fine)", "VG (Very Good)"),
                                                                )
                                                            "strike" ->
                                                                FieldDefinition(
                                                                    name = fieldName,
                                                                    label = fieldName,
                                                                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST,
                                                                    allowed_values = listOf("Full Steps", "Full Bell Lines", "Full Bands"),
                                                                )
                                                            else -> null
                                                        }
                                                }
                                            currentSchema.add(
                                                EditorField(
                                                    field =
                                                        defaultMatch?.copy(ignored = false)
                                                            ?: FieldDefinition(
                                                                name = fieldName,
                                                                type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                                                            ),
                                                ),
                                            )
                                            sortSchema()
                                            dispatchUpdate()
                                        }
                                        showAddCustom = false
                                    }) { Text("Add") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showAddCustom = false }) { Text("Cancel") }
                                },
                            )
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(currentSchema, key = { _, item -> item.id }) { index, editorField ->
                            val field = editorField.field
                            val isExpanded = expandedFieldId == editorField.id
                            val isDerived = field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED
                            val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f)

                            Surface(
                                modifier = Modifier.fillMaxWidth().let { if (field.ignored) it.alpha(0.5f) else it },
                                tonalElevation = if (isExpanded) 4.dp else 1.dp,
                                shadowElevation = if (isExpanded) 4.dp else 1.dp,
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Accordion Header
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable { expandedFieldId = if (isExpanded) null else editorField.id }
                                                .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Outlined.ExpandMore,
                                            contentDescription = "Expand",
                                            modifier = Modifier.rotate(rotation).padding(end = 8.dp),
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            if (!field.label.isNullOrBlank() && field.label != field.name) {
                                                Text(field.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    field.name,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            } else {
                                                Text(field.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }

                                        // Type Badge
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.padding(end = 8.dp),
                                        ) {
                                            Text(
                                                field.type.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }

                                        // Hide/Show Toggle
                                        TooltipBox(
                                            positionProvider =
                                                TooltipDefaults.rememberTooltipPositionProvider(
                                                    positioning = TooltipAnchorPosition.Above,
                                                ),
                                            tooltip = {
                                                PlainTooltip {
                                                    Text(
                                                        if (field.ignored) "Restore Field" else "Hide Field",
                                                    )
                                                }
                                            },
                                            state = rememberTooltipState(),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (idx != -1) {
                                                        currentSchema[idx] = editorField.copy(field = field.copy(ignored = !field.ignored))
                                                        sortSchema()
                                                        dispatchUpdate()
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    if (field.ignored) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = "Toggle Visibility",
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }

                                    // Accordion Content
                                    AnimatedVisibility(visible = isExpanded) {
                                        HorizontalDivider()
                                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                            // Label Editor
                                            OutlinedTextField(
                                                value = field.label ?: "",
                                                onValueChange = { newLabel ->
                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (idx != -1) {
                                                        currentSchema[idx] =
                                                            editorField.copy(
                                                                field =
                                                                    field.copy(
                                                                        label = newLabel.takeIf { it.isNotBlank() },
                                                                    ),
                                                            )
                                                        dispatchUpdate()
                                                    }
                                                },
                                                label = { Text("Alias") },
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                                textStyle = MaterialTheme.typography.bodySmall,
                                                singleLine = true,
                                            )

                                            // Type Editor
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(bottom = 12.dp),
                                            ) {
                                                Text(
                                                    "Field Type: ",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                var typeMenuExpanded by remember { mutableStateOf(false) }
                                                Box {
                                                    OutlinedButton(
                                                        onClick = { typeMenuExpanded = true },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(32.dp),
                                                    ) {
                                                        Text(field.type.name.lowercase(), style = MaterialTheme.typography.bodySmall)
                                                        Icon(
                                                            Icons.Outlined.ArrowDropDown,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = typeMenuExpanded,
                                                        onDismissRequest = { typeMenuExpanded = false },
                                                    ) {
                                                        org.edranor.omnix.feature.catalog.domain.FieldDataType.entries.forEach { t ->
                                                            DropdownMenuItem(
                                                                text = { Text(t.name) },
                                                                onClick = {
                                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                    if (idx != -1) {
                                                                        currentSchema[idx] = editorField.copy(field = field.copy(type = t))
                                                                        dispatchUpdate()
                                                                    }
                                                                    typeMenuExpanded = false
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // Properties row
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier =
                                                        Modifier.clickable {
                                                            val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (idx != -1) {
                                                                currentSchema[idx] =
                                                                    editorField.copy(
                                                                        field =
                                                                            field.copy(
                                                                                read_only = !field.read_only,
                                                                            ),
                                                                    )
                                                                dispatchUpdate()
                                                            }
                                                        },
                                                ) {
                                                    Checkbox(
                                                        checked = field.read_only,
                                                        onCheckedChange = null,
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                    Text(
                                                        "Read-Only",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(start = 4.dp),
                                                    )
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier =
                                                        Modifier.clickable {
                                                            val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (idx != -1) {
                                                                currentSchema[idx] =
                                                                    editorField.copy(
                                                                        field =
                                                                            field.copy(
                                                                                required = !field.required,
                                                                            ),
                                                                    )
                                                                dispatchUpdate()
                                                            }
                                                        },
                                                ) {
                                                    Checkbox(
                                                        checked = field.required,
                                                        onCheckedChange = null,
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                    Text(
                                                        "Required",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(start = 4.dp),
                                                    )
                                                }
                                                Spacer(modifier = Modifier.weight(1f))
                                                TooltipBox(
                                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
                                                    tooltip = { PlainTooltip { Text("Delete from Schema") } },
                                                    state = rememberTooltipState(),
                                                ) {
                                                    IconButton(
                                                        onClick = { fieldToDelete = editorField.id },
                                                        modifier = Modifier.size(24.dp),
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.Delete,
                                                            contentDescription = "Delete from Schema",
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                            }

                                            // Derived Formula / Allowed Values / Regex
                                            if (isDerived) {
                                                OutlinedTextField(
                                                    value = field.template ?: "",
                                                    onValueChange = {},
                                                    label = { Text("Formula / Template") },
                                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                    textStyle = MaterialTheme.typography.bodySmall,
                                                    readOnly = true,
                                                    trailingIcon = {
                                                        IconButton(onClick = { formulaEditorFieldId = editorField.id }) {
                                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Formula")
                                                        }
                                                    },
                                                )
                                            }

                                            if (
                                                field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT ||
                                                field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER ||
                                                field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS
                                            ) {
                                                var rawText by remember(editorField.id) {
                                                    mutableStateOf(field.allowed_values?.joinToString(", ") ?: "")
                                                }
                                                LaunchedEffect(editorField.id, field.allowed_values) {
                                                    val formatted = field.allowed_values?.joinToString(", ") ?: ""
                                                    val parsed =
                                                        rawText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                                    if (parsed != (field.allowed_values ?: emptyList<String>())) {
                                                        rawText = formatted
                                                    }
                                                }

                                                OutlinedTextField(
                                                    value = rawText,
                                                    onValueChange = { t ->
                                                        rawText = t
                                                        val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                        if (idx != -1) {
                                                            val list =
                                                                if (t.isBlank()) {
                                                                    null
                                                                } else {
                                                                    t.split(
                                                                        ",",
                                                                    ).map { it.trim() }.filter { it.isNotEmpty() }
                                                                }
                                                            currentSchema[idx] = editorField.copy(field = field.copy(allowed_values = list))
                                                            dispatchUpdate()
                                                        }
                                                    },
                                                    label = { Text("Allowed Values (comma separated)") },
                                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                    textStyle = MaterialTheme.typography.bodySmall,
                                                )
                                            }

                                            if (field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST) {
                                                var customSelected by remember(editorField.id) {
                                                    mutableStateOf(
                                                        !field.select_list.isNullOrBlank() &&
                                                            field.select_list.lowercase() !in
                                                            listOf("countries", "publishers", "denominations"),
                                                    )
                                                }

                                                val isDatabaseTable = field.select_list != null || customSelected
                                                val isFixedValues = !isDatabaseTable && field.allowed_values != null
                                                val isExistingValues = !isDatabaseTable && !isFixedValues

                                                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                                    Text(
                                                        "List Source:",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(bottom = 4.dp),
                                                    )

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier =
                                                                Modifier.clickable {
                                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                    if (idx != -1) {
                                                                        customSelected = false
                                                                        currentSchema[idx] =
                                                                            editorField.copy(
                                                                                field = field.copy(select_list = null, allowed_values = null),
                                                                            )
                                                                        dispatchUpdate()
                                                                    }
                                                                },
                                                        ) {
                                                            RadioButton(
                                                                selected = isExistingValues,
                                                                onClick = null,
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Existing Values", style = MaterialTheme.typography.bodySmall)
                                                        }

                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier =
                                                                Modifier.clickable {
                                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                    if (idx != -1) {
                                                                        customSelected = false
                                                                        val newSource =
                                                                            field.select_list?.takeIf { it.isNotBlank() } ?: "countries"
                                                                        currentSchema[idx] =
                                                                            editorField.copy(
                                                                                field =
                                                                                    field.copy(
                                                                                        select_list = newSource,
                                                                                        allowed_values = null,
                                                                                    ),
                                                                            )
                                                                        dispatchUpdate()
                                                                    }
                                                                },
                                                        ) {
                                                            RadioButton(
                                                                selected = isDatabaseTable,
                                                                onClick = null,
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Database Table", style = MaterialTheme.typography.bodySmall)
                                                        }

                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier =
                                                                Modifier.clickable {
                                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                    if (idx != -1) {
                                                                        customSelected = false
                                                                        currentSchema[idx] =
                                                                            editorField.copy(
                                                                                field =
                                                                                    field.copy(
                                                                                        allowed_values = field.allowed_values ?: emptyList(),
                                                                                        select_list = null,
                                                                                    ),
                                                                            )
                                                                        dispatchUpdate()
                                                                    }
                                                                },
                                                        ) {
                                                            RadioButton(
                                                                selected = isFixedValues,
                                                                onClick = null,
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Fixed Values", style = MaterialTheme.typography.bodySmall)
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(6.dp))

                                                    if (isExistingValues) {
                                                        Text(
                                                            "Values are dynamically gathered from distinct values in the catalog.",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(vertical = 4.dp),
                                                        )
                                                    } else if (isDatabaseTable) {
                                                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                                            var tableMenuExpanded by remember { mutableStateOf(false) }
                                                            val currentTableLabel =
                                                                when {
                                                                    field.select_list.equals(
                                                                        "countries",
                                                                        ignoreCase = true,
                                                                    ) -> "Countries"
                                                                    field.select_list.equals(
                                                                        "publishers",
                                                                        ignoreCase = true,
                                                                    ) -> "Publishers"
                                                                    field.select_list.equals(
                                                                        "denominations",
                                                                        ignoreCase = true,
                                                                    ) -> "Denominations"
                                                                    !field.select_list.isNullOrBlank() ->
                                                                        "Custom (${field.select_list})"
                                                                    else -> "Custom..."
                                                                }

                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier.padding(bottom = 6.dp),
                                                            ) {
                                                                Text(
                                                                    "Reference Table: ",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    fontWeight = FontWeight.Medium,
                                                                )
                                                                Box {
                                                                    OutlinedButton(
                                                                        onClick = { tableMenuExpanded = true },
                                                                        contentPadding =
                                                                            PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                                        modifier = Modifier.height(32.dp),
                                                                    ) {
                                                                        Text(
                                                                            currentTableLabel,
                                                                            style = MaterialTheme.typography.bodySmall,
                                                                        )
                                                                        Icon(
                                                                            Icons.Outlined.ArrowDropDown,
                                                                            contentDescription = null,
                                                                            modifier = Modifier.size(16.dp),
                                                                        )
                                                                    }
                                                                    DropdownMenu(
                                                                        expanded = tableMenuExpanded,
                                                                        onDismissRequest = { tableMenuExpanded = false },
                                                                    ) {
                                                                        DropdownMenuItem(
                                                                            text = { Text("Countries") },
                                                                            onClick = {
                                                                                val idx =
                                                                                    currentSchema.indexOfFirst {
                                                                                        it.id == editorField.id
                                                                                    }
                                                                                if (idx != -1) {
                                                                                    customSelected = false
                                                                                    currentSchema[idx] =
                                                                                        editorField.copy(
                                                                                            field =
                                                                                                field.copy(
                                                                                                    select_list = "countries",
                                                                                                    allowed_values = null,
                                                                                                ),
                                                                                        )
                                                                                    dispatchUpdate()
                                                                                }
                                                                                tableMenuExpanded = false
                                                                            },
                                                                        )
                                                                        DropdownMenuItem(
                                                                            text = { Text("Publishers") },
                                                                            onClick = {
                                                                                val idx =
                                                                                    currentSchema.indexOfFirst {
                                                                                        it.id == editorField.id
                                                                                    }
                                                                                if (idx != -1) {
                                                                                    customSelected = false
                                                                                    currentSchema[idx] =
                                                                                        editorField.copy(
                                                                                            field =
                                                                                                field.copy(
                                                                                                    select_list = "publishers",
                                                                                                    allowed_values = null,
                                                                                                ),
                                                                                        )
                                                                                    dispatchUpdate()
                                                                                }
                                                                                tableMenuExpanded = false
                                                                            },
                                                                        )
                                                                        DropdownMenuItem(
                                                                            text = { Text("Denominations") },
                                                                            onClick = {
                                                                                val idx =
                                                                                    currentSchema.indexOfFirst {
                                                                                        it.id == editorField.id
                                                                                    }
                                                                                if (idx != -1) {
                                                                                    customSelected = false
                                                                                    currentSchema[idx] =
                                                                                        editorField.copy(
                                                                                            field =
                                                                                                field.copy(
                                                                                                    select_list = "denominations",
                                                                                                    allowed_values = null,
                                                                                                ),
                                                                                        )
                                                                                    dispatchUpdate()
                                                                                }
                                                                                tableMenuExpanded = false
                                                                            },
                                                                        )
                                                                        DropdownMenuItem(
                                                                            text = { Text("Custom...") },
                                                                            onClick = {
                                                                                val idx =
                                                                                    currentSchema.indexOfFirst {
                                                                                        it.id == editorField.id
                                                                                    }
                                                                                if (idx != -1) {
                                                                                    customSelected = true
                                                                                    val currentCustom =
                                                                                        field.select_list?.takeIf {
                                                                                            it.lowercase() !in
                                                                                                listOf(
                                                                                                    "countries",
                                                                                                    "publishers",
                                                                                                    "denominations",
                                                                                                )
                                                                                        }
                                                                                    currentSchema[idx] =
                                                                                        editorField.copy(
                                                                                            field =
                                                                                                field.copy(
                                                                                                    select_list = currentCustom,
                                                                                                    allowed_values = null,
                                                                                                ),
                                                                                        )
                                                                                    dispatchUpdate()
                                                                                }
                                                                                tableMenuExpanded = false
                                                                            },
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            if (customSelected || (
                                                                    !field.select_list.isNullOrBlank() &&
                                                                        field.select_list.lowercase() !in
                                                                        listOf("countries", "publishers", "denominations")
                                                                )
                                                            ) {
                                                                var customTableText by remember(editorField.id) {
                                                                    mutableStateOf(
                                                                        if (field.select_list?.lowercase() !in
                                                                            listOf("countries", "publishers", "denominations")
                                                                        ) {
                                                                            field.select_list ?: ""
                                                                        } else {
                                                                            ""
                                                                        },
                                                                    )
                                                                }
                                                                LaunchedEffect(editorField.id, field.select_list) {
                                                                    val current = field.select_list ?: ""
                                                                    if (current.lowercase() !in
                                                                        listOf("countries", "publishers", "denominations") &&
                                                                        current != customTableText.trim()
                                                                    ) {
                                                                        customTableText = current
                                                                    }
                                                                }

                                                                OutlinedTextField(
                                                                    value = customTableText,
                                                                    onValueChange = { customVal ->
                                                                        customTableText = customVal
                                                                        val idx =
                                                                            currentSchema.indexOfFirst {
                                                                                it.id == editorField.id
                                                                            }
                                                                        if (idx != -1) {
                                                                            val customTrimmed = customVal.trim().ifEmpty { null }
                                                                            currentSchema[idx] =
                                                                                editorField.copy(
                                                                                    field =
                                                                                        field.copy(
                                                                                            select_list = customTrimmed,
                                                                                            allowed_values = null,
                                                                                        ),
                                                                                )
                                                                            dispatchUpdate()
                                                                        }
                                                                    },
                                                                    label = { Text("Custom Table / Source Name") },
                                                                    placeholder = { Text("e.g. currencies") },
                                                                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                                                    textStyle = MaterialTheme.typography.bodySmall,
                                                                    singleLine = true,
                                                                )
                                                            }
                                                        }
                                                    } else if (isFixedValues) {
                                                        var rawFixedText by remember(editorField.id) {
                                                            mutableStateOf(field.allowed_values?.joinToString(", ") ?: "")
                                                        }
                                                        LaunchedEffect(editorField.id, field.allowed_values) {
                                                            val formatted = field.allowed_values?.joinToString(", ") ?: ""
                                                            val parsed =
                                                                rawFixedText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                                            if (parsed != (field.allowed_values ?: emptyList<String>())) {
                                                                rawFixedText = formatted
                                                            }
                                                        }

                                                        OutlinedTextField(
                                                            value = rawFixedText,
                                                            onValueChange = { t ->
                                                                rawFixedText = t
                                                                val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                if (idx != -1) {
                                                                    val list = t.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                                                    currentSchema[idx] =
                                                                        editorField.copy(
                                                                            field =
                                                                                field.copy(
                                                                                    allowed_values = list,
                                                                                    select_list = null,
                                                                                ),
                                                                        )
                                                                    dispatchUpdate()
                                                                }
                                                            },
                                                            label = { Text("Allowed Values (comma separated)") },
                                                            placeholder = { Text("e.g. Mint, Used, Specimen") },
                                                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                            textStyle = MaterialTheme.typography.bodySmall,
                                                        )
                                                    }
                                                }
                                            }

                                            OutlinedTextField(
                                                value = field.regex ?: "",
                                                onValueChange = { r ->
                                                    val idx = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (idx != -1) {
                                                        val reg = r.takeIf { it.isNotBlank() }
                                                        currentSchema[idx] = editorField.copy(field = field.copy(regex = reg))
                                                        dispatchUpdate()
                                                    }
                                                },
                                                label = { Text("Validation Regex") },
                                                modifier = Modifier.fillMaxWidth(),
                                                textStyle = MaterialTheme.typography.bodySmall,
                                            )

                                            Spacer(modifier = Modifier.height(16.dp))

                                            val dbMapping =
                                                if (activeTab == SchemaEditorTab.INVENTORY) {
                                                    when (field.core_mapping?.lowercase() ?: field.name.lowercase()) {
                                                        "condition_code", "condition code", "grade_code", "grade code", "condition_grade.code", "condition_grade_code" ->
                                                            "inventory_item.condition_id / condition_grade.code"
                                                        "condition_name", "condition name", "condition_description", "condition_grade.description", "condition_grade_description", "condition_grade.name", "condition_grade_name" ->
                                                            "inventory_item.condition_id / condition_grade.description"
                                                        "condition", "grade" ->
                                                            "inventory_item.condition_id / condition_grade.description"
                                                        "location" -> "inventory_item_location_quantity.location_id"
                                                        "quantity" -> "inventory_item_location_quantity.quantity"
                                                        "inventory_status", "status" -> "inventory_item.status"
                                                        "purchase_price", "price" -> "inventory_item.purchase_price"
                                                        "acquisition_date", "date" -> "inventory_item.acquisition_date"
                                                        "notes", "note", "remarks" -> "inventory_item.custom_attributes['notes']"
                                                        else -> "inventory_item.custom_attributes['${field.name}']"
                                                    }
                                                } else {
                                                    when (field.name.lowercase()) {
                                                        "title" -> "reference_item.title"
                                                        "country" -> "reference_item.country_name"
                                                        "issue date" -> "reference_item.issue_date"
                                                        "issue year" -> "reference_item.issue_year"
                                                        "face value" -> "reference_item.face_value"
                                                        "denomination" -> "reference_item.denomination_name"
                                                        "category" -> "reference_item.category_name"
                                                        "publisher" -> "reference_item.default_catalog_name"
                                                        "source id", "data source item id", "data_source_item_id" -> "reference_item.source_ref"
                                                        "image gallery", "images" -> "reference_item.images (List)"
                                                        "themes" -> "reference_item_tags (List)"
                                                        "variant",
                                                        "major_variant",
                                                        "minor_variant",
                                                        "overprint",
                                                        -> "reference_item.variant_root_source_ref"
                                                        else -> "reference_item.details['${field.name}']"
                                                    }
                                                }
                                            Text(
                                                "Database mapping: $dbMapping",
                                                style = MaterialTheme.typography.labelSmall,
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
    }
}

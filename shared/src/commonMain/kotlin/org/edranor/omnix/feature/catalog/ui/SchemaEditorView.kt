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
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.ConfirmationDialog

data class EditorField(val id: String = generateUuidString(), val field: FieldDefinition)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaEditorView(
    schema: List<FieldDefinition>,
    suggestedFields: List<String> = emptyList(),
    onUpdateSchema: (List<FieldDefinition>) -> Unit,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
    onToggleSide: (() -> Unit)? = null,
    onClose: () -> Unit,
    onSaveAsBlueprint: ((List<FieldDefinition>, () -> Unit) -> Unit)? = null,
    onReapplySchema: (() -> Unit)? = null,
) {
    val originalLayoutElements = remember(schema) { schema.filter { false } }

    // Sort fields alphabetically by name
    val currentSchema =
        remember {
            mutableStateListOf(
                *schema.filter { true }
                    .sortedWith(
                        compareBy({ it.ignored }, {
                            (
                                it.label.takeIf {
                                        l ->
                                    !l.isNullOrBlank()
                                } ?: it.name
                            ).lowercase()
                        }),
                    )
                    .map { EditorField(field = it) }.toTypedArray(),
            )
        }

    val allSuggestedFields =
        remember(suggestedFields, currentSchema.size) {
            val currentKeys = currentSchema.map { it.field.name.lowercase() }
            val stdFields =
                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA
                    .map { it.name }
                    .filter { it.lowercase() !in currentKeys && it !in suggestedFields }
            (stdFields + suggestedFields).sortedBy { it.lowercase() }
        }

    fun sortSchema() {
        currentSchema.sortWith(
            compareBy({ it.field.ignored }, {
                (
                    it.field.label.takeIf {
                            l ->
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
        val finalSchema = originalLayoutElements + currentSchema.map { it.field }
        onUpdateSchema(finalSchema)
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
                        if (onReapplySchema != null) {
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
                        IconButton(onClick = onClose) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close Schema")
                        }
                    }
                }

                HorizontalDivider()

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
                                                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
                                                    .DEFAULT_SCHEMA
                                                    .find { it.name.equals(fieldName, ignoreCase = true) }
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
                                                OutlinedTextField(
                                                    value = field.allowed_values?.joinToString(", ") ?: "",
                                                    onValueChange = { t ->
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
                                                when (field.name.lowercase()) {
                                                    "title" -> "reference_item.title"
                                                    "country" -> "reference_item.country_name"
                                                    "issue date" -> "reference_item.issue_date"
                                                    "issue year" -> "reference_item.issue_year"
                                                    "face value" -> "reference_item.face_value"
                                                    "denomination" -> "reference_item.denomination_name"
                                                    "category" -> "reference_item.category_name"
                                                    "publisher" -> "reference_item.default_catalog_name"
                                                    "source id" -> "reference_item.source_ref"
                                                    "image gallery", "images" -> "reference_item.images (List)"
                                                    "themes" -> "reference_item_tags (List)"
                                                    "variant",
                                                    "major_variant",
                                                    "minor_variant",
                                                    "overprint",
                                                    -> "reference_item.variant_root_source_ref"
                                                    else -> "reference_item.details['${field.name}']"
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

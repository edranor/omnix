/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.schema

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.EditorField
import org.edranor.omnix.feature.catalog.ui.SchemaEditorTab

/**
 * Panel rendering editable properties and validation rules for a single schema field definition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaFieldPropertiesPanel(
    editorField: EditorField,
    activeTab: SchemaEditorTab,
    onUpdateField: (FieldDefinition) -> Unit,
    onDeleteField: () -> Unit,
    onOpenFormulaEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = editorField.field
    val isDerived = field.type == FieldDataType.DERIVED

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        // Label / Alias Editor
        OutlinedTextField(
            value = field.label ?: "",
            onValueChange = { newLabel ->
                onUpdateField(field.copy(label = newLabel.takeIf { it.isNotBlank() }))
            },
            label = { Text("Alias") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
        )

        // Field Type Selector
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
                    FieldDataType.entries.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.name) },
                            onClick = {
                                onUpdateField(field.copy(type = t))
                                typeMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        // Properties Row (Read-Only, Required, Delete)
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier.clickable {
                        onUpdateField(field.copy(read_only = !field.read_only))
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
                        onUpdateField(field.copy(required = !field.required))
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
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Delete from Schema") } },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onDeleteField,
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

        // Derived Formula Editor
        if (isDerived) {
            OutlinedTextField(
                value = field.template ?: "",
                onValueChange = {},
                label = { Text("Formula / Template") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                readOnly = true,
                trailingIcon = {
                    IconButton(onClick = onOpenFormulaEditor) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Formula")
                    }
                },
            )
        }

        // Text / Number / Tags Allowed Values
        if (field.type == FieldDataType.TEXT ||
            field.type == FieldDataType.NUMBER ||
            field.type == FieldDataType.TAGS
        ) {
            var rawText by remember(editorField.id) {
                mutableStateOf(field.allowed_values?.joinToString(", ") ?: "")
            }
            LaunchedEffect(editorField.id, field.allowed_values) {
                val formatted = field.allowed_values?.joinToString(", ") ?: ""
                val parsed = rawText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (parsed != (field.allowed_values ?: emptyList<String>())) {
                    rawText = formatted
                }
            }

            OutlinedTextField(
                value = rawText,
                onValueChange = { t ->
                    rawText = t
                    val list =
                        if (t.isBlank()) {
                            null
                        } else {
                            t.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        }
                    onUpdateField(field.copy(allowed_values = list))
                },
                label = { Text("Allowed Values (comma separated)") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                textStyle = MaterialTheme.typography.bodySmall,
            )
        }

        // List Source Editor
        if (field.type == FieldDataType.LIST) {
            SchemaFieldListSourceEditor(
                editorField = editorField,
                onUpdateField = onUpdateField,
            )
        }

        // Validation Regex
        OutlinedTextField(
            value = field.regex ?: "",
            onValueChange = { r ->
                val reg = r.takeIf { it.isNotBlank() }
                onUpdateField(field.copy(regex = reg))
            },
            label = { Text("Validation Regex") },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodySmall,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Database Mapping Text
        val dbMapping = computeDatabaseMapping(field, activeTab)
        Text(
            "Database mapping: $dbMapping",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SchemaFieldListSourceEditor(
    editorField: EditorField,
    onUpdateField: (FieldDefinition) -> Unit,
) {
    val field = editorField.field
    var customSelected by remember(editorField.id) {
        val selectList = field.select_list
        mutableStateOf(
            !selectList.isNullOrBlank() &&
                selectList.lowercase() !in listOf("countries", "publishers", "denominations"),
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
                        customSelected = false
                        onUpdateField(field.copy(select_list = null, allowed_values = null))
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
                        customSelected = false
                        val newSource = field.select_list?.takeIf { it.isNotBlank() } ?: "countries"
                        onUpdateField(field.copy(select_list = newSource, allowed_values = null))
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
                        customSelected = false
                        onUpdateField(field.copy(allowed_values = field.allowed_values ?: emptyList(), select_list = null))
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
                        field.select_list.equals("countries", ignoreCase = true) -> "Countries"
                        field.select_list.equals("publishers", ignoreCase = true) -> "Publishers"
                        field.select_list.equals("denominations", ignoreCase = true) -> "Denominations"
                        !field.select_list.isNullOrBlank() -> "Custom (${field.select_list})"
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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp),
                        ) {
                            Text(currentTableLabel, style = MaterialTheme.typography.bodySmall)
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
                                    customSelected = false
                                    onUpdateField(field.copy(select_list = "countries", allowed_values = null))
                                    tableMenuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Publishers") },
                                onClick = {
                                    customSelected = false
                                    onUpdateField(field.copy(select_list = "publishers", allowed_values = null))
                                    tableMenuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Denominations") },
                                onClick = {
                                    customSelected = false
                                    onUpdateField(field.copy(select_list = "denominations", allowed_values = null))
                                    tableMenuExpanded = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Custom...") },
                                onClick = {
                                    customSelected = true
                                    val currentCustom =
                                        field.select_list?.takeIf {
                                            it.lowercase() !in listOf("countries", "publishers", "denominations")
                                        }
                                    onUpdateField(field.copy(select_list = currentCustom, allowed_values = null))
                                    tableMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                val currentSelectList = field.select_list
                if (customSelected || (
                        !currentSelectList.isNullOrBlank() &&
                            currentSelectList.lowercase() !in listOf("countries", "publishers", "denominations")
                    )
                ) {
                    var customTableText by remember(editorField.id) {
                        mutableStateOf(
                            if (field.select_list?.lowercase() !in listOf("countries", "publishers", "denominations")) {
                                field.select_list ?: ""
                            } else {
                                ""
                            },
                        )
                    }
                    LaunchedEffect(editorField.id, field.select_list) {
                        val current = field.select_list ?: ""
                        if (current.lowercase() !in listOf("countries", "publishers", "denominations") &&
                            current != customTableText.trim()
                        ) {
                            customTableText = current
                        }
                    }

                    OutlinedTextField(
                        value = customTableText,
                        onValueChange = { customVal ->
                            customTableText = customVal
                            val customTrimmed = customVal.trim().ifEmpty { null }
                            onUpdateField(field.copy(select_list = customTrimmed, allowed_values = null))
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
                val parsed = rawFixedText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (parsed != (field.allowed_values ?: emptyList<String>())) {
                    rawFixedText = formatted
                }
            }

            OutlinedTextField(
                value = rawFixedText,
                onValueChange = { t ->
                    rawFixedText = t
                    val list = t.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onUpdateField(field.copy(allowed_values = list, select_list = null))
                },
                label = { Text("Allowed Values (comma separated)") },
                placeholder = { Text("e.g. Mint, Used, Specimen") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                textStyle = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Suppress("ComplexMethod")
private fun computeDatabaseMapping(
    field: FieldDefinition,
    activeTab: SchemaEditorTab,
): String {
    return if (activeTab == SchemaEditorTab.INVENTORY) {
        when (field.core_mapping?.lowercase() ?: field.name.lowercase()) {
            "condition_code", "condition code", "grade_code", "grade code",
            "condition_grade.code", "condition_grade_code",
            -> "inventory_item.condition_id / condition_grade.code"
            "condition_name", "condition name", "condition_description",
            "condition_grade.description", "condition_grade_description",
            "condition_grade.name", "condition_grade_name",
            -> "inventory_item.condition_id / condition_grade.description"
            "condition", "grade" -> "inventory_item.condition_id / condition_grade.description"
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
            "variant", "major_variant", "minor_variant", "overprint" -> "reference_item.variant_root_source_ref"
            else -> "reference_item.details['${field.name}']"
        }
    }
}

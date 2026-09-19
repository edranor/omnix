/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.schema

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.SchemaEditorTab

/**
 * Modal dialog for adding a new custom or suggested field definition to the schema.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSchemaFieldDialog(
    allSuggestedFields: List<String>,
    activeTab: SchemaEditorTab,
    onDismissRequest: () -> Unit,
    onAddField: (FieldDefinition) -> Unit,
) {
    var newFieldName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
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
                    val fieldDef = resolveNewFieldDefinition(fieldName, activeTab)
                    onAddField(fieldDef)
                }
                onDismissRequest()
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}

private fun resolveNewFieldDefinition(
    fieldName: String,
    activeTab: SchemaEditorTab,
): FieldDefinition {
    val defaultMatch =
        if (activeTab == SchemaEditorTab.CATALOG) {
            CoreSchemaManager.DEFAULT_SCHEMA.find { it.name.equals(fieldName, ignoreCase = true) }
        } else {
            CoreSchemaManager.DEFAULT_INVENTORY_SCHEMA.find { it.name.equals(fieldName, ignoreCase = true) }
                ?: when (fieldName.lowercase()) {
                    "gum", "centering" ->
                        FieldDefinition(
                            name = fieldName,
                            label = fieldName,
                            type = FieldDataType.LIST,
                            allowed_values = listOf("Superb", "XF (Extremely Fine)", "VF (Very Fine)", "F (Fine)", "VG (Very Good)"),
                        )
                    "strike" ->
                        FieldDefinition(
                            name = fieldName,
                            label = fieldName,
                            type = FieldDataType.LIST,
                            allowed_values = listOf("Full Steps", "Full Bell Lines", "Full Bands"),
                        )
                    else -> null
                }
        }
    return defaultMatch?.copy(ignored = false)
        ?: FieldDefinition(
            name = fieldName,
            type = FieldDataType.TEXT,
        )
}

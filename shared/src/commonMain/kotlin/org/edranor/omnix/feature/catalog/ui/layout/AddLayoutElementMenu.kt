/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.layout

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Dropdown menu for adding sections, spacers, image galleries, or fields to the layout.
 */
@Composable
fun AddLayoutElementMenu(
    unusedFields: List<FieldDefinition>,
    effectiveAllFields: List<FieldDefinition>,
    onAddSection: () -> Unit,
    onAddSpacer: () -> Unit,
    onAddImageGallery: () -> Unit,
    onAddField: (FieldDefinition) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddMenu by remember { mutableStateOf(false) }
    var fieldsExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TooltipIconButton(text = "Add Layout Element", onClick = { showAddMenu = true }) {
            Icon(Icons.Outlined.Add, contentDescription = "Add Layout Element")
        }

        DropdownMenu(
            expanded = showAddMenu,
            onDismissRequest = {
                showAddMenu = false
                fieldsExpanded = false
            },
            modifier = Modifier.heightIn(max = 600.dp),
        ) {
            DropdownMenuItem(
                text = { Text("Section") },
                onClick = {
                    onAddSection()
                    showAddMenu = false
                },
                leadingIcon = { Icon(Icons.Outlined.HorizontalSplit, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text("Spacer") },
                onClick = {
                    onAddSpacer()
                    showAddMenu = false
                },
                leadingIcon = { Icon(Icons.Outlined.SpaceBar, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text("Image Gallery") },
                onClick = {
                    onAddImageGallery()
                    showAddMenu = false
                },
                leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
            )

            HorizontalDivider()

            DropdownMenuItem(
                text = { Text("Fields", fontWeight = FontWeight.Bold) },
                onClick = { fieldsExpanded = !fieldsExpanded },
                leadingIcon = { Icon(Icons.Outlined.DataArray, contentDescription = null) },
                trailingIcon = {
                    Icon(
                        if (fieldsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                    )
                },
            )

            if (fieldsExpanded) {
                if (unusedFields.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "No unused fields",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {},
                    )
                } else {
                    unusedFields.forEach { field ->
                        val fieldLabel = resolveFieldDisplayLabel(effectiveAllFields, field.name, field.label)
                        val isFieldReadOnly =
                            field.read_only ||
                                field.core_mapping?.equals("id", ignoreCase = true) == true ||
                                field.name.lowercase() in listOf("id", "uuid", "item uuid", "item_uuid", "item id", "item_id")
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("  + $fieldLabel")
                                    if (isFieldReadOnly) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Outlined.Lock,
                                            contentDescription = "Read-Only",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onAddField(field)
                                showAddMenu = false
                            },
                        )
                    }
                }
            }
        }
    }
}

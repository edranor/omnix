/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.findField
import org.edranor.omnix.feature.catalog.domain.formatFieldLabel
import org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.FieldNode

/**
 * Configuration panel for editing a [FieldNode] in the layout editor.
 */
@Composable
fun FieldNodeConfigPanel(
    node: FieldNode,
    effectiveAllFields: List<FieldDefinition>,
    showEditableOption: Boolean,
    onUpdateNode: (FieldNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fieldName = node.id
    val displayLabel = resolveFieldDisplayLabel(effectiveAllFields, fieldName, null)
    val fieldDef = effectiveAllFields.findField(node.id)
    val isForcedReadOnly =
        fieldDef?.read_only == true ||
            node.id.lowercase() in
            listOf(
                "id", "uuid", "item uuid", "item_uuid", "item id", "item_id",
                "source_ref", "source id", "source_id", "data source item id", "data_source_item_id",
                "data_source", "data source", "data_source_code",
            ) ||
            fieldDef?.core_mapping?.lowercase() in listOf("id", "source_ref", "data_source", "data_source_code")

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 40.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
    ) {
        OutlinedTextField(
            value = node.labelOverride ?: "",
            onValueChange = { newLabel ->
                onUpdateNode(node.copy(labelOverride = newLabel))
            },
            label = { Text("Label Override") },
            placeholder = { Text(displayLabel) },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "Width:",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.width(80.dp),
            )

            var widthDropdownExpanded by remember { mutableStateOf(false) }
            val currentWidthLabel = layoutWidthOptions.find { it.first == node.width }?.second ?: "Full Width"

            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { widthDropdownExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(currentWidthLabel, style = MaterialTheme.typography.bodySmall)
                        Icon(
                            Icons.Outlined.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    DropdownMenu(
                        expanded = widthDropdownExpanded,
                        onDismissRequest = { widthDropdownExpanded = false },
                    ) {
                        layoutWidthOptions.forEach { (wValue, wLabel) ->
                            DropdownMenuItem(
                                text = { Text(wLabel, style = MaterialTheme.typography.bodySmall) },
                                onClick = {
                                    onUpdateNode(node.copy(width = wValue))
                                    widthDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "Alignment:",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.width(80.dp),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TooltipIconButton(
                    text = "Left",
                    onClick = { onUpdateNode(node.copy(alignment = "left")) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.FormatAlignLeft,
                        contentDescription = "Left",
                        tint =
                            if (node.alignment == "left") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.size(20.dp),
                    )
                }

                TooltipIconButton(
                    text = "Center",
                    onClick = { onUpdateNode(node.copy(alignment = "center")) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.FormatAlignCenter,
                        contentDescription = "Center",
                        tint =
                            if (node.alignment == "center") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.size(20.dp),
                    )
                }

                TooltipIconButton(
                    text = "Right",
                    onClick = { onUpdateNode(node.copy(alignment = "right")) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.FormatAlignRight,
                        contentDescription = "Right",
                        tint =
                            if (node.alignment == "right") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = node.wrap,
                onCheckedChange = { w -> onUpdateNode(node.copy(wrap = w)) },
            )
            Text(
                "Wrap",
                style = MaterialTheme.typography.bodySmall,
            )

            Spacer(modifier = Modifier.width(16.dp))

            Checkbox(
                checked = node.reserveSpace,
                onCheckedChange = { rs -> onUpdateNode(node.copy(reserveSpace = rs)) },
            )
            Text(
                "Reserve Space",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (showEditableOption) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(
                    checked = if (isForcedReadOnly) false else node.editable,
                    onCheckedChange =
                        if (isForcedReadOnly) {
                            {}
                        } else {
                            { ed -> onUpdateNode(node.copy(editable = ed)) }
                        },
                    enabled = !isForcedReadOnly,
                )
                Text(
                    "Editable",
                    style = MaterialTheme.typography.bodySmall,
                    modifier =
                        if (!isForcedReadOnly) {
                            Modifier.clickable { onUpdateNode(node.copy(editable = !node.editable)) }
                        } else {
                            Modifier
                        },
                    color =
                        if (isForcedReadOnly) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                )
                if (isForcedReadOnly) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = "Read-Only in Schema",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "(Read-only in schema)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (fieldDef != null) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Data Type:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val typeLabel =
                    when (fieldDef.type) {
                        FieldDataType.TEXT -> "Text"
                        FieldDataType.LIST -> {
                            val selectList = fieldDef.select_list
                            val allowedValues = fieldDef.allowed_values
                            when {
                                !selectList.isNullOrBlank() ->
                                    "List • ${formatFieldLabel(selectList)}"
                                !allowedValues.isNullOrEmpty() ->
                                    "List • ${allowedValues.size} values"
                                else -> "List • Existing Values"
                            }
                        }
                        FieldDataType.NUMBER -> "Number"
                        FieldDataType.TAGS -> "Tags"
                        FieldDataType.IMAGE -> "Image"
                        else -> fieldDef.type.name
                    }
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

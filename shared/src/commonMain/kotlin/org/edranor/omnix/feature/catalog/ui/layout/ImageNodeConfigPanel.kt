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
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.ImageNode

/**
 * Configuration panel for editing an [ImageNode] in the layout editor.
 */
@Composable
fun ImageNodeConfigPanel(
    node: ImageNode,
    onUpdateNode: (ImageNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 40.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
    ) {
        OutlinedTextField(
            value = node.caption ?: "",
            onValueChange = { newValue ->
                onUpdateNode(node.copy(caption = newValue.takeIf { it.isNotBlank() }))
            },
            label = { Text("Caption Expression") },
            placeholder = { Text("e.g. \${item.catalog_ref}") },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
        )

        Spacer(modifier = Modifier.height(12.dp))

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

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Alignment", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(80.dp))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TooltipIconButton("Left", onClick = {
                    onUpdateNode(node.copy(alignment = "left"))
                }, modifier = Modifier.size(32.dp)) {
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
                TooltipIconButton("Center", onClick = {
                    onUpdateNode(node.copy(alignment = "center"))
                }, modifier = Modifier.size(32.dp)) {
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
                TooltipIconButton("Right", onClick = {
                    onUpdateNode(node.copy(alignment = "right"))
                }, modifier = Modifier.size(32.dp)) {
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
    }
}

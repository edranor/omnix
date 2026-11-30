/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.schema

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.ui.EditorField
import org.edranor.omnix.feature.catalog.ui.SchemaEditorTab

/**
 * Accordion item representing a single field in the schema editor list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchemaFieldAccordionItem(
    editorField: EditorField,
    isExpanded: Boolean,
    activeTab: SchemaEditorTab,
    onToggleExpand: () -> Unit,
    onToggleVisibility: () -> Unit,
    onUpdateField: (FieldDefinition) -> Unit,
    onDeleteField: () -> Unit,
    onOpenFormulaEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = editorField.field
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f)

    Surface(
        modifier = modifier.fillMaxWidth().let { if (field.ignored) it.alpha(0.5f) else it },
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isExpanded) 0.8f else 0.4f)),
        shadowElevation = if (isExpanded) 2.dp else 0.dp,
        shape = RoundedCornerShape(8.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Accordion Header
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleExpand)
                        .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.ExpandMore,
                    contentDescription = "Expand",
                    modifier = Modifier.rotate(rotation).padding(end = 8.dp),
                )

                Column(modifier = Modifier.weight(1f)) {
                    val label = field.label
                    if (!label.isNullOrBlank() && label != field.name) {
                        Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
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
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Text(
                        field.type.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            Text(if (field.ignored) "Restore Field" else "Hide Field")
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onToggleVisibility,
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
                SchemaFieldPropertiesPanel(
                    editorField = editorField,
                    activeTab = activeTab,
                    onUpdateField = onUpdateField,
                    onDeleteField = onDeleteField,
                    onOpenFormulaEditor = onOpenFormulaEditor,
                )
            }
        }
    }
}

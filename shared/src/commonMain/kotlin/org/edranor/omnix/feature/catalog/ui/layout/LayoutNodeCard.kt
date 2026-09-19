/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.findField
import org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.ImageNode
import org.edranor.omnix.ui.components.table.LayoutNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode

/**
 * Card representation for an individual [LayoutNode] in the layout editor list.
 */
@Composable
fun LayoutNodeCard(
    element: LayoutNode,
    effectiveAllFields: List<FieldDefinition>,
    showEditableOption: Boolean,
    isDragging: Boolean,
    onRemove: () -> Unit,
    onUpdateNode: (LayoutNode) -> Unit,
    draggableHandleModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val elevation by animateDpAsState(if (isDragging) 8.dp else 1.dp)
    var isExpanded by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    val toggleExpand = {
        isExpanded = !isExpanded
        if (isExpanded) {
            coroutineScope.launch {
                delay(200)
                bringIntoViewRequester.bringIntoView()
            }
        }
    }

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .bringIntoViewRequester(bringIntoViewRequester),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = toggleExpand,
                        )
                        .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = "Reorder",
                    modifier = draggableHandleModifier.padding(end = 8.dp),
                )

                when (element) {
                    is SectionNode -> {
                        Text(
                            text = element.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    is SpacerNode -> {
                        Text(
                            "Spacer",
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is ImageNode -> {
                        Text(
                            "Image Gallery",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    is FieldNode -> {
                        val fieldName = element.id
                        val displayLabel = resolveFieldDisplayLabel(effectiveAllFields, fieldName, element.labelOverride)
                        val fieldDef = effectiveAllFields.findField(fieldName)
                        val isReadOnly =
                            fieldDef?.read_only == true ||
                                !element.editable ||
                                fieldName.lowercase() in listOf("id", "uuid", "item uuid", "item_uuid", "item id", "item_id") ||
                                fieldDef?.core_mapping?.equals("id", ignoreCase = true) == true

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isReadOnly) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Read-Only",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Read-Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                TooltipIconButton(
                    text = "Remove",
                    onClick = onRemove,
                    modifier = Modifier.padding(end = 4.dp).size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.RemoveCircleOutline,
                        contentDescription = "Remove",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = toggleExpand, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "Edit",
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                    )
                    when (element) {
                        is SectionNode ->
                            SectionNodeConfigPanel(
                                node = element,
                                effectiveAllFields = effectiveAllFields,
                                onUpdateNode = onUpdateNode,
                            )
                        is SpacerNode ->
                            SpacerNodeConfigPanel(
                                node = element,
                                onUpdateNode = onUpdateNode,
                            )
                        is ImageNode ->
                            ImageNodeConfigPanel(
                                node = element,
                                onUpdateNode = onUpdateNode,
                            )
                        is FieldNode ->
                            FieldNodeConfigPanel(
                                node = element,
                                effectiveAllFields = effectiveAllFields,
                                showEditableOption = showEditableOption,
                                onUpdateNode = onUpdateNode,
                            )
                    }
                }
            }
        }
    }
}

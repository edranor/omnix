/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.feature.catalog.ui.layout.AddLayoutElementMenu
import org.edranor.omnix.feature.catalog.ui.layout.AddSectionDialog
import org.edranor.omnix.feature.catalog.ui.layout.LayoutNodeCard
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.ImageNode
import org.edranor.omnix.ui.components.table.LayoutNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Editor for configuring detail layout elements, sections, spacers, and field nodes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutElementsEditor(
    allFields: List<FieldDefinition>,
    layoutElements: List<LayoutNode>,
    onUpdateLayoutElements: (List<LayoutNode>) -> Unit,
    modifier: Modifier = Modifier,
    showEditableOption: Boolean = false,
    onUpdateSchema: ((List<FieldDefinition>) -> Unit)? = null,
    onOpenSchemaEditor: (() -> Unit)? = null,
) {
    var showAddSection by remember { mutableStateOf(false) }

    val effectiveAllFields =
        remember(allFields) {
            val hasUuid =
                allFields.any { field ->
                    field.core_mapping?.equals("id", ignoreCase = true) == true ||
                        field.name.equals("Item UUID", ignoreCase = true) ||
                        field.name.equals("id", ignoreCase = true) ||
                        field.name.equals("uuid", ignoreCase = true) ||
                        field.name.equals("item_uuid", ignoreCase = true) ||
                        field.name.equals("item id", ignoreCase = true) ||
                        field.name.equals("item_id", ignoreCase = true)
                }
            if (!hasUuid) {
                val itemUuidDef =
                    CoreSchemaManager.DEFAULT_SCHEMA.find {
                        it.core_mapping == "id"
                    } ?: FieldDefinition(
                        name = "Item UUID",
                        label = "Item UUID",
                        type = FieldDataType.TEXT,
                        core_mapping = "id",
                        read_only = true,
                        import_aliases = listOf("id", "uuid", "item_uuid", "item id"),
                    )
                allFields + itemUuidDef
            } else {
                allFields
            }
        }

    val usedFields = layoutElements.filterIsInstance<FieldNode>().map { it.id }
    val unusedFields =
        effectiveAllFields.filter { field ->
            field.type != FieldDataType.IMAGE &&
                !field.ignored &&
                usedFields.none { usedId -> field.matches(usedId) }
        }.sortedBy { (it.label ?: it.name).lowercase() }

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
        horizontalArrangement = Arrangement.End,
    ) {
        AddLayoutElementMenu(
            unusedFields = unusedFields,
            effectiveAllFields = effectiveAllFields,
            onAddSection = { showAddSection = true },
            onAddSpacer = {
                val newLayout = layoutElements.toMutableList()
                newLayout.add(SpacerNode(id = generateUuidString()))
                onUpdateLayoutElements(newLayout)
            },
            onAddImageGallery = {
                val newLayout = layoutElements.toMutableList()
                newLayout.add(ImageNode(id = generateUuidString()))
                onUpdateLayoutElements(newLayout)
            },
            onAddField = { field ->
                val isFieldReadOnly =
                    field.read_only ||
                        field.core_mapping?.equals("id", ignoreCase = true) == true ||
                        field.name.lowercase() in listOf("id", "uuid", "item uuid", "item_uuid", "item id", "item_id")
                val newLayout = layoutElements.toMutableList()
                newLayout.add(
                    FieldNode(
                        id = field.core_mapping ?: field.name,
                        width = "small",
                        wrap = false,
                        alignment = "left",
                        editable = !isFieldReadOnly,
                    ),
                )
                onUpdateLayoutElements(newLayout)
            },
        )
    }

    if (showAddSection) {
        AddSectionDialog(
            onDismissRequest = { showAddSection = false },
            onAddSection = { name ->
                val newLayout = layoutElements.toMutableList()
                newLayout.add(
                    SectionNode(
                        id = generateUuidString(),
                        name = name,
                    ),
                )
                onUpdateLayoutElements(newLayout)
            },
        )
    }

    val listState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(listState) { from, to ->
            if (from.index in layoutElements.indices && to.index in layoutElements.indices) {
                val newLayout = layoutElements.toMutableList()
                val item = newLayout.removeAt(from.index)
                newLayout.add(to.index, item)
                onUpdateLayoutElements(newLayout)
            }
        }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(layoutElements, key = { _, item -> item.id }) { _, element ->
            ReorderableItem(reorderableState, key = element.id) { isDragging ->
                LayoutNodeCard(
                    element = element,
                    effectiveAllFields = effectiveAllFields,
                    showEditableOption = showEditableOption,
                    isDragging = isDragging,
                    draggableHandleModifier = Modifier.draggableHandle(),
                    onRemove = {
                        val newLayout = layoutElements.toMutableList()
                        newLayout.remove(element)
                        onUpdateLayoutElements(newLayout)
                    },
                    onUpdateNode = { updatedNode ->
                        val newLayout =
                            layoutElements.map {
                                if (it.id == updatedNode.id) updatedNode else it
                            }
                        onUpdateLayoutElements(newLayout)
                    },
                )
            }
        }
    }
}

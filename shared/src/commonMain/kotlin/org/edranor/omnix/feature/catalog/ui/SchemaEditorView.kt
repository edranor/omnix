/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
import androidx.compose.material.icons.filled.Add
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Represents a field currently being configured in the schema editor.
 *
 * @property id A unique identifier for the editor UI to track this field.
 * @property field The actual field definition being edited.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
data class EditorField(
    val id: String = org.edranor.omnix.core.utils.generateUuidString(),
    val field: FieldDefinition,
)

/**
 * A dialog view for visually editing the validation schema and layout rules of dynamic fields.
 *
 * @param schema The current list of field definitions to edit.
 * @param onUpdateSchema Callback invoked with the updated list of field definitions when changes are saved.
 * @param onClose Callback invoked to dismiss the editor view.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchemaEditorView(
    schema: List<FieldDefinition>,
    onUpdateSchema: (List<FieldDefinition>) -> Unit,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
    onToggleSide: (() -> Unit)? = null,
    onClose: () -> Unit,
    onSaveAsBlueprint: ((List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>, () -> Unit) -> Unit)? = null,
) {
    val currentSchema = remember { mutableStateListOf(*schema.map { EditorField(field = it) }.toTypedArray()) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showSavedFeedback by remember { mutableStateOf(false) }

    var reorderJob: kotlinx.coroutines.Job? by remember { mutableStateOf(null) }

    val reorderableState =
        rememberReorderableLazyListState(listState) { from, to ->
            val item = currentSchema.removeAt(from.index)
            currentSchema.add(to.index, item)

            // Update section assignments based on the new list order
            var currentSectionName: String? = null
            for (i in currentSchema.indices) {
                val editorField = currentSchema[i]
                if (editorField.field.type == "section") {
                    currentSectionName = editorField.field.name
                } else if (editorField.field.type != "spacer") {
                    if (editorField.field.section != currentSectionName) {
                        currentSchema[i] = editorField.copy(field = editorField.field.copy(section = currentSectionName))
                    }
                }
            }

            reorderJob?.cancel()
            reorderJob =
                coroutineScope.launch {
                    delay(500)
                    onUpdateSchema(currentSchema.map { it.field })
                }
        }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier.fillMaxWidth().height(64.dp).background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors =
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceVariant,
                            ),
                    ),
                ).padding(horizontal = org.edranor.omnix.theme.Dimens.paddingLarge),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Edit Layout",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text(if (showSavedFeedback) "Saved" else "Save Layout") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = {
                    onUpdateSchema(currentSchema.map { it.field })
                    coroutineScope.launch {
                        showSavedFeedback = true
                        delay(2000)
                        showSavedFeedback = false
                    }
                }) {
                    Icon(
                        imageVector = if (showSavedFeedback) Icons.Default.Check else Icons.Outlined.Save,
                        contentDescription = if (showSavedFeedback) "Saved" else "Save Layout",
                        tint = if (showSavedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onSaveAsBlueprint != null) {
                var showBlueprintSavedFeedback by remember { mutableStateOf(false) }
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = androidx.compose.material3.TooltipAnchorPosition.Below,
                        ),
                    tooltip = {
                        PlainTooltip {
                            Text(
                                if (showBlueprintSavedFeedback) "Saved as Factory Default" else "Save as Factory Default",
                            )
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = {
                        onSaveAsBlueprint(currentSchema.map { it.field }) {
                            coroutineScope.launch {
                                showBlueprintSavedFeedback = true
                                delay(2000)
                                showBlueprintSavedFeedback = false
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (showBlueprintSavedFeedback) Icons.Default.Check else Icons.Outlined.Star,
                            contentDescription = if (showBlueprintSavedFeedback) "Saved as Factory Default" else "Save as Factory Default",
                            tint = if (showBlueprintSavedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (onToggleSide != null) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text("Toggle Side") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onToggleSide) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "Toggle Side",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Close Layout Edit") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Close Layout Edit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (onUpdateShowCatalogsAsTab != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Show Catalogs as Tab",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = showCatalogsAsTab,
                    onCheckedChange = onUpdateShowCatalogsAsTab,
                )
            }
        }
        if (onUpdateShowTagsAsTab != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Show Assigned Tags in Details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = !showTagsAsTab,
                    onCheckedChange = { onUpdateShowTagsAsTab?.invoke(!it) },
                )
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add Spacer") } },
                state = rememberTooltipState(),
            ) {
                Button(
                    onClick = {
                        val newSpacer =
                            FieldDefinition(
                                name = "Spacer_${org.edranor.omnix.core.utils.generateUuidString().take(6)}",
                                type = "spacer",
                                section = null,
                                visibility = org.edranor.omnix.feature.catalog.domain.FieldVisibility(editor_width = "full"),
                            )
                        currentSchema.add(EditorField(field = newSpacer))
                        onUpdateSchema(currentSchema.map { it.field })
                    },
                ) {
                    Text("+Spacer")
                }
            }

            var showAddField by remember { mutableStateOf(false) }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add Field") } },
                state = rememberTooltipState(),
            ) {
                Button(onClick = { showAddField = true }) {
                    Text("+Field")
                }
            }

            var showAddSection by remember { mutableStateOf(false) }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add Section") } },
                state = rememberTooltipState(),
            ) {
                Button(onClick = { showAddSection = true }) {
                    Text("+Section")
                }
            }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add Image Gallery") } },
                state = rememberTooltipState(),
            ) {
                Button(
                    onClick = {
                        val newImage =
                            FieldDefinition(
                                name = "Images_${org.edranor.omnix.core.utils.generateUuidString().take(6)}",
                                label = "Images",
                                type = "image",
                                section = null,
                                visibility = org.edranor.omnix.feature.catalog.domain.FieldVisibility(editor_width = "small"),
                            )
                        currentSchema.add(EditorField(field = newImage))
                        onUpdateSchema(currentSchema.map { it.field })
                    },
                ) {
                    Text("+Image")
                }
            }

            if (showAddField) {
                var newFieldName by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showAddField = false },
                    title = { Text("Add Field") },
                    text = {
                        OutlinedTextField(
                            value = newFieldName,
                            onValueChange = { newFieldName = it },
                            label = { Text("Field Name") },
                            singleLine = true,
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (newFieldName.isNotBlank() && currentSchema.none { it.field.name.equals(newFieldName, ignoreCase = true) }) {
                                    val newField =
                                        FieldDefinition(
                                            name = newFieldName,
                                            type = "text",
                                            section = null,
                                        )
                                    currentSchema.add(EditorField(field = newField))
                                    onUpdateSchema(currentSchema.map { it.field })
                                }
                                showAddField = false
                            },
                        ) { Text("Add") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddField = false }) { Text("Cancel") }
                    },
                )
            }

            if (showAddSection) {
                var newSectionName by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showAddSection = false },
                    title = { Text("Add Section") },
                    text = {
                        OutlinedTextField(
                            value = newSectionName,
                            onValueChange = { newSectionName = it },
                            label = { Text("Section Name") },
                            singleLine = true,
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (newSectionName.isNotBlank() && currentSchema.none { it.field.name.equals(newSectionName, ignoreCase = true) }) {
                                    val newSection =
                                        FieldDefinition(
                                            name = newSectionName,
                                            type = "section",
                                            section = null,
                                        )
                                    currentSchema.add(EditorField(field = newSection))
                                    onUpdateSchema(currentSchema.map { it.field })
                                }
                                showAddSection = false
                            },
                        ) { Text("Add") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddSection = false }) { Text("Cancel") }
                    },
                )
            }
        }

        HorizontalDivider()

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            items(currentSchema, key = { it.id }) { editorField ->
                val field = editorField.field
                ReorderableItem(reorderableState, key = editorField.id) { isDragging ->
                    val elevation by animateDpAsState(if (isDragging) 8.dp else 2.dp)
                    val isSection = field.type == "section"

                    val sectionIndex = if (isSection) currentSchema.filter { it.field.type == "section" }.indexOf(editorField) else -1
                    var expanded by remember { mutableStateOf(false) }
                    var editNameValue by remember(field.name, field.label) {
                        mutableStateOf(if (field.type == "section") field.name else (field.label ?: field.name))
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isSection) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else if (field.visibility.in_editor >= 0) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                            ),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                            // Main Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (!(isSection && sectionIndex == 0)) {
                                    TooltipBox(
                                        positionProvider =
                                            TooltipDefaults.rememberTooltipPositionProvider(
                                                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                            ),
                                        tooltip = { PlainTooltip { Text("Drag to reorder") } },
                                        state = rememberTooltipState(),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DragIndicator,
                                            contentDescription = "Reorder",
                                            modifier = Modifier.draggableHandle(),
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(24.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    if (isSection) {
                                        Text(
                                            field.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    } else {
                                        val displayName = if (field.type == "image") "Images" else field.name
                                        Text(displayName, style = MaterialTheme.typography.bodyLarge)
                                        if (field.type == "spacer") {
                                            Text(
                                                "Spacer",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }

                                IconButton(onClick = { expanded = !expanded }) {
                                    Icon(
                                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand",
                                    )
                                }
                            }

                            // Accordion Content
                            if (expanded) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Label",
                                        modifier = Modifier.width(60.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    var sectionFormulaMenuExpanded by remember { mutableStateOf(false) }
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        androidx.compose.foundation.text.BasicTextField(
                                            value = editNameValue,
                                            onValueChange = {
                                                editNameValue = it
                                                val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                if (index != -1) {
                                                    if (field.type == "section") {
                                                        val oldName = field.name
                                                        currentSchema[index] = editorField.copy(field = field.copy(name = it))
                                                        for (i in currentSchema.indices) {
                                                            if (currentSchema[i].field.section == oldName) {
                                                                currentSchema[i] = currentSchema[i].copy(field = currentSchema[i].field.copy(section = it))
                                                            }
                                                        }
                                                    } else {
                                                        currentSchema[index] =
                                                            editorField.copy(
                                                                field =
                                                                    field.copy(
                                                                        label =
                                                                            it.takeIf {
                                                                                    lbl ->
                                                                                lbl.isNotEmpty()
                                                                            },
                                                                    ),
                                                            )
                                                    }
                                                    onUpdateSchema(currentSchema.map { f -> f.field })
                                                }
                                            },
                                            textStyle =
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                ),
                                            singleLine = true,
                                            modifier =
                                                Modifier
                                                    .weight(1f)
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                        androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                            decorationBox = { innerTextField ->
                                                if (editNameValue.isEmpty()) {
                                                    Text(
                                                        text = "Field Name",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                innerTextField()
                                            },
                                        )
                                        if (field.type == "section") {
                                            IconButton(onClick = { sectionFormulaMenuExpanded = true }) {
                                                Icon(Icons.Outlined.Edit, contentDescription = "Open Formula Editor")
                                            }
                                            if (sectionFormulaMenuExpanded) {
                                                FormulaEditorDialog(
                                                    initialTemplate = editNameValue,
                                                    availableFields =
                                                        (
                                                            org.edranor.omnix.feature.catalog.domain.FormulaBindings.UI_DROPDOWN_OPTIONS +
                                                                currentSchema.filter { it.field.type != "image" && it.field.type != "spacer" }.map {
                                                                    it.field.name
                                                                }
                                                        ).filter { it.isNotBlank() && !it.startsWith("Images_") && it != "Images" && it != "Spacer" }.distinct().sorted(),
                                                    onDismissRequest = { sectionFormulaMenuExpanded = false },
                                                    onSave = { newTemplate ->
                                                        editNameValue = newTemplate
                                                        val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                        if (index != -1) {
                                                            val oldName = field.name
                                                            currentSchema[index] = editorField.copy(field = field.copy(name = newTemplate))
                                                            for (i in currentSchema.indices) {
                                                                if (currentSchema[i].field.section == oldName) {
                                                                    currentSchema[i] = currentSchema[i].copy(field = currentSchema[i].field.copy(section = newTemplate))
                                                                }
                                                            }
                                                            onUpdateSchema(currentSchema.map { f -> f.field })
                                                        }
                                                        sectionFormulaMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    if (isSection && sectionIndex > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TooltipBox(
                                            positionProvider =
                                                TooltipDefaults.rememberTooltipPositionProvider(
                                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                                ),
                                            tooltip = { PlainTooltip { Text("Delete Section") } },
                                            state = rememberTooltipState(),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (index != -1) {
                                                        currentSchema.removeAt(index)
                                                        onUpdateSchema(currentSchema.map { it.field })
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Delete Section")
                                            }
                                        }
                                    } else if (field.type == "spacer") {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TooltipBox(
                                            positionProvider =
                                                TooltipDefaults.rememberTooltipPositionProvider(
                                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                                ),
                                            tooltip = { PlainTooltip { Text("Delete Spacer") } },
                                            state = rememberTooltipState(),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (index != -1) {
                                                        currentSchema.removeAt(index)
                                                        onUpdateSchema(currentSchema.map { it.field })
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Delete Spacer")
                                            }
                                        }
                                    } else if (field.type == "image") {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TooltipBox(
                                            positionProvider =
                                                TooltipDefaults.rememberTooltipPositionProvider(
                                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                                ),
                                            tooltip = { PlainTooltip { Text("Delete Image Field") } },
                                            state = rememberTooltipState(),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (index != -1) {
                                                        currentSchema.removeAt(index)
                                                        onUpdateSchema(currentSchema.map { it.field })
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Delete Image Field")
                                            }
                                        }
                                    } else if (!org.edranor.omnix.feature.catalog.domain.FixedFields.ALL.any {
                                            it.equals(
                                                field.name,
                                                ignoreCase = true,
                                            )
                                        }
                                    ) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TooltipBox(
                                            positionProvider =
                                                TooltipDefaults.rememberTooltipPositionProvider(
                                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                                ),
                                            tooltip = { PlainTooltip { Text("Delete Custom Field") } },
                                            state = rememberTooltipState(),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (index != -1) {
                                                        currentSchema.removeAt(index)
                                                        onUpdateSchema(currentSchema.map { it.field })
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Delete Custom Field")
                                            }
                                        }
                                    }
                                }

                                if (field.type != "spacer" && !isSection) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Type",
                                            modifier = Modifier.width(60.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        var typeExpanded by remember { mutableStateOf(false) }
                                        Box {
                                            TextButton(
                                                onClick = { typeExpanded = true },
                                                modifier = Modifier.height(32.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            ) {
                                                Text(field.type.replaceFirstChar { it.uppercase() })
                                            }
                                            DropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                                                listOf("text", "number", "date", "boolean", "derived").forEach { t ->
                                                    DropdownMenuItem(
                                                        text = { Text(t.replaceFirstChar { it.uppercase() }) },
                                                        onClick = {
                                                            typeExpanded = false
                                                            val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (index != -1) {
                                                                currentSchema[index] = editorField.copy(field = field.copy(type = t))
                                                                onUpdateSchema(currentSchema.map { it.field })
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        if (field.type == "derived") {
                                            var formulaMenuExpanded by remember { mutableStateOf(false) }

                                            OutlinedTextField(
                                                value = field.template ?: "",
                                                onValueChange = {
                                                    val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (index != -1) {
                                                        currentSchema[index] = editorField.copy(field = field.copy(template = it))
                                                        onUpdateSchema(currentSchema.map { f -> f.field })
                                                    }
                                                },
                                                label = { Text("Formula Template") },
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyMedium,
                                                trailingIcon = {
                                                    IconButton(onClick = { formulaMenuExpanded = true }) {
                                                        Icon(Icons.Outlined.Edit, contentDescription = "Open Formula Editor")
                                                    }
                                                },
                                            )
                                            if (formulaMenuExpanded) {
                                                FormulaEditorDialog(
                                                    initialTemplate = field.template ?: "",
                                                    availableFields =
                                                        (
                                                            org.edranor.omnix.feature.catalog.domain.FormulaBindings.UI_DROPDOWN_OPTIONS +
                                                                currentSchema.filter { it.field.type != "image" && it.field.type != "spacer" }.map {
                                                                    it.field.name
                                                                }
                                                        ).filter { it.isNotBlank() && !it.startsWith("Images_") && it != "Images" && it != "Spacer" }.distinct().sorted(),
                                                    onDismissRequest = { formulaMenuExpanded = false },
                                                    onSave = { newTemplate ->
                                                        val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                        if (index != -1) {
                                                            currentSchema[index] = editorField.copy(field = field.copy(template = newTemplate))
                                                            onUpdateSchema(currentSchema.map { f -> f.field })
                                                        }
                                                        formulaMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                if (true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Width",
                                            modifier = Modifier.width(60.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        var widthExpanded by remember { mutableStateOf(false) }
                                        Box {
                                            TextButton(
                                                onClick = { widthExpanded = true },
                                                modifier = Modifier.height(32.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            ) {
                                                val w = field.visibility.editor_width.lowercase()
                                                val label =
                                                    when (w) {
                                                        "tiny", "x-small" -> "X-Small (¼)"
                                                        "small" -> "Small (⅓)"
                                                        "medium" -> "Medium (½)"
                                                        "large" -> "Large (⅔)"
                                                        "x-large" -> "X-Large (¾)"
                                                        else -> "Full"
                                                    }
                                                Text(label)
                                            }
                                            DropdownMenu(expanded = widthExpanded, onDismissRequest = { widthExpanded = false }) {
                                                listOf("x-small", "small", "medium", "large", "x-large", "full").forEach { w ->
                                                    val label =
                                                        when (w) {
                                                            "x-small" -> "X-Small (¼)"
                                                            "small" -> "Small (⅓)"
                                                            "medium" -> "Medium (½)"
                                                            "large" -> "Large (⅔)"
                                                            "x-large" -> "X-Large (¾)"
                                                            else -> "Full"
                                                        }
                                                    DropdownMenuItem(
                                                        text = { Text(label) },
                                                        onClick = {
                                                            widthExpanded = false
                                                            val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (index != -1) {
                                                                currentSchema[index] = editorField.copy(field = field.copy(visibility = field.visibility.copy(editor_width = w)))
                                                                onUpdateSchema(currentSchema.map { it.field })
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        if (field.type != "section" && field.type != "spacer") {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Text(
                                                "Align",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(end = 4.dp),
                                            )
                                            val currentAlign = field.visibility.alignment.lowercase()
                                            val nextAlign =
                                                when (currentAlign) {
                                                    "start" -> "center"
                                                    "center" -> "end"
                                                    else -> "start"
                                                }
                                            val alignIcon =
                                                when (currentAlign) {
                                                    "center" -> androidx.compose.material.icons.Icons.Outlined.FormatAlignCenter
                                                    "end" -> androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignRight
                                                    else -> androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignLeft
                                                }
                                            IconButton(
                                                onClick = {
                                                    val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                    if (index != -1) {
                                                        currentSchema[index] = editorField.copy(field = field.copy(visibility = field.visibility.copy(alignment = nextAlign)))
                                                        onUpdateSchema(currentSchema.map { it.field })
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = alignIcon,
                                                    contentDescription = "Alignment",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (true) { // checkboxes block
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier =
                                                        Modifier.weight(1f).height(32.dp).clickable {
                                                            val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (index != -1) {
                                                                val newVal = if (field.visibility.in_editor >= 0) -1 else 999
                                                                currentSchema[index] = editorField.copy(field = field.copy(visibility = field.visibility.copy(in_editor = newVal)))
                                                                onUpdateSchema(currentSchema.map { it.field })
                                                            }
                                                        },
                                                ) {
                                                    androidx.compose.material3.Checkbox(
                                                        checked = field.visibility.in_editor >= 0,
                                                        onCheckedChange = null,
                                                    )
                                                    Text(
                                                        "Show in Editor",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(start = 4.dp),
                                                    )
                                                }

                                                if (field.type != "image") {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier =
                                                            Modifier.weight(1f).height(32.dp).clickable {
                                                                val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                if (index != -1) {
                                                                    currentSchema[index] = editorField.copy(field = field.copy(read_only = !field.read_only))
                                                                    onUpdateSchema(currentSchema.map { it.field })
                                                                }
                                                            },
                                                    ) {
                                                        androidx.compose.material3.Checkbox(
                                                            checked = field.read_only,
                                                            onCheckedChange = null,
                                                        )
                                                        Text(
                                                            "Read Only",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.padding(start = 4.dp),
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier =
                                                        Modifier.weight(1f).height(32.dp).clickable {
                                                            val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (index != -1) {
                                                                val newVal = if (field.visibility.in_details >= 0) -1 else 999
                                                                currentSchema[index] = editorField.copy(field = field.copy(visibility = field.visibility.copy(in_details = newVal)))
                                                                onUpdateSchema(currentSchema.map { it.field })
                                                            }
                                                        },
                                                ) {
                                                    androidx.compose.material3.Checkbox(
                                                        checked = field.visibility.in_details >= 0,
                                                        onCheckedChange = null,
                                                    )
                                                    Text(
                                                        "Show in Detail",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(start = 4.dp),
                                                    )
                                                }

                                                if (field.type != "image") {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier =
                                                            Modifier.weight(1f).height(32.dp).clickable {
                                                                val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                if (index != -1) {
                                                                    currentSchema[index] = editorField.copy(field = field.copy(wrap = !field.wrap))
                                                                    onUpdateSchema(currentSchema.map { it.field })
                                                                }
                                                            },
                                                    ) {
                                                        androidx.compose.material3.Checkbox(checked = field.wrap, onCheckedChange = null)
                                                        Text(
                                                            "Wrap",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.padding(start = 4.dp),
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }

                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier =
                                                        Modifier.weight(1f).height(32.dp).clickable {
                                                            val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (index != -1) {
                                                                val newVal = if (field.visibility.in_inventory >= 0) -1 else 999
                                                                currentSchema[index] = editorField.copy(field = field.copy(visibility = field.visibility.copy(in_inventory_raw = newVal)))
                                                                onUpdateSchema(currentSchema.map { it.field })
                                                            }
                                                        },
                                                ) {
                                                    androidx.compose.material3.Checkbox(
                                                        checked = field.visibility.in_inventory >= 0,
                                                        onCheckedChange = null,
                                                    )
                                                    Text(
                                                        "Show in Inventory",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(start = 4.dp),
                                                    )
                                                }

                                                if (field.type != "section" && field.type != "image") {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier =
                                                            Modifier.weight(1f).height(32.dp).clickable {
                                                                val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                                if (index != -1) {
                                                                    currentSchema[index] = editorField.copy(field = field.copy(visibility = field.visibility.copy(show_if_empty = !field.visibility.show_if_empty)))
                                                                    onUpdateSchema(currentSchema.map { it.field })
                                                                }
                                                            },
                                                    ) {
                                                        androidx.compose.material3.Checkbox(
                                                            checked = field.visibility.show_if_empty,
                                                            onCheckedChange = null,
                                                        )
                                                        Text(
                                                            "Reserve Space",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.padding(start = 4.dp),
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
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
    }
}

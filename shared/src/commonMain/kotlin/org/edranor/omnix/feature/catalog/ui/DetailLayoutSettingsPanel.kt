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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.DetailLayoutSettings
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailLayoutSettingsPanel(
    allFields: List<FieldDefinition>,
    detailSettings: DetailLayoutSettings,
    onUpdateDetailSettings: (layoutElements: List<org.edranor.omnix.ui.components.table.LayoutNode>) -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onClose: () -> Unit,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
) {
    var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }
    var fieldToEdit by remember { mutableStateOf<org.edranor.omnix.ui.components.table.FieldNode?>(null) }

    LaunchedEffect(detailSettings) {
        if (detailSettings.layoutElements.isEmpty()) {
            val defaults = mutableListOf<org.edranor.omnix.ui.components.table.LayoutNode>(org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = "General Information"))
            val visibleFields = allFields.filter { 
                it.type != "section" && it.type != "spacer" && it.type != "image" && it.visibility.in_details != -1 && !it.visibility.ignored
            }.sortedBy { it.visibility.in_details }
            
            defaults.addAll(visibleFields.map { org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${it.name}") })
            
            defaults.add(org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = "Images"))
            defaults.add(org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString()))
            layoutElements = defaults
            onUpdateDetailSettings(defaults)
        }
    }


    if (fieldToEdit != null) {
        var labelOverride by remember { mutableStateOf(fieldToEdit!!.labelOverride ?: "") }
        var width by remember { mutableStateOf(fieldToEdit!!.width) }
        var alignment by remember { mutableStateOf(fieldToEdit!!.alignment) }
        var reserveSpace by remember { mutableStateOf(fieldToEdit!!.reserveSpace) }
        
        AlertDialog(
            onDismissRequest = { fieldToEdit = null },
            title = { Text("Edit Field Display") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labelOverride,
                        onValueChange = { labelOverride = it },
                        label = { Text("Label Override (optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = width,
                        onValueChange = { width = it },
                        label = { Text("Width (small, medium, large, full)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = alignment,
                        onValueChange = { alignment = it },
                        label = { Text("Alignment (start, center, end)") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = reserveSpace, onCheckedChange = { reserveSpace = it })
                        Text("Reserve Space if Empty")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newLayout = layoutElements.map { 
                        if (it.id == fieldToEdit!!.id && it is org.edranor.omnix.ui.components.table.FieldNode) {
                            it.copy(
                                labelOverride = labelOverride.takeIf { s -> s.isNotBlank() },
                                width = width,
                                alignment = alignment,
                                reserveSpace = reserveSpace
                            )
                        } else it 
                    }
                    layoutElements = newLayout
                    onUpdateDetailSettings(newLayout)
                    fieldToEdit = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { fieldToEdit = null }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = Modifier.width(Dimens.settingsPanelWidth + 50.dp).fillMaxHeight(),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.settingsPanelElevation),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Details View Layout",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                TooltipIconButton(text = "Close", onClick = onClose) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            Text(
                "Arrange fields into sections. Drag to reorder, add spacers or images.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
            )

            var layoutOptionsExpanded by remember { mutableStateOf(false) }
            
            Row(
                modifier = Modifier.fillMaxWidth().clickable { layoutOptionsExpanded = !layoutOptionsExpanded }.padding(vertical = Dimens.paddingSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Layout Options", style = MaterialTheme.typography.titleSmall)
                Icon(
                    imageVector = if (layoutOptionsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (layoutOptionsExpanded) "Collapse" else "Expand",
                )
            }

            androidx.compose.animation.AnimatedVisibility(visible = layoutOptionsExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (onUpdateShowCatalogsAsTab != null) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Show Catalogs as Tab", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = showCatalogsAsTab, onCheckedChange = onUpdateShowCatalogsAsTab)
                        }
                    }
                    if (onUpdateShowTagsAsTab != null) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Show Tags as Tab", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = showTagsAsTab, onCheckedChange = onUpdateShowTagsAsTab)
                        }
                    }
                }
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            OutlinedButton(
                onClick = onOpenSchemaEditor,
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
            ) {
                Text("Open Global Schema Editor")
            }

            var showAddSection by remember { mutableStateOf(false) }
            var showAddMenu by remember { mutableStateOf(false) }
            var fieldsExpanded by remember { mutableStateOf(false) }
            
            val usedFields = layoutElements.filterIsInstance<org.edranor.omnix.ui.components.table.FieldNode>().map { it.id }
            val unusedFields = allFields.filter {
                it.type != "section" && it.type != "spacer" && it.type != "image" && !usedFields.contains("dyn_${it.name}") && !usedFields.contains("fix_${it.name}") && !it.visibility.ignored
            }.sortedBy { (it.label ?: it.name).lowercase() }

            Row(modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Add Layout Element", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                
                Box {
                    IconButton(onClick = { showAddMenu = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add")
                    }
                    
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { 
                            showAddMenu = false 
                            fieldsExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Section") },
                            onClick = { 
                                showAddSection = true
                                showAddMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.HorizontalSplit, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Spacer") },
                            onClick = {
                                val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                newLayout.add(org.edranor.omnix.ui.components.table.SpacerNode(id = org.edranor.omnix.core.utils.generateUuidString()))
                                layoutElements = newLayout
                                onUpdateDetailSettings(newLayout)
                                showAddMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.SpaceBar, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Image Gallery") },
                            onClick = {
                                val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                newLayout.add(org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString()))
                                layoutElements = newLayout
                                onUpdateDetailSettings(newLayout)
                                showAddMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) }
                        )
                        
                        HorizontalDivider()
                        
                        DropdownMenuItem(
                            text = { Text("Fields", fontWeight = FontWeight.Bold) },
                            onClick = { fieldsExpanded = !fieldsExpanded },
                            leadingIcon = { Icon(Icons.Outlined.DataArray, contentDescription = null) },
                            trailingIcon = { 
                                Icon(
                                    if (fieldsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, 
                                    contentDescription = null
                                ) 
                            }
                        )
                        
                        if (fieldsExpanded) {
                            if (unusedFields.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No unused fields", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    onClick = { }
                                )
                            } else {
                                unusedFields.forEach { field ->
                                    DropdownMenuItem(
                                        text = { Text("  + ${field.label ?: field.name}") },
                                        onClick = {
                                            val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                            newLayout.add(org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${field.name}"))
                                            layoutElements = newLayout
                                            onUpdateDetailSettings(newLayout)
                                            showAddMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            
            if (showAddSection) {
                var sectionName by remember { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { showAddSection = false },
                    title = { Text("Add Section") },
                    text = {
                        OutlinedTextField(
                            value = sectionName,
                            onValueChange = { sectionName = it },
                            label = { Text("Section Name") },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                newLayout.add(org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = sectionName))
                                layoutElements = newLayout
                                onUpdateDetailSettings(newLayout)
                                showAddSection = false
                            },
                        ) { Text("Add") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddSection = false }) { Text("Cancel") }
                    },
                )
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            val listState = rememberLazyListState()
            val reorderableState =
                rememberReorderableLazyListState(listState) { from, to ->
                    val newLayout = layoutElements.toMutableList()
                    val item = newLayout.removeAt(from.index)
                    newLayout.add(to.index, item)
                    layoutElements = newLayout
                    onUpdateDetailSettings(newLayout)
                }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(layoutElements, key = { it.id }) { element ->
                    ReorderableItem(reorderableState, key = element.id) { isDragging ->
                        val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp)
                        val isSection = element is org.edranor.omnix.ui.components.table.SectionNode
                        val isSpacer = element is org.edranor.omnix.ui.components.table.SpacerNode
                        val isImage = element is org.edranor.omnix.ui.components.table.ImageNode

                        LaunchedEffect(detailSettings) {
        if (detailSettings.layoutElements.isEmpty()) {
            val defaults = mutableListOf<org.edranor.omnix.ui.components.table.LayoutNode>(org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = "General Information"))
            val visibleFields = allFields.filter { 
                it.type != "section" && it.type != "spacer" && it.type != "image" && it.visibility.in_details != -1 && !it.visibility.ignored
            }.sortedBy { it.visibility.in_details }
            
            defaults.addAll(visibleFields.map { org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${it.name}") })
            
            defaults.add(org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = "Images"))
            defaults.add(org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString()))
            layoutElements = defaults
            onUpdateDetailSettings(defaults)
        }
    }


    if (fieldToEdit != null) {
        var labelOverride by remember { mutableStateOf(fieldToEdit!!.labelOverride ?: "") }
        var width by remember { mutableStateOf(fieldToEdit!!.width) }
        var alignment by remember { mutableStateOf(fieldToEdit!!.alignment) }
        var reserveSpace by remember { mutableStateOf(fieldToEdit!!.reserveSpace) }
        
        AlertDialog(
            onDismissRequest = { fieldToEdit = null },
            title = { Text("Edit Field Display") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labelOverride,
                        onValueChange = { labelOverride = it },
                        label = { Text("Label Override (optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = width,
                        onValueChange = { width = it },
                        label = { Text("Width (small, medium, large, full)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = alignment,
                        onValueChange = { alignment = it },
                        label = { Text("Alignment (start, center, end)") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = reserveSpace, onCheckedChange = { reserveSpace = it })
                        Text("Reserve Space if Empty")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newLayout = layoutElements.map { 
                        if (it.id == fieldToEdit!!.id && it is org.edranor.omnix.ui.components.table.FieldNode) {
                            it.copy(
                                labelOverride = labelOverride.takeIf { s -> s.isNotBlank() },
                                width = width,
                                alignment = alignment,
                                reserveSpace = reserveSpace
                            )
                        } else it 
                    }
                    layoutElements = newLayout
                    onUpdateDetailSettings(newLayout)
                    fieldToEdit = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { fieldToEdit = null }) { Text("Cancel") }
            }
        )
    }

    Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = if (isSection) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Reorder",
                                    modifier = Modifier.draggableHandle().padding(end = 8.dp),
                                )

                                when (element) {
                                    is org.edranor.omnix.ui.components.table.SectionNode -> {
                                        Text(
                                            text = element.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    is org.edranor.omnix.ui.components.table.SpacerNode -> {
                                        Text("Spacer", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    is org.edranor.omnix.ui.components.table.ImageNode -> {
                                        Text("Image Gallery", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    is org.edranor.omnix.ui.components.table.FieldNode -> {
                                        val fieldName = element.id.removePrefix("dyn_").removePrefix("fix_")
                                        val fieldDef = allFields.find { it.name == fieldName }
                                        val displayLabel = element.labelOverride ?: fieldDef?.label ?: fieldName
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = displayLabel, fontWeight = FontWeight.SemiBold)
                                            Text("Width: ${element.width} | Align: ${element.alignment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { fieldToEdit = element }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                        }
                                    }
                                }

                                IconButton(onClick = {
                                    val newLayout = layoutElements.toMutableList()
                                    newLayout.remove(element)
                                    layoutElements = newLayout
                                    onUpdateDetailSettings(newLayout)
                                }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    }
                }

            }
        }
    }
}

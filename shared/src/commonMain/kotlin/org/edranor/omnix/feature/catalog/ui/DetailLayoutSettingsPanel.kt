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
import androidx.compose.material.icons.outlined.FormatAlignCenter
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
    onToggleSide: () -> Unit = {},
    onResetToBlueprint: () -> Unit = {},
    onClose: () -> Unit,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
) {
    var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }
    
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
                            Text("Show Assigned Tags in Details View", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = !showTagsAsTab, onCheckedChange = { onUpdateShowTagsAsTab(!it) })
                        }
                    }
                }
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            var showAddSection by remember { mutableStateOf(false) }
            var showAddMenu by remember { mutableStateOf(false) }
            var fieldsExpanded by remember { mutableStateOf(false) }
            
            val usedFields = layoutElements.filterIsInstance<org.edranor.omnix.ui.components.table.FieldNode>().map { it.id }
            val unusedFields = allFields.filter {
                it.type != "section" && it.type != "spacer" && it.type != "image" && !usedFields.contains("dyn_${it.name}") && !usedFields.contains("fix_${it.name}") && !it.visibility.ignored
            }.sortedBy { (it.label ?: it.name).lowercase() }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TooltipIconButton(text = "Reset to Blueprint", onClick = onResetToBlueprint) {
                    Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "Reset to Blueprint")
                }
                TooltipIconButton(text = "Switch Sides", onClick = onToggleSide) {
                    Icon(imageVector = Icons.Outlined.SwapHoriz, contentDescription = "Switch Sides")
                }
                TooltipIconButton(text = "Open Category Schema Editor", onClick = onOpenSchemaEditor) {
                    Icon(Icons.Outlined.Code, contentDescription = "Open Category Schema Editor")
                }
                Spacer(modifier = Modifier.width(8.dp))
                
                Box {
                    TooltipIconButton(text = "Add Layout Element", onClick = { showAddMenu = true }) {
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
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Reorder",
                                    modifier = Modifier.draggableHandle().padding(top = 2.dp, end = 8.dp),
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
                                        var isExpanded by remember { mutableStateOf(false) }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Image Gallery", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                IconButton(onClick = { isExpanded = !isExpanded }) {
                                                    Icon(if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Edit")
                                                }
                                            }
                                            
                                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text("Additional gallery settings coming soon...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    
                                                    androidx.compose.material3.TextButton(
                                                        onClick = {
                                                            val newLayout = layoutElements.toMutableList()
                                                            newLayout.remove(element)
                                                            layoutElements = newLayout
                                                            onUpdateDetailSettings(newLayout)
                                                        },
                                                        modifier = Modifier.align(Alignment.End)
                                                    ) {
                                                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Remove Gallery")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                                                        is org.edranor.omnix.ui.components.table.FieldNode -> {
                                        val fieldName = element.id.removePrefix("dyn_").removePrefix("fix_")
                                        val fieldDef = allFields.find { it.name == fieldName }
                                        val displayLabel = element.labelOverride?.takeIf { it.isNotBlank() } ?: fieldDef?.label?.takeIf { it.isNotBlank() } ?: fieldName
                                        var isExpanded by remember { mutableStateOf(false) }
                                        
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(text = displayLabel, fontWeight = FontWeight.SemiBold)
                                                    if (!isExpanded) {
                                                        Text("Width: ${element.width} | Align: ${element.alignment}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                                IconButton(onClick = { isExpanded = !isExpanded }) {
                                                    Icon(if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = "Edit")
                                                }
                                            }
                                            
                                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedTextField(
                                                        value = element.labelOverride ?: "",
                                                        onValueChange = { newValue -> 
                                                            val newLayout = layoutElements.map { if (it.id == element.id) element.copy(labelOverride = newValue.takeIf { s -> s.isNotBlank() }) else it }
                                                            layoutElements = newLayout
                                                            onUpdateDetailSettings(newLayout) 
                                                        },
                                                        label = { Text("Label Override (optional)") },
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.height(50.dp)
                                                    )
                                                    
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        var widthDropdownExpanded by remember { mutableStateOf(false) }
                                                        val widthOptions = listOf(
                                                            "x-small" to "X-Small (¼)",
                                                            "small" to "Small (⅓)",
                                                            "medium" to "Medium (½)",
                                                            "large" to "Large (⅔)",
                                                            "x-large" to "X-Large (¾)",
                                                            "full" to "Full (1)"
                                                        )
                                                        val currentWidthLabel = widthOptions.find { it.first == element.width }?.second ?: element.width
                                                        
                                                        androidx.compose.material3.ExposedDropdownMenuBox(
                                                            expanded = widthDropdownExpanded,
                                                            onExpandedChange = { widthDropdownExpanded = !widthDropdownExpanded },
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            OutlinedTextField(
                                                                value = currentWidthLabel,
                                                                onValueChange = {},
                                                                readOnly = true,
                                                                label = { Text("Width") },
                                                                trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = widthDropdownExpanded) },
                                                                colors = androidx.compose.material3.ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                                                modifier = Modifier.menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable).fillMaxWidth().height(50.dp),
                                                                textStyle = MaterialTheme.typography.bodySmall
                                                            )
                                                            ExposedDropdownMenu(
                                                                expanded = widthDropdownExpanded,
                                                                onDismissRequest = { widthDropdownExpanded = false },
                                                            ) {
                                                                widthOptions.forEach { (wValue, wLabel) ->
                                                                    androidx.compose.material3.DropdownMenuItem(
                                                                        text = { Text(wLabel, style = MaterialTheme.typography.bodySmall) },
                                                                        onClick = {
                                                                            val newLayout = layoutElements.map { if (it.id == element.id) element.copy(width = wValue) else it }
                                                                            layoutElements = newLayout
                                                                            onUpdateDetailSettings(newLayout)
                                                                            widthDropdownExpanded = false
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        
                                                        val alignNext = mapOf("left" to "center", "center" to "right", "right" to "left")
                                                        val alignIcon = mapOf(
                                                            "left" to androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignLeft,
                                                            "center" to androidx.compose.material.icons.Icons.Outlined.FormatAlignCenter,
                                                            "right" to androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignRight
                                                        )
                                                        
                                                        TooltipIconButton(
                                                            text = "Alignment: ${element.alignment.replaceFirstChar { it.uppercase() }}",
                                                            onClick = {
                                                                val nextAlign = alignNext[element.alignment] ?: "left"
                                                                val newLayout = layoutElements.map { if (it.id == element.id) element.copy(alignment = nextAlign) else it }
                                                                layoutElements = newLayout
                                                                onUpdateDetailSettings(newLayout)
                                                            }
                                                        ) {
                                                            Icon(alignIcon[element.alignment] ?: androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignLeft, contentDescription = "Align")
                                                        }
                                                        
                                                        TooltipIconButton(
                                                            text = if (element.wrap) "Wrap Text: On" else "Wrap Text: Off",
                                                            onClick = {
                                                                val newLayout = layoutElements.map { if (it.id == element.id) element.copy(wrap = !element.wrap) else it }
                                                                layoutElements = newLayout
                                                                onUpdateDetailSettings(newLayout)
                                                            }
                                                        ) {
                                                            Icon(
                                                                if (element.wrap) Icons.Outlined.WrapText else Icons.Outlined.Subject, 
                                                                contentDescription = "Wrap Text",
                                                                tint = if (element.wrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            androidx.compose.material3.Checkbox(
                                                                checked = element.reserveSpace, 
                                                                onCheckedChange = { newValue -> 
                                                                    val newLayout = layoutElements.map { if (it.id == element.id) element.copy(reserveSpace = newValue) else it }
                                                                    layoutElements = newLayout
                                                                    onUpdateDetailSettings(newLayout) 
                                                                }
                                                            )
                                                            Text("Reserve Space if Empty", style = MaterialTheme.typography.bodySmall)
                                                        }
                                                        
                                                        TooltipIconButton(
                                                            text = "Remove Field",
                                                            onClick = {
                                                                val newLayout = layoutElements.toMutableList()
                                                                newLayout.remove(element)
                                                                layoutElements = newLayout
                                                                onUpdateDetailSettings(newLayout)
                                                            }
                                                        ) {
                                                            Icon(Icons.Outlined.Delete, contentDescription = "Remove Field", tint = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } // end when
                                
                                if (element is org.edranor.omnix.ui.components.table.SectionNode || element is org.edranor.omnix.ui.components.table.SpacerNode) {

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
}

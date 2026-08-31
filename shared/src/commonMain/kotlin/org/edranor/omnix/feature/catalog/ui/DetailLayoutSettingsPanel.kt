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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.FormatAlignCenter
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
    onUpdateDetailSettings: (settings: org.edranor.omnix.ui.components.table.DetailLayoutSettings) -> Unit,
    onOpenSchemaEditor: () -> Unit,
    onToggleSide: () -> Unit = {},
    onResetToBlueprint: () -> Unit = {},
    onClose: () -> Unit,
    panelOnLeft: Boolean = false,
    showCatalogsAsTab: Boolean = true,
    onUpdateShowCatalogsAsTab: ((Boolean) -> Unit)? = null,
    showTagsAsTab: Boolean = true,
    onUpdateShowTagsAsTab: ((Boolean) -> Unit)? = null,
) {
    var layoutElements by remember(detailSettings) { mutableStateOf(detailSettings.layoutElements) }
    var showAddMenu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showAddSection by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(detailSettings) {
        if (detailSettings.layoutElements.isEmpty()) {
            val defaults =
                mutableListOf<org.edranor.omnix.ui.components.table.LayoutNode>(
                    org.edranor.omnix.ui.components.table.SectionNode(
                        id = org.edranor.omnix.core.utils.generateUuidString(),
                        name = "General Information",
                    ),
                )
            val visibleFields =
                allFields.filter {
                    it.type != "section" && it.type != "spacer" && it.type != "image" && it.visibility.in_details != -1 && !it.visibility.ignored
                }.sortedBy { it.visibility.in_details }

            defaults.addAll(visibleFields.map { org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${it.name}") })

            defaults.add(
                org.edranor.omnix.ui.components.table.SectionNode(id = org.edranor.omnix.core.utils.generateUuidString(), name = "Images"),
            )
            defaults.add(org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString()))
            layoutElements = defaults
            onUpdateDetailSettings(detailSettings.copy(layoutElements = defaults))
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
                if (panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.ChevronLeft,
                            contentDescription = "Collapse Panel",
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TooltipIconButton(text = "Open Category Schema Editor", onClick = onOpenSchemaEditor) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.Code, contentDescription = "Open Schema Editor")
                }
                TooltipIconButton(text = "Reset to Blueprint", onClick = onResetToBlueprint) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.Refresh, contentDescription = "Reset to Blueprint")
                }
                TooltipIconButton(text = "Switch Sides", onClick = onToggleSide) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.SwapHoriz, contentDescription = "Switch Sides")
                }
                if (!panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = onClose) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.ChevronRight,
                            contentDescription = "Collapse Panel",
                        )
                    }
                }
            }

            var layoutOptionsExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

            Row(
                modifier =
                    Modifier.fillMaxWidth().clickable { layoutOptionsExpanded = !layoutOptionsExpanded }.padding(
                        vertical = Dimens.paddingSmall,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Detail Layout Options", style = MaterialTheme.typography.titleSmall)
                Icon(
                    imageVector = if (layoutOptionsExpanded) androidx.compose.material.icons.Icons.Outlined.ExpandLess else androidx.compose.material.icons.Icons.Outlined.ExpandMore,
                    contentDescription = if (layoutOptionsExpanded) "Collapse" else "Expand",
                )
            }

            androidx.compose.animation.AnimatedVisibility(visible = layoutOptionsExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (onUpdateShowCatalogsAsTab != null) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth().padding(
                                    horizontal = Dimens.paddingSmall,
                                    vertical = Dimens.paddingExtraSmall,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Show Catalogs as Tab", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = showCatalogsAsTab, onCheckedChange = onUpdateShowCatalogsAsTab)
                        }
                    }
                    if (onUpdateShowTagsAsTab != null) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth().padding(
                                    horizontal = Dimens.paddingSmall,
                                    vertical = Dimens.paddingExtraSmall,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Show Assigned Tags in Details View", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Switch(checked = !showTagsAsTab, onCheckedChange = { onUpdateShowTagsAsTab(!it) })
                        }
                    }

                    OutlinedTextField(
                        value = detailSettings.variantHeadingExpression ?: "",
                        onValueChange = {
                            onUpdateDetailSettings(
                                detailSettings.copy(
                                    variantHeadingExpression =
                                        it.takeIf {
                                                s ->
                                            s.isNotBlank()
                                        },
                                ),
                            )
                        },
                        label = { Text("Variant Heading Template") },
                        placeholder = { Text("\${catalogCode} \${title}") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    OutlinedTextField(
                        value = detailSettings.variantSubHeadingExpression ?: "",
                        onValueChange = {
                            onUpdateDetailSettings(
                                detailSettings.copy(
                                    variantSubHeadingExpression =
                                        it.takeIf {
                                                s ->
                                            s.isNotBlank()
                                        },
                                ),
                            )
                        },
                        label = { Text("Variant Sub-heading Template") },
                        placeholder = { Text("\${Variant Note}") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingSmall, vertical = Dimens.paddingExtraSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Show Variant Description", style = MaterialTheme.typography.bodyMedium)
                        androidx.compose.material3.Switch(
                            checked = detailSettings.showVariantDescription,
                            onCheckedChange = { onUpdateDetailSettings(detailSettings.copy(showVariantDescription = it)) },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            var showAddSection by remember { mutableStateOf(false) }
            var showAddMenu by remember { mutableStateOf(false) }
            var fieldsExpanded by remember { mutableStateOf(false) }

            val usedFields = layoutElements.filterIsInstance<org.edranor.omnix.ui.components.table.FieldNode>().map { it.id }
            val unusedFields =
                allFields.filter {
                    it.type != "section" && it.type != "spacer" && it.type != "image" && !usedFields.contains("dyn_${it.name}") && !usedFields.contains("fix_${it.name}") && !it.visibility.ignored
                }.sortedBy { (it.label ?: it.name).lowercase() }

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
                            singleLine = true,
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                newLayout.add(
                                    org.edranor.omnix.ui.components.table.SectionNode(
                                        id = org.edranor.omnix.core.utils.generateUuidString(),
                                        name = sectionName,
                                    ),
                                )
                                layoutElements = newLayout
                                onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                showAddSection = false
                            },
                        ) { Text("Add") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddSection = false }) { Text("Cancel") }
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                horizontalArrangement = Arrangement.End,
            ) {
                androidx.compose.foundation.layout.Box {
                    TooltipIconButton(text = "Add Layout Element", onClick = { showAddMenu = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Add, contentDescription = "Add Layout Element")
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false },
                        modifier = Modifier.heightIn(max = 600.dp),
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Section") },
                            onClick = {
                                showAddSection = true
                                showAddMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.HorizontalSplit, contentDescription = null) },
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Spacer") },
                            onClick = {
                                val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                newLayout.add(
                                    org.edranor.omnix.ui.components.table.SpacerNode(
                                        id = org.edranor.omnix.core.utils.generateUuidString(),
                                    ),
                                )
                                layoutElements = newLayout
                                onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                showAddMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.SpaceBar, contentDescription = null) },
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Image Gallery") },
                            onClick = {
                                val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                newLayout.add(
                                    org.edranor.omnix.ui.components.table.ImageNode(id = org.edranor.omnix.core.utils.generateUuidString()),
                                )
                                layoutElements = newLayout
                                onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                showAddMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                        )

                        HorizontalDivider()

                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Fields", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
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
                                androidx.compose.material3.DropdownMenuItem(
                                    text = {
                                        Text(
                                            "No unused fields",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = { },
                                )
                            } else {
                                unusedFields.forEach { field ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("  + ${field.label ?: field.name}") },
                                        onClick = {
                                            val newLayout = layoutElements.toMutableList<org.edranor.omnix.ui.components.table.LayoutNode>()
                                            newLayout.add(org.edranor.omnix.ui.components.table.FieldNode(id = "dyn_${field.name}"))
                                            layoutElements = newLayout
                                            onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                            showAddMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val listState = rememberLazyListState()
            val reorderableState =
                rememberReorderableLazyListState(listState) { from, to ->
                    val newLayout = layoutElements.toMutableList()
                    val item = newLayout.removeAt(from.index)
                    newLayout.add(to.index, item)
                    layoutElements = newLayout
                    onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(layoutElements, key = { it.id }) { element ->
                    ReorderableItem(reorderableState, key = element.id) { isDragging ->
                        val elevation by animateDpAsState(if (isDragging) 8.dp else 1.dp)
                        val isSection = element is org.edranor.omnix.ui.components.table.SectionNode
                        val isSpacer = element is org.edranor.omnix.ui.components.table.SpacerNode
                        val isImage = element is org.edranor.omnix.ui.components.table.ImageNode

                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            var isExpanded by remember { mutableStateOf(false) }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier =
                                        Modifier.fillMaxWidth().clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            isExpanded = !isExpanded
                                        }.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DragIndicator,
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
                                            Text(
                                                "Spacer",
                                                modifier = Modifier.weight(1f),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        is org.edranor.omnix.ui.components.table.ImageNode -> {
                                            Text(
                                                "Image Gallery",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        }
                                        is org.edranor.omnix.ui.components.table.FieldNode -> {
                                            val fieldName = element.id.removePrefix("dyn_").removePrefix("fix_")
                                            val fieldDef = allFields.find { it.name == fieldName }
                                            val displayLabel = element.labelOverride?.takeIf { it.isNotBlank() } ?: fieldDef?.label?.takeIf { it.isNotBlank() } ?: fieldName

                                            Text(
                                                text = displayLabel,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    TooltipIconButton(
                                        text = "Remove",
                                        onClick = {
                                            val newLayout = layoutElements.toMutableList()
                                            newLayout.remove(element)
                                            layoutElements = newLayout
                                            onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                        },
                                        modifier = Modifier.size(24.dp).padding(end = 4.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.RemoveCircleOutline,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { isExpanded = !isExpanded }, modifier = Modifier.size(24.dp)) {
                                        Icon(
                                            if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = "Edit",
                                        )
                                    }
                                }

                                if (element is org.edranor.omnix.ui.components.table.SectionNode) {
                                    var showExpressionEditor by remember { mutableStateOf(false) }
                                    if (showExpressionEditor) {
                                        FieldExpressionEditorDialog(
                                            initialExpression = element.name,
                                            allFields = allFields,
                                            onConfirm = { newName ->
                                                val newLayout = layoutElements.map {
                                                    if (it.id == element.id) element.copy(name = newName) else it
                                                }
                                                layoutElements = newLayout
                                                onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                showExpressionEditor = false
                                            },
                                            onDismiss = { showExpressionEditor = false }
                                        )
                                    }

                                    androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            androidx.compose.material3.HorizontalDivider(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            )
                                            Column(
                                                modifier =
                                                    Modifier.fillMaxWidth().padding(
                                                        start = 40.dp,
                                                        end = 8.dp,
                                                        top = 8.dp,
                                                        bottom = 16.dp,
                                                    ),
                                            ) {
                                                OutlinedTextField(
                                                    value = element.name,
                                                    onValueChange = { newName ->
                                                        val newLayout = layoutElements.map {
                                                            if (it.id == element.id) element.copy(name = newName) else it
                                                        }
                                                        layoutElements = newLayout
                                                        onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                    },
                                                    label = { Text("Heading Template (e.g. \${Width})") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    trailingIcon = {
                                                        IconButton(onClick = { showExpressionEditor = true }) {
                                                            Icon(Icons.Outlined.Code, contentDescription = "Expression Editor")
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (element is org.edranor.omnix.ui.components.table.SpacerNode) {
                                    androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            androidx.compose.material3.HorizontalDivider(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            )
                                            Column(
                                                modifier =
                                                    Modifier.fillMaxWidth().padding(
                                                        start = 40.dp,
                                                        end = 8.dp,
                                                        top = 8.dp,
                                                        bottom = 16.dp,
                                                    ),
                                            ) {
                                                val sizeText = element.size.toString().removeSuffix(".0")
                                                OutlinedTextField(
                                                    value = sizeText,
                                                    onValueChange = { newSizeStr ->
                                                        val newSize = newSizeStr.toFloatOrNull() ?: element.size
                                                        val newLayout = layoutElements.map {
                                                            if (it.id == element.id) element.copy(size = newSize) else it
                                                        }
                                                        layoutElements = newLayout
                                                        onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                    },
                                                    label = { Text("Size") },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }

                                if (element is org.edranor.omnix.ui.components.table.ImageNode) {
                                    androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            androidx.compose.material3.HorizontalDivider(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            )
                                            Column(
                                                modifier =
                                                    Modifier.fillMaxWidth().padding(
                                                        start = 40.dp,
                                                        end = 8.dp,
                                                        top = 8.dp,
                                                        bottom = 16.dp,
                                                    ),
                                            ) {
                                                Text(
                                                    "Additional gallery settings coming soon...",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (element is org.edranor.omnix.ui.components.table.FieldNode) {
                                    val fieldName = element.id.removePrefix("dyn_").removePrefix("fix_")
                                    val fieldDef = allFields.find { it.name == fieldName }

                                    androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            androidx.compose.material3.HorizontalDivider(
                                                modifier = Modifier.fillMaxWidth(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                            )

                                            Column(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .padding(
                                                            start = 40.dp,
                                                            end = Dimens.paddingSmall,
                                                            top = Dimens.paddingSmall,
                                                            bottom = Dimens.paddingMedium,
                                                        ),
                                            ) {
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        "Label: ",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.width(60.dp),
                                                    )
                                                    androidx.compose.foundation.text.BasicTextField(
                                                        value = element.labelOverride ?: "",
                                                        onValueChange = { newValue ->
                                                            val newLayout =
                                                                layoutElements.map {
                                                                    if (it.id == element.id) {
                                                                        element.copy(
                                                                            labelOverride =
                                                                                newValue.takeIf {
                                                                                        s ->
                                                                                    s.isNotBlank()
                                                                                },
                                                                        )
                                                                    } else {
                                                                        it
                                                                    }
                                                                }
                                                            layoutElements = newLayout
                                                            onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                        },
                                                        textStyle =
                                                            MaterialTheme.typography.bodySmall.copy(
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            ),
                                                        singleLine = true,
                                                        modifier =
                                                            Modifier.weight(
                                                                1f,
                                                            ).background(
                                                                MaterialTheme.colorScheme.surfaceVariant,
                                                                androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                                            ).padding(horizontal = Dimens.paddingExtraSmall, vertical = 6.dp),
                                                        decorationBox = { innerTextField ->
                                                            if (element.labelOverride.isNullOrEmpty()) {
                                                                Text(
                                                                    text =
                                                                        fieldDef?.label?.takeIf {
                                                                            it.isNotBlank()
                                                                        } ?: fieldName,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color =
                                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                                            alpha = 0.5f,
                                                                        ),
                                                                    maxLines = 1,
                                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                            innerTextField()
                                                        },
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        "Width: ",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.width(60.dp),
                                                    )

                                                    var widthDropdownExpanded by remember { mutableStateOf(false) }
                                                    val widthOptions =
                                                        listOf(
                                                            "x-small" to "X-Small (¼)",
                                                            "small" to "Small (⅓)",
                                                            "medium" to "Medium (½)",
                                                            "large" to "Large (⅔)",
                                                            "x-large" to "X-Large (¾)",
                                                            "full" to "Full Width",
                                                        )
                                                    val currentWidthLabel = widthOptions.find { it.first == element.width }?.second ?: "Full Width"

                                                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            modifier =
                                                                Modifier.fillMaxWidth().clickable {
                                                                    widthDropdownExpanded = true
                                                                }.background(
                                                                    MaterialTheme.colorScheme.surfaceVariant,
                                                                    androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                                                ).padding(
                                                                    horizontal = Dimens.paddingSmall,
                                                                    vertical = 6.dp,
                                                                ),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                        ) {
                                                            Text(
                                                                currentWidthLabel,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            )
                                                            Icon(
                                                                Icons.Outlined.ExpandMore,
                                                                contentDescription = "Select Width",
                                                                modifier = Modifier.size(16.dp),
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }

                                                        DropdownMenu(
                                                            expanded = widthDropdownExpanded,
                                                            onDismissRequest = { widthDropdownExpanded = false },
                                                        ) {
                                                            widthOptions.forEach { (wValue, wLabel) ->
                                                                DropdownMenuItem(
                                                                    text = { Text(wLabel, style = MaterialTheme.typography.bodySmall) },
                                                                    onClick = {
                                                                        val newLayout =
                                                                            layoutElements.map {
                                                                                if (it.id == element.id) {
                                                                                    element.copy(
                                                                                        width = wValue,
                                                                                    )
                                                                                } else {
                                                                                    it
                                                                                }
                                                                            }
                                                                        layoutElements = newLayout
                                                                        onUpdateDetailSettings(
                                                                            detailSettings.copy(layoutElements = newLayout),
                                                                        )
                                                                        widthDropdownExpanded = false
                                                                    },
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Text(
                                                        "Align: ",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.width(50.dp).padding(start = 12.dp),
                                                    )

                                                    val alignNext = mapOf("left" to "center", "center" to "right", "right" to "left")
                                                    val alignIcon =
                                                        mapOf(
                                                            "left" to androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignLeft,
                                                            "center" to androidx.compose.material.icons.Icons.Outlined.FormatAlignCenter,
                                                            "right" to androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignRight,
                                                        )

                                                    IconButton(
                                                        onClick = {
                                                            val nextAlign = alignNext[element.alignment] ?: "left"
                                                            val newLayout =
                                                                layoutElements.map {
                                                                    if (it.id == element.id) {
                                                                        element.copy(
                                                                            alignment = nextAlign,
                                                                        )
                                                                    } else {
                                                                        it
                                                                    }
                                                                }
                                                            layoutElements = newLayout
                                                            onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                        },
                                                        modifier = Modifier.size(32.dp).padding(start = 4.dp),
                                                    ) {
                                                        Icon(
                                                            alignIcon[element.alignment] ?: androidx.compose.material.icons.Icons.AutoMirrored.Filled.FormatAlignLeft,
                                                            contentDescription = "Align",
                                                            modifier = Modifier.size(20.dp),
                                                            tint = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier =
                                                            Modifier.clickable(
                                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                                indication = null,
                                                            ) {
                                                                val newLayout =
                                                                    layoutElements.map {
                                                                        if (it.id == element.id) {
                                                                            element.copy(
                                                                                wrap = !element.wrap,
                                                                            )
                                                                        } else {
                                                                            it
                                                                        }
                                                                    }
                                                                layoutElements = newLayout
                                                                onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                            },
                                                    ) {
                                                        Icon(
                                                            if (element.wrap) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                                            contentDescription = "Wrap Text",
                                                            modifier = Modifier.size(20.dp).padding(end = 4.dp),
                                                            tint = if (element.wrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Text(
                                                            "Wrap Text",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (element.wrap) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier =
                                                            Modifier.clickable(
                                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                                indication = null,
                                                            ) {
                                                                val newLayout =
                                                                    layoutElements.map {
                                                                        if (it.id == element.id) {
                                                                            element.copy(
                                                                                reserveSpace = !element.reserveSpace,
                                                                            )
                                                                        } else {
                                                                            it
                                                                        }
                                                                    }
                                                                layoutElements = newLayout
                                                                onUpdateDetailSettings(detailSettings.copy(layoutElements = newLayout))
                                                            },
                                                    ) {
                                                        Icon(
                                                            if (element.reserveSpace) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                                            contentDescription = "Reserve Space",
                                                            modifier = Modifier.size(20.dp).padding(end = 4.dp),
                                                            tint = if (element.reserveSpace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Text(
                                                            "Reserve Space",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (element.reserveSpace) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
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
}

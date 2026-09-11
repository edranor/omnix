package org.edranor.omnix.feature.catalog.ui
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.ImageNode
import org.edranor.omnix.ui.components.table.LayoutNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutElementsEditor(
    allFields: List<FieldDefinition>,
    layoutElements: List<LayoutNode>,
    onUpdateLayoutElements: (List<LayoutNode>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddSection by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var fieldsExpanded by remember { mutableStateOf(false) }

    val usedFields = layoutElements.filterIsInstance<FieldNode>().map { it.id }
    val unusedFields =
        allFields.filter {
            true && it.type != org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE && !usedFields.contains(it.name) && !it.ignored
        }.sortedBy { (it.label ?: it.name).lowercase() }

    Row(modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall), horizontalArrangement = Arrangement.End) {
        Box {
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
                        showAddSection = true
                        showAddMenu = false
                    },
                    leadingIcon = { Icon(Icons.Outlined.HorizontalSplit, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text("Spacer") },
                    onClick = {
                        val newLayout = layoutElements.toMutableList()
                        newLayout.add(SpacerNode(id = generateUuidString()))
                        onUpdateLayoutElements(newLayout)
                        showAddMenu = false
                    },
                    leadingIcon = { Icon(Icons.Outlined.SpaceBar, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text("Image Gallery") },
                    onClick = {
                        val newLayout = layoutElements.toMutableList()
                        newLayout.add(ImageNode(id = generateUuidString()))
                        onUpdateLayoutElements(newLayout)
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
                            onClick = { },
                        )
                    } else {
                        unusedFields.forEach { field ->
                            DropdownMenuItem(
                                text = { Text("  + ${field.label ?: field.name}") },
                                onClick = {
                                    val newLayout = layoutElements.toMutableList()
                                    newLayout.add(
                                        FieldNode(
                                            id = field.name,
                                            width = "small",
                                            wrap = false,
                                            alignment = "left",
                                        ),
                                    )
                                    onUpdateLayoutElements(newLayout)
                                    showAddMenu = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSection) {
        var sectionName by remember { mutableStateOf("") }
        val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        val addAction = {
            if (sectionName.isNotBlank()) {
                val newLayout = layoutElements.toMutableList()
                newLayout.add(
                    SectionNode(
                        id = generateUuidString(),
                        name = sectionName,
                    ),
                )
                onUpdateLayoutElements(newLayout)
                showAddSection = false
            }
        }

        AlertDialog(
            onDismissRequest = { showAddSection = false },
            title = { Text("Add Section") },
            text = {
                OutlinedTextField(
                    value = sectionName,
                    onValueChange = { sectionName = it },
                    label = { Text("Section Name") },
                    singleLine = true,
                    modifier =
                        Modifier.focusRequester(focusRequester).onKeyEvent {
                            if (it.key == androidx.compose.ui.input.key.Key.Enter &&
                                it.type == androidx.compose.ui.input.key.KeyEventType.KeyUp
                            ) {
                                addAction()
                                true
                            } else {
                                false
                            }
                        },
                )
            },
            confirmButton = {
                Button(
                    onClick = { addAction() },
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
            onUpdateLayoutElements(newLayout)
        }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(layoutElements, key = { _, item -> item.id }) { _, element ->
            ReorderableItem(reorderableState, key = element.id) { isDragging ->
                val elevation by animateDpAsState(if (isDragging) 8.dp else 1.dp)

                @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                var isExpanded by remember { mutableStateOf(false) }

                @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                val bringIntoViewRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                val coroutineScope = rememberCoroutineScope()

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).bringIntoViewRequester(bringIntoViewRequester),
                    elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth().clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    isExpanded = !isExpanded
                                    if (isExpanded) {
                                        coroutineScope.launch {
                                            kotlinx.coroutines.delay(200)
                                            bringIntoViewRequester.bringIntoView()
                                        }
                                    }
                                }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DragIndicator,
                                contentDescription = "Reorder",
                                modifier = Modifier.draggableHandle().padding(end = 8.dp),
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
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    )
                                }
                                is FieldNode -> {
                                    val fieldName = element.id
                                    val fieldDef = allFields.find { it.name == fieldName }
                                    val displayLabel =
                                        element.labelOverride?.takeIf { it.isNotBlank() }
                                            ?: fieldDef?.label?.takeIf { it.isNotBlank() } ?: fieldName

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
                                    onUpdateLayoutElements(newLayout)
                                },
                                modifier = Modifier.padding(end = 4.dp).size(32.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.RemoveCircleOutline,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                isExpanded = !isExpanded
                                if (isExpanded) {
                                    coroutineScope.launch {
                                        kotlinx.coroutines.delay(200)
                                        bringIntoViewRequester.bringIntoView()
                                    }
                                }
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "Edit",
                                )
                            }
                        }

                        if (element is SectionNode) {
                            var showExpressionEditor by remember { mutableStateOf(false) }
                            if (showExpressionEditor) {
                                FieldExpressionEditorDialog(
                                    initialExpression = element.name,
                                    allFields = allFields,
                                    onConfirm = { newName ->
                                        val newLayout =
                                            layoutElements.map {
                                                if (it.id == element.id) element.copy(name = newName) else it
                                            }
                                        onUpdateLayoutElements(newLayout)
                                        showExpressionEditor = false
                                    },
                                    onDismiss = { showExpressionEditor = false },
                                )
                            }

                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider(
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
                                                val newLayout =
                                                    layoutElements.map {
                                                        if (it.id == element.id) element.copy(name = newName) else it
                                                    }
                                                onUpdateLayoutElements(newLayout)
                                            },
                                            label = { Text("Heading Template (e.g. \${Width})") },
                                            modifier = Modifier.fillMaxWidth(),
                                            trailingIcon = {
                                                IconButton(onClick = { showExpressionEditor = true }) {
                                                    Icon(Icons.Outlined.Code, contentDescription = "Expression Editor")
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (element is SpacerNode) {
                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider(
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
                                            val widthOptions =
                                                listOf(
                                                    "x-small" to "X-Small (¼)",
                                                    "small" to "Small (⅓)",
                                                    "medium" to "Medium (½)",
                                                    "large" to "Large (⅔)",
                                                    "full" to "Full Width",
                                                )
                                            val currentWidthLabel = widthOptions.find { it.first == element.width }?.second ?: "Full Width"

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
                                                        widthOptions.forEach { (wValue, wLabel) ->
                                                            DropdownMenuItem(
                                                                text = { Text(wLabel, style = MaterialTheme.typography.bodySmall) },
                                                                onClick = {
                                                                    val newLayout =
                                                                        layoutElements.map {
                                                                            if (it.id == element.id) {
                                                                                element.copy(width = wValue)
                                                                            } else {
                                                                                it
                                                                            }
                                                                        }
                                                                    onUpdateLayoutElements(newLayout)
                                                                    widthDropdownExpanded = false
                                                                },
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

                        if (element is ImageNode) {
                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider(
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
                                            value = element.caption ?: "",
                                            onValueChange = { newValue ->
                                                val newLayout =
                                                    layoutElements.map {
                                                        if (it.id == element.id) {
                                                            element.copy(
                                                                caption =
                                                                    newValue.takeIf {
                                                                            s ->
                                                                        s.isNotBlank()
                                                                    },
                                                            )
                                                        } else {
                                                            it
                                                        }
                                                    }
                                                onUpdateLayoutElements(newLayout)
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
                                            val widthOptions =
                                                listOf(
                                                    "x-small" to "X-Small (¼)",
                                                    "small" to "Small (⅓)",
                                                    "medium" to "Medium (½)",
                                                    "large" to "Large (⅔)",
                                                    "full" to "Full Width",
                                                )
                                            val currentWidthLabel = widthOptions.find { it.first == element.width }?.second ?: "Full Width"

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
                                                        widthOptions.forEach { (wValue, wLabel) ->
                                                            DropdownMenuItem(
                                                                text = { Text(wLabel, style = MaterialTheme.typography.bodySmall) },
                                                                onClick = {
                                                                    val newLayout =
                                                                        layoutElements.map {
                                                                            if (it.id == element.id) element.copy(width = wValue) else it
                                                                        }
                                                                    onUpdateLayoutElements(newLayout)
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
                                                    val newLayout =
                                                        layoutElements.map {
                                                            if (it.id == element.id) {
                                                                element.copy(
                                                                    alignment = "left",
                                                                )
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    onUpdateLayoutElements(newLayout)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(
                                                        Icons.Outlined.FormatAlignLeft,
                                                        contentDescription = "Left",
                                                        tint =
                                                            if (element.alignment == "left") {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                                TooltipIconButton("Center", onClick = {
                                                    val newLayout =
                                                        layoutElements.map {
                                                            if (it.id == element.id) {
                                                                element.copy(
                                                                    alignment = "center",
                                                                )
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    onUpdateLayoutElements(newLayout)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(
                                                        Icons.Outlined.FormatAlignCenter,
                                                        contentDescription = "Center",
                                                        tint =
                                                            if (element.alignment == "center") {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                                TooltipIconButton("Right", onClick = {
                                                    val newLayout =
                                                        layoutElements.map {
                                                            if (it.id == element.id) {
                                                                element.copy(
                                                                    alignment = "right",
                                                                )
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    onUpdateLayoutElements(newLayout)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(
                                                        Icons.Outlined.FormatAlignRight,
                                                        contentDescription = "Right",
                                                        tint =
                                                            if (element.alignment == "right") {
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
                            }
                        }

                        if (element is FieldNode) {
                            val fieldName = element.id
                            val fieldDef = allFields.find { it.name == fieldName }

                            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HorizontalDivider(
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
                                            value = element.labelOverride ?: "",
                                            onValueChange = { newLabel ->
                                                val newLayout =
                                                    layoutElements.map {
                                                        if (it.id == element.id) element.copy(labelOverride = newLabel) else it
                                                    }
                                                onUpdateLayoutElements(newLayout)
                                            },
                                            label = { Text("Label Override") },
                                            placeholder = { Text(fieldDef?.label ?: fieldName) },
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
                                            val widthOptions =
                                                listOf(
                                                    "x-small" to "X-Small (¼)",
                                                    "small" to "Small (⅓)",
                                                    "medium" to "Medium (½)",
                                                    "large" to "Large (⅔)",
                                                    "full" to "Full Width",
                                                )
                                            val currentWidthLabel = widthOptions.find { it.first == element.width }?.second ?: "Full Width"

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
                                                        widthOptions.forEach { (wValue, wLabel) ->
                                                            DropdownMenuItem(
                                                                text = { Text(wLabel, style = MaterialTheme.typography.bodySmall) },
                                                                onClick = {
                                                                    val newLayout =
                                                                        layoutElements.map {
                                                                            if (it.id == element.id) {
                                                                                element.copy(width = wValue)
                                                                            } else {
                                                                                it
                                                                            }
                                                                        }
                                                                    onUpdateLayoutElements(newLayout)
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
                                                    onClick = {
                                                        val newLayout =
                                                            layoutElements.map {
                                                                if (it.id == element.id) element.copy(alignment = "left") else it
                                                            }
                                                        onUpdateLayoutElements(newLayout)
                                                    },
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.FormatAlignLeft,
                                                        contentDescription = "Left",
                                                        tint =
                                                            if (element.alignment == "left") {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }

                                                TooltipIconButton(
                                                    text = "Center",
                                                    onClick = {
                                                        val newLayout =
                                                            layoutElements.map {
                                                                if (it.id == element.id) element.copy(alignment = "center") else it
                                                            }
                                                        onUpdateLayoutElements(newLayout)
                                                    },
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.FormatAlignCenter,
                                                        contentDescription = "Center",
                                                        tint =
                                                            if (element.alignment == "center") {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }

                                                TooltipIconButton(
                                                    text = "Right",
                                                    onClick = {
                                                        val newLayout =
                                                            layoutElements.map {
                                                                if (it.id == element.id) element.copy(alignment = "right") else it
                                                            }
                                                        onUpdateLayoutElements(newLayout)
                                                    },
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.FormatAlignRight,
                                                        contentDescription = "Right",
                                                        tint =
                                                            if (element.alignment == "right") {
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
                                            androidx.compose.material3.Checkbox(
                                                checked = element.wrap,
                                                onCheckedChange = { w ->
                                                    val newLayout =
                                                        layoutElements.map {
                                                            if (it.id == element.id) element.copy(wrap = w) else it
                                                        }
                                                    onUpdateLayoutElements(newLayout)
                                                },
                                            )
                                            Text(
                                                "Wrap",
                                                style = MaterialTheme.typography.bodySmall,
                                            )

                                            Spacer(modifier = Modifier.width(16.dp))

                                            androidx.compose.material3.Checkbox(
                                                checked = element.reserveSpace,
                                                onCheckedChange = { rs ->
                                                    val newLayout =
                                                        layoutElements.map {
                                                            if (it.id == element.id) element.copy(reserveSpace = rs) else it
                                                        }
                                                    onUpdateLayoutElements(newLayout)
                                                },
                                            )
                                            Text(
                                                "Reserve Space",
                                                style = MaterialTheme.typography.bodySmall,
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

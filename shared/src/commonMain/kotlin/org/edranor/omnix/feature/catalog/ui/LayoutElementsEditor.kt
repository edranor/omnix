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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.findField
import org.edranor.omnix.feature.catalog.domain.formatFieldLabel
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.feature.catalog.domain.resolveFieldDisplayLabel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.ImageNode
import org.edranor.omnix.ui.components.table.LayoutNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.ui.input.key.type as keyType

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
    var showAddMenu by remember { mutableStateOf(false) }
    var fieldsExpanded by remember { mutableStateOf(false) }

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
                    org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA.find {
                        it.core_mapping == "id"
                    } ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                        name = "Item UUID",
                        label = "Item UUID",
                        type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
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
            field.type != org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE &&
                !field.ignored &&
                usedFields.none { usedId -> field.matches(usedId) }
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
                            val fieldLabel = resolveFieldDisplayLabel(effectiveAllFields, field.name, field.label)
                            val isFieldReadOnly =
                                field.read_only ||
                                    field.core_mapping?.equals("id", ignoreCase = true) == true ||
                                    field.name.lowercase() in listOf("id", "uuid", "item uuid", "item_uuid", "item id", "item_id")
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("  + $fieldLabel")
                                        if (isFieldReadOnly) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.Outlined.Lock,
                                                contentDescription = "Read-Only",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                                onClick = {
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
                                it.keyType == androidx.compose.ui.input.key.KeyEventType.KeyUp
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
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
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
                                    allFields = effectiveAllFields,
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
                                                    "x-large" to "X-Large (¾)",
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
                                                    "x-large" to "X-Large (¾)",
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
                            val displayLabel = resolveFieldDisplayLabel(effectiveAllFields, fieldName, null)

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

                                        val fieldDef = effectiveAllFields.findField(element.id)
                                        val isForcedReadOnly =
                                            fieldDef?.read_only == true ||
                                                element.id.lowercase() in
                                                listOf(
                                                    "id", "uuid", "item uuid", "item_uuid", "item id", "item_id",
                                                    "source_ref", "source id", "source_id", "data source item id", "data_source_item_id",
                                                    "data_source", "data source", "data_source_code",
                                                ) ||
                                                fieldDef?.core_mapping?.lowercase() in
                                                listOf("id", "source_ref", "data_source", "data_source_code")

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

                                        if (showEditableOption) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                androidx.compose.material3.Checkbox(
                                                    checked = if (isForcedReadOnly) false else element.editable,
                                                    onCheckedChange =
                                                        if (isForcedReadOnly) {
                                                            {}
                                                        } else {
                                                            { ed ->
                                                                val newLayout =
                                                                    layoutElements.map {
                                                                        if (it.id == element.id) {
                                                                            element.copy(editable = ed)
                                                                        } else {
                                                                            it
                                                                        }
                                                                    }
                                                                onUpdateLayoutElements(newLayout)
                                                            }
                                                        },
                                                    enabled = !isForcedReadOnly,
                                                )
                                                Text(
                                                    "Editable",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier =
                                                        if (!isForcedReadOnly) {
                                                            Modifier.clickable {
                                                                val newLayout =
                                                                    layoutElements.map {
                                                                        if (it.id == element.id) {
                                                                            element.copy(editable = !element.editable)
                                                                        } else {
                                                                            it
                                                                        }
                                                                    }
                                                                onUpdateLayoutElements(newLayout)
                                                            }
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
                                                        org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT -> "Text"
                                                        org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST -> {
                                                            when {
                                                                !fieldDef.select_list.isNullOrBlank() ->
                                                                    "List • ${formatFieldLabel(fieldDef.select_list)}"
                                                                !fieldDef.allowed_values.isNullOrEmpty() ->
                                                                    "List • ${fieldDef.allowed_values.size} values"
                                                                else ->
                                                                    "List • Existing Values"
                                                            }
                                                        }
                                                        org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER -> "Number"
                                                        org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS -> "Tags"
                                                        org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE -> "Image"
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
                            }
                        }
                    }
                }
            }
        }
    }
}

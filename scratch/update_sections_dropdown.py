import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# 1. Update the "Sections" column to be a collapsible block
old_sections_block = """                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall)) {
                                        Text("Sections", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                        
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            LazyRow(
                                                state = sectionListState,
                                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                items(sectionFields, key = { it.id }) { sectionField ->
                                                    val indexInFields = fields.indexOf(sectionField)
                                                    
                                                    ReorderableItem(sectionReorderableState, key = sectionField.id) { isDragging ->
                                                        androidx.compose.material3.InputChip(
                                                            selected = true,
                                                            onClick = {},
                                                            modifier = Modifier.draggableHandle(),
                                                            colors = androidx.compose.material3.InputChipDefaults.inputChipColors(
                                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                            ),
                                                            elevation = androidx.compose.material3.InputChipDefaults.inputChipElevation(
                                                                elevation = if (isDragging) 8.dp else 0.dp
                                                            ),
                                                            label = {
                                                                androidx.compose.foundation.text.BasicTextField(
                                                                    value = sectionField.name,
                                                                    onValueChange = { n ->
                                                                        val newFields = fields.toMutableList()
                                                                        newFields[indexInFields] = sectionField.copy(name = n)
                                                                        fields = newFields
                                                                    },
                                                                    textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
                                                                    modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 40.dp)
                                                                )
                                                            },
                                                            trailingIcon = {
                                                                androidx.compose.material3.IconButton(
                                                                    onClick = {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields.removeAt(indexInFields)
                                                                        fields = newFields
                                                                    },
                                                                    modifier = Modifier.size(24.dp)
                                                                ) {
                                                                    Icon(Icons.Default.Close, contentDescription = "Delete Section")
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                                
                                                item {
                                                    androidx.compose.material3.InputChip(
                                                        selected = false,
                                                        onClick = {
                                                            fields = listOf(
                                                                DynamicFieldModel(
                                                                    name = "New Section",
                                                                    type = "section",
                                                                    editorWidth = "medium",
                                                                ),
                                                            ) + fields
                                                        },
                                                        label = { Text("+ Add Section", style = MaterialTheme.typography.labelLarge) }
                                                    )
                                                }
                                            }
                                        }
                                    }"""

# Actually, the user wants the Sections button to be alongside the other Action buttons!
# "+ Add Dynamic Field", "+ Add Spacer", "Fixed Fields Palette", "Sections"
# Let's remove the Sections block from above the LazyColumn and put it inside the `item` block inside `LazyColumn`!
content = content.replace(old_sections_block, "")

# 2. Add "Sections" button to the FlowRow
old_flow_row = """                                                    OutlinedButton(
                                                        onClick = { isPaletteExpanded = !isPaletteExpanded },
                                                    ) {
                                                        Icon(
                                                            if (isPaletteExpanded) {
                                                                Icons.Default.ExpandLess
                                                            } else {
                                                                Icons.Default.ExpandMore
                                                            },
                                                            contentDescription = null,
                                                        )
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Fixed Fields Palette")
                                                    }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isPaletteExpanded && missingFixedFields.isNotEmpty(),
                                                ) {"""

new_flow_row = """                                                    OutlinedButton(
                                                        onClick = { isPaletteExpanded = !isPaletteExpanded },
                                                    ) {
                                                        Icon(
                                                            if (isPaletteExpanded) {
                                                                Icons.Outlined.ExpandLess
                                                            } else {
                                                                Icons.Outlined.ExpandMore
                                                            },
                                                            contentDescription = null,
                                                        )
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Fixed Fields Palette")
                                                    }
                                                    
                                                    var isSectionsExpanded by remember { mutableStateOf(false) }
                                                    OutlinedButton(
                                                        onClick = { isSectionsExpanded = !isSectionsExpanded },
                                                    ) {
                                                        Icon(
                                                            if (isSectionsExpanded) {
                                                                Icons.Outlined.ExpandLess
                                                            } else {
                                                                Icons.Outlined.ExpandMore
                                                            },
                                                            contentDescription = null,
                                                        )
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Sections")
                                                    }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isSectionsExpanded,
                                                ) {
                                                    Column(modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingMedium)) {
                                                        Text(
                                                            "Define custom sections for the editor layout",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                                        
                                                        val sectionListState = rememberLazyListState()
                                                        val sectionReorderableState =
                                                            rememberReorderableLazyListState(sectionListState) { from, to ->
                                                                val fromKey = from.key as? Long
                                                                val toKey = to.key as? Long
                                                                if (fromKey != null && toKey != null) {
                                                                    val newFields = fields.toMutableList()
                                                                    val fromIdx = newFields.indexOfFirst { it.id == fromKey }
                                                                    val toIdx = newFields.indexOfFirst { it.id == toKey }
                                                                    if (fromIdx != -1 && toIdx != -1) {
                                                                        newFields.add(toIdx, newFields.removeAt(fromIdx))
                                                                        fields = newFields
                                                                    }
                                                                }
                                                            }
                                                            
                                                        LazyRow(
                                                            state = sectionListState,
                                                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            items(sectionFields, key = { it.id }) { sectionField ->
                                                                val indexInFields = fields.indexOf(sectionField)
                                                                
                                                                ReorderableItem(sectionReorderableState, key = sectionField.id) { isDragging ->
                                                                    androidx.compose.material3.InputChip(
                                                                        selected = true,
                                                                        onClick = {},
                                                                        modifier = Modifier.draggableHandle(),
                                                                        colors = androidx.compose.material3.InputChipDefaults.inputChipColors(
                                                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                                        ),
                                                                        elevation = androidx.compose.material3.InputChipDefaults.inputChipElevation(
                                                                            elevation = if (isDragging) 8.dp else 0.dp
                                                                        ),
                                                                        label = {
                                                                            androidx.compose.foundation.text.BasicTextField(
                                                                                value = sectionField.name,
                                                                                onValueChange = { n ->
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields[indexInFields] = sectionField.copy(name = n)
                                                                                    fields = newFields
                                                                                },
                                                                                textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
                                                                                modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 40.dp)
                                                                            )
                                                                        },
                                                                        trailingIcon = {
                                                                            androidx.compose.material3.IconButton(
                                                                                onClick = {
                                                                                    val newFields = fields.toMutableList()
                                                                                    newFields.removeAt(indexInFields)
                                                                                    fields = newFields
                                                                                },
                                                                                modifier = Modifier.size(24.dp)
                                                                            ) {
                                                                                Icon(Icons.Outlined.Close, contentDescription = "Delete Section")
                                                                            }
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                            
                                                            item {
                                                                androidx.compose.material3.InputChip(
                                                                    selected = false,
                                                                    onClick = {
                                                                        fields = listOf(
                                                                            DynamicFieldModel(
                                                                                name = "New Section",
                                                                                type = "section",
                                                                                editorWidth = "medium",
                                                                            ),
                                                                        ) + fields
                                                                    },
                                                                    label = { Text("+ Add Section", style = MaterialTheme.typography.labelLarge) }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isPaletteExpanded && missingFixedFields.isNotEmpty(),
                                                ) {"""
content = content.replace(old_flow_row, new_flow_row)

# 3. Use Outlined Icons instead of Default Icons
content = content.replace("Icons.Default.Add", "Icons.Outlined.Add")
content = content.replace("Icons.Default.DragIndicator", "Icons.Outlined.DragIndicator")
content = content.replace("Icons.Default.Visibility", "Icons.Outlined.Visibility")
content = content.replace("Icons.Default.VisibilityOff", "Icons.Outlined.VisibilityOff")
content = content.replace("Icons.Default.Delete", "Icons.Outlined.Delete")
content = content.replace("Icons.Default.Close", "Icons.Outlined.Close")

with open(file_path, "w") as f:
    f.write(content)

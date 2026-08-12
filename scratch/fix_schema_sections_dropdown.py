import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    lines = f.readlines()

# Remove lines 418 to 506 (0-indexed: 417 to 505)
sections_block = lines[417:506]
for i in range(417, 506):
    lines[i] = ""

# Now, find the FlowRow closing brace, which is at line 571 (index 570)
# Wait, if I replace lines with "", the line numbers for the rest of the file stay the same!
# At line 570, we have `                                                }`
# Let's verify line 570 is indeed the closing brace of FlowRow
if "}" in lines[570]:
    # We want to insert the "Sections" button before line 570, or inside the FlowRow.
    # FlowRow has:
    # 526: OutlinedButton( Add Dynamic Field )
    # 538: OutlinedButton( Add Spacer )
    # 555: if (missingFixedFields.isNotEmpty()) {
    # 556:     OutlinedButton( Fixed Fields Palette )
    # 570: } (end of if)
    # 571: } (end of FlowRow)
    pass

# Let's just do a string replace on the whole content.
content = "".join(lines)

# We need to insert the Sections button in the FlowRow, and the AnimatedVisibility after it.
flow_row_end = """                                                    if (missingFixedFields.isNotEmpty()) {
                                                        OutlinedButton(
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
                                                }

                                                androidx.compose.animation.AnimatedVisibility("""

# Note: `Icons.Default.ExpandLess` is still there! I should change it to `Icons.Outlined`

new_flow_row_end = """                                                    if (missingFixedFields.isNotEmpty()) {
                                                        OutlinedButton(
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
                                                        Text("Sections Palette")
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

                                                androidx.compose.animation.AnimatedVisibility("""

content = content.replace(flow_row_end, new_flow_row_end)

with open(file_path, "w") as f:
    f.write(content)

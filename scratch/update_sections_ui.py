import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/referencedata/ui/SchemaEditorDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# 1. Update displayFields to EXCLUDE sections completely from the main list.
old_displayFields = """                                    val displayFields =
                                        if (isSortedAlphabetically) {
                                            fields.sortedWith(compareBy<DynamicFieldModel> { it.type != "section" }.thenBy { it.name.lowercase() })
                                        } else {
                                            val activeSections = fields.filter { !it.isIgnored && it.type == "section" }
                                            val activeFields = fields.filter { !it.isIgnored && it.type != "section" }
                                            val ignored = fields.filter { it.isIgnored }.sortedBy { it.name.lowercase() }
                                            activeSections + activeFields + ignored
                                        }"""

new_displayFields = """                                    val sectionFields = fields.filter { it.type == "section" }
                                    val displayFields =
                                        if (isSortedAlphabetically) {
                                            fields.filter { it.type != "section" }.sortedBy { it.name.lowercase() }
                                        } else {
                                            val activeFields = fields.filter { !it.isIgnored && it.type != "section" }
                                            val ignored = fields.filter { it.isIgnored && it.type != "section" }.sortedBy { it.name.lowercase() }
                                            activeFields + ignored
                                        }"""
content = content.replace(old_displayFields, new_displayFields)


# 2. Render the LazyRow of sections above the LazyColumn
old_lazyColumn = """                                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium)) {"""

new_lazyColumn = """                                    val sectionListState = rememberLazyListState()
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
                                        
                                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall)) {
                                        Text("Sections", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                        
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            LazyRow(
                                                state = sectionListState,
                                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                items(sectionFields.size, key = { sectionFields[it].id }) { i ->
                                                    val sectionField = sectionFields[i]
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
                                                                IconButtonWithTooltip(
                                                                    onClick = {
                                                                        val newFields = fields.toMutableList()
                                                                        newFields.removeAt(indexInFields)
                                                                        fields = newFields
                                                                    },
                                                                    icon = Icons.Default.Close,
                                                                    tooltip = "Delete Section",
                                                                    contentDescription = "Delete Section",
                                                                    modifier = Modifier.size(16.dp)
                                                                )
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

                                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.paddingMedium)) {"""
content = content.replace(old_lazyColumn, new_lazyColumn)

# 3. Remove the old "+ Add Section" button from the main add buttons block
old_add_section = """                                                    OutlinedButton(
                                                        onClick = {
                                                            fields = listOf(
                                                                DynamicFieldModel(
                                                                    name = "New Section",
                                                                    type = "section",
                                                                    editorWidth = "medium",
                                                                ),
                                                            ) + fields
                                                        },
                                                    ) {
                                                        Icon(Icons.Default.Add, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                                                        Text("Add Section")
                                                    }"""
content = content.replace(old_add_section, "")

with open(file_path, "w") as f:
    f.write(content)

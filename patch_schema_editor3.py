with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "r") as f:
    content = f.read()

# Lines to remove:
spacer_add = """            TooltipBox(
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
            }"""
content = content.replace(spacer_add, "")

image_add = """            TooltipBox(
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
            }"""
content = content.replace(image_add, "")

section_dialog = """            if (showAddSection) {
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
            }"""
content = content.replace(section_dialog, "")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "w") as f:
    f.write(content)

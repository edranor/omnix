with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt', 'r') as f:
    content = f.read()

# Replace the specific modifier blocks
old_read_only = """                                                        modifier = Modifier.weight(1f).clickable {
                                                            val index = currentSchema.indexOfFirst { it.id == editorField.id }
                                                            if (index != -1) {
                                                                currentSchema[index] = editorField.copy(field = field.copy(read_only = !field.read_only))
                                                                onUpdateSchema(currentSchema.map { it.field })
                                                            }
                                                        },
                                                ) {
                                                    androidx.compose.material3.Checkbox(checked = field.read_only, onCheckedChange = null)
                                                    Text("Read Only", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp))
                                                }"""

# Actually, the file is reformatted so `ktlintFormat` might have changed `Modifier.weight(1f).clickable {`

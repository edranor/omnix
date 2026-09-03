import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "r") as f:
    content = f.read()

new_text_block = """                                text = {
                                    Column {
                                        OutlinedTextField(
                                            value = newFieldName,
                                            onValueChange = { newFieldName = it },
                                            label = { Text("Field Name") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (suggestedFields.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text("Orphan Fields from Database:", style = MaterialTheme.typography.labelMedium)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            androidx.compose.foundation.lazy.LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                items(suggestedFields.size) { index ->
                                                    val field = suggestedFields[index]
                                                    SuggestionChip(
                                                        onClick = { newFieldName = field },
                                                        label = { Text(field) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },"""

content = re.sub(r'                                text = \{.*?                                \},', new_text_block, content, flags=re.DOTALL)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "w") as f:
    f.write(content)

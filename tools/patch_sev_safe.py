import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "r") as f:
    content = f.read()

# Add suggestedFields to parameters
if "suggestedFields: List<String> = emptyList()" not in content:
    content = content.replace("    schema: List<FieldDefinition>,", "    schema: List<FieldDefinition>,\n    suggestedFields: List<String> = emptyList(),")

old_text_block = """                                text = {
                                    OutlinedTextField(
                                        value = newFieldName,
                                        onValueChange = { newFieldName = it },
                                        label = { Text("Field Name") },
                                        singleLine = true,
                                    )
                                },"""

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

content = content.replace(old_text_block, new_text_block)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "w") as f:
    f.write(content)

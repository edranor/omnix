import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

replacement = """                                    var suggestedFields by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<String>>(emptyList()) }
                                    val activeCat by viewModel.activeCategoryId.collectAsState(initial = null)
                                    androidx.compose.runtime.LaunchedEffect(activeCat, showSchemaEditor) {
                                        if (showSchemaEditor) {
                                            suggestedFields = viewModel.getOrphanKeys()
                                        }
                                    }
                                    SchemaEditorView(
                                        schema = fullSchema,
                                        suggestedFields = suggestedFields,"""

content = content.replace("""                                    SchemaEditorView(
                                        schema = fullSchema,""", replacement)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
    f.write(content)

import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "r") as f:
    content = f.read()

replacement = """                                var suggestedFields by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<String>>(emptyList()) }
                                val activeCat by viewModel.activeCategoryId.collectAsState(initial = null)
                                androidx.compose.runtime.LaunchedEffect(activeCat, showSchemaEditor) {
                                    if (showSchemaEditor) {
                                        suggestedFields = viewModel.getOrphanKeys()
                                    }
                                }
                                SchemaEditorView(
                                    schema = viewModel.getCategorySchema(),
                                    suggestedFields = suggestedFields,"""

content = content.replace("""                                SchemaEditorView(
                                    schema = viewModel.getCategorySchema(),""", replacement)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogScreen.kt", "w") as f:
    f.write(content)

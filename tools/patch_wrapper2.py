import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/CategoryEditor.kt", "r") as f:
    content = f.read()

launch_logic = """
    var suggestedFields by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<String>>(emptyList()) }
    androidx.compose.runtime.LaunchedEffect(categoryId) {
        if (onFetchOrphanKeys != null) {
            suggestedFields = onFetchOrphanKeys(categoryId)
        }
    }
"""

if "var suggestedFields by" not in content:
    content = content.replace("    org.edranor.omnix.feature.catalog.ui.SchemaEditorView(", launch_logic + "\n    org.edranor.omnix.feature.catalog.ui.SchemaEditorView(")

if "suggestedFields = suggestedFields," not in content:
    content = content.replace("        schema = schemaList,", "        schema = schemaList,\n        suggestedFields = suggestedFields,")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/ui/CategoryEditor.kt", "w") as f:
    f.write(content)

import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "r") as f:
    content = f.read()

if "suggestedFields: List<String> = emptyList()" not in content:
    content = content.replace("    schema: List<FieldDefinition>,", "    schema: List<FieldDefinition>,\n    suggestedFields: List<String> = emptyList(),")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "w") as f:
    f.write(content)

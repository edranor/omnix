import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace availableFields = currentSchema.map { it.field.name }
content = content.replace(
    'availableFields = currentSchema.map { it.field.name },',
    'availableFields = currentSchema.filter { it.field.type != "section" && it.field.type != "spacer" }.map { it.field.name }.sorted(),'
)

with open(filepath, "w") as f:
    f.write(content)
print("Updated Formula Editor to be sorted and filtered in SchemaEditorView.")

import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace .sorted() with .sortedBy { it.lowercase() }
content = content.replace(
    '.map { it.name }.sorted(),',
    '.map { it.name }.sortedBy { it.lowercase() },'
)

with open(filepath, "w") as f:
    f.write(content)

filepath_schema = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath_schema, "r") as f:
    content_schema = f.read()

content_schema = content_schema.replace(
    '.map { it.field.name }.sorted(),',
    '.map { it.field.name }.sortedBy { it.lowercase() },'
)

with open(filepath_schema, "w") as f:
    f.write(content_schema)

print("Updated sorting to be case-insensitive.")

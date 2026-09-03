import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('Text(\n                                                field.type,', 'Text(\n                                                field.type.name,')

content = content.replace('listOf("text", "number", "tags", "derived", "boolean", "image").forEach { t ->', 'org.edranor.omnix.feature.catalog.domain.FieldDataType.entries.forEach { t ->')
content = content.replace('text = { Text(t) }', 'text = { Text(t.name) }')
content = content.replace('field.copy(type = t)', 'field.copy(type = t)') # t is now FieldDataType

content = content.replace('field.type == "number"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER')
content = content.replace('Text(field.type)', 'Text(field.type.name)')
content = content.replace('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT')

with open(filepath, "w") as f:
    f.write(content)

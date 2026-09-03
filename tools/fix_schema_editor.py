import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('it.field.type != "section" && it.field.type != "spacer"', 'true')
content = content.replace('Text(field.type,', 'Text(field.type.name,')
content = content.replace('FieldDefinition(name = newFieldName.trim(), type = "text")', 'FieldDefinition(name = newFieldName.trim(), type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT)')

content = content.replace('field.type == "dropdown"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST')

content = content.replace('field.type == "text" || field.type == "derived" || field.type == "tags"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT || field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED || field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')

with open(filepath, "w") as f:
    f.write(content)

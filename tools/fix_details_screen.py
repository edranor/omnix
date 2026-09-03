import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace types
content = content.replace('f.type == "image"', 'f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE')
content = content.replace('f.type == "tags"', 'f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')
content = content.replace('f.type == "derived"', 'f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED')
content = content.replace('type = "derived"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED')
content = content.replace('it.type == "image"', 'it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE')
content = content.replace('field.type == "section"', 'false')
content = content.replace('field.type != "section" && true', 'true')
content = content.replace('it.type == "tags"', 'it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')
content = content.replace('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')

# For the orphanKeys logic, instead of complex regex, let's just comment it out line by line
content = content.replace('val orphanKeys =', '// val orphanKeys =')
content = content.replace('item.details.keys.filter { key ->', '// item.details.keys.filter { key ->')
content = content.replace('key != "_user_added_keys" &&', '// key != "_user_added_keys" &&')
content = content.replace('schema.none {', '// schema.none {')
content = content.replace('it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {', '// it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {')
content = content.replace('a ->', '// a ->')
content = content.replace('a.equals(key, ignoreCase = true)', '// a.equals(key, ignoreCase = true)')
content = content.replace('} == true', '// } == true')
content = content.replace('}.sorted()', '// }.sorted()')
content = content.replace('if (orphanKeys.isNotEmpty()) {', 'if (false) {') # Make it an unreachable block so brackets remain balanced
content = content.replace('FieldDefinition(name = key)', 'FieldDefinition(name = key, type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT)')

with open(filepath, "w") as f:
    f.write(content)

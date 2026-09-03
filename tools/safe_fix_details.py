import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# Lines 180, 192, 794, 809: type = "text" or type = "image"
content = content.replace('type = "image"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE')
content = content.replace('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')
content = content.replace('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT')
content = content.replace('type = "derived"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED')
content = content.replace('type = "number"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER')
content = content.replace('type = "list"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST')

# Lines 932, 942, 953: field.type == "image", field.type == "tags", field.type == "derived"
content = content.replace('== "image"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE')
content = content.replace('== "tags"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')
content = content.replace('== "derived"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED')
content = content.replace('== "text"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT')
content = content.replace('== "number"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER')

# Line 1043: f.type == "tags" -> it's caught by == "tags" above hopefully?
# Let's do f.type == "tags" explicitly if not.
content = content.replace('f.type == "tags"', 'f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS')

with open(filepath, "w") as f:
    f.write(content)

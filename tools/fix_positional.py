import re

def replace_in_file(filepath, replacements):
    with open(filepath, "r") as f:
        content = f.read()
    for old, new in replacements:
        content = content.replace(old, new)
    with open(filepath, "w") as f:
        f.write(content)

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt", [
    (' "image"', ' org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    (' "text"', ' org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    (' "number"', ' org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt", [
    ('ruleForRemovable?.type == "list"', 'ruleForRemovable?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", [
    (', "text")', ', org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT)'),
    ('f.type == "list"', 'f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('f.type == "derived"', 'f.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
])

print("Fixed positional")

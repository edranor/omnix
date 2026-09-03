import re

def replace_in_file(filepath, replacements):
    with open(filepath, "r") as f:
        content = f.read()
    for old, new in replacements:
        content = content.replace(old, new)
    with open(filepath, "w") as f:
        f.write(content)

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/InventoryAllocationDialog.kt", [
    ('field.type == "dropdown"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('field.type == "list"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/settings/ui/DefaultGradingScreen.kt", [
    ('type = "dropdown"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type = "list"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", [
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

print("Fixed remnants")

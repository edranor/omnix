import re

def replace_in_file(filepath, replacements):
    with open(filepath, "r") as f:
        content = f.read()
    for old, new in replacements:
        content = content.replace(old, new)
    with open(filepath, "w") as f:
        f.write(content)

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt", [
    ('type = "image"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type = "number"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('type = "derived"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt", [
    ('ruleForRemovable?.type == "derived"', 'ruleForRemovable?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('ruleForRemovable?.type == "tags"', 'ruleForRemovable?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", [
    ('type = "image"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type = "number"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('type = "derived"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('== "tags"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('== "derived"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('== "image"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('== "text"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('== "number"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/InventoryAllocationDialog.kt", [
    ('field.type == "dropdown"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/settings/ui/DefaultGradingScreen.kt", [
    ('type = "dropdown"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", [
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

print("Fixed leftovers")

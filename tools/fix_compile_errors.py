import re

def replace_in_file(filepath, replacements):
    with open(filepath, "r") as f:
        content = f.read()
    for old, new in replacements:
        content = content.replace(old, new)
    with open(filepath, "w") as f:
        f.write(content)

# SchemaEditorView.kt
schema_editor = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt"
replace_in_file(schema_editor, [
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('it.type == "text"', 'it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('Text(field.type,', 'Text(field.type.name.lowercase(),'),
    ('field.type == "derived"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED'),
    ('field.type == "text"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('field.type == "tags"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

# CategoryGradingDefaultsManager.kt
grad_mgr = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/domain/CategoryGradingDefaultsManager.kt"
replace_in_file(grad_mgr, [
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
])

# InventoryLayoutViewModel.kt
inv_vm = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/presentation/InventoryLayoutViewModel.kt"
# Remove filter { !it.ignored && it.type != "spacer" && it.type != "section" } -> filter { !it.ignored }
replace_in_file(inv_vm, [
    ('!it.ignored && it.type != "spacer" && it.type != "section"', '!it.ignored'),
])

# InventoryAllocationDialog.kt
inv_dialog = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/InventoryAllocationDialog.kt"
replace_in_file(inv_dialog, [
    ('field.type == "dropdown"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# CategoriesViewModel.kt
cat_vm = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt"
replace_in_file(cat_vm, [
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
])

# DefaultGradingScreen.kt
grad_scr = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/settings/ui/DefaultGradingScreen.kt"
replace_in_file(grad_scr, [
    ('it.type == "dropdown"', 'it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type = "dropdown"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# ColnectImporter.kt
colnect = "shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt"
replace_in_file(colnect, [
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

print("Fixed compiler errors")

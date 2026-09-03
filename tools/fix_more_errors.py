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
    ('it.type == "section" || it.type == "spacer"', 'false'),
    ('it.type != "section" && it.type != "spacer"', 'true'),
    ('Text(field.type)', 'Text(field.type.name)'),
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('field.type == "text" || field.type == "derived" || field.type == "tags"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT || field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED || field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

# LayoutElementsEditor.kt
layout_editor = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/LayoutElementsEditor.kt"
replace_in_file(layout_editor, [
    ('it.type != "section" && it.type != "spacer"', 'true'),
])

# DefaultGradingScreen.kt
grad_scr = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/settings/ui/DefaultGradingScreen.kt"
replace_in_file(grad_scr, [
    ('it.type == "dropdown"', 'it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
    ('type = "dropdown"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# InventoryAllocationDialog.kt
inv_dialog = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/InventoryAllocationDialog.kt"
replace_in_file(inv_dialog, [
    ('field.type == "dropdown"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# ColnectImporter.kt
colnect = "shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt"
replace_in_file(colnect, [
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

print("Fixed more errors")

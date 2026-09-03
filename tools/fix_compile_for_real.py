import re

def replace_in_file(filepath, replacements):
    with open(filepath, "r") as f:
        content = f.read()
    for old, new in replacements:
        content = content.replace(old, new)
    with open(filepath, "w") as f:
        f.write(content)

# CoreSchemaManager.kt
replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt", [
    ('FieldDefinition("Images", "Images", org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE, core_mapping = "image")', 'FieldDefinition("Images", "Images", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE, core_mapping = "image")'),
    ('FieldDefinition("Title", "Title", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "title")', 'FieldDefinition("Title", "Title", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "title")'),
    ('FieldDefinition("Country", "Country", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "country")', 'FieldDefinition("Country", "Country", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "country")'),
    ('FieldDefinition("Issue Year", "Year", org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER, core_mapping = "issue_year")', 'FieldDefinition("Issue Year", "Year", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER, core_mapping = "issue_year")'),
    ('FieldDefinition("Category", "Category", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "category")', 'FieldDefinition("Category", "Category", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "category")'),
    ('FieldDefinition("Catalog Ref", "Catalog Ref", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "catalog_code")', 'FieldDefinition("Catalog Ref", "Catalog Ref", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "catalog_code")'),
    ('FieldDefinition("Issue Date", "Issue Date", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "issued")', 'FieldDefinition("Issue Date", "Issue Date", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "issued")'),
    ('FieldDefinition("Source ID", "Source ID", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "source_ref")', 'FieldDefinition("Source ID", "Source ID", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "source_ref")'),
    ('FieldDefinition("Data Source", "Data Source", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "data_source")', 'FieldDefinition("Data Source", "Data Source", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "data_source")'),
    ('FieldDefinition("Publisher", "Publisher", org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "publisher")', 'FieldDefinition("Publisher", "Publisher", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, core_mapping = "publisher")'),
])

# EditDetailsTab.kt
replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt", [
    ('ruleForRemovable?.type == "list"', 'ruleForRemovable?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# ReferenceItemDetailsScreen.kt
replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", [
    ('type = "text"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT'),
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
    ('== "image"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE'),
    ('== "tags"', '== org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

# InventoryAllocationDialog.kt
replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/inventory/ui/InventoryAllocationDialog.kt", [
    ('field.type == "dropdown"', 'field.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# DefaultGradingScreen.kt
replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/settings/ui/DefaultGradingScreen.kt", [
    ('type = "dropdown"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST'),
])

# ColnectImporter.kt
replace_in_file("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", [
    ('type = "tags"', 'type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS'),
])

print("Done")

import re

# 1. CoreSchemaManager.kt
filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('FieldDefinition("image", "Image", "image")', 'FieldDefinition("Images", "Images", "image")')
content = content.replace('FieldDefinition("title", "Title", "text")', 'FieldDefinition("Title", "Title", "text")')
content = content.replace('FieldDefinition("country", "Country", "text")', 'FieldDefinition("Country", "Country", "text")')
content = content.replace('FieldDefinition("issue_year", "Year", "number")', 'FieldDefinition("Issue Year", "Year", "number")')
content = content.replace('FieldDefinition("category", "Category", "text")', 'FieldDefinition("Category", "Category", "text")')
content = content.replace('FieldDefinition("catalog_code", "Catalog Ref", "text")', 'FieldDefinition("Catalog Ref", "Catalog Ref", "text")')
content = content.replace('FieldDefinition("issued", "Issue Date", "text")', 'FieldDefinition("Issue Date", "Issue Date", "text")')
content = content.replace('FieldDefinition("source_ref", "Source Ref", "text")', 'FieldDefinition("Source ID", "Source ID", "text")')
content = content.replace('FieldDefinition("data_source", "Data Source", "text")', 'FieldDefinition("Data Source", "Data Source", "text")')
content = content.replace('FieldDefinition("publisher", "Publisher", "text")', 'FieldDefinition("Publisher", "Publisher", "text")')

with open(filepath, "w") as f:
    f.write(content)

# 2. TableColumn.kt
filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/TableColumn.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'listOf("image", "country", "catalog_code", "issued", "issue_year", "title", "source_ref")',
    'listOf("Images", "Country", "Catalog Ref", "Issue Date", "Issue Year", "Title", "Source ID")'
)
with open(filepath, "w") as f:
    f.write(content)

# 3. CoreFieldResolver.kt
filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreFieldResolver.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('"issue_year"', '"Issue Year"')
content = content.replace('"issued"', '"Issue Date"')
content = content.replace('"country"', '"Country"')
content = content.replace('"title"', '"Title"')
content = content.replace('"catalog_code"', '"Catalog Ref"')
content = content.replace('"source_ref"', '"Source ID"')
content = content.replace('"data_source"', '"Data Source"')
content = content.replace('"publisher"', '"Publisher"')

with open(filepath, "w") as f:
    f.write(content)

# 4. EditDetailsTab.kt
filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'listOf("country", "title", "catalog_code", "source_ref", "data_source", "data_source_code", "publisher", "issued", "issue_year", "face_value", "denomination", "variant", "major_variant", "minor_variant", "overprint", "category")',
    'listOf("country", "title", "catalog ref", "source id", "data source", "data_source_code", "publisher", "issue date", "issue year", "face value", "denomination", "variant", "major_variant", "minor_variant", "overprint", "category")'
)

content = content.replace('"issue_year"', '"issue year"')
content = content.replace('"issued"', '"issue date"')
content = content.replace('"catalog_code"', '"catalog ref"')
content = content.replace('"source_ref"', '"source id"')
content = content.replace('"data_source"', '"data source"')

with open(filepath, "w") as f:
    f.write(content)

# 5. DynamicQueryBuilder.kt
filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/DynamicQueryBuilder.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace('"year", "issue_year"', '"year", "issue_year", "issue year"')
content = content.replace('"date", "issue_date", "issuedate"', '"date", "issue_date", "issuedate", "issue date"')
content = content.replace('"catalog.code"', '"catalog.code", "catalog ref"')
content = content.replace('"source.name"', '"source.name", "data source"')
content = content.replace('"source_ref"', '"source_ref", "source id"')
content = content.replace('"face_value", "face value"', '"face_value", "face value"')

with open(filepath, "w") as f:
    f.write(content)

print("Updated core schema names globally.")

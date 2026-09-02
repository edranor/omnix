import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/ui/components/table/LayoutSettingsManager.kt"
with open(filepath, "r") as f:
    content = f.read()

migration_code = """
        // Migrate legacy IDs in layoutElements
        val migratedLayoutElements = layoutElements.map { node ->
            if (node is FieldNode && node.id.startsWith("fix_")) {
                val baseName = node.id.removePrefix("fix_")
                val newBaseName = when (baseName.lowercase()) {
                    "image", "image_gallery" -> "Images"
                    "catalog", "catalog_code" -> "Catalog Ref"
                    "title" -> "Title"
                    "issued", "issue_date" -> "Issue Date"
                    "issue_year" -> "Issue Year"
                    "country" -> "Country"
                    "face_value" -> "Face Value"
                    "denomination" -> "Denomination"
                    "source_ref", "source_id" -> "Source ID"
                    "data_source" -> "Data Source"
                    "publisher" -> "Publisher"
                    "category" -> "Category"
                    else -> baseName
                }
                node.copy(id = "fix_$newBaseName")
            } else {
                node
            }
        }
"""

content = content.replace(
    'return DetailLayoutSettings(',
    migration_code + '\n        return DetailLayoutSettings('
)

content = content.replace(
    'layoutElements = layoutElements,',
    'layoutElements = migratedLayoutElements,'
)


with open(filepath, "w") as f:
    f.write(content)

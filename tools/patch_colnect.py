import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

content = content.replace(
    "categoryId = categoryName.lowercase()",
    'categoryId = categoryName.lowercase().replace(Regex("[^a-z0-9]"), "_")'
)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)

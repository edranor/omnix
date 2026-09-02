import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt"
with open(filepath, "r") as f:
    content = f.read()

# I want to replace the FieldDefinition creation in ColnectImporter.kt
old_code = """                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                    name = key,
                    label = key,
                )"""

new_code = """                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                    name = key,
                    label = key,
                    type = if (key.equals("Images", ignoreCase = true) || key.equals("Image Gallery", ignoreCase = true) || key.equals("Image", ignoreCase = true)) "image" else "text"
                )"""

content = content.replace(old_code, new_code)
with open(filepath, "w") as f:
    f.write(content)
print("Updated ColnectImporter.kt")

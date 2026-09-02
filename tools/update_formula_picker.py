import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace allFields.map { it.name }
# with allFields.filter { it.type != "section" && it.type != "spacer" }.map { it.name }.sorted()

content = content.replace(
    'availableFields = allFields.map { it.name },',
    'availableFields = allFields.filter { it.type != "section" && it.type != "spacer" }.map { it.name }.sorted(),'
)

with open(filepath, "w") as f:
    f.write(content)
print("Updated Formula Editor available fields.")

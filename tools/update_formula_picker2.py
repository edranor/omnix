import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt"
with open(filepath, "r") as f:
    content = f.read()

# Add a filter to remove hardcoded DB fields in case they are lingering in user's DB schema
content = content.replace(
    'availableFields = allFields.filter { it.type != "section" && it.type != "spacer" }.map { it.name }.sorted(),',
    'availableFields = allFields.filter { it.type != "section" && it.type != "spacer" && it.name !in listOf("major_variant", "minor_variant", "overprint", "variant") }.map { it.name }.sorted(),'
)

with open(filepath, "w") as f:
    f.write(content)
print("Added extra filter for lingering DB fields.")

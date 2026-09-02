import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace allFields with baseSchema for the FormulaEditorDialog
content = content.replace(
    'availableFields = allFields.filter { it.type != "section" && it.type != "spacer"',
    'availableFields = baseSchema.filter { it.type != "section" && it.type != "spacer"'
)

with open(filepath, "w") as f:
    f.write(content)
print("Updated Formula Editor to use baseSchema.")

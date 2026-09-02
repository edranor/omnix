import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(filepath, "r") as f:
    content = f.read()

# Fix FieldDefinition with dangling parentheses and commas
content = re.sub(
    r"type = \"spacer\",\s*\)\s*\)\s*\)",
    r"type = \"spacer\"\n)\n)",
    content
)

content = re.sub(
    r"type = \"image\",\s*\)\s*\)\s*\)",
    r"type = \"image\"\n)\n)",
    content
)

# Also check for any remaining `, )` or `,\n)` 
content = re.sub(r",(\s*\))", r"\1", content)

with open(filepath, "w") as f:
    f.write(content)

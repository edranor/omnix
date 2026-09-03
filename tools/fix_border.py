filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogItemImage.kt"
with open(filepath, "r") as f:
    content = f.read()

import re
pattern = r'val border =[\s\S]*?else \{\s*null\s*\}'
replacement = '''val border =
        if (isDraggingOver) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }'''
content = re.sub(pattern, replacement, content)

with open(filepath, "w") as f:
    f.write(content)
print("Fixed border in CatalogItemImage")

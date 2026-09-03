filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/CatalogItemImage.kt"
with open(filepath, "r") as f:
    content = f.read()

import re

# 1. Replace the color of the Surface in the lightbox
content = re.sub(
    r'Surface\(\s*shape = RoundedCornerShape\(8\.dp\),\s*color = Color\.Black\.copy\(alpha = 0\.8f\),',
    'Surface(\n                    shape = RoundedCornerShape(8.dp),\n                    color = containerColor,\n                    contentColor = if (containerColor == Color.White || containerColor == Color.Transparent) Color.Black else Color.White,',
    content
)

# 2. Replace hardcoded Color.White tints and colors in the lightbox with LocalContentColor.current
content = content.replace('tint = Color.White', 'tint = LocalContentColor.current')
content = content.replace('color = Color.White', 'color = LocalContentColor.current')

with open(filepath, "w") as f:
    f.write(content)
print("Fixed lightbox in CatalogItemImage")

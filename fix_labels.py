with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt", "r") as f:
    content = f.read()

import re
content = re.sub(r'\{\s*"name": "variant",\s*"section":', '{\n    "name": "variant",\n    "label": "Variant",\n    "section":', content)
content = re.sub(r'\{\s*"name": "variant",\s*"scopes":', '{\n    "name": "variant",\n    "label": "Variant",\n    "scopes":', content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt", "w") as f:
    f.write(content)

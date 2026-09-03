import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "r") as f:
    content = f.read()

# Pattern to remove lines 390 to 411 roughly
pattern = r'\s*// --- Update schema definition with newly discovered dynamic fields ---.*?if \(newFields\.isNotEmpty\(\)\) \{.*?categoriesRepository\.upsertCategory\(it\)\s*\}\s*\}'
content = re.sub(pattern, '', content, flags=re.DOTALL)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/ColnectImporter.kt", "w") as f:
    f.write(content)

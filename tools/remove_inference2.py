import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/OmnixCsvImporter.kt", "r") as f:
    content = f.read()

pattern = r'\s*// --- Update schema definition for each category with newly discovered dynamic fields ---.*?if \(newFields\.isNotEmpty\(\)\) \{.*?categoriesRepository\.upsertCategory\(it\)\s*\}\s*\}'
content = re.sub(pattern, '', content, flags=re.DOTALL)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/importer/OmnixCsvImporter.kt", "w") as f:
    f.write(content)

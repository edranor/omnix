import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreSchemaManager.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace("DEFAULT_SCHEMA.find", "CoreSchemaManager.DEFAULT_SCHEMA.find")

with open(filepath, "w") as f:
    f.write(content)

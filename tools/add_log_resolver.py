import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreFieldResolver.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'return when (coreMapping) {',
    '''println("DEBUG getReferenceValue: coreMapping=$coreMapping, itemTitle=${item.title}")
        return when (coreMapping) {'''
)

with open(filepath, "w") as f:
    f.write(content)

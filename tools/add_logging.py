import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/CoreFieldResolver.kt"
with open(filepath, "r") as f:
    content = f.read()

content = content.replace(
    'return when (coreMapping) {',
    '''println("CoreFieldResolver.getReferenceValue: coreMapping=$coreMapping, item.title=${item.title}")
        return when (coreMapping) {'''
)

with open(filepath, "w") as f:
    f.write(content)

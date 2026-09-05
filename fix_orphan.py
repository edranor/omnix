with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CategorySchemaViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("item.details?.jsonObject?.keys?.forEach { k ->", "item.details.jsonObject.keys.forEach { k ->\n                observedKeys.add(k)\n            }")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CategorySchemaViewModel.kt", "w") as f:
    f.write(content)

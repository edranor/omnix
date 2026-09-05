with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CategorySchemaViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("""        items.forEach { item ->
            item.details.jsonObject.keys.forEach { k ->
                observedKeys.add(k)
            }
            }
            }
        }""", """        items.forEach { item ->
            item.details.jsonObject.keys.forEach { k ->
                observedKeys.add(k)
            }
        }""")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CategorySchemaViewModel.kt", "w") as f:
    f.write(content)

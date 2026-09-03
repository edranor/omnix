import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

content = content.replace("val activeCat = currentItem.categoryId", "val activeCat = item?.categoryId")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
    f.write(content)

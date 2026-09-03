import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

content = content.replace("val activeCat by viewModel.activeCategoryId.collectAsState(initial = null)", "val activeCat = currentItem.categoryId")
content = content.replace("suggestedFields = viewModel.getOrphanKeys()", "suggestedFields = viewModel.getOrphanKeys(activeCat ?: \"\")")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
    f.write(content)

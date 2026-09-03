import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt", "r") as f:
    content = f.read()

content = content.replace("val detailsStrings = queries.getDetailsForCategory(categoryId).executeAsList()", "val detailsStrings = queries.getDetailsForCategory(categoryId).executeAsList().map { it.details }")
content = content.replace("detailsJson?.isBlank() != false", "detailsJson.isNullOrBlank()")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt", "w") as f:
    f.write(content)

import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt", "r") as f:
    content = f.read()

content = content.replace("jsonParser.parseToJsonElement", "Json.parseToJsonElement")
content = content.replace("detailsJson.isNullOrBlank()", "detailsJson?.isBlank() != false")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt", "w") as f:
    f.write(content)

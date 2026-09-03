import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "r") as f:
    content = f.read()

init_block = """
    init {
        println("CategoriesViewModel INIT")
        println("repository: $repository")
        println("publishersRepository: $publishersRepository")
        println("referenceItemsRepository: $referenceItemsRepository")
    }
"""

# Insert it after `private val prettyJson = kotlinx.serialization.json.Json { prettyPrint = true }`
content = content.replace("private val prettyJson = kotlinx.serialization.json.Json { prettyPrint = true }", "private val prettyJson = kotlinx.serialization.json.Json { prettyPrint = true }\n" + init_block)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "w") as f:
    f.write(content)

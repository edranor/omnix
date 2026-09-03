import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt", "r") as f:
    content = f.read()

import_json = "import kotlinx.serialization.json.jsonObject\nimport kotlinx.serialization.json.Json"
if "import kotlinx.serialization.json.jsonObject" not in content:
    content = content.replace("import kotlinx.serialization.json.Json", import_json)

new_func = """    fun getDynamicKeysForCategory(categoryId: String): Set<String> {
        val detailsStrings = queries.getDetailsForCategory(categoryId).executeAsList()
        val keys = mutableSetOf<String>()
        detailsStrings.forEach { detailsJson ->
            if (!detailsJson.isNullOrBlank()) {
                try {
                    val jsonObj = jsonParser.parseToJsonElement(detailsJson).jsonObject
                    keys.addAll(jsonObj.keys)
                } catch (e: Exception) {
                    // Ignore
                }
            }
        }
        return keys
    }"""

if "fun getDynamicKeysForCategory" not in content:
    # Insert right before transaction {
    content = content.replace("    fun transaction(block: () -> Unit) {", new_func + "\n\n    fun transaction(block: () -> Unit) {")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/data/ReferenceItemsRepository.kt", "w") as f:
    f.write(content)

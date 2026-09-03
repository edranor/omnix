import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "r") as f:
    content = f.read()

import_json = "import kotlinx.serialization.json.Json"
if "import kotlinx.serialization.json.Json" not in content:
    content = content.replace("import kotlinx.coroutines.withContext", "import kotlinx.coroutines.withContext\nimport kotlinx.serialization.json.Json\nimport org.edranor.omnix.feature.catalog.domain.FieldDefinition")

new_logic = """        val existingKeys = try {
            Json { ignoreUnknownKeys = true }.decodeFromString<List<FieldDefinition>>(category.schemaDefinition)
                .map { it.name.lowercase() }
                .toSet()
        } catch (e: Exception) {
            emptySet()
        }"""

content = content.replace("val existingKeys = coreSchemaManager?.getSchemaForCategory(category)?.map { it.name.lowercase() }?.toSet() ?: emptySet()", new_logic)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "w") as f:
    f.write(content)

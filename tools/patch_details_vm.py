import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/ItemDetailsViewModel.kt", "r") as f:
    content = f.read()

orphan_logic = """
    suspend fun getOrphanKeys(categoryId: String): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        val allKeys = referenceItemsRepository.getDynamicKeysForCategory(categoryId)
        val category = categoriesRepository?.getCategoryById(categoryId) ?: return@withContext emptyList()
        val existingKeys = try {
            val jsonParser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            if (category.schemaDefinition.isNotBlank() && category.schemaDefinition != "[]") {
                jsonParser.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition.serializer(),
                    ),
                    category.schemaDefinition,
                ).map { it.name.lowercase() }.toSet()
            } else emptySet()
        } catch (e: Exception) {
            emptySet()
        }
        allKeys.filter { it.lowercase() !in existingKeys }.sorted()
    }
"""

content = content.replace("    fun loadCustomTools()", orphan_logic + "\n    fun loadCustomTools()")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/ItemDetailsViewModel.kt", "w") as f:
    f.write(content)

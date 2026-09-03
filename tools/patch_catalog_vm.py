import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt", "r") as f:
    content = f.read()

orphan_logic = """
    suspend fun getOrphanKeys(): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        val categoryId = _activeCategoryId.value ?: return@withContext emptyList()
        val allKeys = repository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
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

# Insert before getCategorySchema
content = content.replace("    fun getCategorySchema()", orphan_logic + "\n    fun getCategorySchema()")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt", "w") as f:
    f.write(content)

import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "r") as f:
    content = f.read()

new_func = """    suspend fun getOrphanKeys(categoryId: String): List<String> = withContext(defaultDispatcher) {
        val allKeys = referenceItemsRepository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
        val category = repository?.getCategoryById(categoryId) ?: return@withContext emptyList()
        val existingKeys = coreSchemaManager?.getSchemaForCategory(category)?.map { it.name.lowercase() }?.toSet() ?: emptySet()
        allKeys.filter { it.lowercase() !in existingKeys }.sorted()
    }"""

if "suspend fun getOrphanKeys" not in content:
    content = content.replace("    fun updateCategory(", new_func + "\n\n    fun updateCategory(")

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "w") as f:
    f.write(content)

import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "r") as f:
    content = f.read()

new_logic = """    suspend fun getOrphanKeys(categoryId: String): List<String> = withContext(defaultDispatcher) {
        println("Fetching orphans for categoryId: $categoryId")
        if (referenceItemsRepository == null) {
            println("ERROR: referenceItemsRepository is NULL!")
        }
        val allKeys = referenceItemsRepository?.getDynamicKeysForCategory(categoryId) ?: emptySet()
        println("Found allKeys: $allKeys")
        
        val category = repository?.getCategoryById(categoryId) ?: return@withContext emptyList().also { println("ERROR: category is NULL!") }
        
        val existingKeys = try {
            Json { ignoreUnknownKeys = true }.decodeFromString<List<FieldDefinition>>(category.schemaDefinition)
                .map { it.name.lowercase() }
                .toSet()
        } catch (e: Exception) {
            println("ERROR decoding schema: ${e.message}")
            emptySet()
        }
        println("Existing keys: $existingKeys")
        
        val orphans = allKeys.filter { it.lowercase() !in existingKeys }.sorted()
        println("Returning orphans: $orphans")
        orphans
    }"""

# Replace the existing function
pattern = r'    suspend fun getOrphanKeys\(categoryId: String\): List<String> = withContext\(defaultDispatcher\) \{.*?\n    \}'
content = re.sub(pattern, new_logic, content, flags=re.DOTALL)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt", "w") as f:
    f.write(content)

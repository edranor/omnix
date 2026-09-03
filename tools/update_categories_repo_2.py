filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt"
with open(filepath, "r") as f:
    content = f.read()

# In updateCategory
old_update = """    fun updateCategory(
        id: String,
        code: String?,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
    ) {
        val existing = getCategoryById(id)
        val invSchema = existing?.inventorySchemaDefinition ?: "[]"
        queries.updateCategory(code, name, schemaDefinition ?: "[]", invSchema, defaultCatalogId, id)"""
new_update = """    fun updateCategory(
        id: String,
        code: String?,
        name: String,
        schemaDefinition: String?,
        defaultCatalogId: String?,
    ) {
        val finalCatalogId = resolvePublisherId(defaultCatalogId)
        val existing = getCategoryById(id)
        val invSchema = existing?.inventorySchemaDefinition ?: "[]"
        queries.updateCategory(code, name, schemaDefinition ?: "[]", invSchema, finalCatalogId, id)"""
content = content.replace(old_update, new_update)

with open(filepath, "w") as f:
    f.write(content)
print("Updated updateCategory in CategoriesRepository.kt")

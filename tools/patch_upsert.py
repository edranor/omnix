import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt", "r") as f:
    content = f.read()

upsert_logic = """    fun upsertCategory(category: org.edranor.omnix.feature.referencedata.domain.CategoryModel) {
        val existing = category.code?.let { getCategoryByCode(it) }
        
        val finalCode = category.code ?: existing?.code
        val overrideCatalog = finalCode?.let { getOverrides().categories.find { cat -> cat.code == it }?.defaultCatalog }
        val catalogToUse = overrideCatalog ?: category.defaultCatalogId ?: existing?.defaultCatalogId
        val finalCatalogId = resolvePublisherId(catalogToUse)
        
        queries.upsertCategory(
            category.id,
            category.code,
            category.name,
            category.schemaDefinition,
            category.inventorySchemaDefinition,
            finalCatalogId,
        )"""

content = re.sub(r'    fun upsertCategory\(category: org\.edranor\.omnix\.feature\.referencedata\.domain\.CategoryModel\) \{.*?        \)', upsert_logic, content, flags=re.DOTALL)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt", "w") as f:
    f.write(content)

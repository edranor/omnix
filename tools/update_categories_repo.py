filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt"
with open(filepath, "r") as f:
    content = f.read()

# Add resolvePublisherId
resolve_method = """
    private fun resolvePublisherId(catalogIdOrCode: String?): String? {
        if (catalogIdOrCode.isNullOrBlank()) return null
        
        var publisher = queries.getPublisherById(catalogIdOrCode).executeAsOneOrNull()
        if (publisher == null) {
            publisher = queries.getPublisherByCode(catalogIdOrCode).executeAsOneOrNull()
            if (publisher == null) {
                val pubId = "cat_${catalogIdOrCode.hashCode().toUInt()}"
                queries.insertPublisher(pubId, catalogIdOrCode, catalogIdOrCode)
                publisher = queries.getPublisherByCode(catalogIdOrCode).executeAsOneOrNull()
            }
        }
        return publisher?.id
    }
"""

if "resolvePublisherId" not in content:
    content = content.replace("private fun insertDefaultConditions(", resolve_method + "\n    private fun insertDefaultConditions(")

# In ensureCategoryExists
old_ensure_1 = "val finalCatalogId = overrideCatalog ?: defaultCatalogId"
new_ensure_1 = "val finalCatalogId = resolvePublisherId(overrideCatalog ?: defaultCatalogId)"
content = content.replace(old_ensure_1, new_ensure_1)

# In addCategory
old_add_1 = "val finalCatalogId = overrideCatalog ?: defaultCatalogId"
new_add_1 = "val finalCatalogId = resolvePublisherId(overrideCatalog ?: defaultCatalogId)"
content = content.replace(old_add_1, new_add_1)

with open(filepath, "w") as f:
    f.write(content)
print("Updated CategoriesRepository.kt")

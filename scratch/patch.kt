    suspend fun exportCsv(): String? {
        val catId = activeCategoryId.value ?: return null
        val query = searchQuery.value
        val limit = Long.MAX_VALUE
        
        // Fetch ALL items matching the current query (ignoring pagination)
        val allItems = if (query.isBlank()) {
            repository?.getReferenceItemsPaged(limit, 0, catId)?.firstOrNull() ?: emptyList()
        } else {
            try {
                val ast = org.edranor.timbrix.feature.catalog.domain.CatalogQueryParser(query).parse() ?: throw IllegalArgumentException("Empty parse result")
                repository?.searchByAstPaged(ast, limit, 0, catId) ?: emptyList()
            } catch (e: Exception) {
                repository?.searchReferenceItemsPaged(query, limit, 0, catId)?.firstOrNull() ?: emptyList()
            }
        }
        
        return exporter?.exportCsv(allItems, catId)
    }

package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.shared.db.TimbrixDatabase

class CatalogsRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun getOrCreateCatalog(
        code: String,
        name: String,
    ): String {
        val existing = queries.getCatalogByCode(code).executeAsOneOrNull()
        if (existing != null) {
            return existing.id
        }
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertCatalog(newId, code, name, 0L)
        return newId
    }

    fun getAllCatalogs(): Flow<List<CatalogModel>> {
        return queries.getAllCatalogs()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCatalog(
        code: String,
        name: String,
    ) {
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertCatalog(newId, code, name, 0L)
    }

    fun updateCatalog(
        id: String,
        code: String,
        name: String,
    ) {
        queries.updateCatalog(code, name, id)
    }

    fun setCatalogAsSystemDefault(id: String) {
        queries.setCatalogAsDefault(id)
    }

    fun deleteCatalog(id: String) {
        queries.deleteCatalog(id)
    }

    fun countCatalogItems(catalogId: String): Long {
        return queries.countCatalogItems(catalogId).executeAsOne()
    }
}

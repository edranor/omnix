package org.edranor.timbrix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.domain.PublisherModel
import org.edranor.timbrix.feature.catalog.domain.toDomainModel

/**
 * Repository for managing catalog reference data in the database.
 * Catalogs represent reference systems (e.g., Michel, Scott, Yvert et Tellier).
 */
class PublishersRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Retrieves an existing catalog by its code, or creates a new one if it doesn't exist.
     *
     * @param code The unique code for the catalog (e.g., "Mi" for Michel).
     * @param name The display name of the catalog (e.g., "Michel").
     * @return The string ID of the retrieved or newly created catalog.
     */
    fun getOrCreatePublisher(
        code: String,
        name: String,
    ): String {
        val existing = queries.getPublisherByCode(code).executeAsOneOrNull()
        if (existing != null) {
            return existing.id
        }
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertPublisher(newId, code, name)
        return newId
    }

    /**
     * Retrieves a paginated flow of all catalogs.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [PublisherModel] objects.
     */
    fun getAllPublishers(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<PublisherModel>> {
        return queries.getAllPublishers(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Adds a new catalog to the database, generating an ID based on its code.
     *
     * @param code The unique code for the catalog.
     * @param name The display name of the catalog.
     */
    fun addPublisher(
        code: String,
        name: String,
    ) {
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertPublisher(newId, code, name)
    }

    /**
     * Inserts a new publisher or updates it if it already exists.
     *
     * @param publisher The [PublisherModel] domain model to upsert.
     */
    fun upsertPublisher(publisher: PublisherModel) {
        queries.upsertPublisher(publisher.id, publisher.code, publisher.name)
    }

    /**
     * Updates an existing catalog in the database.
     *
     * @param id The ID of the catalog to update.
     * @param code The new code for the catalog.
     * @param name The new name for the catalog.
     */
    fun updatePublisher(
        id: String,
        code: String,
        name: String,
    ) {
        queries.updatePublisher(code, name, id)
    }

    /**
     * Deletes a catalog from the database by its ID.
     *
     * @param id The ID of the catalog to delete.
     */
    fun deletePublisher(id: String) {
        queries.deletePublisher(id)
    }

    /**
     * Counts the number of items associated with a specific catalog.
     *
     * @param catalogId The ID of the catalog.
     * @return The number of catalog items mapped to this catalog.
     */
    fun countReferenceItems(catalogId: String): Long {
        return queries.countReferenceItems(catalogId).executeAsOne()
    }
}

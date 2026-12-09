/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.PublisherSummaryModel
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository

typealias PublishersRepository = org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository

/**
 * Repository implementation for managing catalog reference data in the database.
 * Catalogs represent reference systems (e.g., Michel, Scott, Yvert et Tellier).
 */
class PublishersRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PublishersRepository {
    private val queries = database.collectiblesQueries

    /**
     * Retrieves an existing catalog by its code, or creates a new one if it doesn't exist.
     *
     * @param code The unique code for the catalog (e.g., "Mi" for Michel).
     * @param name The display name of the catalog (e.g., "Michel").
     * @param isPricingCatalog Whether this publisher publishes pricing/valuation data.
     * @return The string ID of the retrieved or newly created catalog.
     */
    override fun getOrCreatePublisher(
        code: String,
        name: String,
        isPricingCatalog: Boolean,
    ): String {
        val existing =
            queries.getPublisherByCode(code).executeAsOneOrNull()
                ?: queries.getPublisherByName(name).executeAsOneOrNull()
        if (existing != null) {
            // Auto-heal publishers that were created with identical code and name during early seeding
            if (existing.name == existing.code && name != existing.code) {
                queries.upsertPublisher(existing.id, existing.code, name, existing.is_pricing_catalog)
            }
            return existing.id
        }
        val newId = "cat_${code.hashCode().toUInt()}"
        val isPricing =
            if (!isPricingCatalog || code.equals("Col", ignoreCase = true) || name.equals("Colnect", ignoreCase = true)) {
                0L
            } else {
                1L
            }
        queries.insertPublisher(newId, code, name, isPricing)
        return newId
    }

    /**
     * Retrieves a paginated flow of all catalogs.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [PublisherModel] objects.
     */
    override fun getAllPublishers(
        limit: Long,
        offset: Long,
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
     * @param isPricingCatalog Whether this publisher publishes pricing/valuation data.
     * @param defaultEditionYear Optional default catalog edition year for this publisher.
     */
    override fun addPublisher(
        code: String,
        name: String,
        isPricingCatalog: Boolean,
        defaultEditionYear: Int?,
    ) {
        val newId = "cat_${code.hashCode().toUInt()}"
        queries.insertPublisher(newId, code, name, if (isPricingCatalog) 1L else 0L)
        if (defaultEditionYear != null) {
            queries.updatePublisherDefaultEditionYear(defaultEditionYear.toLong(), newId)
        }
    }

    /**
     * Inserts a new publisher or updates it if it already exists.
     *
     * @param publisher The [PublisherModel] domain model to upsert.
     */
    override fun upsertPublisher(publisher: PublisherModel) {
        queries.upsertPublisher(publisher.id, publisher.code, publisher.name, if (publisher.isPricingCatalog) 1L else 0L)
        queries.updatePublisherDefaultEditionYear(publisher.defaultEditionYear?.toLong(), publisher.id)
    }

    /**
     * Updates an existing catalog in the database.
     *
     * @param id The ID of the catalog to update.
     * @param code The new code for the catalog.
     * @param name The new name for the catalog.
     * @param isPricingCatalog Whether this publisher publishes pricing/valuation data.
     * @param defaultEditionYear Optional default catalog edition year for this publisher.
     */
    override fun updatePublisher(
        id: String,
        code: String,
        name: String,
        isPricingCatalog: Boolean,
        defaultEditionYear: Int?,
    ) {
        queries.updatePublisher(code, name, if (isPricingCatalog) 1L else 0L, id)
        queries.updatePublisherDefaultEditionYear(defaultEditionYear?.toLong(), id)
    }

    /**
     * Deletes a catalog from the database by its ID.
     *
     * @param id The ID of the catalog to delete.
     */
    override fun deletePublisher(id: String) {
        queries.deletePublisher(id)
    }

    /**
     * Counts the number of items associated with a specific catalog.
     *
     * @param catalogId The ID of the catalog.
     * @return The number of catalog items mapped to this catalog.
     */
    override fun countReferenceItems(catalogId: String): Long {
        return queries.countReferenceItems(catalogId).executeAsOne()
    }

    /**
     * Retrieves aggregated collection statistics for all publishers/catalogs.
     */
    override fun getAllPublisherSummaries(): Flow<List<PublisherSummaryModel>> {
        return queries.getAllPublisherSummaries()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Retrieves aggregated collection statistics for a specific publisher/catalog by ID.
     */
    override fun getPublisherSummaryById(catalogId: String): Flow<PublisherSummaryModel?> {
        return queries.getPublisherSummaryById(catalogId)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override suspend fun getAllPublishersList(
        limit: Long,
        offset: Long,
    ): List<PublisherModel> =
        withContext(dispatcher) {
            queries.getAllPublishers(limit, offset).executeAsList().map { it.toDomainModel() }
        }

    override fun getPricingPublishers(): Flow<List<PublisherModel>> {
        return queries.getPricingPublishers()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun getPricingPublishersList(): List<PublisherModel> =
        withContext(dispatcher) {
            queries.getPricingPublishers().executeAsList().map { it.toDomainModel() }
        }

    override fun insertPublisherCode(
        itemId: String,
        catalogId: String,
        code: String,
    ) {
        val parsed = org.edranor.omnix.feature.catalog.domain.CatalogCodeParser.parse(code)
        queries.insertPublisherCode(
            reference_item_id = itemId,
            publisher_id = catalogId,
            code_value = code,
            code_prefix = parsed.prefix,
            code_number = parsed.number,
            code_suffix = parsed.suffix,
        )
    }

    override fun deletePublisherCodesForItem(itemId: String) {
        queries.deletePublisherCodesForItem(itemId)
    }

    override fun deletePublisherCode(
        itemId: String,
        publisherId: String,
    ) {
        queries.deletePublisherCode(itemId, publisherId)
    }
}

fun PublishersRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): PublishersRepository = PublishersRepositoryImpl(database, dispatcher)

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

package org.edranor.omnix.feature.catalog.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.PublisherSummaryModel

/**
 * Domain interface for managing catalog publisher reference data.
 */
interface PublishersRepository {
    /**
     * Retrieves an existing publisher ID matching the given code, or creates a new publisher if none exists.
     *
     * @param code The unique code of the publisher.
     * @param name The display name of the publisher.
     * @param isPricingCatalog Whether this publisher publishes pricing/valuation data.
     * @return The ID of the found or newly created publisher.
     */
    fun getOrCreatePublisher(
        code: String,
        name: String,
        isPricingCatalog: Boolean = true,
    ): String

    /**
     * Observes all publishers with pagination.
     *
     * @param limit Maximum number of records to retrieve.
     * @param offset Starting offset.
     * @return Flow emitting the list of [PublisherModel] instances.
     */
    fun getAllPublishers(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<PublisherModel>>

    /**
     * Adds a new publisher with the specified code, name, and pricing catalog flag.
     *
     * @param code Unique code for the publisher.
     * @param name Display name for the publisher.
     * @param isPricingCatalog Whether this publisher publishes pricing/valuation data.
     * @param defaultEditionYear Optional default catalog edition year for this publisher.
     */
    fun addPublisher(
        code: String,
        name: String,
        isPricingCatalog: Boolean = true,
        defaultEditionYear: Int? = null,
    )

    /**
     * Inserts or updates a publisher record.
     *
     * @param publisher The publisher model to upsert.
     */
    fun upsertPublisher(publisher: PublisherModel)

    /**
     * Updates an existing publisher's code, name, and pricing catalog flag.
     *
     * @param id The publisher ID.
     * @param code The updated code.
     * @param name The updated name.
     * @param isPricingCatalog Whether this publisher publishes pricing/valuation data.
     * @param defaultEditionYear Optional default catalog edition year for this publisher.
     */
    fun updatePublisher(
        id: String,
        code: String,
        name: String,
        isPricingCatalog: Boolean = true,
        defaultEditionYear: Int? = null,
    )

    /**
     * Deletes a publisher by ID.
     *
     * @param id The publisher ID to remove.
     */
    fun deletePublisher(id: String)

    /**
     * Counts the number of reference items associated with a publisher catalog ID.
     *
     * @param catalogId The publisher catalog ID.
     * @return Total count of reference items.
     */
    fun countReferenceItems(catalogId: String): Long

    /**
     * Observes summaries of all publishers including total item counts.
     *
     * @return Flow emitting list of [PublisherSummaryModel] instances.
     */
    fun getAllPublisherSummaries(): Flow<List<PublisherSummaryModel>>

    /**
     * Observes a publisher summary by its catalog ID.
     *
     * @param catalogId The publisher catalog ID.
     * @return Flow emitting [PublisherSummaryModel] or null if not found.
     */
    fun getPublisherSummaryById(catalogId: String): Flow<PublisherSummaryModel?>

    /**
     * Retrieves all publishers as a list.
     *
     * @param limit Maximum number of records to retrieve.
     * @param offset Starting offset.
     * @return List of [PublisherModel] instances.
     */
    suspend fun getAllPublishersList(
        limit: Long = 10000,
        offset: Long = 0,
    ): List<PublisherModel>

    /**
     * Observes all publishers configured as valuation/pricing catalogs.
     *
     * @return Flow emitting list of [PublisherModel] instances.
     */
    fun getPricingPublishers(): Flow<List<PublisherModel>>

    /**
     * Retrieves all publishers configured as valuation/pricing catalogs as a list.
     *
     * @return List of [PublisherModel] instances.
     */
    suspend fun getPricingPublishersList(): List<PublisherModel>

    /**
     * Inserts a publisher catalog code reference for an item.
     *
     * @param itemId Reference item ID.
     * @param catalogId Publisher catalog ID.
     * @param code Catalog code string.
     */
    fun insertPublisherCode(
        itemId: String,
        catalogId: String,
        code: String,
    )

    /**
     * Deletes all publisher codes associated with a reference item.
     *
     * @param itemId Reference item ID.
     */
    fun deletePublisherCodesForItem(itemId: String)

    /**
     * Deletes a specific publisher code for an item.
     *
     * @param itemId Reference item ID.
     * @param publisherId Publisher catalog ID.
     */
    fun deletePublisherCode(
        itemId: String,
        publisherId: String,
    )
}

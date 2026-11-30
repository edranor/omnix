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

package org.edranor.omnix.feature.inventory.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotType

/**
 * Domain interface for managing inventory items and locations.
 */
@Suppress("TooManyFunctions")
interface InventoryRepository {
    /**
     * Observes an inventory item by its unique ID.
     *
     * @param id The inventory item ID.
     * @return Flow emitting [InventoryItemModel] or null if not found.
     */
    fun getInventoryItemById(id: String): Flow<InventoryItemModel?>

    /**
     * Observes all inventory items linked to a reference item.
     *
     * @param referenceItemId The reference item ID.
     * @return Flow emitting list of [InventoryItemModel].
     */
    fun getInventoryItemsForReferenceItem(referenceItemId: String): Flow<List<InventoryItemModel>>

    /**
     * Observes all inventory items.
     *
     * @return Flow emitting list of [InventoryItemModel].
     */
    fun getAllInventoryItems(): Flow<List<InventoryItemModel>>

    /**
     * Observes all available currency codes in the database.
     *
     * @return Flow emitting list of currency code strings.
     */
    fun getAllCurrencies(): Flow<List<String>>

    /**
     * Observes the active base currency code in the database.
     *
     * @return Flow emitting base currency code string, or null if no currencies are defined.
     */
    fun getBaseCurrency(): Flow<String?>

    /**
     * Inserts a new inventory item record.
     *
     * @param item The inventory item to persist.
     */
    suspend fun insertInventoryItem(item: InventoryItemModel)

    /**
     * Inserts multiple new inventory item records in bulk.
     *
     * @param items The list of inventory items to persist.
     */
    suspend fun insertInventoryItems(items: List<InventoryItemModel>)

    /**
     * Inserts or updates multiple inventory item records in bulk.
     *
     * @param items The list of inventory items to persist or update.
     */
    suspend fun upsertInventoryItems(items: List<InventoryItemModel>)

    /**
     * Updates an existing inventory item record.
     *
     * @param item The updated inventory item.
     */
    suspend fun updateInventoryItem(item: InventoryItemModel)

    /**
     * Deletes an inventory item by ID.
     *
     * @param id The inventory item ID to delete.
     */
    suspend fun deleteInventoryItem(id: String)

    /**
     * Deletes multiple inventory items by their identifiers.
     *
     * @param ids The list of inventory item IDs to delete.
     */
    suspend fun deleteInventoryItems(ids: List<String>)

    /**
     * Updates the status for multiple inventory items.
     *
     * @param ids The list of inventory item IDs to update.
     * @param status The new status to apply.
     */
    suspend fun updateInventoryItemsStatus(
        ids: List<String>,
        status: org.edranor.omnix.feature.inventory.domain.InventoryStatus,
    )

    /**
     * Updates the location for multiple inventory items within a transaction.
     *
     * @param ids The list of inventory item IDs to update.
     * @param locationId The new destination location ID.
     */
    suspend fun updateInventoryItemsLocation(
        ids: List<String>,
        locationId: String,
    )

    /**
     * Observes all storage locations.
     *
     * @return Flow emitting list of [LocationModel].
     */
    fun getAllLocations(): Flow<List<LocationModel>>

    /**
     * Observes all locations filtered by category ID (and global locations).
     *
     * @param categoryId The category ID to filter by.
     * @return Flow emitting list of [LocationModel].
     */
    fun getLocationsByCategoryId(categoryId: String): Flow<List<LocationModel>>

    /**
     * Observes all location views with computed item counts.
     *
     * @return Flow emitting list of [LocationModel].
     */
    fun getAllLocationViews(): Flow<List<LocationModel>>

    /**
     * Observes all location views with computed item counts, filtered by category ID (and global locations).
     *
     * @param categoryId The category ID to filter by.
     * @return Flow emitting list of [LocationModel].
     */
    fun getLocationViewsByCategoryId(categoryId: String): Flow<List<LocationModel>>

    /**
     * Observes a specific location view by ID.
     *
     * @param id The location ID.
     * @return Flow emitting [LocationModel] or null if not found.
     */
    fun getLocationViewById(id: String): Flow<LocationModel?>

    /**
     * Inserts a new storage location.
     *
     * @param location The location to persist.
     */
    suspend fun insertLocation(location: LocationModel)

    /**
     * Updates an existing storage location.
     *
     * @param location The updated location.
     */
    suspend fun updateLocation(location: LocationModel)

    /**
     * Deletes a storage location by ID.
     *
     * @param id The location ID to delete.
     */
    suspend fun deleteLocation(id: String)

    /**
     * Performs paged search of inventory items with joined reference data.
     *
     * @param query Search query string.
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @param categoryId Optional category ID filter.
     * @param sortQuery Optional sort expression or query string.
     * @return List of matching [InventoryItemDetailsModel].
     */
    suspend fun searchInventoryItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
        sortQuery: String? = null,
    ): List<InventoryItemDetailsModel>

    /**
     * Counts matching inventory items for a search query.
     *
     * @param query Search query string.
     * @param categoryId Optional category ID filter.
     * @return Total count of matching items.
     */
    suspend fun searchInventoryItemsCount(
        query: String,
        categoryId: String? = null,
    ): Long

    /**
     * Ensures a location exists by name. If not present, creates it with the given type and hierarchy.
     *
     * @param name Display name of the location.
     * @param type Location type (e.g. Box, Album, Binder).
     * @param parentLocationId Optional parent location ID.
     * @param id Optional specific ID to assign if created.
     * @param categoryId Optional category ID to scope the location to.
     * @return The ID of the existing or newly created location.
     */
    suspend fun ensureLocationExists(
        name: String,
        type: String = "Box",
        parentLocationId: String? = null,
        id: String? = null,
        categoryId: String? = null,
    ): String

    /**
     * Looks up a location by its name and optional category.
     *
     * @param name The location name.
     * @param categoryId Optional category ID.
     * @return Matching [LocationModel], or null if not found.
     */
    suspend fun getLocationByNameAndCategory(
        name: String,
        categoryId: String? = null,
    ): LocationModel?

    /**
     * Seeds multiple locations from seed models, ignoring any locations that already exist by name.
     *
     * @param locations List of [org.edranor.omnix.feature.referencedata.domain.LocationSeed] models to seed.
     * @param categoryId Optional default category ID to assign to seeds that do not specify one.
     */
    suspend fun seedLocations(
        locations: List<org.edranor.omnix.feature.referencedata.domain.LocationSeed>,
        categoryId: String? = null,
    )

    /**
     * Observes all images associated with a given inventory item.
     *
     * @param inventoryItemId The inventory item ID.
     * @return Flow emitting list of [org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel].
     */
    fun getImagesForInventoryItem(inventoryItemId: String): Flow<List<org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel>>

    /**
     * Inserts a new image for an inventory item.
     */
    suspend fun insertInventoryItemImage(
        inventoryItemId: String,
        imageData: ByteArray,
        originalFilename: String? = null,
        caption: String? = null,
        isPrimary: Boolean = true,
    ): String

    /**
     * Updates an inventory item image's caption.
     */
    suspend fun updateInventoryItemImageCaption(
        imageId: String,
        caption: String?,
    )

    /**
     * Sets an inventory item image as primary.
     */
    suspend fun setInventoryItemImagePrimary(
        inventoryItemId: String,
        imageId: String,
    )

    /**
     * Deletes an inventory item image.
     */
    suspend fun deleteInventoryItemImage(imageId: String)

    /**
     * Reorders images for an inventory item.
     */
    suspend fun reorderInventoryItemImages(
        inventoryItemId: String,
        imageIds: List<String>,
    )

    /**
     * Observes all inventory item images associated with physical copies of a catalog reference item.
     *
     * @param referenceItemId The reference item ID.
     * @return Flow emitting list of [org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel].
     */
    fun getInventoryImagesForReferenceItem(
        referenceItemId: String,
    ): Flow<List<org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel>>

    /**
     * Observes inventory item counts grouped by country ID (or null for unassigned).
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting map of country ID (nullable) to inventory item count.
     */
    fun getInventoryItemCountsByCountry(categoryId: String?): Flow<Map<String?, Long>>

    /**
     * Observes inventory item counts grouped by catalog section ID.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting map of section ID to inventory item count.
     */
    fun getInventoryItemCountsBySection(categoryId: String?): Flow<Map<String, Long>>

    /**
     * Observes inventory item counts grouped by (country ID to section ID).
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting map of (country ID to section ID) to inventory item count.
     */
    fun getInventoryItemCountsByCountryAndSection(categoryId: String?): Flow<Map<Pair<String?, String>, Long>>

    /**
     * Observes inventory item counts grouped by status.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting map of [org.edranor.omnix.feature.inventory.domain.InventoryStatus] to item count.
     */
    fun getInventoryStatusCounts(categoryId: String?): Flow<Map<org.edranor.omnix.feature.inventory.domain.InventoryStatus, Long>>

    /**
     * Observes an inventory lot by its unique ID.
     *
     * @param id The lot ID.
     * @return Flow emitting [InventoryLotModel] or null if not found.
     */
    fun getInventoryLotById(id: String): Flow<InventoryLotModel?>

    /**
     * Observes all inventory lots.
     *
     * @return Flow emitting list of [InventoryLotModel].
     */
    fun getAllInventoryLots(): Flow<List<InventoryLotModel>>

    /**
     * Observes inventory lots filtered by lot type.
     *
     * @param type The [LotType] filter.
     * @return Flow emitting list of [InventoryLotModel].
     */
    fun getInventoryLotsByType(type: LotType): Flow<List<InventoryLotModel>>

    /**
     * Observes all inventory items assigned to a specific lot.
     *
     * @param lotId The lot ID.
     * @return Flow emitting list of [InventoryItemModel].
     */
    fun getInventoryItemsByLotId(lotId: String): Flow<List<InventoryItemModel>>

    /**
     * Inserts a new inventory lot.
     *
     * @param lot The [InventoryLotModel] to persist.
     */
    suspend fun insertInventoryLot(lot: InventoryLotModel)

    /**
     * Updates an existing inventory lot.
     *
     * @param lot The [InventoryLotModel] with updated values.
     */
    suspend fun updateInventoryLot(lot: InventoryLotModel)

    /**
     * Deletes an inventory lot. Associated items have their lot ID set to null.
     *
     * @param lotId The ID of the lot to delete.
     */
    suspend fun deleteInventoryLot(lotId: String)

    /**
     * Assigns one or more inventory items to an inventory lot.
     *
     * @param lotId The destination lot ID.
     * @param itemIds List of inventory item IDs to assign.
     */
    suspend fun assignItemsToLot(
        lotId: String,
        itemIds: List<String>,
    )

    /**
     * Removes one or more inventory items from their assigned lot.
     *
     * @param itemIds List of inventory item IDs to unassign.
     */
    suspend fun removeItemsFromLot(itemIds: List<String>)
}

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

package org.edranor.omnix.feature.inventory.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.toDomainModel
import org.edranor.omnix.feature.catalog.data.toDomainModel as toReferenceItemDomainModel

typealias InventoryRepository = org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository

class InventoryRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : InventoryRepository {
    private val queries = database.collectiblesQueries

    override fun getInventoryItemById(
        id: String,
    ): kotlinx.coroutines.flow.Flow<org.edranor.omnix.feature.inventory.domain.InventoryItemModel?> {
        return queries.getInventoryItemById(id).asFlow().mapToOneOrNull(dispatcher).map { dbItem ->
            dbItem?.toDomainModel()
        }
    }

    override fun getInventoryItemsForReferenceItem(referenceItemId: String): Flow<List<InventoryItemModel>> {
        return queries.getInventoryItemsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    override fun getUnmountedOwnedInventoryItemsForReferenceItem(referenceItemId: String): Flow<List<InventoryItemModel>> {
        return queries.getUnmountedOwnedInventoryItemsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    override fun getAllInventoryItems(): Flow<List<InventoryItemModel>> {
        return queries.getAllInventoryItems()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    override suspend fun insertInventoryItem(item: InventoryItemModel) {
        withContext(dispatcher) {
            queries.transaction {
                queries.insertInventoryItem(
                    id = item.id,
                    reference_item_id = item.referenceItemId,
                    condition_id = item.conditionId,
                    status = item.status.name,
                    purchase_price = item.purchasePrice,
                    acquisition_date = item.acquisitionDate,
                    custom_attributes = item.customAttributes,
                )

                item.locationQuantities.forEach { locationQuantity ->
                    queries.insertOrUpdateLocationQuantity(
                        inventory_item_id = item.id,
                        location_id = locationQuantity.locationId,
                        quantity = locationQuantity.quantity.toLong(),
                    )
                }
            }
        }
    }

    override suspend fun updateInventoryItem(item: InventoryItemModel) {
        withContext(dispatcher) {
            queries.transaction {
                queries.updateInventoryItem(
                    id = item.id,
                    condition_id = item.conditionId,
                    status = item.status.name,
                    purchase_price = item.purchasePrice,
                    acquisition_date = item.acquisitionDate,
                    custom_attributes = item.customAttributes,
                )

                queries.deleteAllLocationMappingsForInventoryItem(item.id)

                item.locationQuantities.forEach { locationQuantity ->
                    queries.insertOrUpdateLocationQuantity(
                        inventory_item_id = item.id,
                        location_id = locationQuantity.locationId,
                        quantity = locationQuantity.quantity.toLong(),
                    )
                }
            }
        }
    }

    override suspend fun deleteInventoryItem(id: String) {
        withContext(dispatcher) {
            queries.deleteInventoryItem(id)
        }
    }

    override fun getAllLocations(): Flow<List<LocationModel>> {
        return queries.getAllLocations()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    /**
     * Retrieves all locations enriched with their parent location names and full hierarchical path strings.
     */
    override fun getAllLocationViews(): Flow<List<LocationModel>> {
        return queries.getAllLocationViews()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    /**
     * Retrieves a specific location view with its parent name and full hierarchical path.
     */
    override fun getLocationViewById(id: String): Flow<LocationModel?> {
        return queries.getLocationViewById(id)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override suspend fun insertLocation(location: LocationModel) {
        withContext(dispatcher) {
            queries.insertLocation(
                id = location.id,
                parent_location_id = location.parentLocationId,
                type = location.type,
                name = location.name,
                printable_album_id = location.printableAlbumId,
            )
        }
    }

    override suspend fun updateLocation(location: LocationModel) {
        withContext(dispatcher) {
            queries.updateLocation(
                id = location.id,
                parent_location_id = location.parentLocationId,
                type = location.type,
                name = location.name,
                printable_album_id = location.printableAlbumId,
            )
        }
    }

    override suspend fun deleteLocation(id: String) {
        withContext(dispatcher) {
            queries.deleteLocation(id)
        }
    }

    override suspend fun searchInventoryItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String?,
    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> =
        withContext(dispatcher) {
            val pagedViewItems =
                queries.searchInventoryItemsPaged(
                    query = query.trim(),
                    categoryId = categoryId,
                    limit = limit,
                    offset = offset,
                ).executeAsList()

            val pagedItems = pagedViewItems.map { it.toDomainModel() }
            val referenceItemIds = pagedItems.mapNotNull { it.referenceItemId }.distinct()
            val referenceItems: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemModel> =
                if (referenceItemIds.isNotEmpty()) {
                    queries.getReferenceItemsByIds(referenceItemIds).executeAsList().map { it.toReferenceItemDomainModel() }
                } else {
                    emptyList()
                }

            val referenceItemMap = referenceItems.associateBy { it.id }

            pagedItems.map { inventoryItem ->
                val referenceItem = inventoryItem.referenceItemId?.let { referenceItemMap[it] }
                org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(inventoryItem, referenceItem)
            }
        }

    override suspend fun searchInventoryItemsCount(
        query: String,
        categoryId: String?,
    ): Long =
        withContext(dispatcher) {
            queries.searchInventoryItemsCount(
                query = query.trim(),
                categoryId = categoryId,
            ).executeAsOne()
        }
}

fun InventoryRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): InventoryRepository = InventoryRepositoryImpl(database, dispatcher)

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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.toDomainModel
import org.edranor.omnix.feature.catalog.data.toDomainModel as toReferenceItemDomainModel

class InventoryRepository(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun getInventoryItemById(id: String): kotlinx.coroutines.flow.Flow<org.edranor.omnix.feature.inventory.domain.InventoryItemModel?> {
        return queries.getInventoryItemById(id).asFlow().mapToOneOrNull(dispatcher).map { dbItem ->

            if (dbItem == null) return@map null

            val locQuantities =
                queries.getLocationsForInventoryItem(dbItem.id).executeAsList().map {
                    org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel(it.id, it.name, it.quantity?.toInt() ?: 1)
                }

            dbItem.toDomainModel(locQuantities)
        }
    }

    fun getInventoryItemsForReferenceItem(referenceItemId: String): Flow<List<InventoryItemModel>> {
        return queries.getInventoryItemsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { item ->
                    val mappings =
                        queries.getLocationsForInventoryItem(item.id).executeAsList().map { mapping ->
                            InventoryItemLocationQuantityModel(mapping.id, mapping.name, mapping.quantity?.toInt() ?: 1)
                        }
                    item.toDomainModel(mappings)
                }
            }
    }

    fun getUnmountedOwnedInventoryItemsForReferenceItem(referenceItemId: String): Flow<List<InventoryItemModel>> {
        return queries.getUnmountedOwnedInventoryItemsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { item ->
                    val mappings =
                        queries.getLocationsForInventoryItem(item.id).executeAsList().map { mapping ->
                            InventoryItemLocationQuantityModel(mapping.id, mapping.name, mapping.quantity?.toInt() ?: 1)
                        }
                    item.toDomainModel(mappings)
                }
            }
    }

    fun getAllInventoryItems(): Flow<List<InventoryItemModel>> {
        return queries.getAllInventoryItems()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { item ->
                    val mappings =
                        queries.getLocationsForInventoryItem(item.id).executeAsList().map { mapping ->
                            InventoryItemLocationQuantityModel(mapping.id, mapping.name, mapping.quantity?.toInt() ?: 1)
                        }
                    item.toDomainModel(mappings)
                }
            }
    }

    suspend fun insertInventoryItem(item: InventoryItemModel) {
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

    suspend fun updateInventoryItem(item: InventoryItemModel) {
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

                val existingLocations = queries.getLocationsForInventoryItem(item.id).executeAsList()
                existingLocations.forEach { loc ->
                    queries.deleteLocationMapping(inventory_item_id = item.id, location_id = loc.id)
                }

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

    suspend fun deleteInventoryItem(id: String) {
        withContext(dispatcher) {
            queries.deleteInventoryItem(id)
        }
    }

    fun getAllLocations(): Flow<List<LocationModel>> {
        return queries.getAllLocations()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    suspend fun insertLocation(location: LocationModel) {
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

    suspend fun updateLocation(location: LocationModel) {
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

    suspend fun deleteLocation(id: String) {
        withContext(dispatcher) {
            queries.deleteLocation(id)
        }
    }

    suspend fun searchInventoryItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> =
        withContext(dispatcher) {
            val allItems = getAllInventoryItems().firstOrNull() ?: emptyList()
            val filtered =
                allItems.filter { item ->
                    (categoryId == null) && (query.isBlank() || item.id.contains(query, ignoreCase = true))
                }.drop(offset.toInt()).take(limit.toInt())

            val referenceItemIds = filtered.mapNotNull { it.referenceItemId }.distinct()
            val referenceItems: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemModel> =
                if (referenceItemIds.isNotEmpty()) {
                    queries.getReferenceItemsByIds(referenceItemIds).executeAsList().map { it.toReferenceItemDomainModel() }
                } else {
                    emptyList()
                }

            val referenceItemMap = referenceItems.associateBy { it.id }

            filtered.map { inventoryItem ->
                val referenceItem = inventoryItem.referenceItemId?.let { referenceItemMap[it] }
                org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(inventoryItem, referenceItem)
            }
        }

    suspend fun searchInventoryItemsCount(
        query: String,
        categoryId: String? = null,
    ): Long =
        withContext(dispatcher) {
            val allItems = getAllInventoryItems().firstOrNull() ?: emptyList()
            allItems.filter { item ->
                (categoryId == null) && (query.isBlank() || item.id.contains(query, ignoreCase = true))
            }.size.toLong()
        }
}

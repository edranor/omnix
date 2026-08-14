package org.edranor.timbrix.feature.inventory.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.timbrix.feature.inventory.domain.InventoryItemModel
import org.edranor.timbrix.feature.inventory.domain.LocationModel
import org.edranor.timbrix.feature.inventory.domain.toDomainModel

class InventoryRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun getInventoryItemsForReferenceItem(referenceItemId: String): Flow<List<InventoryItemModel>> {
        return queries.getInventoryItemsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { item ->
                    val mappings = queries.getLocationsForInventoryItem(item.id).executeAsList().map { mapping ->
                        InventoryItemLocationQuantityModel(mapping.id, mapping.quantity?.toInt() ?: 1)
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
                    val mappings = queries.getLocationsForInventoryItem(item.id).executeAsList().map { mapping ->
                        InventoryItemLocationQuantityModel(mapping.id, mapping.quantity?.toInt() ?: 1)
                    }
                    item.toDomainModel(mappings)
                }
            }
    }

    suspend fun insertInventoryItem(item: InventoryItemModel, ownerUserId: String?) {
        withContext(dispatcher) {
            queries.transaction {
                queries.insertInventoryItem(
                    id = item.id,
                    reference_item_id = item.referenceItemId,
                    owner_user_id = ownerUserId,
                    condition_id = item.conditionId,
                    status = item.status.name,
                    purchase_price = item.purchasePrice,
                    acquisition_date = item.acquisitionDate,
                    custom_attributes = item.customAttributes
                )
                
                item.locationQuantities.forEach { locationQuantity ->
                    queries.insertOrUpdateLocationQuantity(
                        inventory_item_id = item.id,
                        location_id = locationQuantity.locationId,
                        quantity = locationQuantity.quantity.toLong()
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
                    custom_attributes = item.customAttributes
                )
                
                val existingLocations = queries.getLocationsForInventoryItem(item.id).executeAsList()
                existingLocations.forEach { loc ->
                    queries.deleteLocationMapping(inventory_item_id = item.id, location_id = loc.id)
                }

                item.locationQuantities.forEach { locationQuantity ->
                    queries.insertOrUpdateLocationQuantity(
                        inventory_item_id = item.id,
                        location_id = locationQuantity.locationId,
                        quantity = locationQuantity.quantity.toLong()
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

    suspend fun insertLocation(location: LocationModel, ownerUserId: String?) {
        withContext(dispatcher) {
            queries.insertLocation(
                id = location.id,
                owner_user_id = ownerUserId,
                parent_location_id = location.parentLocationId,
                type = location.type,
                name = location.name
            )
        }
    }

    suspend fun updateLocation(location: LocationModel) {
        withContext(dispatcher) {
            queries.updateLocation(
                id = location.id,
                parent_location_id = location.parentLocationId,
                type = location.type,
                name = location.name
            )
        }
    }
    
    suspend fun deleteLocation(id: String) {
        withContext(dispatcher) {
            queries.deleteLocation(id)
        }
    }
}

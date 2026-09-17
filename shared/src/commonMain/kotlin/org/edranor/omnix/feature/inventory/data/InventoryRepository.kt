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
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.feature.catalog.data.DynamicQueryBuilder
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.toDomainModel
import org.edranor.omnix.feature.catalog.data.toDomainModel as toReferenceItemDomainModel

typealias InventoryRepository = org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository

class InventoryRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val driver: app.cash.sqldelight.db.SqlDriver? = null,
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

    override suspend fun insertInventoryItems(items: List<InventoryItemModel>) {
        if (items.isEmpty()) return
        withContext(dispatcher) {
            items.chunked(500).forEach { chunk ->
                queries.transaction {
                    chunk.forEach { item ->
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
            queries.transaction {
                queries.deleteAllLocationMappingsForInventoryItem(id)
                queries.deleteInventoryItem(id)
            }
        }
    }

    override suspend fun deleteInventoryItems(ids: List<String>) {
        if (ids.isEmpty()) return
        withContext(dispatcher) {
            queries.transaction {
                ids.chunked(500).forEach { chunk ->
                    queries.deleteAllLocationMappingsForInventoryItems(chunk)
                    queries.deleteInventoryItems(chunk)
                }
            }
        }
    }

    override suspend fun updateInventoryItemsStatus(
        ids: List<String>,
        status: org.edranor.omnix.feature.inventory.domain.InventoryStatus,
    ) {
        if (ids.isEmpty()) return
        withContext(dispatcher) {
            queries.transaction {
                ids.chunked(500).forEach { chunk ->
                    queries.updateInventoryItemsStatus(status.name, chunk)
                }
            }
        }
    }

    override suspend fun updateInventoryItemsLocation(
        ids: List<String>,
        locationId: String,
    ) {
        if (ids.isEmpty()) return
        withContext(dispatcher) {
            queries.transaction {
                val existingTotals = mutableMapOf<String, Long>()
                ids.chunked(500).forEach { chunk ->
                    queries.getInventoryItemsTotalQuantities(chunk)
                        .executeAsList()
                        .forEach { record ->
                            record.inventory_item_id?.let { invId ->
                                existingTotals[invId] = record.total_quantity
                            }
                        }
                }

                ids.chunked(500).forEach { chunk ->
                    queries.deleteAllLocationMappingsForInventoryItems(chunk)
                }

                ids.forEach { itemId ->
                    val qty = existingTotals[itemId]?.takeIf { it > 0 } ?: 1L
                    queries.insertOrUpdateLocationQuantity(
                        inventory_item_id = itemId,
                        location_id = locationId,
                        quantity = qty,
                    )
                }
            }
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

    override fun getLocationsByCategoryId(categoryId: String): Flow<List<LocationModel>> {
        return queries.getLocationsByCategoryId(categoryId)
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

    override fun getLocationViewsByCategoryId(categoryId: String): Flow<List<LocationModel>> {
        return queries.getLocationViewsByCategoryId(categoryId)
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
                category_id = location.categoryId,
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
                category_id = location.categoryId,
                parent_location_id = location.parentLocationId,
                type = location.type,
                name = location.name,
                printable_album_id = location.printableAlbumId,
                id = location.id,
            )
        }
    }

    override suspend fun deleteLocation(id: String) {
        withContext(dispatcher) {
            queries.deleteLocation(id)
        }
    }

    private fun executeIdQuery(
        driver: app.cash.sqldelight.db.SqlDriver,
        sql: String,
        binds: List<Any>,
    ): List<String>? {
        val ids = mutableListOf<String>()
        return try {
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    while (cursor.next().value) {
                        ids.add(cursor.getString(0)!!)
                    }
                    app.cash.sqldelight.db.QueryResult.Value(Unit)
                },
                parameters = binds.size,
                binders = {
                    binds.forEachIndexed { i, bind ->
                        when (bind) {
                            is String -> bindString(i, bind)
                            is Long -> bindLong(i, bind)
                            is Int -> bindLong(i, bind.toLong())
                            is Double -> bindDouble(i, bind)
                        }
                    }
                },
            ).value
            ids
        } catch (e: Exception) {
            null
        }
    }

    private fun attachReferenceItems(
        pagedItems: List<InventoryItemModel>,
    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> {
        val referenceItemIds = pagedItems.mapNotNull { it.referenceItemId }.distinct()
        val referenceItems: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemModel> =
            if (referenceItemIds.isNotEmpty()) {
                referenceItemIds.chunked(500).flatMap { chunk ->
                    queries.getReferenceItemsByIds(chunk).executeAsList().map { it.toReferenceItemDomainModel() }
                }
            } else {
                emptyList()
            }

        val referenceItemMap = referenceItems.associateBy { it.id }

        return pagedItems.map { inventoryItem ->
            val referenceItem = inventoryItem.referenceItemId?.let { referenceItemMap[it] }
            org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(inventoryItem, referenceItem)
        }
    }

    override suspend fun searchInventoryItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String?,
        sortQuery: String?,
    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> =
        withContext(dispatcher) {
            if (driver != null) {
                val cleanQuery = query.trim()
                val ast =
                    if (cleanQuery.isNotBlank()) {
                        QueryParser(cleanQuery).parse() ?: QueryExpr.TextSearch(cleanQuery)
                    } else {
                        null
                    }
                val builder = DynamicQueryBuilder()
                val whereClause = builder.buildWhereClause(ast, categoryId)
                val orderByClause = builder.buildOrderByClause(sortQuery)
                val fromClause = "FROM inventory_item_view i"

                val sql = "SELECT i.id $fromClause $whereClause $orderByClause LIMIT ? OFFSET ?"
                val binds = builder.binds + listOf(limit, offset)

                val ids =
                    executeIdQuery(driver, sql, binds)
                        ?: run {
                            val fallbackSql = "SELECT i.id $fromClause $whereClause ${DynamicQueryBuilder.DEFAULT_ORDER_BY} LIMIT ? OFFSET ?"
                            executeIdQuery(driver, fallbackSql, binds) ?: return@withContext emptyList()
                        }

                if (ids.isEmpty()) return@withContext emptyList()

                val pagedViewItems = ids.chunked(500).flatMap { queries.getInventoryItemsByIds(it).executeAsList() }
                val itemMap = pagedViewItems.associateBy { it.id }
                val orderedViewItems = ids.mapNotNull { itemMap[it] }

                attachReferenceItems(orderedViewItems.map { it.toDomainModel() })
            } else {
                val pagedViewItems =
                    queries.searchInventoryItemsPaged(
                        query = query.trim(),
                        categoryId = categoryId,
                        limit = limit,
                        offset = offset,
                    ).executeAsList()

                attachReferenceItems(pagedViewItems.map { it.toDomainModel() })
            }
        }

    override suspend fun searchInventoryItemsCount(
        query: String,
        categoryId: String?,
    ): Long =
        withContext(dispatcher) {
            if (driver != null) {
                val cleanQuery = query.trim()
                val ast =
                    if (cleanQuery.isNotBlank()) {
                        QueryParser(cleanQuery).parse() ?: QueryExpr.TextSearch(cleanQuery)
                    } else {
                        null
                    }
                val builder = DynamicQueryBuilder()
                val whereClause = builder.buildWhereClause(ast, categoryId)
                val fromClause = "FROM inventory_item_view i"
                val sql = "SELECT COUNT(*) $fromClause $whereClause"
                val binds = builder.binds

                var count = 0L
                driver.executeQuery(
                    identifier = null,
                    sql = sql,
                    mapper = { cursor ->
                        if (cursor.next().value) {
                            count = cursor.getLong(0) ?: 0L
                        }
                        app.cash.sqldelight.db.QueryResult.Value(Unit)
                    },
                    parameters = binds.size,
                    binders = {
                        binds.forEachIndexed { i, bind ->
                            when (bind) {
                                is String -> bindString(i, bind)
                                is Long -> bindLong(i, bind)
                                is Int -> bindLong(i, bind.toLong())
                                is Double -> bindDouble(i, bind)
                            }
                        }
                    },
                ).value
                count
            } else {
                queries.searchInventoryItemsCount(
                    query = query.trim(),
                    categoryId = categoryId,
                ).executeAsOne()
            }
        }

    override suspend fun ensureLocationExists(
        name: String,
        type: String,
        parentLocationId: String?,
        id: String?,
        categoryId: String?,
    ): String =
        withContext(dispatcher) {
            val trimmedName = name.trim()
            require(trimmedName.isNotBlank()) { "Location name cannot be blank" }
            val existing =
                if (categoryId != null) {
                    queries.getLocationByNameAndCategory(trimmedName, categoryId).executeAsOneOrNull()
                } else {
                    queries.getLocationByName(trimmedName).executeAsOneOrNull()
                }
            if (existing != null) return@withContext existing.id
            val finalId = id ?: "loc_${trimmedName.hashCode().toUInt()}_${categoryId ?: "global"}"
            queries.insertOrIgnoreLocation(
                id = finalId,
                category_id = categoryId,
                parent_location_id = parentLocationId,
                type = type.trim().ifBlank { "Box" },
                name = trimmedName,
                printable_album_id = null,
            )
            finalId
        }

    override suspend fun seedLocations(
        locations: List<org.edranor.omnix.feature.referencedata.domain.LocationSeed>,
        categoryId: String?,
    ) {
        withContext(dispatcher) {
            locations
                .filter { it.name.isNotBlank() }
                .distinctBy { (it.categoryId ?: categoryId ?: "") + ":" + it.name.trim() }
                .forEach { seed ->
                    val trimmedName = seed.name.trim()
                    val targetCategoryId = seed.categoryId ?: categoryId
                    val existing =
                        if (targetCategoryId != null) {
                            queries.getLocationByNameAndCategory(trimmedName, targetCategoryId).executeAsOneOrNull()
                        } else {
                            queries.getLocationByName(trimmedName).executeAsOneOrNull()
                        }
                    if (existing == null) {
                        val finalId = seed.id ?: "loc_${trimmedName.hashCode().toUInt()}_${targetCategoryId ?: "global"}"
                        queries.insertOrIgnoreLocation(
                            id = finalId,
                            category_id = targetCategoryId,
                            parent_location_id = seed.parentLocationId,
                            type = seed.type.trim().ifBlank { "Box" },
                            name = trimmedName,
                            printable_album_id = null,
                        )
                    }
                }
        }
    }
}

/**
 * Factory function creating an instance of [InventoryRepository].
 *
 * @param database The [OmnixDatabase] instance.
 * @param dispatcher Coroutine dispatcher used for repository operations.
 * @param driver Optional SQL driver connection.
 * @return A new [InventoryRepository] implementation.
 */
fun InventoryRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    driver: app.cash.sqldelight.db.SqlDriver? = null,
): InventoryRepository = InventoryRepositoryImpl(database, dispatcher, driver)

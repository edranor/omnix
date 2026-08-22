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
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.toDomainModel
import org.edranor.omnix.feature.catalog.domain.toDomainModel as toReferenceItemDomainModel

class InventoryRepository(
    private val database: OmnixDatabase,
    private val driver: app.cash.sqldelight.db.SqlDriver,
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

    suspend fun searchByAstPaged(
        ast: org.edranor.omnix.domain.query.QueryExpr?,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
        sortAst: List<org.edranor.omnix.domain.query.SortExpr> = emptyList(),
    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> =
        withContext(dispatcher) {
            val builder = org.edranor.omnix.feature.catalog.data.DynamicQueryBuilder()

            val whereClause =
                if (ast != null) {
                    builder.buildWhereClause(ast, categoryId)
                } else {
                    var clause = "WHERE 1=1"
                    if (categoryId != null) {
                        clause += " AND c.category_id = ?"
                        builder.binds.add(categoryId)
                    }
                    clause
                }

            val orderByClause =
                if (sortAst.isNotEmpty()) {
                    val columns =
                        sortAst.mapNotNull { sortExpr ->
                            val col = builder.mapFieldToColumn(sortExpr.field)
                            if (col != null) {
                                val dir = if (sortExpr.isAscending) "ASC" else "DESC"
                                "($col IS NULL OR $col = '') ASC, $col $dir"
                            } else {
                                null
                            }
                        }
                    if (columns.isNotEmpty()) {
                        "ORDER BY ${columns.joinToString(", ")}"
                    } else {
                        "ORDER BY c.issue_year ASC, c.title ASC"
                    }
                } else {
                    "ORDER BY c.issue_year ASC, c.title ASC"
                }

            val sql =
                """
                SELECT i.id
                FROM inventory_item i
                LEFT JOIN reference_item c ON i.reference_item_id = c.id
                LEFT JOIN country co ON co.id = c.country_id
                LEFT JOIN category_schema cs ON cs.id = c.category_id
                LEFT JOIN data_source ds ON ds.id = c.source_id
                LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
                LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
                $whereClause
                $orderByClause
                LIMIT $limit OFFSET $offset
                """.trimIndent()

            val result =
                driver.executeQuery(
                    identifier = null,
                    sql = sql,
                    mapper = { cursor ->
                        val ids = mutableListOf<String>()
                        while (cursor.next().value) {
                            cursor.getString(0)?.let { ids.add(it) }
                        }
                        app.cash.sqldelight.db.QueryResult.Value(ids)
                    },
                    parameters = builder.binds.size,
                    binders = {
                        builder.binds.forEachIndexed { index, bind ->
                            when (bind) {
                                is String -> bindString(index, bind)
                                is Long -> bindLong(index, bind)
                                is Double -> bindDouble(index, bind)
                                is Int -> bindLong(index, bind.toLong())
                                is Boolean -> bindLong(index, if (bind) 1L else 0L)
                                else -> bindString(index, bind.toString())
                            }
                        }
                    },
                ).value

            if (result.isEmpty()) return@withContext emptyList()

            val inventoryItems =
                queries.getInventoryItemsByIds(result).executeAsList().map { dbItem ->
                    val mappings =
                        queries.getLocationsForInventoryItem(dbItem.id).executeAsList().map { mapping ->
                            InventoryItemLocationQuantityModel(mapping.id, mapping.name, mapping.quantity?.toInt() ?: 1)
                        }
                    dbItem.toDomainModel(mappings)
                }

            val referenceItemIds = inventoryItems.mapNotNull { it.referenceItemId }.distinct()
            val referenceItems: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemModel> =
                if (referenceItemIds.isNotEmpty()) {
                    queries.getReferenceItemsByIds(referenceItemIds).executeAsList().map { it.toReferenceItemDomainModel() }
                } else {
                    emptyList()
                }

            val referenceItemMap = referenceItems.associateBy { it.id }
            val inventoryItemMap = inventoryItems.associateBy { it.id }

            result.mapNotNull { inventoryItemId ->
                val inventoryItem = inventoryItemMap[inventoryItemId] ?: return@mapNotNull null
                val referenceItem = inventoryItem.referenceItemId?.let { referenceItemMap[it] }
                org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(inventoryItem, referenceItem)
            }
        }

    suspend fun searchByAstCount(
        ast: org.edranor.omnix.domain.query.QueryExpr?,
        categoryId: String? = null,
    ): Long =
        withContext(dispatcher) {
            val builder = org.edranor.omnix.feature.catalog.data.DynamicQueryBuilder()
            val whereClause = if (ast != null) builder.buildWhereClause(ast, categoryId) else ""

            val sql =
                """
                SELECT COUNT(i.id)
                FROM inventory_item i
                LEFT JOIN reference_item c ON i.reference_item_id = c.id
                LEFT JOIN country co ON co.id = c.country_id
                LEFT JOIN category_schema cs ON cs.id = c.category_id
                LEFT JOIN data_source ds ON ds.id = c.source_id
                LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
                LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
                $whereClause
                """.trimIndent()

            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    if (cursor.next().value) {
                        app.cash.sqldelight.db.QueryResult.Value(cursor.getLong(0) ?: 0L)
                    } else {
                        app.cash.sqldelight.db.QueryResult.Value(0L)
                    }
                },
                parameters = builder.binds.size,
                binders = {
                    builder.binds.forEachIndexed { index, bind ->
                        when (bind) {
                            is String -> bindString(index, bind)
                            is Long -> bindLong(index, bind)
                            is Double -> bindDouble(index, bind)
                            is Int -> bindLong(index, bind.toLong())
                            is Boolean -> bindLong(index, if (bind) 1L else 0L)
                            else -> bindString(index, bind.toString())
                        }
                    }
                },
            ).value
        }
}

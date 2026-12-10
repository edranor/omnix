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
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.feature.catalog.data.DynamicQueryBuilder
import org.edranor.omnix.feature.inventory.domain.InventoryItemImageModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.util.sha256
import org.edranor.omnix.feature.catalog.data.toDomainModel as toReferenceItemDomainModel

typealias InventoryRepository = org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository

@Suppress("TooManyFunctions", "LargeClass")
class InventoryRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val driver: app.cash.sqldelight.db.SqlDriver? = null,
    private val eventBus: OmnixEventBus? = null,
    private val appEventBus: org.edranor.omnix.core.eventbus.AppEventBus? = null,
    private val syncDeltaTracker: org.edranor.omnix.feature.sync.domain.SyncDeltaTracker? = null,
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

    override fun getAllInventoryItems(): Flow<List<InventoryItemModel>> {
        return queries.getAllInventoryItems()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { it.toDomainModel() }
            }
    }

    override fun getAllCurrencies(): Flow<List<String>> {
        return queries.getAllCurrencyRates()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.code } }
    }

    override fun getBaseCurrency(): Flow<String?> {
        return queries.getAllCurrencyRates()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.firstOrNull { it.is_base == 1L }?.code ?: list.firstOrNull()?.code }
    }

    override suspend fun insertInventoryItem(item: InventoryItemModel) {
        insertInventoryItems(listOf(item))
    }

    override suspend fun insertInventoryItems(items: List<InventoryItemModel>) {
        if (items.isEmpty()) return
        withContext(dispatcher) {
            items.chunked(500).forEach { chunk ->
                queries.transaction {
                    chunk.forEach { item ->
                        if (item.lotId != null) {
                            queries.insertInventoryItemWithLot(
                                id = item.id,
                                lot_id = item.lotId,
                                reference_item_id = item.referenceItemId,
                                condition_id = item.conditionId,
                                status = item.status.name,
                                custom_attributes = item.customAttributes,
                                acquisition_date = item.acquisitionDate,
                                acquisition_date_num = item.acquisitionDateNum,
                                acquired_from = item.acquiredFrom,
                                sold_date = item.soldDate,
                                sold_date_num = item.soldDateNum,
                                sold_to = item.soldTo,
                                disposition_notes = item.dispositionNotes,
                            )
                        } else {
                            queries.insertInventoryItem(
                                id = item.id,
                                reference_item_id = item.referenceItemId,
                                condition_id = item.conditionId,
                                status = item.status.name,
                                custom_attributes = item.customAttributes,
                                acquisition_date = item.acquisitionDate,
                                acquisition_date_num = item.acquisitionDateNum,
                                acquired_from = item.acquiredFrom,
                                sold_date = item.soldDate,
                                sold_date_num = item.soldDateNum,
                                sold_to = item.soldTo,
                                disposition_notes = item.dispositionNotes,
                            )
                        }

                        if (item.financialDetails != null) {
                            val fin = item.financialDetails
                            queries.insertInventoryItemFinancial(
                                inventory_item_id = item.id,
                                currency = fin.currency,
                                purchase_price = fin.purchasePrice,
                                original_purchase_price = fin.originalPurchasePrice,
                                original_currency = fin.originalCurrency,
                                cost_additional = fin.costAdditional ?: 0.0,
                                current_value = fin.currentValue,
                                replacement_value = fin.replacementValue,
                                sold_price = fin.soldPrice,
                            )
                            database.valuationQueries.updateInventorySpecimenFormat(
                                specimenFormat = fin.specimenFormat,
                                unitsPerSpecimen = fin.unitsPerSpecimen.coerceAtLeast(1).toLong(),
                                formatMultiplier = fin.formatMultiplier.coerceAtLeast(0.0),
                                inventoryItemId = item.id,
                            )
                        } else {
                            queries.deleteInventoryItemFinancial(item.id)
                        }

                        if (item.certification != null) {
                            val cert = item.certification
                            queries.insertInventoryItemCertification(
                                inventory_item_id = item.id,
                                cert_service = cert.service,
                                cert_number = cert.certNumber,
                                cert_grade = cert.grade,
                                cert_url = cert.url,
                            )
                        } else {
                            queries.deleteInventoryItemCertification(item.id)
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
        }
        items.forEach { item ->
            eventBus?.emit(
                OmnixEvent.InventoryItemAcquired(
                    inventoryId = item.id,
                    referenceItemId = item.referenceItemId,
                    purchasePrice = item.financialDetails?.purchasePrice,
                    locationId = item.locationQuantities.firstOrNull()?.locationId,
                ),
            )
            appEventBus?.notifyReferenceItemUpdated(item.referenceItemId ?: "")
        }
        syncDeltaTracker?.recordInventoryItems(items)
    }

    override suspend fun upsertInventoryItems(items: List<InventoryItemModel>) {
        if (items.isEmpty()) return
        withContext(dispatcher) {
            items.chunked(500).forEach { chunk ->
                queries.transaction {
                    chunk.forEach { item ->
                        if (item.lotId != null) {
                            queries.insertOrReplaceInventoryItemWithLot(
                                id = item.id,
                                lot_id = item.lotId,
                                reference_item_id = item.referenceItemId,
                                condition_id = item.conditionId,
                                status = item.status.name,
                                custom_attributes = item.customAttributes,
                                acquisition_date = item.acquisitionDate,
                                acquisition_date_num = item.acquisitionDateNum,
                                acquired_from = item.acquiredFrom,
                                sold_date = item.soldDate,
                                sold_date_num = item.soldDateNum,
                                sold_to = item.soldTo,
                                disposition_notes = item.dispositionNotes,
                            )
                        } else {
                            queries.insertOrReplaceInventoryItem(
                                id = item.id,
                                reference_item_id = item.referenceItemId,
                                condition_id = item.conditionId,
                                status = item.status.name,
                                custom_attributes = item.customAttributes,
                                acquisition_date = item.acquisitionDate,
                                acquisition_date_num = item.acquisitionDateNum,
                                acquired_from = item.acquiredFrom,
                                sold_date = item.soldDate,
                                sold_date_num = item.soldDateNum,
                                sold_to = item.soldTo,
                                disposition_notes = item.dispositionNotes,
                            )
                        }

                        if (item.financialDetails != null) {
                            val fin = item.financialDetails
                            queries.insertInventoryItemFinancial(
                                inventory_item_id = item.id,
                                currency = fin.currency,
                                purchase_price = fin.purchasePrice,
                                original_purchase_price = fin.originalPurchasePrice,
                                original_currency = fin.originalCurrency,
                                cost_additional = fin.costAdditional ?: 0.0,
                                current_value = fin.currentValue,
                                replacement_value = fin.replacementValue,
                                sold_price = fin.soldPrice,
                            )
                            database.valuationQueries.updateInventorySpecimenFormat(
                                specimenFormat = fin.specimenFormat,
                                unitsPerSpecimen = fin.unitsPerSpecimen.coerceAtLeast(1).toLong(),
                                formatMultiplier = fin.formatMultiplier.coerceAtLeast(0.0),
                                inventoryItemId = item.id,
                            )
                        } else {
                            queries.deleteInventoryItemFinancial(item.id)
                        }

                        if (item.certification != null) {
                            val cert = item.certification
                            queries.insertInventoryItemCertification(
                                inventory_item_id = item.id,
                                cert_service = cert.service,
                                cert_number = cert.certNumber,
                                cert_grade = cert.grade,
                                cert_url = cert.url,
                            )
                        } else {
                            queries.deleteInventoryItemCertification(item.id)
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
        }
        items.forEach { item ->
            eventBus?.emit(
                OmnixEvent.InventoryItemAcquired(
                    inventoryId = item.id,
                    referenceItemId = item.referenceItemId,
                    purchasePrice = item.financialDetails?.purchasePrice,
                    locationId = item.locationQuantities.firstOrNull()?.locationId,
                ),
            )
            appEventBus?.notifyReferenceItemUpdated(item.referenceItemId ?: "")
        }
        syncDeltaTracker?.recordInventoryItems(items)
    }

    override suspend fun updateInventoryItem(item: InventoryItemModel) {
        withContext(dispatcher) {
            queries.transaction {
                queries.updateInventoryItem(
                    id = item.id,
                    condition_id = item.conditionId,
                    status = item.status.name,
                    custom_attributes = item.customAttributes,
                    acquisition_date = item.acquisitionDate,
                    acquisition_date_num = item.acquisitionDateNum,
                    acquired_from = item.acquiredFrom,
                    sold_date = item.soldDate,
                    sold_date_num = item.soldDateNum,
                    sold_to = item.soldTo,
                    disposition_notes = item.dispositionNotes,
                )
                queries.updateInventoryItemLot(
                    lotId = item.lotId,
                    id = item.id,
                )

                if (item.financialDetails != null) {
                    val fin = item.financialDetails
                    queries.insertInventoryItemFinancial(
                        inventory_item_id = item.id,
                        currency = fin.currency,
                        purchase_price = fin.purchasePrice,
                        original_purchase_price = fin.originalPurchasePrice,
                        original_currency = fin.originalCurrency,
                        cost_additional = fin.costAdditional ?: 0.0,
                        current_value = fin.currentValue,
                        replacement_value = fin.replacementValue,
                        sold_price = fin.soldPrice,
                    )
                    database.valuationQueries.updateInventorySpecimenFormat(
                        specimenFormat = fin.specimenFormat,
                        unitsPerSpecimen = fin.unitsPerSpecimen.coerceAtLeast(1).toLong(),
                        formatMultiplier = fin.formatMultiplier.coerceAtLeast(0.0),
                        inventoryItemId = item.id,
                    )
                } else {
                    queries.deleteInventoryItemFinancial(item.id)
                }

                if (item.certification != null) {
                    val cert = item.certification
                    queries.insertInventoryItemCertification(
                        inventory_item_id = item.id,
                        cert_service = cert.service,
                        cert_number = cert.certNumber,
                        cert_grade = cert.grade,
                        cert_url = cert.url,
                    )
                } else {
                    queries.deleteInventoryItemCertification(item.id)
                }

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
        eventBus?.emit(
            OmnixEvent.InventoryStatusChanged(
                inventoryId = item.id,
                newStatus = item.status.name,
            ),
        )
        if (item.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD) {
            val purchasePrice = item.financialDetails?.purchasePrice
            val soldPrice = item.financialDetails?.soldPrice
            val gainLoss = if (soldPrice != null && purchasePrice != null) soldPrice - purchasePrice else null
            eventBus?.emit(
                OmnixEvent.InventoryItemDisposed(
                    inventoryId = item.id,
                    salePrice = soldPrice,
                    saleDate = item.soldDate,
                    realizedGainLoss = gainLoss,
                ),
            )
        }
        appEventBus?.notifyReferenceItemUpdated(item.referenceItemId ?: "")
        syncDeltaTracker?.recordInventoryItem(item, isUpdate = true)
    }

    override suspend fun deleteInventoryItem(id: String) {
        withContext(dispatcher) {
            queries.transaction {
                queries.deleteAllLocationMappingsForInventoryItem(id)
                queries.deleteInventoryItem(id)
            }
        }
        appEventBus?.notifyReferenceItemUpdated("")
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
        appEventBus?.notifyReferenceItemUpdated("")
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
        ids.forEach { id ->
            eventBus?.emit(
                OmnixEvent.InventoryStatusChanged(
                    inventoryId = id,
                    newStatus = status.name,
                ),
            )
        }
        appEventBus?.notifyReferenceItemUpdated("")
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
                            existingTotals[record.inventory_item_id] = record.total_quantity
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
        ids.forEach { id ->
            eventBus?.emit(
                OmnixEvent.ItemLocationChanged(
                    inventoryId = id,
                    newLocationId = locationId,
                ),
            )
        }
        appEventBus?.notifyReferenceItemUpdated("")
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
                id = location.id,
            )
        }
    }

    override suspend fun deleteLocation(id: String) {
        withContext(dispatcher) {
            queries.deleteLocation(id)
        }
    }

    private suspend fun executeIdQuery(
        driver: app.cash.sqldelight.db.SqlDriver,
        sql: String,
        binds: List<Any>,
    ): List<String>? =
        withContext(dispatcher) {
            val ids = mutableListOf<String>()
            try {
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
            val effectiveReferenceItem =
                referenceItem?.let { ref ->
                    if (inventoryItem.inventoryImage != null) {
                        ref.copy(
                            primaryImage = inventoryItem.inventoryImage,
                            images = inventoryItem.inventoryImages.ifEmpty { ref.images },
                        )
                    } else {
                        ref
                    }
                }
            org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(inventoryItem, effectiveReferenceItem)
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
                val builder = DynamicQueryBuilder(isInventoryQuery = true)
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
                val builder = DynamicQueryBuilder(isInventoryQuery = true)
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
            val resolvedCatId =
                categoryId?.let { raw ->
                    queries.getCategorySummaryById(raw).executeAsOneOrNull()?.id
                        ?: queries.getCategoryByCodeOrName(raw).executeAsOneOrNull()?.id
                        ?: raw
                }
            val existing =
                if (resolvedCatId != null) {
                    queries.getLocationByNameAndCategory(trimmedName, resolvedCatId).executeAsOneOrNull()
                        ?: (
                            categoryId.takeIf { it != resolvedCatId }?.let { raw ->
                                queries.getLocationByNameAndCategory(trimmedName, raw).executeAsOneOrNull()
                            }
                        )
                } else {
                    queries.getLocationByName(trimmedName).executeAsOneOrNull()
                }
            if (existing != null) return@withContext existing.id
            val finalId = id ?: "loc_${trimmedName.hashCode().toUInt()}_${resolvedCatId ?: "global"}"
            queries.insertOrIgnoreLocation(
                id = finalId,
                category_id = resolvedCatId,
                parent_location_id = parentLocationId,
                type = type.trim().ifBlank { "Box" },
                name = trimmedName,
            )
            finalId
        }

    override suspend fun getLocationByNameAndCategory(
        name: String,
        categoryId: String?,
    ): LocationModel? =
        withContext(dispatcher) {
            val trimmedName = name.trim()
            val resolvedCatId =
                categoryId?.let { raw ->
                    queries.getCategorySummaryById(raw).executeAsOneOrNull()?.id
                        ?: queries.getCategoryByCodeOrName(raw).executeAsOneOrNull()?.id
                        ?: raw
                }
            val existing =
                if (resolvedCatId != null) {
                    queries.getLocationByNameAndCategory(trimmedName, resolvedCatId).executeAsOneOrNull()
                        ?: (
                            categoryId.takeIf { it != resolvedCatId }?.let { raw ->
                                queries.getLocationByNameAndCategory(trimmedName, raw).executeAsOneOrNull()
                            }
                        )
                } else {
                    queries.getLocationByName(trimmedName).executeAsOneOrNull()
                }
            existing?.toDomainModel()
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
                    val rawTargetCat = seed.categoryId ?: categoryId
                    val resolvedCatId =
                        rawTargetCat?.let { raw ->
                            queries.getCategorySummaryById(raw).executeAsOneOrNull()?.id
                                ?: queries.getCategoryByCodeOrName(raw).executeAsOneOrNull()?.id
                                ?: raw
                        }
                    val existing =
                        if (resolvedCatId != null) {
                            queries.getLocationByNameAndCategory(trimmedName, resolvedCatId).executeAsOneOrNull()
                                ?: (
                                    rawTargetCat.takeIf { it != resolvedCatId }?.let { raw ->
                                        queries.getLocationByNameAndCategory(trimmedName, raw).executeAsOneOrNull()
                                    }
                                )
                        } else {
                            queries.getLocationByName(trimmedName).executeAsOneOrNull()
                        }
                    if (existing == null) {
                        val finalId = seed.id ?: "loc_${trimmedName.hashCode().toUInt()}_${resolvedCatId ?: "global"}"
                        queries.insertOrIgnoreLocation(
                            id = finalId,
                            category_id = resolvedCatId,
                            parent_location_id = seed.parentLocationId,
                            type = seed.type.trim().ifBlank { "Box" },
                            name = trimmedName,
                        )
                    }
                }
        }
    }

    override fun getImagesForInventoryItem(inventoryItemId: String): Flow<List<InventoryItemImageModel>> {
        return queries.getImagesForInventoryItem(inventoryItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun insertInventoryItemImage(
        inventoryItemId: String,
        imageData: ByteArray,
        originalFilename: String?,
        caption: String?,
        isPrimary: Boolean,
    ): String =
        withContext(dispatcher) {
            val newId = generateUuidString()
            val hash = imageData.sha256()
            val existingImages = queries.getImagesForInventoryItem(inventoryItemId).executeAsList()
            val maxSort = if (existingImages.isNotEmpty()) existingImages.maxOf { it.sort_order } else 0L

            queries.transactionWithResult {
                queries.insertImageBlob(hash, imageData)
                val makePrimary = isPrimary || existingImages.isEmpty()
                if (makePrimary) {
                    queries.clearInventoryItemPrimaryImages(inventoryItemId)
                }
                queries.insertInventoryItemImage(
                    id = newId,
                    inventory_item_id = inventoryItemId,
                    image_hash = hash,
                    original_filename = originalFilename,
                    caption = caption,
                    is_primary = if (makePrimary) 1L else 0L,
                    sort_order = maxSort + 1,
                )
                if (imageData.isNotEmpty()) {
                    queries.healForSaleValidationByInventoryItem(inventoryItemId)
                }
                newId
            }
        }

    override suspend fun updateInventoryItemImageCaption(
        imageId: String,
        caption: String?,
    ) {
        withContext(dispatcher) {
            queries.updateInventoryItemImageCaption(caption, imageId)
        }
    }

    override suspend fun setInventoryItemImagePrimary(
        inventoryItemId: String,
        imageId: String,
    ) = withContext(dispatcher) {
        queries.transaction {
            queries.setPrimaryImageForInventoryItem(
                imageId = imageId,
                inventoryItemId = inventoryItemId,
            )
        }
    }

    override suspend fun deleteInventoryItemImage(imageId: String) =
        withContext(dispatcher) {
            queries.transaction {
                val image = queries.getAllInventoryItemImages().executeAsList().firstOrNull { it.id == imageId }
                queries.deleteInventoryItemImage(imageId)
                if (image?.is_primary == 1L) {
                    val remaining = queries.getImagesForInventoryItem(image.inventory_item_id).executeAsList()
                    if (remaining.isNotEmpty()) {
                        queries.setInventoryItemImagePrimary(remaining.first().id)
                    }
                }
            }
        }

    override suspend fun reorderInventoryItemImages(
        inventoryItemId: String,
        imageIds: List<String>,
    ) = withContext(dispatcher) {
        queries.transaction {
            imageIds.forEachIndexed { index, id ->
                queries.updateInventoryImageSortOrder(index.toLong(), id)
            }
        }
    }

    override fun getInventoryImagesForReferenceItem(
        referenceItemId: String,
    ): Flow<List<org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel>> {
        return queries.getInventoryImagesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getInventoryItemCountsByCountry(categoryId: String?): Flow<Map<String?, Long>> {
        return queries.getInventoryItemCountsByCountry(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.associate { it.country_id to it.item_count }
            }
    }

    override fun getInventoryItemCountsBySection(categoryId: String?): Flow<Map<String, Long>> {
        return queries.getInventoryItemCountsBySection(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.associate { it.section_id to it.item_count }
            }
    }

    override fun getInventoryItemCountsByCountryAndSection(categoryId: String?): Flow<Map<Pair<String?, String>, Long>> {
        return queries.getInventoryItemCountsByCountryAndSection(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.associate { (it.country_id to it.section_id) to it.item_count }
            }
    }

    override fun getInventoryStatusCounts(
        categoryId: String?,
    ): Flow<Map<org.edranor.omnix.feature.inventory.domain.InventoryStatus, Long>> {
        return queries.getInventoryStatusCounts(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.mapNotNull { row ->
                    val status =
                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.entries.find {
                            it.name.equals(row.status, ignoreCase = true)
                        }
                    if (status != null) status to row.item_count else null
                }.toMap()
            }
    }

    override fun getInventoryLotById(id: String): Flow<InventoryLotModel?> {
        return queries.getInventoryLotById(id)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override fun getAllInventoryLots(): Flow<List<InventoryLotModel>> {
        return queries.getAllInventoryLots()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getInventoryLotsByType(type: LotType): Flow<List<InventoryLotModel>> {
        return queries.getInventoryLotsByType(type.name)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getInventoryItemsByLotId(lotId: String): Flow<List<InventoryItemModel>> {
        return queries.getInventoryItemsByLotId(lotId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun insertInventoryLot(lot: InventoryLotModel) {
        withContext(dispatcher) {
            queries.insertInventoryLot(
                id = lot.id,
                name = lot.name,
                lot_type = lot.lotType.name,
                seller = lot.seller,
                acquisition_date = lot.acquisitionDate,
                acquisition_date_num = lot.acquisitionDateNum,
                total_cost = lot.totalCost,
                cost_additional = lot.costAdditional,
                currency = lot.currency,
                allocation_method = lot.allocationMethod.name,
                catalog_set_id = lot.catalogSetId,
                notes = lot.notes,
            )
        }
    }

    override suspend fun updateInventoryLot(lot: InventoryLotModel) {
        withContext(dispatcher) {
            queries.updateInventoryLot(
                id = lot.id,
                name = lot.name,
                lotType = lot.lotType.name,
                seller = lot.seller,
                acquisitionDate = lot.acquisitionDate,
                acquisitionDateNum = lot.acquisitionDateNum,
                totalCost = lot.totalCost,
                costAdditional = lot.costAdditional,
                currency = lot.currency,
                allocationMethod = lot.allocationMethod.name,
                catalogSetId = lot.catalogSetId,
                notes = lot.notes,
            )
        }
    }

    override suspend fun deleteInventoryLot(lotId: String) {
        withContext(dispatcher) {
            queries.transaction {
                queries.clearInventoryItemLot(lotId)
                queries.deleteInventoryLot(lotId)
            }
        }
    }

    override suspend fun assignItemsToLot(
        lotId: String,
        itemIds: List<String>,
    ) {
        if (itemIds.isEmpty()) return
        withContext(dispatcher) {
            queries.transaction {
                itemIds.chunked(500).forEach { chunk ->
                    queries.updateInventoryItemsLot(lotId = lotId, ids = chunk)
                }
            }
        }
        appEventBus?.notifyReferenceItemUpdated("")
    }

    override suspend fun removeItemsFromLot(itemIds: List<String>) {
        if (itemIds.isEmpty()) return
        withContext(dispatcher) {
            queries.transaction {
                itemIds.chunked(500).forEach { chunk ->
                    queries.removeInventoryItemsFromLot(ids = chunk)
                }
            }
        }
        appEventBus?.notifyReferenceItemUpdated("")
    }
}

/**
 * Factory function creating an instance of [InventoryRepository].
 *
 * @param database The [OmnixDatabase] instance.
 * @param dispatcher Coroutine dispatcher used for repository operations.
 * @param driver Optional SQL driver connection.
 * @param eventBus Optional event bus for emitting domain events.
 * @param appEventBus Optional application event bus for UI synchronization.
 * @param syncDeltaTracker Optional tracker for logging offline changes.
 * @return A new [InventoryRepository] implementation.
 */
fun InventoryRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    driver: app.cash.sqldelight.db.SqlDriver? = null,
    eventBus: OmnixEventBus? = null,
    appEventBus: org.edranor.omnix.core.eventbus.AppEventBus? = null,
    syncDeltaTracker: org.edranor.omnix.feature.sync.domain.SyncDeltaTracker? = null,
): InventoryRepository = InventoryRepositoryImpl(database, dispatcher, driver, eventBus, appEventBus, syncDeltaTracker)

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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemPriceRepository

typealias ReferenceItemPriceRepository = org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemPriceRepository

/**
 * Implementation of [ReferenceItemPriceRepository] using SQLDelight and SQLite.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 */
class ReferenceItemPriceRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ReferenceItemPriceRepository {
    private val queries = database.collectiblesQueries

    override fun getPriceHistoryForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemPriceModel>> {
        return queries.getPriceHistoryWithDetailsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.map { row ->
                    ReferenceItemPriceModel(
                        id = row.id,
                        referenceItemId = row.reference_item_id,
                        publisherId = row.publisher_id,
                        publisherName = row.publisher_name,
                        conditionId = row.condition_id,
                        conditionCode = row.condition_code,
                        conditionDescription = row.condition_description,
                        priceDate = row.price_date,
                        priceDateNum = row.price_date_num,
                        price = row.price,
                        currency = row.currency,
                        priceType = row.price_type,
                        sourceNotes = row.source_notes,
                        createdAt = row.created_at,
                    )
                }
            }
    }

    override suspend fun saveReferenceItemPrice(price: ReferenceItemPriceModel) {
        withContext(dispatcher) {
            val id = if (price.id.isBlank()) generateUuidString() else price.id
            val dateNum = price.priceDateNum ?: parseDateNum(price.priceDate)
            queries.insertReferenceItemPrice(
                id = id,
                reference_item_id = price.referenceItemId,
                publisher_id = price.publisherId,
                condition_id = price.conditionId,
                price_date = price.priceDate,
                price_date_num = dateNum,
                price = price.price,
                currency = price.currency,
                price_type = price.priceType,
                source_notes = price.sourceNotes,
            )
        }
    }

    override suspend fun deleteReferenceItemPrice(id: String) {
        withContext(dispatcher) {
            queries.deleteReferenceItemPriceById(id)
        }
    }

    /**
     * Parses a date string (e.g. "2024" or "2024-05-15") into an 8-digit numeric integer (e.g. 20240101, 20240515)
     * satisfying the database constraint `price_date_num >= 10000101 AND price_date_num <= 99991231`.
     */
    internal fun parseDateNum(dateStr: String): Long? = ReferenceItemPriceModel.parseDateNum(dateStr)
}

/**
 * Factory function creating a [ReferenceItemPriceRepository] instance.
 */
fun ReferenceItemPriceRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): ReferenceItemPriceRepository = ReferenceItemPriceRepositoryImpl(database, dispatcher)

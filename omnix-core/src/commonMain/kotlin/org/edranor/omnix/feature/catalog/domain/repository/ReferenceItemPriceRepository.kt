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
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel

/**
 * Domain repository interface for managing reference item catalog prices and valuations.
 */
interface ReferenceItemPriceRepository {
    /**
     * Observes the price history entries with publisher and condition details for a reference item.
     *
     * @param referenceItemId ID of the reference item.
     * @return Flow emitting list of [ReferenceItemPriceModel] ordered by date descending.
     */
    fun getPriceHistoryForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemPriceModel>>

    /**
     * Inserts or replaces a catalog price record.
     *
     * @param price The price record to save.
     */
    suspend fun saveReferenceItemPrice(price: ReferenceItemPriceModel)

    /**
     * Deletes a catalog price record by its ID.
     *
     * @param id The unique identifier of the price record.
     */
    suspend fun deleteReferenceItemPrice(id: String)
}

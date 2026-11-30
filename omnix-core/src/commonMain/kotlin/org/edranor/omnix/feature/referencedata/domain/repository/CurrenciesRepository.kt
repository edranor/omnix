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

package org.edranor.omnix.feature.referencedata.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel

/**
 * Repository interface for managing currencies and exchange rates in the database.
 */
interface CurrenciesRepository {
    /**
     * Observes all currency rates ordered with the base currency first, then by code ascending.
     */
    fun getAllCurrencies(): Flow<List<CurrencyModel>>

    /**
     * Observes a single currency by its 3-letter code.
     */
    fun getCurrencyByCode(code: String): Flow<CurrencyModel?>

    /**
     * Inserts or updates a currency rate. If [oldCode] is provided and differs from [currency.code],
     * renames the currency, cascading the update across all referencing database records.
     * If [CurrencyModel.isBase] is true, clears any existing base currency, sets this currency as base,
     * and fixes rateToBase to 1.0.
     */
    suspend fun upsertCurrency(
        currency: CurrencyModel,
        oldCode: String? = null,
    )

    /**
     * Deletes a currency by its code. Fails if the currency is designated as base currency
     * or is currently referenced by any inventory items.
     */
    suspend fun deleteCurrency(code: String): Result<Unit>

    /**
     * Sets the specified currency as the base currency and adjusts other currencies to non-base.
     */
    suspend fun setBaseCurrency(code: String)

    /**
     * Batch updates exchange rates for existing non-base currencies against the base currency.
     *
     * @param rates Map of currency code to rate relative to base currency.
     * @return Number of currencies updated in the database.
     */
    suspend fun updateExchangeRates(rates: Map<String, Double>): Int
}

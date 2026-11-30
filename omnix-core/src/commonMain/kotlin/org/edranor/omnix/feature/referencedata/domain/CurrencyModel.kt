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

package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a currency and its exchange rate relative to the base currency.
 *
 * @property code 3-letter currency code (e.g. USD, EUR, GBP).
 * @property name Full descriptive name of the currency.
 * @property symbol Optional currency symbol (e.g. $, €, £).
 * @property rateToBase Conversion exchange rate to the portfolio base currency.
 * @property isBase True if this currency is the portfolio base currency (rateToBase = 1.0).
 * @property updatedAt Timestamp when this rate was last updated.
 */
@Serializable
data class CurrencyModel(
    val code: String,
    val name: String,
    val symbol: String? = null,
    val rateToBase: Double = 1.0,
    val isBase: Boolean = false,
    val updatedAt: String? = null,
)

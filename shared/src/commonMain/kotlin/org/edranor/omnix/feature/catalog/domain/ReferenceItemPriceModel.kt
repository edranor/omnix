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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Domain representation of a catalog valuation or price record for a reference item.
 *
 * @property id Unique identifier for the price record.
 * @property referenceItemId ID of the associated reference item.
 * @property publisherId Optional ID of the catalog publisher.
 * @property publisherName Optional name of the catalog publisher.
 * @property conditionId Optional condition grade ID.
 * @property conditionCode Optional condition code (e.g. MNH, Used).
 * @property conditionDescription Optional description of the condition.
 * @property priceDate Date or year string (e.g. "2024" or "2024-05-15").
 * @property priceDateNum Numerical representation of the date for sorting (e.g. 20240101).
 * @property price Numeric valuation/price amount.
 * @property currency 3-letter currency code (e.g. "USD").
 * @property priceType Type of price ("CATALOG", "AUCTION", "RETAIL", "ESTIMATE").
 * @property sourceNotes Optional source or edition notes.
 * @property createdAt Timestamp string when the record was created.
 */
@Serializable
data class ReferenceItemPriceModel(
    val id: String,
    val referenceItemId: String,
    val publisherId: String? = null,
    val publisherName: String? = null,
    val conditionId: Long? = null,
    val conditionCode: String? = null,
    val conditionDescription: String? = null,
    val priceDate: String,
    val priceDateNum: Long? = null,
    val price: Double,
    val currency: String = "USD",
    val priceType: String = "CATALOG",
    val sourceNotes: String? = null,
    val createdAt: String? = null,
) {
    companion object {
        private const val MIN_DATE_NUM = 10000101L
        private const val MAX_DATE_NUM = 99991231L

        /**
         * Parses a date or catalog year string into an 8-digit numeric date representation (YYYYMMDD).
         * Supports 4-digit years (e.g. "2024" -> 20240101), ISO dates ("2024-05-15"), year-month ("2024-06" or "202406"),
         * compact dates ("20240515"), and dates with slash or dot separators ("2024/05/15", "2024.05.15").
         * Returns null if parsing fails or falls outside the valid SQLite date range.
         */
        fun parseDateNum(dateStr: String): Long? {
            val clean = dateStr.trim()
            if (clean.length == 6 && clean.all { it.isDigit() }) {
                val y = clean.substring(0, 4).toLongOrNull() ?: return null
                val m = clean.substring(4, 6).toLongOrNull()?.coerceIn(1L, 12L) ?: 1L
                return (y * 10000 + m * 100 + 1).takeIf { it in MIN_DATE_NUM..MAX_DATE_NUM }
            }
            return parseDateToNum(clean)?.takeIf { it in MIN_DATE_NUM..MAX_DATE_NUM }
        }
    }
}

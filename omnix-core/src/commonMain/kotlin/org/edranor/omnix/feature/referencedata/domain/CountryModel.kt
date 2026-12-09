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
 * Domain model representing a country.
 *
 * @property id The unique identifier of the country.
 * @property name The external source match name of the country.
 * @property code The code of the country.
 * @property displayName The application-wide display name for the country.
 */
@Serializable
data class CountryModel(
    val id: String,
    val name: String,
    val code: String? = null,
    val displayName: String? = null,
    val defaultChannel: String = "DIRECT",
) {
    val effectiveDisplayName: String
        get() = displayName?.takeIf { it.isNotBlank() } ?: name

    val shortName: String?
        get() = displayName?.takeIf { it.isNotBlank() }
}

/**
 * Domain model representing aggregated collection statistics for a country.
 */
@Serializable
data class CountrySummaryModel(
    val id: String,
    val name: String,
    val code: String?,
    val displayName: String?,
    val createdAt: String?,
    val totalReferenceItems: Long,
    val totalInventoryItems: Long,
    val ownedCount: Long,
    val wantedCount: Long,
    val totalPurchaseCost: Double = 0.0,
    val totalCurrentValue: Double = 0.0,
) {
    val effectiveDisplayName: String
        get() = displayName?.takeIf { it.isNotBlank() } ?: name
}

/**
 * Per-country default catalog assignment for a category, with an optional edition year override.
 */
@Serializable
data class CountryDefaultCatalog(
    val countryId: String,
    val categoryId: String,
    val publisherId: String,
    val defaultEditionYear: Int? = null,
)

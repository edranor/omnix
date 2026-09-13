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
import org.edranor.omnix.database.Country

/**
 * Domain model representing a country.
 *
 * @property id The unique identifier of the country.
 * @property name The name of the country.
 * @property code The ISO code or other code of the country.
 * @property shortName A shorter name for the country.
 */
@Serializable
data class CountryModel(
    val id: String,
    val name: String,
    val code: String?,
    val shortName: String?,
)

/**
 * Converts a database Country entity to a domain CountryModel.
 *
 * @return The domain representation of the country.
 */
fun Country.toDomainModel(): CountryModel {
    return CountryModel(
        id = id,
        name = name,
        code = code,
        shortName = short_name,
    )
}

/**
 * Domain model representing aggregated collection statistics for a country.
 */
@Serializable
data class CountrySummaryModel(
    val id: String,
    val name: String,
    val code: String?,
    val shortName: String?,
    val createdAt: String?,
    val totalReferenceItems: Long,
    val totalInventoryItems: Long,
    val ownedCount: Long,
    val wantedCount: Long,
)

fun org.edranor.omnix.database.Country_summary_view.toDomainModel(): CountrySummaryModel {
    return CountrySummaryModel(
        id = id,
        name = name,
        code = code,
        shortName = short_name,
        createdAt = created_at,
        totalReferenceItems = total_reference_items,
        totalInventoryItems = total_inventory_items,
        ownedCount = owned_count,
        wantedCount = wanted_count,
    )
}

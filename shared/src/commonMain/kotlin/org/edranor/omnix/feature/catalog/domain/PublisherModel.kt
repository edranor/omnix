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
 * Domain model representing a catalog publisher.
 *
 * @property id The unique identifier of the publisher.
 * @property code The short code of the publisher.
 * @property name The full display name of the publisher.
 */
@Serializable
data class PublisherModel(
    val id: String,
    val code: String,
    val name: String,
)

/**
 * Domain model representing aggregated collection statistics for a publisher/catalog.
 */
@Serializable
data class PublisherSummaryModel(
    val id: String,
    val code: String,
    val name: String,
    val totalReferenceItems: Long,
    val totalInventoryItems: Long,
    val ownedCount: Long,
    val wantedCount: Long,
)

fun org.edranor.omnix.database.Publisher_summary_view.toDomainModel(): PublisherSummaryModel {
    return PublisherSummaryModel(
        id = id,
        code = code,
        name = name,
        totalReferenceItems = total_reference_items,
        totalInventoryItems = total_inventory_items,
        ownedCount = owned_count,
        wantedCount = wanted_count,
    )
}

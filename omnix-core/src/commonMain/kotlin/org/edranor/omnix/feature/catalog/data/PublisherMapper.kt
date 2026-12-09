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

import org.edranor.omnix.database.Publisher_summary_view
import org.edranor.omnix.feature.catalog.domain.PublisherSummaryModel

/**
 * Converts a database Publisher_summary_view entity to a domain PublisherSummaryModel.
 */
fun Publisher_summary_view.toDomainModel(): PublisherSummaryModel {
    return PublisherSummaryModel(
        id = id,
        code = code,
        name = name,
        isPricingCatalog = is_pricing_catalog == 1L,
        defaultEditionYear = default_edition_year?.toInt(),
        totalReferenceItems = total_reference_items,
        totalInventoryItems = total_inventory_items,
        ownedCount = owned_count,
        wantedCount = wanted_count,
    )
}

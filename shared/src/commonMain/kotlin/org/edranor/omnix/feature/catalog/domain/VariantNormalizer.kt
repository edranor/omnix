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

import org.edranor.omnix.database.Reference_item_view

/**
 * Model representing an update to a reference item's variant root pointer.
 *
 * @property referenceItemId ID of the item being updated.
 * @property variantType The variant type (e.g. "MAJOR", "MINOR", "OVERPRINT").
 * @property rootDataSourceId Data source ID of the root item.
 * @property rootDataSourceItemId External item ID / reference of the root item.
 */
data class VariantRootUpdate(
    val referenceItemId: String,
    val variantType: String,
    val rootDataSourceId: String?,
    val rootDataSourceItemId: String?,
)

/**
 * Strategy interface for resolving and normalizing variant relationships across items.
 */
interface VariantNormalizer {
    /**
     * Inspects a collection of reference items and computes any required minor variant root updates.
     *
     * @param allItems The list of all reference items in the system.
     * @return List of [VariantRootUpdate] specifying the computed variant root linkages.
     */
    fun computeMinorVariantUpdates(allItems: List<Reference_item_view>): List<VariantRootUpdate>
}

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

package org.edranor.timbrix.feature.inventory.domain

import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel

/**
 * A combined model containing both the inventory item data and its associated reference item.
 */
data class InventoryItemDetailsModel(
    val inventoryItem: InventoryItemModel,
    override val referenceItem: ReferenceItemModel?,
) : org.edranor.timbrix.feature.catalog.domain.TableRowData {
    override val id: String get() = inventoryItem.id
    override val inventoryStatus: String? get() = inventoryItem.status.name
    override val purchasePrice: Double? get() = inventoryItem.purchasePrice
    override val acquisitionDate: String? get() = inventoryItem.acquisitionDate
    override val inventoryQuantity: Int? get() = inventoryItem.locationQuantities.sumOf { it.quantity }.takeIf { it > 0 }
    override val locationSummaries: String? get() =
        inventoryItem.locationQuantities.joinToString(", ") {
            it.locationName ?: it.locationId
        }.takeIf { it.isNotBlank() }
}

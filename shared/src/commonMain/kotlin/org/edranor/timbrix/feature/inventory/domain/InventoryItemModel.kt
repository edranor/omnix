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

import org.edranor.timbrix.database.Inventory_item

enum class InventoryStatus { OWNED, WANTED, SOLD, IN_TRANSIT }

data class InventoryItemLocationQuantityModel(
    val locationId: String,
    val locationName: String?,
    val quantity: Int,
)

data class InventoryItemModel(
    val id: String,
    val referenceItemId: String?,
    val conditionId: Long?,
    val status: InventoryStatus,
    val purchasePrice: Double?,
    val acquisitionDate: String?,
    val customAttributes: String,
    val locationQuantities: List<InventoryItemLocationQuantityModel> = emptyList(),
)

fun Inventory_item.toDomainModel(locationQuantities: List<InventoryItemLocationQuantityModel> = emptyList()): InventoryItemModel {
    return InventoryItemModel(
        id = this.id,
        referenceItemId = this.reference_item_id,
        conditionId = this.condition_id,
        status = runCatching { InventoryStatus.valueOf(this.status ?: "OWNED") }.getOrDefault(InventoryStatus.OWNED),
        purchasePrice = this.purchase_price,
        acquisitionDate = this.acquisition_date,
        customAttributes = this.custom_attributes ?: "{}",
        locationQuantities = locationQuantities,
    )
}

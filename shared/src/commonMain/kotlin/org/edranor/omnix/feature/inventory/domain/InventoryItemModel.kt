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

package org.edranor.omnix.feature.inventory.domain

import org.edranor.omnix.database.Inventory_item
import org.edranor.omnix.database.Inventory_item_view

enum class InventoryStatus { OWNED, WANTED, SOLD, TRADED, IN_TRANSIT }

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
    val conditionName: String? = null,
    val conditionCode: String? = null,
    val primaryImage: String? = null,
    val inventoryImage: String? = null,
    val inventoryImages: List<String> = emptyList(),
    val currentValue: Double? = null,
    val acquiredFrom: String? = null,
    val soldPrice: Double? = null,
    val soldDate: String? = null,
    val dispositionNotes: String? = null,
    val realizedGainLoss: Double? = null,
    val unrealizedGainLoss: Double? = null,
)

fun parseLocationsString(locationsString: String?): List<InventoryItemLocationQuantityModel> {
    if (locationsString.isNullOrBlank()) return emptyList()
    val parsed =
        locationsString.split("|||").mapNotNull { chunk ->
            val trimmed = chunk.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val parts = trimmed.split("::")
            if (parts.isEmpty()) return@mapNotNull null
            val locationId = parts[0]
            if (locationId.isBlank()) return@mapNotNull null
            val quantity = parts.last().toIntOrNull() ?: 1
            val locationName =
                if (parts.size > 2) {
                    parts.subList(1, parts.size - 1).joinToString("::").takeIf { it.isNotBlank() }
                } else if (parts.size == 2) {
                    val secondAsInt = parts[1].toIntOrNull()
                    if (secondAsInt != null) {
                        null
                    } else {
                        parts[1].takeIf { it.isNotBlank() }
                    }
                } else {
                    null
                }
            val actualQuantity =
                if (parts.size == 2 && parts[1].toIntOrNull() != null) {
                    parts[1].toInt()
                } else {
                    quantity
                }
            InventoryItemLocationQuantityModel(
                locationId = locationId,
                locationName = locationName,
                quantity = actualQuantity,
            )
        }

    if (parsed.size <= 1) return parsed
    return parsed.groupBy { it.locationId }.map { (locId, list) ->
        val name = list.firstNotNullOfOrNull { it.locationName }
        val totalQty = list.sumOf { it.quantity }
        InventoryItemLocationQuantityModel(
            locationId = locId,
            locationName = name,
            quantity = totalQty,
        )
    }
}

fun Inventory_item.toDomainModel(locationQuantities: List<InventoryItemLocationQuantityModel> = emptyList()): InventoryItemModel {
    val realized = if (this.sold_price != null && this.purchase_price != null) this.sold_price - this.purchase_price else null
    val unrealized = if (this.current_value != null && this.purchase_price != null) this.current_value - this.purchase_price else null
    return InventoryItemModel(
        id = this.id,
        referenceItemId = this.reference_item_id,
        conditionId = this.condition_id,
        status = runCatching { InventoryStatus.valueOf(this.status ?: "OWNED") }.getOrDefault(InventoryStatus.OWNED),
        purchasePrice = this.purchase_price,
        acquisitionDate = this.acquisition_date,
        customAttributes = this.custom_attributes ?: "{}",
        locationQuantities = locationQuantities,
        currentValue = this.current_value,
        acquiredFrom = this.acquired_from,
        soldPrice = this.sold_price,
        soldDate = this.sold_date,
        dispositionNotes = this.disposition_notes,
        realizedGainLoss = realized,
        unrealizedGainLoss = unrealized,
    )
}

fun Inventory_item_view.toDomainModel(): InventoryItemModel {
    return InventoryItemModel(
        id = this.id,
        referenceItemId = this.reference_item_id,
        conditionId = this.condition_id,
        status = runCatching { InventoryStatus.valueOf(this.status ?: "OWNED") }.getOrDefault(InventoryStatus.OWNED),
        purchasePrice = this.purchase_price,
        acquisitionDate = this.acquisition_date,
        customAttributes = this.custom_attributes ?: "{}",
        locationQuantities = parseLocationsString(this.locations_string),
        conditionName = this.condition_description ?: this.condition_code,
        conditionCode = this.condition_code,
        primaryImage = this.primary_image_path,
        inventoryImage = this.inventory_image_path,
        inventoryImages = this.all_inventory_images_string?.split("|||")?.filter { it.isNotBlank() } ?: emptyList(),
        currentValue = this.current_value,
        acquiredFrom = this.acquired_from,
        soldPrice = this.sold_price,
        soldDate = this.sold_date,
        dispositionNotes = this.disposition_notes,
        realizedGainLoss = this.realized_gain_loss,
        unrealizedGainLoss = this.unrealized_gain_loss,
    )
}

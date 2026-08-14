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

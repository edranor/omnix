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

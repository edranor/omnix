package org.edranor.timbrix.feature.catalog.domain

/**
 * Interface representing a row of data that can be displayed in the generic Table/Card views.
 */
interface TableRowData {
    val id: String
    val referenceItem: ReferenceItemModel?
    
    // Optional Inventory Fields
    val inventoryStatus: String? get() = null
    val purchasePrice: Double? get() = null
    val acquisitionDate: String? get() = null
    val inventoryQuantity: Int? get() = null
    val locationSummaries: String? get() = null
}

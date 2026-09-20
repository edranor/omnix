package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable

/**
 * Summary information representing allocated physical inventory for a catalog reference item.
 *
 * @property id Unique identifier of the inventory item.
 * @property conditionCode Short code of the item condition grade.
 * @property conditionName Full name or description of the item condition grade.
 * @property status Current inventory status string (e.g. OWNED, FOR_SALE).
 * @property purchasePrice Purchase price paid for this inventory item.
 * @property acquisitionDate Date when the item was acquired.
 * @property locationName Storage location name where this item is kept.
 * @property quantity Quantity of items at this location.
 * @property primaryImageHash Hash of the primary image for the inventory item, if any.
 * @property imageCount Number of photos attached to this inventory item.
 * @property customAttributes Raw JSON string representing category-specific custom attributes.
 * @property currentValue Estimated or replacement value of the inventory item.
 * @property acquiredFrom Acquisition source or vendor.
 * @property soldPrice Realized sold price or trade credit.
 * @property soldDate Date of sale or trade disposition.
 * @property dispositionNotes Buyer or trade details notes.
 * @property realizedGainLoss Realized profit or loss upon disposition.
 * @property unrealizedGainLoss Unrealized equity appreciation or loss.
 */
@Serializable
data class InventorySummaryModel(
    val id: String,
    val conditionCode: String? = null,
    val conditionName: String? = null,
    val status: String? = null,
    val purchasePrice: Double? = null,
    val acquisitionDate: String? = null,
    val locationName: String? = null,
    val quantity: Double? = null,
    val primaryImageHash: String? = null,
    val imageCount: Long = 0L,
    val customAttributes: String? = null,
    val currentValue: Double? = null,
    val acquiredFrom: String? = null,
    val soldPrice: Double? = null,
    val soldDate: String? = null,
    val dispositionNotes: String? = null,
    val realizedGainLoss: Double? = null,
    val unrealizedGainLoss: Double? = null,
)

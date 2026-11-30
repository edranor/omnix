package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable

/**
 * Summary information representing allocated physical inventory for a catalog reference item.
 *
 * @property id Unique identifier of the inventory item.
 * @property conditionCode Short code of the item condition grade.
 * @property conditionName Full name or description of the item condition grade.
 * @property status Current inventory status string (e.g. OWNED, FOR_SALE).
 * @property locationName Storage location name where this item is kept.
 * @property quantity Quantity of items at this location.
 * @property primaryImageHash Hash of the primary image for the inventory item, if any.
 * @property imageCount Number of photos attached to this inventory item.
 * @property customAttributes Raw JSON string representing category-specific custom attributes.
 * @property acquisitionDate Date when the item was acquired.
 * @property acquiredFrom Source or vendor from which the item was acquired.
 * @property soldDate Date when the item was sold or traded.
 * @property soldTo Buyer or recipient when the item was sold or traded.
 * @property dispositionNotes Notes detailing the disposal or sale.
 * @property financialDetails Financial and monetary details for this inventory item.
 * @property certification Certification and grading details for this inventory item.
 * @property sku Read-only storefront/BackOffice SKU linked to this inventory item, if assigned.
 */
@Serializable
data class InventorySummaryModel(
    val id: String,
    val conditionCode: String? = null,
    val conditionName: String? = null,
    val status: String? = null,
    val locationName: String? = null,
    val quantity: Double? = null,
    val primaryImageHash: String? = null,
    val imageCount: Long = 0L,
    val customAttributes: String? = null,
    val acquisitionDate: String? = null,
    val acquiredFrom: String? = null,
    val soldDate: String? = null,
    val soldTo: String? = null,
    val dispositionNotes: String? = null,
    val financialDetails: FinancialDetails? = null,
    val certification: CertificationDetails? = null,
    val sku: String? = null,
) {
    val purchasePrice: Double? get() = financialDetails?.purchasePrice
    val currentValue: Double? get() = financialDetails?.currentValue
    val soldPrice: Double? get() = financialDetails?.soldPrice
    val realizedGainLoss: Double? get() = financialDetails?.realizedGainLoss
    val unrealizedGainLoss: Double? get() = financialDetails?.unrealizedGainLoss
    val currency: String? get() = financialDetails?.currency
    val costAdditional: Double? get() = financialDetails?.costAdditional
    val originalPurchasePrice: Double? get() = financialDetails?.originalPurchasePrice
    val originalCurrency: String? get() = financialDetails?.originalCurrency

    val certService: String? get() = certification?.service
    val certNumber: String? get() = certification?.certNumber
    val certGrade: String? get() = certification?.grade
    val certUrl: String? get() = certification?.url

    constructor(
        id: String,
        conditionCode: String? = null,
        conditionName: String? = null,
        status: String? = null,
        purchasePrice: Double? = null,
        acquisitionDate: String? = null,
        locationName: String? = null,
        quantity: Double? = null,
        primaryImageHash: String? = null,
        imageCount: Long = 0L,
        customAttributes: String? = null,
        currentValue: Double? = null,
        acquiredFrom: String? = null,
        soldPrice: Double? = null,
        soldDate: String? = null,
        dispositionNotes: String? = null,
        realizedGainLoss: Double? = null,
        unrealizedGainLoss: Double? = null,
        financialDetails: FinancialDetails? =
            buildSummaryFinancialDetails(
                purchasePrice,
                currentValue,
                soldPrice,
                realizedGainLoss,
                unrealizedGainLoss,
            ),
        certification: CertificationDetails? = null,
    ) : this(
        id = id,
        conditionCode = conditionCode,
        conditionName = conditionName,
        status = status,
        locationName = locationName,
        quantity = quantity,
        primaryImageHash = primaryImageHash,
        imageCount = imageCount,
        customAttributes = customAttributes,
        acquisitionDate = acquisitionDate,
        acquiredFrom = acquiredFrom,
        soldDate = soldDate,
        soldTo = null,
        dispositionNotes = dispositionNotes,
        financialDetails = financialDetails,
        certification = certification,
    )
}

private fun buildSummaryFinancialDetails(
    purchasePrice: Double?,
    currentValue: Double?,
    soldPrice: Double?,
    realizedGainLoss: Double?,
    unrealizedGainLoss: Double?,
): FinancialDetails? {
    val hasFinancials =
        listOf(
            purchasePrice,
            currentValue,
            soldPrice,
            realizedGainLoss,
            unrealizedGainLoss,
        ).any { it != null }
    return if (hasFinancials) {
        FinancialDetails(
            purchasePrice = purchasePrice,
            currentValue = currentValue,
            soldPrice = soldPrice,
            realizedGainLoss = realizedGainLoss,
            unrealizedGainLoss = unrealizedGainLoss,
        )
    } else {
        null
    }
}

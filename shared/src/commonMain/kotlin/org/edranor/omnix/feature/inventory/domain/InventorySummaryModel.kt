package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable
import org.edranor.omnix.database.GetInventorySummaryForReferenceItem

@Serializable
data class InventorySummaryModel(
    val id: String,
    val conditionCode: String?,
    val status: String?,
    val purchasePrice: Double?,
    val acquisitionDate: String?,
    val locationName: String?,
    val quantity: Double?,
)

fun GetInventorySummaryForReferenceItem.toDomainModel(): InventorySummaryModel {
    return InventorySummaryModel(
        id = id,
        conditionCode = condition_code,
        status = status,
        purchasePrice = purchase_price,
        acquisitionDate = acquisition_date,
        locationName = location_name,
        quantity = quantity?.toDouble(),
    )
}

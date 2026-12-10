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

import kotlinx.serialization.Serializable
import org.edranor.omnix.feature.catalog.domain.parseDateToNum

enum class InventoryStatus { OWNED, WANTED, SOLD, TRADED, IN_TRANSIT, FOR_SALE, DISPOSAL, FOR_SALE_INVALID, RESERVED }

/**
 * Physical unit format of an inventory specimen (distinguishing intact multiples such as blocks,
 * plate blocks, sheets, or coin rolls from separate loose duplicate copies counted by `quantity`).
 */
@Serializable
enum class SpecimenFormat(
    val displayLabel: String,
    val defaultUnits: Int,
    val defaultMultiplier: Double,
) {
    SINGLE("Single", 1, 1.0),
    PAIR("Pair", 2, 1.0),
    STRIP("Strip", 3, 1.05),
    BLOCK("Block of 4", 4, 1.1),
    PLATE_BLOCK("Plate / Cylinder Block", 4, 1.25),
    BOOKLET_PANE("Booklet Pane", 6, 1.15),
    FULL_SHEET("Full Sheet / Sheetlet", 10, 1.2),
    COIN_ROLL("Coin Roll", 20, 1.0),
    LOT_PACKET("Lot / Packet", 1, 1.0),
    ;

    companion object {
        /** Resolves a [SpecimenFormat] from its persisted code, defaulting to [SINGLE]. */
        fun fromCode(code: String?): SpecimenFormat {
            if (code.isNullOrBlank()) return SINGLE
            return entries.firstOrNull { it.name.equals(code.trim(), ignoreCase = true) } ?: SINGLE
        }
    }
}

data class InventoryItemLocationQuantityModel(
    val locationId: String,
    val locationName: String?,
    val quantity: Int,
)

/**
 * Financial metrics and monetary details for an inventory item.
 */
@Serializable
data class FinancialDetails(
    val currency: String = "USD",
    val purchasePrice: Double? = null,
    val originalPurchasePrice: Double? = null,
    val originalCurrency: String? = null,
    val costAdditional: Double? = 0.0,
    val currentValue: Double? = null,
    val replacementValue: Double? = null,
    val soldPrice: Double? = null,
    val realizedGainLoss: Double? = null,
    val unrealizedGainLoss: Double? = null,
    val valuationBasis: String = "MANUAL",
    val valuationReviewedAt: String? = null,
    val valuationLocked: Boolean = false,
    val specimenFormat: String = SpecimenFormat.SINGLE.name,
    val unitsPerSpecimen: Int = 1,
    val formatMultiplier: Double = 1.0,
)

/**
 * Third-party certification and grading details for an inventory item.
 */
@Serializable
data class CertificationDetails(
    val service: String,
    val certNumber: String,
    val grade: String? = null,
    val url: String? = null,
)

data class InventoryItemModel(
    val id: String,
    val referenceItemId: String?,
    val conditionId: Long?,
    val status: InventoryStatus,
    val customAttributes: String,
    val locationQuantities: List<InventoryItemLocationQuantityModel> = emptyList(),
    val conditionName: String? = null,
    val conditionCode: String? = null,
    val primaryImage: String? = null,
    val inventoryImage: String? = null,
    val inventoryImages: List<String> = emptyList(),
    val acquisitionDate: String? = null,
    val acquisitionDateNum: Long? = null,
    val acquiredFrom: String? = null,
    val soldDate: String? = null,
    val soldDateNum: Long? = null,
    val soldTo: String? = null,
    val dispositionNotes: String? = null,
    val financialDetails: FinancialDetails? = null,
    val certification: CertificationDetails? = null,
    val lotId: String? = null,
    val lotName: String? = null,
    val lotType: String? = null,
    val sku: String? = null,
) {
    val purchasePrice: Double? get() = financialDetails?.purchasePrice
    val currentValue: Double? get() = financialDetails?.currentValue
    val replacementValue: Double? get() = financialDetails?.replacementValue
    val soldPrice: Double? get() = financialDetails?.soldPrice
    val realizedGainLoss: Double? get() = financialDetails?.realizedGainLoss
    val unrealizedGainLoss: Double? get() = financialDetails?.unrealizedGainLoss
    val currency: String? get() = financialDetails?.currency
    val costAdditional: Double? get() = financialDetails?.costAdditional
    val originalPurchasePrice: Double? get() = financialDetails?.originalPurchasePrice
    val originalCurrency: String? get() = financialDetails?.originalCurrency
    val valuationBasis: String get() = financialDetails?.valuationBasis ?: "MANUAL"
    val valuationReviewedAt: String? get() = financialDetails?.valuationReviewedAt
    val valuationLocked: Boolean get() = financialDetails?.valuationLocked ?: false
    val specimenFormat: String get() = financialDetails?.specimenFormat ?: SpecimenFormat.SINGLE.name
    val unitsPerSpecimen: Int get() = (financialDetails?.unitsPerSpecimen ?: 1).coerceAtLeast(1)
    val formatMultiplier: Double get() = (financialDetails?.formatMultiplier ?: 1.0).coerceAtLeast(0.0)

    constructor(
        id: String,
        referenceItemId: String?,
        conditionId: Long?,
        status: InventoryStatus,
        purchasePrice: Double?,
        acquisitionDate: String?,
        customAttributes: String,
        locationQuantities: List<InventoryItemLocationQuantityModel> = emptyList(),
        conditionName: String? = null,
        conditionCode: String? = null,
        primaryImage: String? = null,
        inventoryImage: String? = null,
        inventoryImages: List<String> = emptyList(),
        currentValue: Double? = null,
        acquiredFrom: String? = null,
        soldPrice: Double? = null,
        soldDate: String? = null,
        dispositionNotes: String? = null,
        realizedGainLoss: Double? = null,
        unrealizedGainLoss: Double? = null,
        financialDetails: FinancialDetails? =
            buildItemFinancialDetails(
                purchasePrice,
                currentValue,
                soldPrice,
                realizedGainLoss,
                unrealizedGainLoss,
            ),
        certification: CertificationDetails? = null,
    ) : this(
        id = id,
        referenceItemId = referenceItemId,
        conditionId = conditionId,
        status = status,
        customAttributes = customAttributes,
        locationQuantities = locationQuantities,
        conditionName = conditionName,
        conditionCode = conditionCode,
        primaryImage = primaryImage,
        inventoryImage = inventoryImage,
        inventoryImages = inventoryImages,
        acquisitionDate = acquisitionDate,
        acquisitionDateNum = parseDateToNum(acquisitionDate),
        acquiredFrom = acquiredFrom,
        soldDate = soldDate,
        soldDateNum = parseDateToNum(soldDate),
        soldTo = null,
        dispositionNotes = dispositionNotes,
        financialDetails = financialDetails,
        certification = certification,
    )
}

private fun buildItemFinancialDetails(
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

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

/**
 * Classification of how an acquisition lot or grouping was obtained.
 */
@Serializable
enum class LotType {
    SET,
    AUCTION,
    DEALER,
    ESTATE,
    GIFT,
    OTHER,
    ;

    companion object {
        /**
         * Resolves a [LotType] from its string name, defaulting to [SET] if null or unrecognized.
         */
        fun fromString(value: String?): LotType = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SET
    }
}

/**
 * Method used to allocate lump-sum acquisition costs across individual lot items.
 */
@Serializable
enum class LotAllocationMethod {
    CATALOG_RATIO,
    EQUAL_SPLIT,
    MANUAL,
    ;

    companion object {
        /**
         * Resolves a [LotAllocationMethod] from its string name, defaulting to [CATALOG_RATIO] if null or unrecognized.
         */
        fun fromString(value: String?): LotAllocationMethod =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CATALOG_RATIO
    }
}

/**
 * Domain entity representing an acquisition lot, dealer parcel, auction lot, or set acquisition.
 *
 * @property id Unique identifier of the lot.
 * @property name Human-readable label or lot title (e.g. "Spink Lot 1102 - Cape Triangles").
 * @property lotType Classification of how the group was acquired (SET, AUCTION, DEALER, etc.).
 * @property seller Vendor, auction house, collector, or provenance source.
 * @property acquisitionDate Formatted acquisition date string (YYYY-MM-DD).
 * @property acquisitionDateNum Numeric acquisition date (YYYYMMDD) for sorting.
 * @property totalCost Lump-sum purchase price paid for the entire lot.
 * @property costAdditional Additional fees such as buyer's premium, shipping, or taxes.
 * @property currency Three-letter currency code (defaults to USD).
 * @property allocationMethod Strategy used to distribute total lot cost across individual items.
 * @property catalogSetId Optional link to an abstract catalog set if acquired as a complete set.
 * @property catalogSetName Optional display name of the linked catalog set.
 * @property notes Provenance details, invoice numbers, condition remarks.
 * @property createdAt Timestamp when lot was entered into the database.
 * @property itemsCount Total number of items linked to this lot.
 * @property ownedCount Count of items currently owned.
 * @property soldCount Count of items disposed/sold.
 * @property forSaleCount Count of items currently listed for sale.
 * @property totalAllocatedCost Sum of purchase prices + additional costs allocated across items.
 * @property totalRealizedProceeds Total realized sales proceeds for items sold from this lot.
 * @property totalCurrentValue Total current market valuation of items in this lot.
 */
@Serializable
data class InventoryLotModel(
    val id: String,
    val name: String,
    val lotType: LotType = LotType.SET,
    val seller: String? = null,
    val acquisitionDate: String? = null,
    val acquisitionDateNum: Long? = parseDateToNum(acquisitionDate),
    val totalCost: Double = 0.0,
    val costAdditional: Double? = 0.0,
    val currency: String = "USD",
    val allocationMethod: LotAllocationMethod = LotAllocationMethod.CATALOG_RATIO,
    val catalogSetId: String? = null,
    val catalogSetName: String? = null,
    val notes: String? = null,
    val createdAt: String? = null,
    val itemsCount: Long = 0L,
    val ownedCount: Long = 0L,
    val soldCount: Long = 0L,
    val forSaleCount: Long = 0L,
    val totalAllocatedCost: Double = 0.0,
    val totalRealizedProceeds: Double = 0.0,
    val totalCurrentValue: Double = 0.0,
)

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

package org.edranor.omnix.companion.domain

import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel

/**
 * Status of ownership for a catalog reference item within the mobile companion.
 */
enum class CompanionOwnershipStatus {
    /** Item is present in inventory with status OWNED. */
    OWNED,

    /** Item is marked for sale / disposal. */
    FOR_SALE,

    /** Item is present in inventory with status WANTED. */
    WANTED,

    /** Item has been sold or disposed of. */
    SOLD,

    /** Item is not present in inventory. */
    NOT_OWNED,
}

/**
 * Summarized ownership details for an item in the mobile companion.
 *
 * @property status Current ownership status.
 * @property quantity Total number of owned copies.
 * @property condition Description or code of the condition grade of the primary owned copy.
 * @property totalCost Combined purchase price of owned copies if recorded.
 * @property soldPrice Realized sale price if item has been sold.
 * @property soldDate Date of disposition if recorded.
 * @property soldTo Counterparty or buyer if recorded.
 */
data class CompanionOwnershipInfo(
    val status: CompanionOwnershipStatus,
    val quantity: Int = 0,
    val condition: String? = null,
    val totalCost: Double? = null,
    val soldPrice: Double? = null,
    val soldDate: String? = null,
    val soldTo: String? = null,
)

/**
 * Resolves [CompanionOwnershipInfo] from a list of [InventorySummaryModel] records.
 *
 * @param summaries The list of inventory summary records for a reference item.
 * @return Computed [CompanionOwnershipInfo].
 */
fun resolveOwnershipInfo(summaries: List<InventorySummaryModel>): CompanionOwnershipInfo {
    val owned = summaries.filter { it.status.equals("OWNED", ignoreCase = true) }
    val forSale = summaries.filter { it.status.equals("FOR_SALE", ignoreCase = true) || it.status.equals("DISPOSAL", ignoreCase = true) }
    val wanted = summaries.filter { it.status.equals("WANTED", ignoreCase = true) }
    val sold = summaries.filter { it.status.equals("SOLD", ignoreCase = true) }

    return when {
        owned.isNotEmpty() -> {
            val totalQty = owned.sumOf { (it.quantity ?: 1.0).toInt() }.coerceAtLeast(1)
            val condition = owned.mapNotNull { it.conditionCode ?: it.conditionName }.firstOrNull()
            val totalCost = owned.mapNotNull { it.purchasePrice }.takeIf { it.isNotEmpty() }?.sum()
            CompanionOwnershipInfo(
                status = CompanionOwnershipStatus.OWNED,
                quantity = totalQty,
                condition = condition,
                totalCost = totalCost,
            )
        }
        forSale.isNotEmpty() -> {
            val totalQty = forSale.sumOf { (it.quantity ?: 1.0).toInt() }.coerceAtLeast(1)
            val condition = forSale.mapNotNull { it.conditionCode ?: it.conditionName }.firstOrNull()
            val totalCost = forSale.mapNotNull { it.purchasePrice }.takeIf { it.isNotEmpty() }?.sum()
            CompanionOwnershipInfo(
                status = CompanionOwnershipStatus.FOR_SALE,
                quantity = totalQty,
                condition = condition,
                totalCost = totalCost,
            )
        }
        wanted.isNotEmpty() -> {
            CompanionOwnershipInfo(
                status = CompanionOwnershipStatus.WANTED,
                quantity = wanted.sumOf { (it.quantity ?: 1.0).toInt() }.coerceAtLeast(1),
            )
        }
        sold.isNotEmpty() -> {
            val primarySold = sold.first()
            CompanionOwnershipInfo(
                status = CompanionOwnershipStatus.SOLD,
                quantity = sold.sumOf { (it.quantity ?: 1.0).toInt() }.coerceAtLeast(1),
                soldPrice = primarySold.soldPrice,
                soldDate = primarySold.soldDate,
                soldTo = primarySold.soldTo,
            )
        }
        else -> {
            CompanionOwnershipInfo(
                status = CompanionOwnershipStatus.NOT_OWNED,
            )
        }
    }
}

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

package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.presentation.BulkAddToInventoryOptions
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository

/**
 * Use case coordinating bulk additions of catalog reference items to the physical inventory or wishlist.
 *
 * @param repository Repository for searching reference items.
 * @param inventoryRepository Repository for inserting physical inventory items.
 */
class BulkInventoryOperationsUseCase(
    private val repository: ReferenceItemsRepository,
    private val inventoryRepository: InventoryRepository,
) {
    /**
     * Adds all catalog items matching the search query in the category to physical inventory.
     *
     * @param categoryId Scope category ID.
     * @param query Search filter query.
     * @param options Pricing, condition, status, and location options.
     * @return Number of items added.
     */
    suspend fun bulkAddToInventory(
        categoryId: String,
        query: String,
        options: BulkAddToInventoryOptions,
    ): Int {
        val allItems = repository.searchReferenceItemsPaged(query, Long.MAX_VALUE, 0, categoryId).firstOrNull() ?: emptyList()
        if (allItems.isEmpty()) return 0

        val inventoryItems =
            allItems.map { refItem ->
                val hasFinancials =
                    listOf(
                        options.purchasePrice,
                        options.currentValue,
                    ).any { it != null }
                val financialDetails =
                    if (hasFinancials) {
                        FinancialDetails(
                            purchasePrice = options.purchasePrice,
                            currentValue = options.currentValue,
                        )
                    } else {
                        null
                    }

                val acqDate = options.acquisitionDate?.takeIf { it.isNotBlank() }
                val acqFrom = options.acquiredFrom?.takeIf { it.isNotBlank() }

                InventoryItemModel(
                    id = "inv_" + generateUuidString(),
                    referenceItemId = refItem.id,
                    conditionId = options.conditionId,
                    status = options.status,
                    customAttributes = "{}",
                    locationQuantities =
                        if (!options.locationId.isNullOrBlank()) {
                            listOf(
                                InventoryItemLocationQuantityModel(
                                    locationId = options.locationId,
                                    locationName = null,
                                    quantity = options.quantity.coerceAtLeast(1),
                                ),
                            )
                        } else {
                            emptyList()
                        },
                    acquisitionDate = acqDate,
                    acquisitionDateNum = parseDateToNum(acqDate),
                    acquiredFrom = acqFrom,
                    financialDetails = financialDetails,
                )
            }
        inventoryRepository.insertInventoryItems(inventoryItems)
        return inventoryItems.size
    }

    /**
     * Adds all catalog items matching the search query in the category to the wishlist.
     *
     * @param categoryId Scope category ID.
     * @param query Search filter query.
     * @return Number of items added to wishlist.
     */
    suspend fun bulkAddToWishlist(
        categoryId: String,
        query: String,
    ): Int {
        val allItems = repository.searchReferenceItemsPaged(query, Long.MAX_VALUE, 0, categoryId).firstOrNull() ?: emptyList()
        if (allItems.isEmpty()) return 0

        val inventoryItems =
            allItems.map { refItem ->
                InventoryItemModel(
                    id = "inv_" + generateUuidString(),
                    referenceItemId = refItem.id,
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            }
        inventoryRepository.insertInventoryItems(inventoryItems)
        return inventoryItems.size
    }
}

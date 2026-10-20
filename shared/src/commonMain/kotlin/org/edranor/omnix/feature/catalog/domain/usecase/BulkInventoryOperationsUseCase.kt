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
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.presentation.BulkAddToInventoryOptions
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LotAllocationItemInput
import org.edranor.omnix.feature.inventory.domain.LotValuationEngine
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

        val lot = if (options.isLumpSumLot) createLumpSumLot(options).also { inventoryRepository.insertInventoryLot(it) } else null
        val allocations = lot?.let { computeAllocations(it, allItems, options) }

        val inventoryItems =
            allItems.map { refItem ->
                buildInventoryItem(refItem, lot, allocations?.get(refItem.id), options)
            }
        inventoryRepository.insertInventoryItems(inventoryItems)
        return inventoryItems.size
    }

    private fun createLumpSumLot(options: BulkAddToInventoryOptions): InventoryLotModel {
        val acqDate = options.acquisitionDate?.takeIf { it.isNotBlank() }
        return InventoryLotModel(
            id = generateUuidString(),
            name = options.lotName?.takeIf { it.isNotBlank() } ?: "Bulk Lot ${getCurrentIsoDate()}",
            lotType = options.lotType,
            seller = options.acquiredFrom?.takeIf { it.isNotBlank() },
            acquisitionDate = acqDate,
            acquisitionDateNum = parseDateToNum(acqDate),
            totalCost = options.purchasePrice ?: 0.0,
            costAdditional = options.additionalCost ?: 0.0,
            currency = "USD",
            allocationMethod = options.allocationMethod,
        )
    }

    private fun computeAllocations(
        lot: InventoryLotModel,
        allItems: List<ReferenceItemModel>,
        options: BulkAddToInventoryOptions,
    ): Map<String, org.edranor.omnix.feature.inventory.domain.LotAllocationResult> {
        val inputItems =
            allItems.map { refItem ->
                val catPrice =
                    refItem.details["CatalogPrice"]?.toDoubleOrNull()
                        ?: refItem.details["Price"]?.toDoubleOrNull()
                LotAllocationItemInput(
                    id = refItem.id,
                    title = refItem.title,
                    catalogCode = refItem.catalogCode,
                    catalogPrice = catPrice,
                    faceValue = refItem.faceValueNum,
                )
            }
        return LotValuationEngine.allocateAcquisitionCost(
            totalCost = lot.totalCost ?: 0.0,
            costAdditional = lot.costAdditional ?: 0.0,
            items = inputItems,
            method = options.allocationMethod,
        ).associateBy { it.itemId }
    }

    private fun buildInventoryItem(
        refItem: ReferenceItemModel,
        lot: InventoryLotModel?,
        alloc: org.edranor.omnix.feature.inventory.domain.LotAllocationResult?,
        options: BulkAddToInventoryOptions,
    ): InventoryItemModel {
        val financialDetails =
            if (alloc != null) {
                FinancialDetails(
                    purchasePrice = alloc.allocatedPurchasePrice,
                    costAdditional = alloc.allocatedAdditionalCost,
                    currentValue = options.currentValue,
                )
            } else {
                val hasFinancials = listOf(options.purchasePrice, options.currentValue).any { it != null }
                if (hasFinancials) {
                    FinancialDetails(purchasePrice = options.purchasePrice, currentValue = options.currentValue)
                } else {
                    null
                }
            }

        val acqDate = options.acquisitionDate?.takeIf { it.isNotBlank() }
        val acqFrom = options.acquiredFrom?.takeIf { it.isNotBlank() }

        return InventoryItemModel(
            id = "inv_" + generateUuidString(),
            lotId = lot?.id,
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

    /**
     * Directly acquires a set or multi-item lot, persisting the [InventoryLotModel] and batch-inserting
     * inventory items with pro-rata allocated purchase prices and additional costs.
     *
     * @param lot Domain entity representing the parent set/lot acquisition.
     * @param itemAllocations Calculated cost basis allocations for each item.
     * @param conditionId Optional condition grade assigned across all items.
     * @param locationId Optional storage location identifier.
     * @param status Inventory status (defaults to [InventoryStatus.OWNED]).
     * @param quantity Quantity per item (default 1).
     * @return Number of physical inventory items created.
     */
    suspend fun bulkAcquireSet(
        lot: InventoryLotModel,
        itemAllocations: List<org.edranor.omnix.feature.inventory.domain.LotAllocationResult>,
        conditionId: Long? = null,
        locationId: String? = null,
        status: InventoryStatus = InventoryStatus.OWNED,
        quantity: Int = 1,
    ): Int {
        inventoryRepository.insertInventoryLot(lot)
        val inventoryItems =
            itemAllocations.map { alloc ->
                InventoryItemModel(
                    id = "inv_" + generateUuidString(),
                    lotId = lot.id,
                    referenceItemId = alloc.itemId,
                    conditionId = conditionId,
                    status = status,
                    customAttributes = "{}",
                    locationQuantities =
                        if (!locationId.isNullOrBlank()) {
                            listOf(
                                InventoryItemLocationQuantityModel(
                                    locationId = locationId,
                                    locationName = null,
                                    quantity = quantity.coerceAtLeast(1),
                                ),
                            )
                        } else {
                            emptyList()
                        },
                    acquisitionDate = lot.acquisitionDate,
                    acquisitionDateNum = lot.acquisitionDateNum,
                    acquiredFrom = lot.seller,
                    financialDetails =
                        FinancialDetails(
                            currency = lot.currency,
                            purchasePrice = alloc.allocatedPurchasePrice,
                            costAdditional = alloc.allocatedAdditionalCost,
                        ),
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

        val existingWantedRefIds =
            inventoryRepository.getAllInventoryItems().firstOrNull()
                ?.filter { it.status == InventoryStatus.WANTED }
                ?.map { it.referenceItemId }
                ?.toSet() ?: emptySet()

        val itemsToAdd = allItems.filter { it.id !in existingWantedRefIds }
        if (itemsToAdd.isEmpty()) return 0

        val inventoryItems =
            itemsToAdd.map { refItem ->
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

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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.presentation.BulkAddToInventoryOptions
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BulkInventoryOperationsUseCaseTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var useCase: BulkInventoryOperationsUseCase
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        inventoryRepository = InventoryRepository(database, dispatcher = testDispatcher, driver = driver)
        useCase = BulkInventoryOperationsUseCase(repository, inventoryRepository)

        database.collectiblesQueries.insertCategory("cat_bulk", "code_bulk", "Bulk Cat", "[]", "[]", null)
    }

    @Test
    fun testBulkAddToInventory_insertsItemsWithCorrectStatusAndOptions() =
        runTest(testDispatcher) {
            val item1 =
                ReferenceItemModel(
                    id = "item_1",
                    categoryId = CategoryId("cat_bulk"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val item2 = item1.copy(id = "item_2", title = "Item 2")
            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)

            val options =
                BulkAddToInventoryOptions(
                    locationId = "loc_1",
                    status = InventoryStatus.OWNED,
                    purchasePrice = 15.5,
                    currentValue = 20.0,
                    acquiredFrom = "Auction House",
                )
            val count = useCase.bulkAddToInventory("cat_bulk", "", options)
            assertEquals(2, count)

            val invItems = inventoryRepository.getAllInventoryItems().first()
            assertEquals(2, invItems.size)
            assertEquals(InventoryStatus.OWNED, invItems[0].status)
            assertEquals(15.5, invItems[0].purchasePrice)
            assertEquals("Auction House", invItems[0].acquiredFrom)
        }

    @Test
    fun testBulkAddToWishlist_insertsItemsWithWantedStatus() =
        runTest(testDispatcher) {
            val item1 =
                ReferenceItemModel(
                    id = "item_w1",
                    categoryId = CategoryId("cat_bulk"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Wishlist Item",
                    issueYear = 2021, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            repository.insertReferenceItem(item1)

            val count = useCase.bulkAddToWishlist("cat_bulk", "")
            assertEquals(1, count)

            val invItems = inventoryRepository.getAllInventoryItems().first()
            assertEquals(1, invItems.size)
            assertEquals(InventoryStatus.WANTED, invItems[0].status)
            assertEquals("item_w1", invItems[0].referenceItemId)

            // Re-adding should deduplicate and return 0
            val secondCount = useCase.bulkAddToWishlist("cat_bulk", "")
            assertEquals(0, secondCount)
            val invItemsAfter = inventoryRepository.getAllInventoryItems().first()
            assertEquals(1, invItemsAfter.size)
        }

    @Test
    fun testBulkAddToInventory_lumpSumLot_allocatesProRataAndCreatesLot() =
        runTest(testDispatcher) {
            val item1 =
                ReferenceItemModel(
                    id = "item_lot_1",
                    categoryId = CategoryId("cat_bulk"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Stamp 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null,
                    details = mapOf("Price" to "100.0"),
                )
            val item2 =
                ReferenceItemModel(
                    id = "item_lot_2",
                    categoryId = CategoryId("cat_bulk"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Stamp 2",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null,
                    details = mapOf("Price" to "300.0"),
                )
            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)

            val options =
                BulkAddToInventoryOptions(
                    locationId = "loc_1",
                    status = InventoryStatus.OWNED,
                    purchasePrice = 200.0,
                    additionalCost = 20.0,
                    isLumpSumLot = true,
                    lotName = "Auction Lot 42",
                    acquiredFrom = "Spink",
                    allocationMethod = org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.CATALOG_RATIO,
                )
            val count = useCase.bulkAddToInventory("cat_bulk", "", options)
            assertEquals(2, count)

            val allLots = inventoryRepository.getAllInventoryLots().first()
            assertEquals(1, allLots.size)
            val lot = allLots[0]
            assertEquals("Auction Lot 42", lot.name)
            assertEquals(200.0, lot.totalCost)
            assertEquals(20.0, lot.costAdditional)

            val invItems = inventoryRepository.getAllInventoryItems().first().filter { it.lotId == lot.id }
            assertEquals(2, invItems.size)
            val item1Inv = invItems.first { it.referenceItemId == "item_lot_1" }
            val item2Inv = invItems.first { it.referenceItemId == "item_lot_2" }

            // Item 1 has 100/(100+300) = 25% share -> 200 * 0.25 = 50.0 purchase, 20 * 0.25 = 5.0 fee
            assertEquals(50.0, item1Inv.purchasePrice)
            assertEquals(5.0, item1Inv.costAdditional)

            // Item 2 has 300/(100+300) = 75% share -> 200 * 0.75 = 150.0 purchase, 20 * 0.75 = 15.0 fee
            assertEquals(150.0, item2Inv.purchasePrice)
            assertEquals(15.0, item2Inv.costAdditional)
        }

    @Test
    fun testBulkAcquireSet_createsLotAndAllocatedItems() =
        runTest(testDispatcher) {
            val lot =
                org.edranor.omnix.feature.inventory.domain.InventoryLotModel(
                    id = "lot_set_100",
                    name = "1935 Jubilee Complete",
                    lotType = org.edranor.omnix.feature.inventory.domain.LotType.SET,
                    seller = "Stanley Gibbons",
                    totalCost = 120.0,
                    costAdditional = 10.0,
                    catalogSetId = "set_jubilee",
                )
            val allocations =
                listOf(
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "jub_1",
                        allocatedPurchasePrice = 30.0,
                        allocatedAdditionalCost = 2.5,
                        totalCostBasis = 32.5,
                    ),
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "jub_2",
                        allocatedPurchasePrice = 90.0,
                        allocatedAdditionalCost = 7.5,
                        totalCostBasis = 97.5,
                    ),
                )
            val count = useCase.bulkAcquireSet(lot, allocations, locationId = "loc_album", conditionId = null)
            assertEquals(2, count)

            val lots = inventoryRepository.getAllInventoryLots().first()
            assertTrue(lots.any { it.id == "lot_set_100" })

            val items = inventoryRepository.getAllInventoryItems().first().filter { it.lotId == "lot_set_100" }
            assertEquals(2, items.size)
            assertEquals(30.0, items.first { it.referenceItemId == "jub_1" }.purchasePrice)
            assertEquals(90.0, items.first { it.referenceItemId == "jub_2" }.purchasePrice)
        }
}

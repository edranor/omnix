@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.inventory.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryAllocationViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var conditionsRepository: ConditionsRepository
    private lateinit var viewModel: InventoryAllocationViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupStaticColumns() {
        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
            listOf(
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("image", "Image"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("title", "Title"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("country", "Country"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("catalog_code", "Catalog"),
            )
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        inventoryRepository = InventoryRepository(database, testDispatcher)
        conditionsRepository = ConditionsRepository(database, testDispatcher)
        val categoriesRepository =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        val referenceItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)

        viewModel =
            InventoryAllocationViewModel(
                inventoryRepository = inventoryRepository,
                conditionsRepository = conditionsRepository,
                referenceItemsRepository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testAllocateItem() =
        runTest {
            // Assume reference item exists
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)

            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Item 1",
                    issueYear = 2020,
                    faceValueNum = null,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)

            database.collectiblesQueries.insertLocation("loc1", "cat1", null, "BOX", "Box 1")

            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref1",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 10.5,
                    acquisitionDate = "2024-01-01",
                    customAttributesMap = emptyMap(),
                    locationQuantities =
                        listOf(
                            InventoryItemLocationQuantityModel("loc1", "Box 1", 5),
                        ),
                ),
            )
            advanceUntilIdle()

            // Verify it was inserted
            val summary = refItemsRepository.getInventorySummaryForReferenceItem("ref1").first()
            assertEquals(1, summary.size)
            assertEquals<Long>(5L, summary[0].quantity?.toLong() ?: 0L)

            val itemId = summary[0].id
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(itemId))
            advanceUntilIdle()
            assertEquals(itemId, viewModel.state.value.editingItem?.id)
            assertEquals(InventoryStatus.OWNED, viewModel.state.value.editingItem?.status)

            viewModel.processIntent(
                InventoryAllocationIntent.UpdateItem(
                    inventoryItemId = itemId,
                    referenceItemId = "ref1",
                    status = InventoryStatus.WANTED,
                    conditionId = null,
                    purchasePrice = 20.0,
                    acquisitionDate = "2024-02-02",
                    customAttributesMap = emptyMap(),
                    locationQuantities =
                        listOf(
                            InventoryItemLocationQuantityModel("loc1", "Box 1", 3),
                        ),
                ),
            )
            advanceUntilIdle()

            val updatedSummary = refItemsRepository.getInventorySummaryForReferenceItem("ref1").first()
            assertEquals(1, updatedSummary.size)
            assertEquals("WANTED", updatedSummary[0].status)
            assertEquals(20.0, updatedSummary[0].purchasePrice)
            assertEquals<Long>(3L, updatedSummary[0].quantity?.toLong() ?: 0L)
        }

    @Test
    fun testAllocateItem_requiresLocationForOwnedStatus() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref2",
                    categoryId = CategoryId("cat1"),
                    title = "Item 2",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)

            // Attempt to allocate with status = OWNED but empty locations
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref2",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                ),
            )
            advanceUntilIdle()

            // Should set error message and NOT insert
            assertNotNull(viewModel.state.value.errorMessage)
            assertTrue(viewModel.state.value.errorMessage!!.contains("Location is required"))
            val summary = refItemsRepository.getInventorySummaryForReferenceItem("ref2").first()
            assertTrue(summary.isEmpty())
        }

    @Test
    fun testAllocateItem_allowsWantedStatusWithoutLocation() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref3",
                    categoryId = CategoryId("cat1"),
                    title = "Item 3",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)

            // Allocate with status = WANTED without locations
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref3",
                    status = InventoryStatus.WANTED,
                    conditionId = null,
                    purchasePrice = 50.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                ),
            )
            advanceUntilIdle()

            // Should succeed without error
            assertNull(viewModel.state.value.errorMessage)
            assertTrue(viewModel.state.value.saveCompleted)
            val summary = refItemsRepository.getInventorySummaryForReferenceItem("ref3").first()
            assertEquals(1, summary.size)
            assertEquals("WANTED", summary[0].status)
        }

    @Test
    fun testAllocateItem_requiresPositiveQuantity() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref4",
                    categoryId = CategoryId("cat1"),
                    title = "Item 4",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc1", "cat1", null, "BOX", "Box 1")

            // Attempt to allocate with status = OWNED and quantity = 0
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref4",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = listOf(InventoryItemLocationQuantityModel("loc1", "Box 1", 0)),
                ),
            )
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.errorMessage)
            assertTrue(viewModel.state.value.errorMessage!!.contains("Location is required"))
            val summary = refItemsRepository.getInventorySummaryForReferenceItem("ref4").first()
            assertTrue(summary.isEmpty())
        }

    @Test
    fun testUpdateItem_requiresLocationAndPositiveQuantityForOwned() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref5",
                    categoryId = CategoryId("cat1"),
                    title = "Item 5",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc1", "cat1", null, "BOX", "Box 1")

            // First allocate as WANTED
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref5",
                    status = InventoryStatus.WANTED,
                    conditionId = null,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                ),
            )
            advanceUntilIdle()
            val items = inventoryRepository.getInventoryItemsForReferenceItem("ref5").first()
            assertEquals(1, items.size)
            val itemId = items[0].id

            // Attempt to update to OWNED without location
            viewModel.processIntent(
                InventoryAllocationIntent.UpdateItem(
                    inventoryItemId = itemId,
                    referenceItemId = "ref5",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 15.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                ),
            )
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.errorMessage)

            // Update to OWNED with valid location and positive quantity
            viewModel.processIntent(
                InventoryAllocationIntent.UpdateItem(
                    inventoryItemId = itemId,
                    referenceItemId = "ref5",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 15.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = listOf(InventoryItemLocationQuantityModel("loc1", "Box 1", 2)),
                ),
            )
            advanceUntilIdle()
            assertNull(viewModel.state.value.errorMessage)
            assertTrue(viewModel.state.value.saveCompleted)
            val updatedItems = inventoryRepository.getInventoryItemsForReferenceItem("ref5").first()
            assertEquals(1, updatedItems.size)
            assertEquals(InventoryStatus.OWNED, updatedItems[0].status)
            assertEquals(1, updatedItems[0].locationQuantities.size)
            assertEquals("loc1", updatedItems[0].locationQuantities[0].locationId)
            assertEquals(2, updatedItems[0].locationQuantities[0].quantity)
        }

    @Test
    fun testUpdateItem_preservesExistingAcquisitionDate() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_acq",
                    categoryId = CategoryId("cat1"),
                    title = "Item with Acq Date",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc1", "cat1", null, "BOX", "Box 1")

            // Allocate as WANTED with acquisition date
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref_acq",
                    status = InventoryStatus.WANTED,
                    conditionId = null,
                    purchasePrice = 25.0,
                    acquisitionDate = "2024-05-12",
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                ),
            )
            advanceUntilIdle()
            val items = inventoryRepository.getInventoryItemsForReferenceItem("ref_acq").first()
            assertEquals(1, items.size)
            val itemId = items[0].id
            assertEquals("2024-05-12", items[0].acquisitionDate)

            // Update to OWNED preserving the acquisitionDate
            viewModel.processIntent(
                InventoryAllocationIntent.UpdateItem(
                    inventoryItemId = itemId,
                    referenceItemId = "ref_acq",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 30.0,
                    acquisitionDate = items[0].acquisitionDate,
                    customAttributesMap = emptyMap(),
                    locationQuantities = listOf(InventoryItemLocationQuantityModel("loc1", "Box 1", 1)),
                ),
            )
            advanceUntilIdle()
            val updated = inventoryRepository.getInventoryItemsForReferenceItem("ref_acq").first()
            assertEquals(InventoryStatus.OWNED, updated[0].status)
            assertEquals("2024-05-12", updated[0].acquisitionDate)
        }

    @Test
    fun testResetIntent_clearsState() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_reset",
                    categoryId = CategoryId("cat1"),
                    title = "Item for Reset",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)

            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref_reset",
                    status = InventoryStatus.WANTED,
                    conditionId = null,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                ),
            )
            advanceUntilIdle()
            assertTrue(viewModel.state.value.saveCompleted)

            viewModel.processIntent(InventoryAllocationIntent.Reset)
            advanceUntilIdle()
            assertEquals(false, viewModel.state.value.saveCompleted)
            assertNull(viewModel.state.value.errorMessage)
            assertNull(viewModel.state.value.editingItem)
        }

    @Test
    fun testLocationsFilteredByCategoryInAllocationViewModel() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "STP", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_coins", "COI", "Coins", "[]", "[]", null)

            database.collectiblesQueries.insertLocation("loc_stamp_alb", "cat_stamps", null, "ALBUM", "Stamp Album")
            database.collectiblesQueries.insertLocation("loc_coin_cab", "cat_coins", null, "CABINET", "Coin Cabinet")
            advanceUntilIdle()

            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_stamp_1",
                    categoryId = CategoryId("cat_stamps"),
                    title = "Stamp 1",
                    details = emptyMap<String, String>(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)
            advanceUntilIdle()

            viewModel.processIntent(InventoryAllocationIntent.LoadSchemaForReferenceItem("ref_stamp_1"))
            advanceUntilIdle()

            val locs = viewModel.state.value.locations
            assertTrue(locs.any { it.id == "loc_stamp_alb" })
            assertTrue(locs.none { it.id == "loc_coin_cab" })
        }

    @Test
    fun testAllocateItem_withCollectorFinancialFields() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_fin", "FIN", "Financials", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_fin_1",
                    categoryId = CategoryId("cat_fin"),
                    title = "Rare Coin",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc_fin_vault", "cat_fin", null, "VAULT", "Main Vault")

            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref_fin_1",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 120.0,
                    acquisitionDate = "2024-03-01",
                    customAttributesMap = emptyMap(),
                    locationQuantities =
                        listOf(
                            InventoryItemLocationQuantityModel("loc_fin_vault", "Main Vault", 1),
                        ),
                    currentValue = 250.0,
                    acquiredFrom = "Heritage Auctions",
                ),
            )
            advanceUntilIdle()

            assertTrue(viewModel.state.value.saveCompleted)
            assertNull(viewModel.state.value.errorMessage)

            val summary = refItemsRepository.getInventorySummaryForReferenceItem("ref_fin_1").first()
            assertEquals(1, summary.size)
            assertEquals(120.0, summary[0].purchasePrice)
            assertEquals(250.0, summary[0].currentValue)
            assertEquals("Heritage Auctions", summary[0].acquiredFrom)
            assertEquals(130.0, summary[0].unrealizedGainLoss)
            assertNull(summary[0].soldPrice)
            assertNull(summary[0].realizedGainLoss)
        }

    @Test
    fun testAllocateItem_soldAndTradedStatus_allowsWithoutLocation() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_disp", "DSP", "Dispositions", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_disp_1",
                    categoryId = CategoryId("cat_disp"),
                    title = "Disposed Item",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)

            // 1. Allocate SOLD without location
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref_disp_1",
                    status = InventoryStatus.SOLD,
                    conditionId = null,
                    purchasePrice = 30.0,
                    acquisitionDate = "2023-01-01",
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                    currentValue = 80.0,
                    acquiredFrom = "Antique Shop",
                    soldPrice = 75.0,
                    soldDate = "2024-05-10",
                    dispositionNotes = "Sold to John Doe",
                ),
            )
            advanceUntilIdle()

            assertTrue(viewModel.state.value.saveCompleted)
            assertNull(viewModel.state.value.errorMessage)

            // 2. Allocate TRADED without location
            viewModel.processIntent(InventoryAllocationIntent.Reset)
            advanceUntilIdle()

            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref_disp_1",
                    status = InventoryStatus.TRADED,
                    conditionId = null,
                    purchasePrice = 40.0,
                    acquisitionDate = "2023-02-01",
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                    currentValue = 90.0,
                    acquiredFrom = "Online Trader",
                    soldPrice = 85.0,
                    soldDate = "2024-06-15",
                    dispositionNotes = "Traded for silver dollar",
                ),
            )
            advanceUntilIdle()

            assertTrue(viewModel.state.value.saveCompleted)
            assertNull(viewModel.state.value.errorMessage)

            val summaries = refItemsRepository.getInventorySummaryForReferenceItem("ref_disp_1").first()
            assertEquals(2, summaries.size)
            val soldSummary = summaries.first { it.status == "SOLD" }
            assertEquals(75.0, soldSummary.soldPrice)
            assertEquals("2024-05-10", soldSummary.soldDate)
            assertEquals("Sold to John Doe", soldSummary.dispositionNotes)
            assertEquals(45.0, soldSummary.realizedGainLoss) // 75 - 30

            val tradedSummary = summaries.first { it.status == "TRADED" }
            assertEquals(85.0, tradedSummary.soldPrice)
            assertEquals("2024-06-15", tradedSummary.soldDate)
            assertEquals("Traded for silver dollar", tradedSummary.dispositionNotes)
            assertEquals(45.0, tradedSummary.realizedGainLoss) // 85 - 40
        }

    @Test
    fun testUpdateItem_toSoldStatus_savesFinancialsAndLoadsForEditing() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_upd", "UPD", "Updates", "[]", "[]", null)
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_upd_1",
                    categoryId = CategoryId("cat_upd"),
                    title = "Update Item",
                    details = emptyMap(),
                )
            val refItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
            refItemsRepository.insertReferenceItem(refItem)
            database.collectiblesQueries.insertLocation("loc_upd", "cat_upd", null, "CABINET", "Cabinet 1")

            // Allocate initial OWNED item
            viewModel.processIntent(
                InventoryAllocationIntent.AllocateItem(
                    referenceItemId = "ref_upd_1",
                    status = InventoryStatus.OWNED,
                    conditionId = null,
                    purchasePrice = 50.0,
                    acquisitionDate = "2024-01-01",
                    customAttributesMap = emptyMap(),
                    locationQuantities = listOf(InventoryItemLocationQuantityModel("loc_upd", "Cabinet 1", 1)),
                    currentValue = 100.0,
                    acquiredFrom = "Local Dealer",
                ),
            )
            advanceUntilIdle()

            val summary = refItemsRepository.getInventorySummaryForReferenceItem("ref_upd_1").first()
            val itemId = summary[0].id

            // Update to SOLD
            viewModel.processIntent(
                InventoryAllocationIntent.UpdateItem(
                    inventoryItemId = itemId,
                    referenceItemId = "ref_upd_1",
                    status = InventoryStatus.SOLD,
                    conditionId = null,
                    purchasePrice = 50.0,
                    acquisitionDate = "2024-01-01",
                    customAttributesMap = emptyMap(),
                    locationQuantities = emptyList(),
                    currentValue = 110.0,
                    acquiredFrom = "Local Dealer",
                    soldPrice = 125.0,
                    soldDate = "2024-08-20",
                    dispositionNotes = "Sold to private collector",
                ),
            )
            advanceUntilIdle()
            assertTrue(viewModel.state.value.saveCompleted)

            // Load item for editing and verify state
            viewModel.processIntent(InventoryAllocationIntent.LoadItemForEditing(itemId))
            advanceUntilIdle()

            val editingItem = viewModel.state.value.editingItem
            assertNotNull(editingItem)
            assertEquals(InventoryStatus.SOLD, editingItem.status)
            assertEquals(50.0, editingItem.purchasePrice)
            assertEquals(110.0, editingItem.currentValue)
            assertEquals("Local Dealer", editingItem.acquiredFrom)
            assertEquals(125.0, editingItem.soldPrice)
            assertEquals("2024-08-20", editingItem.soldDate)
            assertEquals("Sold to private collector", editingItem.dispositionNotes)
            assertEquals(75.0, editingItem.realizedGainLoss)
            assertEquals(60.0, editingItem.unrealizedGainLoss)
        }
}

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

            database.collectiblesQueries.insertLocation("loc1", null, "BOX", "Box 1", null)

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
}

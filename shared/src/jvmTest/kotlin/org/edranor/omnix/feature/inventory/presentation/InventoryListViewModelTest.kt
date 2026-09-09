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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryListViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository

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
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        inventoryRepository = InventoryRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitializationAndSearch() =
        runTest {
            val viewModel = InventoryListViewModel(inventoryRepository, categoriesRepository, referenceItemsRepository)

            // Initial state should have no items because database is empty
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals(0, viewModel.state.value.currentPage)

            // Test updating search query
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("Test Query"))
            assertEquals("Test Query", viewModel.state.value.searchQuery)
            assertEquals(0, viewModel.state.value.currentPage)

            // Test updating sort query
            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("issueYear:asc"))
            assertEquals("issueYear:asc", viewModel.state.value.sortQuery)

            // Test refresh trigger doesn't crash
            viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
        }

    @Test
    fun testSetActiveCategoryAndCategories() =
        runTest {
            val viewModel = InventoryListViewModel(inventoryRepository, categoriesRepository, referenceItemsRepository)

            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            // Wait for categories flow to emit
            val categories = viewModel.state.map { it.categories }.first { it.isNotEmpty() }
            assertEquals(1, categories.size)

            // Wait for active category id to be set automatically to the first one
            val activeId = viewModel.state.map { it.activeCategoryId }.first { it != null }
            assertEquals(categories[0].id, activeId)
        }

    @Test
    fun testSaveDataset() =
        runTest {
            val viewModel = InventoryListViewModel(inventoryRepository, categoriesRepository, referenceItemsRepository)
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            viewModel.processIntent(InventoryListViewModel.Intent.SaveDataset("My Dataset", "year: 1990", null))
            advanceUntilIdle()

            val datasets = viewModel.savedDatasets.first { it.isNotEmpty() }
            assertEquals(1, datasets.size)
            assertEquals("My Dataset", datasets[0].name)
        }

    @Test
    fun testDatasetOperations() =
        runTest {
            val viewModel = InventoryListViewModel(inventoryRepository, categoriesRepository, referenceItemsRepository)
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            // Save a dataset
            viewModel.processIntent(InventoryListViewModel.Intent.SaveDataset("My Stamps", "year>2000", null))
            advanceUntilIdle()

            // Let flow emit
            val datasets = viewModel.savedDatasets.first { it.isNotEmpty() }
            assertEquals(1, datasets.size)
            val datasetId = datasets[0].id

            // Rename dataset
            viewModel.processIntent(InventoryListViewModel.Intent.RenameDataset(datasetId, "Old Stamps"))
            advanceUntilIdle()
            val renamedDatasets = viewModel.savedDatasets.first { it.isNotEmpty() && it[0].name == "Old Stamps" }
            assertEquals("Old Stamps", renamedDatasets[0].name)

            // Update dataset
            viewModel.processIntent(InventoryListViewModel.Intent.UpdateDataset(datasetId, "year<2000", "title ASC"))
            advanceUntilIdle()
            val updatedDatasets = viewModel.savedDatasets.first { it.isNotEmpty() && it[0].queryString == "year<2000" }
            assertEquals("year<2000", updatedDatasets[0].queryString)
            assertEquals("title ASC", updatedDatasets[0].sortQuery)

            // Delete dataset
            viewModel.processIntent(InventoryListViewModel.Intent.DeleteDataset(datasetId))
            advanceUntilIdle()
            val emptyDatasets = viewModel.savedDatasets.first { it.isEmpty() }
            assertEquals(0, emptyDatasets.size)
        }

    @Test
    fun testInventoryListViewModel_totalItemsAndLoads() =
        runTest {
            val viewModel = InventoryListViewModel(inventoryRepository, categoriesRepository, referenceItemsRepository)
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("qty > 0"))
            runCurrent()

            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("issueYear:asc"))
            runCurrent()

            viewModel.processIntent(InventoryListViewModel.Intent.SetPage(1))
            runCurrent()

            assertTrue(viewModel.totalItems.value >= 0L)
        }
}

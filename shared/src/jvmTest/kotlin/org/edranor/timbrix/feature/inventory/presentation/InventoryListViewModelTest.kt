package org.edranor.timbrix.feature.inventory.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.inventory.data.InventoryRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryListViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        inventoryRepository = InventoryRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitializationAndSearch() = runTest {
        val viewModel = InventoryListViewModel(inventoryRepository, categoriesRepository, referenceItemsRepository)
        
        // Initial state should have no items because database is empty
        assertEquals("", viewModel.searchQuery.value)
        assertEquals(0, viewModel.currentPage.value)
        
        // Test updating search query
        viewModel.setSearchQuery("Test Query")
        assertEquals("Test Query", viewModel.searchQuery.value)
        assertEquals(0, viewModel.currentPage.value)

        // Test updating sort query
        viewModel.setSortQuery("issueYear:asc")
        assertEquals("issueYear:asc", viewModel.sortQuery.value)
        
        // Test refresh trigger doesn't crash
        viewModel.refresh()
    }
}

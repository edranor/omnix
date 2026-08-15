package org.edranor.timbrix.feature.inventory.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.inventory.data.InventoryRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LocationManagementViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: InventoryRepository
    private lateinit var viewModel: LocationManagementViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        repository = InventoryRepository(database, driver, testDispatcher)
        viewModel = LocationManagementViewModel(repository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testAddLocation() =
        runTest {
            viewModel.addLocation("Test Room", "Room", null)
            advanceUntilIdle()

            val locations = viewModel.locations.first { it.isNotEmpty() }
            assertEquals(1, locations.size)
            assertEquals("Test Room", locations[0].name)
            assertEquals("Room", locations[0].type)
        }

    @Test
    fun testUpdateLocation() =
        runTest {
            viewModel.addLocation("Test Room", "Room", null)
            advanceUntilIdle()

            val location = viewModel.locations.first { it.isNotEmpty() }[0]

            viewModel.updateLocation(location.id, "Updated Room", "Room", null)
            advanceUntilIdle()

            // Give stateflow time to emit
            val updatedLocation = viewModel.locations.first { it.firstOrNull()?.name == "Updated Room" }[0]
            assertEquals("Updated Room", updatedLocation.name)
        }

    @Test
    fun testDeleteLocation() =
        runTest {
            viewModel.addLocation("Delete Room", "Room", null)
            advanceUntilIdle()

            val location = viewModel.locations.first { it.isNotEmpty() }[0]

            viewModel.deleteLocation(location.id)
            advanceUntilIdle()

            val locations = viewModel.locations.first { it.isEmpty() }
            assertTrue(locations.isEmpty())
        }
}

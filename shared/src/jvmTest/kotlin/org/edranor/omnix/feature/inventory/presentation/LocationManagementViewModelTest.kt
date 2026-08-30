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
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LocationManagementViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: InventoryRepository
    private lateinit var viewModel: LocationManagementViewModel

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

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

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

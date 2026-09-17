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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.LocationModel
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
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = InventoryRepository(database, testDispatcher)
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
            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Test Room", "Room", null))
            advanceUntilIdle()

            val locations = viewModel.state.value.locations
            assertEquals(1, locations.size)
            assertEquals("Test Room", locations[0].name)
            assertEquals("Room", locations[0].type)
        }

    @Test
    fun testUpdateLocation() =
        runTest {
            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Test Room", "Room", null))
            advanceUntilIdle()

            val location = viewModel.state.value.locations[0]

            viewModel.processIntent(LocationManagementViewModel.Intent.UpdateLocation(location.id, "Updated Room", "Room", null))
            advanceUntilIdle()

            // Give stateflow time to emit
            val updatedLocation = viewModel.state.value.locations[0]
            assertEquals("Updated Room", updatedLocation.name)
        }

    @Test
    fun testDeleteLocation() =
        runTest {
            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Delete Room", "Room", null))
            advanceUntilIdle()

            val location = viewModel.state.value.locations[0]

            viewModel.processIntent(LocationManagementViewModel.Intent.DeleteLocation(location.id))
            advanceUntilIdle()

            val locations = viewModel.state.value.locations
            assertTrue(locations.isEmpty())
        }

    @Test
    fun testHierarchicalLocationsAddAndUpdate() =
        runTest {
            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Lighthouse GB Vol 1", "Album", null))
            advanceUntilIdle()

            val parent = viewModel.state.value.locations.first { it.name == "Lighthouse GB Vol 1" }
            assertEquals("Album", parent.type)
            assertEquals("Lighthouse GB Vol 1", parent.fullPath)

            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Page 1", "Page", parent.id))
            advanceUntilIdle()

            val locations = viewModel.state.value.locations
            assertEquals(2, locations.size)

            val child = locations.first { it.name == "Page 1" }
            assertEquals("Page", child.type)
            assertEquals(parent.id, child.parentLocationId)
            assertEquals("Lighthouse GB Vol 1 > Page 1", child.fullPath)

            // Update child name
            viewModel.processIntent(LocationManagementViewModel.Intent.UpdateLocation(child.id, "Page 1 (Updated)", "Page", parent.id))
            advanceUntilIdle()

            val updatedChild = viewModel.state.value.locations.first { it.id == child.id }
            assertEquals("Page 1 (Updated)", updatedChild.name)
            assertEquals("Lighthouse GB Vol 1 > Page 1 (Updated)", updatedChild.fullPath)
        }

    @Test
    fun testCascadeDeleteParentLocation() =
        runTest {
            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Album Parent", "Album", null))
            advanceUntilIdle()
            val parent = viewModel.state.value.locations.first { it.name == "Album Parent" }

            viewModel.processIntent(LocationManagementViewModel.Intent.AddLocation("Page Child", "Page", parent.id))
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.locations.size)

            viewModel.processIntent(LocationManagementViewModel.Intent.DeleteLocation(parent.id))
            advanceUntilIdle()

            val remaining = viewModel.state.value.locations
            assertTrue(remaining.isEmpty())
        }

    @Test
    fun testGetDescendantLocationIds() {
        val album =
            LocationModel(
                id = "loc_album",
                categoryId = null,
                parentLocationId = null,
                type = "Album",
                name = "My Album",
            )
        val page =
            LocationModel(
                id = "loc_page",
                categoryId = null,
                parentLocationId = "loc_album",
                type = "Page",
                name = "Page 1",
            )
        val pocket =
            LocationModel(
                id = "loc_pocket",
                categoryId = null,
                parentLocationId = "loc_page",
                type = "Pocket",
                name = "Top Pocket",
            )
        val other =
            LocationModel(
                id = "loc_other",
                categoryId = null,
                parentLocationId = null,
                type = "Box",
                name = "Storage Box",
            )
        val all = listOf(album, page, pocket, other)

        val albumDescendants = org.edranor.omnix.feature.inventory.ui.getDescendantLocationIds("loc_album", all)
        assertEquals(setOf("loc_page", "loc_pocket"), albumDescendants)

        val pageDescendants = org.edranor.omnix.feature.inventory.ui.getDescendantLocationIds("loc_page", all)
        assertEquals(setOf("loc_pocket"), pageDescendants)

        val pocketDescendants = org.edranor.omnix.feature.inventory.ui.getDescendantLocationIds("loc_pocket", all)
        assertTrue(pocketDescendants.isEmpty())
    }
}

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

package org.edranor.timbrix.feature.inventory.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.inventory.domain.InventoryItemModel
import org.edranor.timbrix.feature.inventory.domain.InventoryStatus
import org.edranor.timbrix.feature.inventory.domain.LocationModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: InventoryRepository
    private lateinit var driver: JdbcSqliteDriver

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        repository = InventoryRepository(database, driver, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInsertAndRetrieveInventoryItem() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item, "user-1")

            val items = repository.getAllInventoryItems().first()
            assertEquals(1, items.size)
            assertEquals("item-1", items[0].id)
            assertEquals(10.5, items[0].purchasePrice)
        }

    @Test
    fun testUpdateInventoryItem() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item, "user-1")

            val updatedItem = item.copy(purchasePrice = 25.0, status = InventoryStatus.WANTED)
            repository.updateInventoryItem(updatedItem)

            val items = repository.getAllInventoryItems().first()
            assertEquals(1, items.size)
            assertEquals(25.0, items[0].purchasePrice)
            assertEquals(InventoryStatus.WANTED, items[0].status)
        }

    @Test
    fun testDeleteInventoryItem() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-3",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item, "user-1")
            repository.deleteInventoryItem("item-3")

            val items = repository.getAllInventoryItems().first()
            assertTrue(items.isEmpty())
        }

    @Test
    fun testLocationManagement() =
        runTest {
            val location =
                LocationModel(
                    id = "loc-1",
                    parentLocationId = null,
                    type = "Box",
                    name = "Box A",
                )

            repository.insertLocation(location, "user-1")

            var locations = repository.getAllLocations().first()
            assertEquals(1, locations.size)
            assertEquals("Box A", locations[0].name)

            repository.updateLocation(location.copy(name = "Box B"))
            locations = repository.getAllLocations().first()
            assertEquals("Box B", locations[0].name)

            repository.deleteLocation("loc-1")
            locations = repository.getAllLocations().first()
            assertTrue(locations.isEmpty())
        }

    @Test
    fun testSearchByAstPaged() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-ast-1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item, "user-1")

            val results =
                repository.searchByAstPaged(
                    ast = null,
                    limit = 10,
                    offset = 0,
                    categoryId = null,
                )

            assertEquals(1, results.size)
            assertEquals("item-ast-1", results[0].inventoryItem.id)
        }

    @Test
    fun testSearchByAstCount() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-ast-2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(item, "user-1")

            val count = repository.searchByAstCount(ast = null, categoryId = null)
            assertTrue(count >= 1L)
        }
}

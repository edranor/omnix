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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SavedDatasetsRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: SavedDatasetsRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = SavedDatasetsRepository(database, UnconfinedTestDispatcher())

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat2", "coins", "Coins", "[]", "[]", null)
    }

    @Test
    fun testSaveAndGetSavedDatasets() =
        runTest {
            repository.saveDataset(
                categoryId = "cat1",
                name = "Recent Stamps",
                queryString = "year > 2000",
                sortQuery = "year:asc",
            )

            val datasets = repository.getSavedDatasets("cat1").first()
            assertEquals(1, datasets.size)
            assertEquals("Recent Stamps", datasets[0].name)
            assertEquals("year > 2000", datasets[0].queryString)
            assertEquals("year:asc", datasets[0].sortQuery)
            assertEquals("CATALOG", datasets[0].target)
        }

    @Test
    fun testTargetInferredAsInventory() =
        runTest {
            repository.saveDataset(
                categoryId = "cat1",
                name = "Mint Inventory",
                queryString = "status:MINT",
                sortQuery = null,
            )

            val datasets = repository.getSavedDatasets("cat1").first()
            assertEquals(1, datasets.size)
            assertEquals("INVENTORY", datasets[0].target)
        }

    @Test
    fun testFilterByTarget() =
        runTest {
            repository.saveDataset(
                categoryId = "cat1",
                name = "Catalog Query",
                queryString = "title:Queen",
                sortQuery = null,
            )
            repository.saveDataset(
                categoryId = "cat1",
                name = "Inventory Query",
                queryString = "location_name:Vault",
                sortQuery = null,
            )

            val all = repository.getSavedDatasets("cat1").first()
            assertEquals(2, all.size)

            val catalogOnly = repository.getSavedDatasets("cat1", listOf("CATALOG")).first()
            assertEquals(1, catalogOnly.size)
            assertEquals("Catalog Query", catalogOnly[0].name)

            val inventoryOnly = repository.getSavedDatasets("cat1", listOf("INVENTORY")).first()
            assertEquals(1, inventoryOnly.size)
            assertEquals("Inventory Query", inventoryOnly[0].name)
        }

    @Test
    fun testUpdateDataset() =
        runTest {
            repository.saveDataset(
                categoryId = "cat1",
                name = "My Dataset",
                queryString = "year:1990",
                sortQuery = null,
            )
            val dataset = repository.getSavedDatasets("cat1").first().first()

            repository.updateDataset(
                id = dataset.id,
                newQueryString = "year:1995 AND status:MINT",
                newSortQuery = "acquisition_date:desc",
            )

            val updated = repository.getSavedDatasets("cat1").first().first()
            assertEquals("year:1995 AND status:MINT", updated.queryString)
            assertEquals("acquisition_date:desc", updated.sortQuery)
            assertEquals("INVENTORY", updated.target)
        }

    @Test
    fun testRenameDataset() =
        runTest {
            repository.saveDataset(
                categoryId = "cat1",
                name = "Old Name",
                queryString = "title:Test",
                sortQuery = null,
            )
            val dataset = repository.getSavedDatasets("cat1").first().first()

            repository.renameDataset(dataset.id, "New Name")

            val updated = repository.getSavedDatasets("cat1").first().first()
            assertEquals("New Name", updated.name)
        }

    @Test
    fun testDeleteDataset() =
        runTest {
            repository.saveDataset(
                categoryId = "cat1",
                name = "To Delete",
                queryString = "title:DeleteMe",
                sortQuery = null,
            )
            val dataset = repository.getSavedDatasets("cat1").first().first()

            repository.deleteDataset(dataset.id)

            val remaining = repository.getSavedDatasets("cat1").first()
            assertTrue(remaining.isEmpty())
        }

    @Test
    fun testGetAllSavedDatasetViews() =
        runTest {
            repository.saveDataset("cat1", "Cat 1 Set", "title:A", null)
            repository.saveDataset("cat2", "Cat 2 Set", "title:B", null)

            val views = repository.getAllSavedDatasetViews().first()
            assertEquals(2, views.size)
            val names = views.map { it.name }
            assertTrue(names.contains("Cat 1 Set"))
            assertTrue(names.contains("Cat 2 Set"))
        }

    @Test
    fun testUpsertDatasetAndGetLists() =
        runTest {
            repository.upsertDataset(
                id = "ds_upsert_1",
                categoryId = "cat1",
                name = "Original Name",
                queryString = "year = 1950",
                sortQuery = null,
                target = "CATALOG",
            )

            val cat1List = repository.getDatasetsByCategory("cat1")
            assertEquals(1, cat1List.size)
            assertEquals("Original Name", cat1List[0].name)

            // Upsert with same name/category/target should update query without failing
            repository.upsertDataset(
                id = "ds_upsert_2",
                categoryId = "cat1",
                name = "Original Name",
                queryString = "year = 1952",
                sortQuery = "year ASC",
                target = "CATALOG",
            )

            val updatedList = repository.getDatasetsByCategory("cat1")
            assertEquals(1, updatedList.size)
            assertEquals("year = 1952", updatedList[0].queryString)
            assertEquals("year ASC", updatedList[0].sortQuery)

            val all = repository.getAllDatasets()
            assertEquals(1, all.size)
        }
}

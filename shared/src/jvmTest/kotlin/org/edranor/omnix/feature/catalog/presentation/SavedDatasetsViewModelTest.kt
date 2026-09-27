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

package org.edranor.omnix.feature.catalog.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SavedDatasetsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var repository: SavedDatasetsRepository
    private lateinit var viewModel: SavedDatasetsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        repository = SavedDatasetsRepository(database, testDispatcher)
        viewModel = SavedDatasetsViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testExportAndImportDatasetsJson() =
        runTest(testDispatcher) {
            repository.saveDataset("cat1", "Test Set 1", "year > 2000", null)
            repository.saveDataset("cat1", "Test Set 2", "year <= 2000", "year DESC")

            viewModel.processIntent(SavedDatasetsViewModel.Intent.SetActiveCategory("cat1"))

            val exportedJson = viewModel.exportDatasetsJson()
            assertTrue(exportedJson.contains("OmnixDatasets"))
            assertTrue(exportedJson.contains("Test Set 1"))
            assertTrue(exportedJson.contains("Test Set 2"))

            // Wipe database to test clean import
            val existing = repository.getDatasetsByCategory("cat1")
            repository.deleteDataset(existing[0].id)
            repository.deleteDataset(existing[1].id)
            assertEquals(0, repository.getDatasetsByCategory("cat1").size)

            val importedCount = viewModel.importDatasetsJson(exportedJson)
            assertEquals(2, importedCount)

            val restored = repository.getDatasetsByCategory("cat1")
            assertEquals(2, restored.size)
        }

    @Test
    fun testSelectiveExportDatasetsJson() =
        runTest(testDispatcher) {
            repository.saveDataset("cat1", "Alpha Set", "format = 'Stamp'", null)
            repository.saveDataset("cat1", "Beta Set", "format = 'Coin'", null)

            viewModel.processIntent(SavedDatasetsViewModel.Intent.SetActiveCategory("cat1"))

            val datasets = repository.getDatasetsByCategory("cat1")
            val alphaDataset = datasets.first { it.name == "Alpha Set" }

            val selectiveJson = viewModel.exportDatasetsJson(datasetIds = setOf(alphaDataset.id))
            assertTrue(selectiveJson.contains("Alpha Set"))
            org.junit.Assert.assertFalse(selectiveJson.contains("Beta Set"))
        }
}

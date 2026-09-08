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

package org.edranor.omnix.feature.referencedata.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class DataSourcesViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: DataSourcesRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var viewModel: DataSourcesViewModel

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

        repository = DataSourcesRepository(database, testDispatcher)
        viewModel = DataSourcesViewModel(repository, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testAddDataSource() =
        runTest {
            viewModel.processIntent(DataSourcesViewModel.Intent.SetAddingDataSource(true))
            viewModel.processIntent(DataSourcesViewModel.Intent.SaveDataSource("src1", "Source 1", "S1"))
            advanceUntilIdle()

            val sources = viewModel.state.value.dataSources
            assertEquals(1, sources.size)
            assertEquals("src1", sources[0].id)
        }

    @Test
    fun testEditDataSource() =
        runTest {
            viewModel.processIntent(DataSourcesViewModel.Intent.SetAddingDataSource(true))
            viewModel.processIntent(DataSourcesViewModel.Intent.SaveDataSource("src1", "Source 1", "S1"))
            advanceUntilIdle()

            val source = viewModel.state.value.dataSources[0]

            viewModel.processIntent(DataSourcesViewModel.Intent.SetEditingDataSource(source))
            viewModel.processIntent(DataSourcesViewModel.Intent.SaveDataSource("src1", "Source One", "S1"))
            advanceUntilIdle()

            val updated = viewModel.state.value.dataSources[0]
            assertEquals("Source One", updated.name)
        }

    @Test
    fun testDeleteDataSourceFlow() =
        runTest {
            viewModel.processIntent(DataSourcesViewModel.Intent.SetAddingDataSource(true))
            viewModel.processIntent(DataSourcesViewModel.Intent.SaveDataSource("src1", "Source 1", "S1"))
            advanceUntilIdle()
            val source = viewModel.state.value.dataSources[0]

            viewModel.processIntent(DataSourcesViewModel.Intent.AttemptDeleteDataSource(source))
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.deletingDataSource)

            viewModel.processIntent(DataSourcesViewModel.Intent.ConfirmDeleteDataSource)
            advanceUntilIdle()

            val remaining = viewModel.state.value.dataSources
            assertEquals(0, remaining.size)
        }

    @Test
    fun testDeleteDataSourceInUse() =
        runTest {
            viewModel.processIntent(DataSourcesViewModel.Intent.SetAddingDataSource(true))
            viewModel.processIntent(DataSourcesViewModel.Intent.SaveDataSource("src1", "Source 1", "S1"))
            advanceUntilIdle()
            val source = viewModel.state.value.dataSources[0]

            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            // Add reference item pointing to this source
            database.collectiblesQueries.insertReferenceItem(
                id = "ref1",
                source_id = "src1",
                source_ref = "ref1",
                category_id = "cat1",
                country_id = null,
                title = "Title",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                major_variant_root_source_id = null,
                major_variant_root_source_ref = null,
                minor_variant_root_source_id = null,
                minor_variant_root_source_ref = null,
                overprint_root_source_id = null,
                overprint_root_source_ref = null,
                details = "{}",
            )

            viewModel.processIntent(DataSourcesViewModel.Intent.AttemptDeleteDataSource(source))
            viewModel.processIntent(DataSourcesViewModel.Intent.ConfirmDeleteDataSource)
            advanceUntilIdle()

            assertNull(viewModel.state.value.deletingDataSource)
            assertNotNull(viewModel.state.value.appError)

            viewModel.processIntent(DataSourcesViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)
        }
}

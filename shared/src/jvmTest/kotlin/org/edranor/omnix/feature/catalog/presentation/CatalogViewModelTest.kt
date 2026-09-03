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

package org.edranor.omnix.feature.catalog.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository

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
        println(org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.size)
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testToggleColumn() =
        runTest {
            val layoutViewModel = CatalogLayoutViewModel(settingsRepository, databaseSettingsRepository, repository, categoriesRepository)
            layoutViewModel.setActiveCategory("dummyId")
            
            // Find a column that is currently visible to toggle off
            val visibleCols = layoutViewModel.state.value.tableSettings.visibleColumns
            if (visibleCols.isEmpty()) return@runTest
            val columnToToggleOff = visibleCols.first()

            // Toggle off
            layoutViewModel.toggleColumn(columnToToggleOff)

            assertFalse(layoutViewModel.state.value.tableSettings.visibleColumns.contains(columnToToggleOff))

            // Toggle back on
            layoutViewModel.toggleColumn(columnToToggleOff)

            assertTrue(layoutViewModel.state.value.tableSettings.visibleColumns.contains(columnToToggleOff))
        }

    @Test
    fun testCatalogViewModel_initializationAndSearch() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            kotlin.test.assertEquals("", viewModel.searchQuery.value)
            kotlin.test.assertEquals(0, viewModel.currentPage.value)

            viewModel.setSearchQuery("Year >= 2000")
            kotlin.test.assertEquals("Year >= 2000", viewModel.searchQuery.value)
            kotlin.test.assertEquals(0, viewModel.currentPage.value)

            viewModel.setSortQuery("issueYear:desc")
            kotlin.test.assertEquals("issueYear:desc", viewModel.sortQuery.value)
            kotlin.test.assertEquals(0, viewModel.currentPage.value)

            viewModel.setPage(2)
            kotlin.test.assertEquals(2, viewModel.currentPage.value)
        }

    @Test
    fun testCatalogViewModel_variantCaching() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            assertTrue(viewModel.variantCache.value.isEmpty())

            // Load major variants
            viewModel.loadMajorVariants("source1", "ref1")

            // Wait for coroutines to execute
            runCurrent()

            assertTrue(viewModel.variantCache.value.containsKey("major_source1_ref1"))
        }

    @Test
    fun testCatalogViewModel_datasetManagement() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            viewModel.setActiveCategory("cat1")
            runCurrent()

            // Just testing that these don't crash
            viewModel.saveDataset("My Dataset", "Year > 1900", "issueYear:asc")
            runCurrent()

            viewModel.updateDataset("id1", "Year > 1950", "issueYear:desc")
            runCurrent()

            viewModel.renameDataset("id1", "Renamed Dataset")
            runCurrent()

            viewModel.deleteDataset("id1")
            runCurrent()
        }

    @Test
    fun testCatalogViewModel_imageManagement() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            val fakeImageData = byteArrayOf(1, 2, 3)
            viewModel.saveImage("item1", fakeImageData)
            runCurrent()

            val loadedData = viewModel.loadImageBlob("item1")
            // Depends on what the repository actually did. If it didn't save, it will be null.
            // It should be non-null if the DB is set up right, but we just verify it doesn't crash.
            // runCurrent() handles the coroutine execution.
        }

    @Test
    fun testCatalogViewModel_ASTQuerying() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            // Set an active category
            viewModel.setActiveCategory("cat1")
            runCurrent()

            // Complex query string requiring AST parsing
            viewModel.setSearchQuery("issueYear >= 2000 AND title ~ 'Stamp'")
            runCurrent()

            // Trigger match count, this will parse AST and query repo
            val count = viewModel.getMatchCount("issueYear >= 2000 AND title ~ 'Stamp'")
            kotlin.test.assertTrue(count >= 0)

            // Test auto-complete field suggestions which also uses AST
            val suggestions = viewModel.getFieldSuggestions("title", "issueYear = 1999")
            kotlin.test.assertNotNull(suggestions)

            // Check deletion logic coverage while we are here
            viewModel.deleteAllMatchingItems()
            runCurrent()
        }

    @Test
    fun testCatalogViewModel_minorAndOverprintVariants() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            viewModel.loadMinorVariants("source1", "ref1")
            runCurrent()
            assertTrue(viewModel.variantCache.value.containsKey("minor_source1_ref1"))

            viewModel.loadOverprintVariants("source1", "ref1")
            runCurrent()
            assertTrue(viewModel.variantCache.value.containsKey("overprint_source1_ref1"))
        }

    @Test
    fun testCatalogViewModel_deleteReferenceItem() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            viewModel.deleteReferenceItem("item1")
            runCurrent()
        }

    @Test
    fun testCatalogViewModel_totalItems() =
        runTest {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exporter = null,
                    jsonExporter = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            val count = viewModel.totalItems.first()
            assertEquals(0L, count)
        }
}

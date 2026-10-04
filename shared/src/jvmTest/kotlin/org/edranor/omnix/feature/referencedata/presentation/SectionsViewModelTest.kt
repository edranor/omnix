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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SectionsViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var sectionRepository: CatalogSectionRepository
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var viewModel: SectionsViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        sectionRepository = CatalogSectionRepository(database, testDispatcher)
        countriesRepository = CountriesRepository(database, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )

        database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")

        viewModel =
            SectionsViewModel(
                repository = sectionRepository,
                countriesRepository = countriesRepository,
                categoriesRepository = categoriesRepository,
                defaultDispatcher = testDispatcher,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitialState() {
        val state = viewModel.state.value
        assertFalse(state.isAddingSection)
        assertNull(state.editingSection)
        assertNull(state.deletingSection)
        assertNull(state.appError)
        assertNull(state.selectedCategoryId)
        assertNull(state.selectedCountryId)
    }

    @Test
    fun testSetAddingSection() {
        viewModel.processIntent(SectionsViewModel.Intent.SetAddingSection(true))
        assertTrue(viewModel.state.value.isAddingSection)

        viewModel.processIntent(SectionsViewModel.Intent.SetAddingSection(false))
        assertFalse(viewModel.state.value.isAddingSection)
    }

    @Test
    fun testSetEditingSection() {
        val section =
            CatalogSectionModel(
                id = "sec-1",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "Definitives",
            )
        viewModel.processIntent(SectionsViewModel.Intent.SetEditingSection(section))
        assertEquals(section, viewModel.state.value.editingSection)

        viewModel.processIntent(SectionsViewModel.Intent.SetEditingSection(null))
        assertNull(viewModel.state.value.editingSection)
    }

    @Test
    fun testCategoryAndCountryFilter() {
        viewModel.processIntent(SectionsViewModel.Intent.SelectCategory("cat_stamps"))
        assertEquals("cat_stamps", viewModel.state.value.selectedCategoryId)

        viewModel.processIntent(SectionsViewModel.Intent.SelectCountry("co_gb"))
        assertEquals("co_gb", viewModel.state.value.selectedCountryId)

        viewModel.processIntent(SectionsViewModel.Intent.SelectCategory(null))
        assertNull(viewModel.state.value.selectedCategoryId)

        viewModel.processIntent(SectionsViewModel.Intent.SelectCountry(null))
        assertNull(viewModel.state.value.selectedCountryId)
    }

    @Test
    fun testSaveSection() =
        runTest {
            viewModel.processIntent(SectionsViewModel.Intent.SetAddingSection(true))

            val newSection =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Definitives",
                    displayName = "Defs",
                    startYear = 1900,
                    endYear = 1950,
                )
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(newSection))

            assertFalse(viewModel.state.value.isAddingSection)
            assertNull(viewModel.state.value.editingSection)

            val sections = viewModel.sections.first { it.isNotEmpty() }
            assertEquals(1, sections.size)
            assertEquals("Definitives", sections[0].name)
            assertEquals("Defs", sections[0].displayName)
            assertEquals("cat_stamps", sections[0].categoryId)
            assertEquals("co_gb", sections[0].countryId)
            assertEquals(1900L, sections[0].startYear)
            assertEquals(1950L, sections[0].endYear)
        }

    @Test
    fun testAttemptDeleteSectionConfirmAndCancel() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Temporary",
                )
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(section))

            val saved = viewModel.sections.first { it.isNotEmpty() }.first()

            // Test cancel delete
            viewModel.processIntent(SectionsViewModel.Intent.AttemptDeleteSection(saved))
            assertEquals(saved, viewModel.state.value.deletingSection)

            viewModel.processIntent(SectionsViewModel.Intent.CancelDeleteSection)
            assertNull(viewModel.state.value.deletingSection)

            // Test confirm delete
            viewModel.processIntent(SectionsViewModel.Intent.AttemptDeleteSection(saved))
            assertEquals(saved, viewModel.state.value.deletingSection)

            viewModel.processIntent(SectionsViewModel.Intent.ConfirmDeleteSection)
            assertNull(viewModel.state.value.deletingSection)

            val remaining = viewModel.sections.first { it.isEmpty() }
            assertTrue(remaining.isEmpty())
        }

    @Test
    fun testReorderSection() =
        runTest {
            val section1 =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Definitives",
                    sortOrder = 0L,
                )
            val section2 =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Commemoratives",
                    sortOrder = 1L,
                )
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(section1))
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(section2))

            val all = viewModel.sections.first { it.size == 2 }
            val first = all.find { it.name == "Definitives" }
            assertNotNull(first)

            // Move first down (+1)
            viewModel.processIntent(SectionsViewModel.Intent.ReorderSection(first, 1))

            val reordered =
                viewModel.sections.first { list ->
                    list.find { it.name == "Definitives" }?.sortOrder == 1L
                }
            val updatedFirst = reordered.find { it.name == "Definitives" }
            val updatedSecond = reordered.find { it.name == "Commemoratives" }

            assertEquals(1L, updatedFirst?.sortOrder)
            assertEquals(0L, updatedSecond?.sortOrder)
        }

    @Test
    fun testReorderSection_withDuplicateSortOrders_movesOnlyOnePosition() =
        runTest {
            val s1 =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Section A",
                    startYear = 1900,
                    sortOrder = 0L,
                )
            val s2 =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Section B",
                    startYear = 1950,
                    sortOrder = 0L,
                )
            val s3 =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Section C",
                    startYear = 2000,
                    sortOrder = 0L,
                )
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(s1))
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(s2))
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(s3))

            val all = viewModel.sections.first { it.size == 3 }
            val itemA = all.find { it.name == "Section A" }!!
            val itemB = all.find { it.name == "Section B" }!!
            val itemC = all.find { it.name == "Section C" }!!

            // Move Section A down by 1. It must move between B and C (not jump over C!)
            viewModel.processIntent(SectionsViewModel.Intent.ReorderSection(itemA, 1))

            val afterMove1 =
                viewModel.sections.first { list ->
                    val a = list.find { it.name == "Section A" }
                    val b = list.find { it.name == "Section B" }
                    a != null && b != null && a.sortOrder > b.sortOrder
                }
            val a1 = afterMove1.find { it.name == "Section A" }!!
            val b1 = afterMove1.find { it.name == "Section B" }!!
            val c1 = afterMove1.find { it.name == "Section C" }!!

            assertEquals(0L, b1.sortOrder)
            assertEquals(1L, a1.sortOrder)
            assertEquals(2L, c1.sortOrder)
        }

    @Test
    fun testReorderSection_boundaries_noOpWhenOutOfBounds() =
        runTest {
            val s1 =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Section A",
                    sortOrder = 0L,
                )
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(s1))

            val item = viewModel.sections.first { it.size == 1 }.first()

            // Move up when already top
            viewModel.processIntent(SectionsViewModel.Intent.ReorderSection(item, -1))
            assertEquals(0L, viewModel.sections.first().first().sortOrder)

            // Move down when already bottom
            viewModel.processIntent(SectionsViewModel.Intent.ReorderSection(item, 1))
            assertEquals(0L, viewModel.sections.first().first().sortOrder)
        }
}

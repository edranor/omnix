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
    fun testSectionsOrdering_temporalSortedChronologically_followedByNonTemporal() =
        runTest {
            val nonTemporalSpecialty =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Postage Due",
                    sectionType = CatalogSectionModel.TYPE_SPECIALTY,
                    sortOrder = 1L,
                )
            val nonTemporalThematic =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Airmail",
                    sectionType = CatalogSectionModel.TYPE_SPECIALTY,
                    sortOrder = 0L,
                )
            val temporalEarly =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Victoria",
                    startYear = 1840,
                    endYear = 1901,
                    sectionType = CatalogSectionModel.TYPE_TEMPORAL,
                )
            val temporalLate =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "George V",
                    startYear = 1910,
                    endYear = 1936,
                    sectionType = CatalogSectionModel.TYPE_TEMPORAL,
                )

            // Save in arbitrary order
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(nonTemporalSpecialty))
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(temporalLate))
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(nonTemporalThematic))
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(temporalEarly))

            val all = viewModel.sections.first { it.size == 4 }
            val names = all.map { it.name }
            // Temporal sections come first in chronological order (Victoria 1840, then George V 1910)
            // Followed by non-temporal sections ordered by sortOrder (Airmail order 0, then Postage Due order 1)
            assertEquals(listOf("Victoria", "George V", "Airmail", "Postage Due"), names)
        }

    @Test
    fun testDeletingCurrentlyEditedSectionClosesInspector() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "sec_open",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Open In Inspector",
                )
            viewModel.processIntent(SectionsViewModel.Intent.SaveSection(section))
            val saved = viewModel.sections.first { it.isNotEmpty() }.single()

            viewModel.processIntent(SectionsViewModel.Intent.SetEditingSection(saved))
            assertEquals(saved.id, viewModel.state.value.editingSection?.id)

            viewModel.processIntent(SectionsViewModel.Intent.AttemptDeleteSection(saved))
            viewModel.processIntent(SectionsViewModel.Intent.ConfirmDeleteSection)

            assertNull(viewModel.state.value.deletingSection)
            assertNull(viewModel.state.value.editingSection, "Inspector must close when deleting the section being edited")
        }

    @Test
    fun testSaveSectionWithNewGroupCreatesGroupAndScopesSectionToIt() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher()
            database.collectiblesQueries.insertCountry("co_ca", "Canada", "CA", "Canada")
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, dispatcher)
            val vmWithGroups =
                SectionsViewModel(
                    repository = sectionRepository,
                    countriesRepository = countriesRepository,
                    categoriesRepository = categoriesRepository,
                    countryGroupRepository = groupRepo,
                    defaultDispatcher = dispatcher,
                )

            vmWithGroups.processIntent(
                SectionsViewModel.Intent.SaveSectionWithNewGroup(
                    section =
                        CatalogSectionModel(
                            id = "sec_new_grp",
                            categoryId = "cat_stamps",
                            name = "King George VI",
                            startYear = 1936L,
                            endYear = 1952L,
                        ),
                    groupName = "Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_ca"),
                ),
            )

            val createdGroup = groupRepo.getAllGroups().first().single()
            assertEquals("Commonwealth", createdGroup.name)
            assertEquals(listOf("co_ca", "co_gb"), createdGroup.memberCountryIds)

            val savedSection = sectionRepository.getSectionById("sec_new_grp").first()
            kotlin.test.assertNotNull(savedSection)
            assertEquals(createdGroup.id, savedSection.countryGroupId)
            assertNull(savedSection.countryId)
            assertFalse(savedSection.appliesToAllCountries)
        }
}

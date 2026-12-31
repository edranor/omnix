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
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.CountryGroupRepository
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CountryGroupsViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var countryGroupRepository: CountryGroupRepository
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var viewModel: CountryGroupsViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        countryGroupRepository = CountryGroupRepository(database, testDispatcher)
        countriesRepository = CountriesRepository(database, testDispatcher)

        database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
        database.collectiblesQueries.insertCountry("co_ca", "Canada", "CA", "Canada")

        viewModel =
            CountryGroupsViewModel(
                repository = countryGroupRepository,
                countriesRepository = countriesRepository,
                catalogSectionRepository = org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(database, testDispatcher),
                defaultDispatcher = testDispatcher,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitialState() =
        runTest {
            val state = viewModel.state.value
            assertNull(state.appError)
            assertNull(state.editingGroup)
            assertNull(state.deletingGroup)
            assertFalse(state.isAddingGroup)

            val countries = viewModel.countries.first()
            assertEquals(2, countries.size)
        }

    @Test
    fun testSaveGroupIntent() =
        runTest {
            val group =
                CountryGroupModel(
                    id = "grp_test",
                    name = "Test Group",
                    displayName = "TG",
                    code = "TG",
                    memberCountryIds = listOf("co_gb"),
                )
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(group))

            val groups = viewModel.groups.first()
            assertEquals(1, groups.size)
            assertEquals("Test Group", groups[0].name)
            assertEquals("TG", groups[0].displayName)
            assertEquals(listOf("co_gb"), groups[0].memberCountryIds)
        }

    @Test
    fun testDeleteGroupWorkflow() =
        runTest {
            val group = CountryGroupModel(id = "grp_del", name = "Group to Delete")
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(group))
            assertEquals(1, viewModel.groups.first().size)

            viewModel.processIntent(CountryGroupsViewModel.Intent.AttemptDeleteGroup(group))
            assertEquals("grp_del", viewModel.state.value.deletingGroup?.id)

            viewModel.processIntent(CountryGroupsViewModel.Intent.ConfirmDeleteGroup())
            assertNull(viewModel.state.value.deletingGroup)
            assertTrue(viewModel.groups.first().isEmpty())
        }

    @Test
    fun testDeleteGroupCountsScopedSectionsAndOptionallyDeletesThem() =
        runTest {
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(database, UnconfinedTestDispatcher())
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)

            val group = CountryGroupModel(id = "grp_cw", name = "Commonwealth", memberCountryIds = listOf("co_gb", "co_ca"))
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(group))
            sectionRepo.saveSection(
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_cw_kgvi",
                    categoryId = "cat_stamps",
                    name = "King George VI",
                    countryGroupId = "grp_cw",
                ),
            )

            viewModel.processIntent(CountryGroupsViewModel.Intent.AttemptDeleteGroup(group))
            assertEquals(1, viewModel.state.value.deletingGroupSectionCount)

            viewModel.processIntent(CountryGroupsViewModel.Intent.ConfirmDeleteGroup(deleteScopedSections = true))
            assertNull(viewModel.state.value.deletingGroup)
            assertNull(sectionRepo.getSectionById("sec_cw_kgvi").first())
        }

    @Test
    fun testCancelDelete() =
        runTest {
            val group = CountryGroupModel(id = "grp_cancel", name = "Cancel Me")
            viewModel.processIntent(CountryGroupsViewModel.Intent.AttemptDeleteGroup(group))
            assertNotNull(viewModel.state.value.deletingGroup)

            viewModel.processIntent(CountryGroupsViewModel.Intent.CancelDeleteGroup)
            assertNull(viewModel.state.value.deletingGroup)
        }

    @Test
    fun testUpdateGroupMembersUpdatesGroupsFlow() =
        runTest {
            val group =
                CountryGroupModel(
                    id = "grp_vm_test",
                    name = "VM Test Group",
                    memberCountryIds = listOf("co_gb"),
                )
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(group))

            val initialGroups = viewModel.groups.first()
            assertEquals(1, initialGroups.size)
            assertEquals(1, initialGroups[0].memberCountryIds.size)
            assertEquals(listOf("co_gb"), initialGroups[0].memberCountryIds)

            // Edit group: add member country
            val updatedGroup =
                group.copy(
                    memberCountryIds = listOf("co_gb", "co_ca"),
                )
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(updatedGroup))

            val updatedGroups = viewModel.groups.first()
            assertEquals(1, updatedGroups.size)
            assertEquals(2, updatedGroups[0].memberCountryIds.size)
            assertTrue(updatedGroups[0].memberCountryIds.contains("co_gb"))
            assertTrue(updatedGroups[0].memberCountryIds.contains("co_ca"))
        }

    @Test
    fun testDeletingCurrentlyEditedGroupClosesInspector() =
        runTest {
            val group = CountryGroupModel(id = "grp_open", name = "Open In Inspector", memberCountryIds = listOf("co_gb"))
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(group))
            viewModel.processIntent(CountryGroupsViewModel.Intent.SetEditingGroup(group))
            assertEquals("grp_open", viewModel.state.value.editingGroup?.id)

            viewModel.processIntent(CountryGroupsViewModel.Intent.AttemptDeleteGroup(group))
            viewModel.processIntent(CountryGroupsViewModel.Intent.ConfirmDeleteGroup(deleteScopedSections = false))

            assertNull(viewModel.state.value.deletingGroup)
            assertNull(viewModel.state.value.editingGroup, "Inspector must close when deleting the group being edited")
        }

    @Test
    fun testSaveGroupRejectsDuplicateNameAndCodeWithFriendlyError() =
        runTest {
            val original =
                CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    code = "CW",
                    memberCountryIds = listOf("co_gb"),
                )
            viewModel.processIntent(CountryGroupsViewModel.Intent.SaveGroup(original))

            // Attempt creating a second group with duplicate name (different casing + spaces)
            viewModel.processIntent(CountryGroupsViewModel.Intent.SetAddingGroup(true))
            viewModel.processIntent(
                CountryGroupsViewModel.Intent.SaveGroup(
                    CountryGroupModel(id = "", name = "  british commonwealth  "),
                ),
            )
            assertTrue(viewModel.state.value.isAddingGroup, "Add inspector should stay open on duplicate name")
            assertTrue(
                viewModel.state.value.appError.orEmpty().contains("already exists", ignoreCase = true),
                "Duplicate name should produce a friendly error message",
            )
            assertEquals(1, viewModel.groups.first().size)

            // Attempt creating a second group with duplicate code
            viewModel.processIntent(CountryGroupsViewModel.Intent.ClearError)
            viewModel.processIntent(
                CountryGroupsViewModel.Intent.SaveGroup(
                    CountryGroupModel(id = "", name = "Other Group", code = "cw"),
                ),
            )
            assertTrue(
                viewModel.state.value.appError.orEmpty().contains("code", ignoreCase = true),
                "Duplicate code should produce a friendly error message",
            )
            assertEquals(1, viewModel.groups.first().size)
        }
}

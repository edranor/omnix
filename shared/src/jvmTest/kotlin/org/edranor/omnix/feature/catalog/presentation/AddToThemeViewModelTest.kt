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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ThemeRepositoryImpl
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddToThemeViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var themeRepository: ThemeRepositoryImpl
    private lateinit var viewModel: AddToThemeViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        themeRepository = ThemeRepositoryImpl(database, testDispatcher)
        viewModel = AddToThemeViewModel(themeRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun insertTestItem(id: String) {
        database.collectiblesQueries.insertReferenceItem(
            id = id,
            category_id = "cat1",
            country_id = null,
            title = "Item $id",
            issue_year = 2020,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = id,
            details = "{}",
        )
    }

    @Test
    fun testLoadThemes_whenEmpty_defaultsToCreatingNewTheme() =
        runTest {
            viewModel.loadThemes()
            val state = viewModel.state.value
            assertTrue(state.availableThemes.isEmpty())
            assertTrue(state.isCreatingNewTheme)
            assertNull(state.selectedThemeId)
            assertFalse(state.isLoading)
        }

    @Test
    fun testLoadThemes_withExistingThemes_selectsInitial() =
        runTest {
            themeRepository.insertTheme(ThemeModel(id = "th1", name = "Aviation"))
            themeRepository.insertTheme(ThemeModel(id = "th2", name = "Space"))

            viewModel.loadThemes(initialThemeId = "th2")
            val state = viewModel.state.value
            assertEquals(2, state.availableThemes.size)
            assertEquals("th2", state.selectedThemeId)
            assertFalse(state.isCreatingNewTheme)
        }

    @Test
    fun testSaveItemsToTheme_toExistingTheme() =
        runTest {
            insertTestItem("item_a")
            insertTestItem("item_b")
            themeRepository.insertTheme(ThemeModel(id = "th_flora", name = "Flora"))

            viewModel.loadThemes()
            viewModel.selectTheme("th_flora")

            var successName: String? = null
            viewModel.saveItemsToTheme(listOf("item_a", "item_b")) { name ->
                successName = name
            }

            assertEquals("Flora", successName)
            val assignedItems = themeRepository.getReferenceItemsForTheme("th_flora")
            assertEquals(2, assignedItems.size)
        }

    @Test
    fun testSaveItemsToTheme_createNewThemeWithParent() =
        runTest {
            insertTestItem("item_jet")
            themeRepository.insertTheme(ThemeModel(id = "th_transport", name = "Transport"))

            viewModel.loadThemes()
            viewModel.setIsCreatingNewTheme(true)
            viewModel.setNewThemeName("Commercial Aviation")
            viewModel.setNewThemeParentId("th_transport")
            viewModel.setNewThemeDescription("Passenger jets and airliners")

            var successName: String? = null
            viewModel.saveItemsToTheme(listOf("item_jet")) { name ->
                successName = name
            }

            assertEquals("Commercial Aviation", successName)
            val allThemes = themeRepository.getAllThemes()
            val created = allThemes.find { it.name == "Commercial Aviation" }
            assertNotNull(created)
            assertEquals("th_transport", created.parentThemeId)
            assertEquals("Passenger jets and airliners", created.description)

            val items = themeRepository.getReferenceItemsForTheme(created.id)
            assertEquals(1, items.size)
            assertEquals("item_jet", items[0].id)
        }

    @Test
    fun testSaveItemsToTheme_validationErrors() =
        runTest {
            // Empty items list
            viewModel.saveItemsToTheme(emptyList()) {}
            assertEquals("No items selected to add to theme.", viewModel.state.value.errorMessage)

            // Creating new theme with blank name
            viewModel.setIsCreatingNewTheme(true)
            viewModel.setNewThemeName("   ")
            viewModel.saveItemsToTheme(listOf("item1")) {}
            assertEquals("Theme name cannot be empty.", viewModel.state.value.errorMessage)
        }
}

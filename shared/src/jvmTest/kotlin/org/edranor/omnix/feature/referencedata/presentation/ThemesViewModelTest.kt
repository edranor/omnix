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
class ThemesViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ThemeRepositoryImpl
    private lateinit var viewModel: ThemesViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        repository = ThemeRepositoryImpl(database, testDispatcher)
        viewModel = ThemesViewModel(repository, testDispatcher)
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
            assertNull(state.editingTheme)
            assertNull(state.deletingTheme)
            assertFalse(state.isAddingTheme)

            val initialThemes = viewModel.themes.first()
            assertTrue(initialThemes.isEmpty())
        }

    @Test
    fun testSetAddingAndEditingState() =
        runTest {
            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            assertTrue(viewModel.state.value.isAddingTheme)

            val dummy = ThemeModel(id = "th_1", name = "Aviation")
            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(dummy))
            assertEquals(dummy, viewModel.state.value.editingTheme)

            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(false))
            assertFalse(viewModel.state.value.isAddingTheme)

            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(null))
            assertNull(viewModel.state.value.editingTheme)
        }

    @Test
    fun testSaveNewTheme() =
        runTest {
            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            val newTheme =
                ThemeModel(
                    id = "",
                    name = "Space Exploration",
                    description = "Manned and unmanned spaceflight",
                )
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(newTheme))

            val currentThemes = viewModel.themes.first()
            assertEquals(1, currentThemes.size)
            assertEquals("Space Exploration", currentThemes[0].name)
            assertEquals("Manned and unmanned spaceflight", currentThemes[0].description)
            assertNull(currentThemes[0].parentThemeId)
            assertTrue(currentThemes[0].id.isNotBlank())
            assertFalse(viewModel.state.value.isAddingTheme)
            assertNull(viewModel.state.value.appError)
        }

    @Test
    fun testSaveThemeWithParent() =
        runTest {
            val parent = ThemeModel(id = "parent_1", name = "Transport")
            repository.insertTheme(parent)

            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            val child =
                ThemeModel(
                    id = "child_1",
                    name = "Railways",
                    parentThemeId = "parent_1",
                )
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(child))

            val currentThemes = viewModel.themes.first()
            assertEquals(2, currentThemes.size)
            val savedChild = currentThemes.find { it.name == "Railways" }
            assertNotNull(savedChild)
            assertEquals("parent_1", savedChild.parentThemeId)
        }

    @Test
    fun testUpdateExistingTheme() =
        runTest {
            val theme = ThemeModel(id = "th_orig", name = "Original Name", description = "Old Desc")
            repository.insertTheme(theme)

            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(theme))
            val updated = theme.copy(name = "Updated Name", description = "New Desc")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(updated))

            val currentThemes = viewModel.themes.first()
            assertEquals(1, currentThemes.size)
            assertEquals("Updated Name", currentThemes[0].name)
            assertEquals("New Desc", currentThemes[0].description)
            assertNull(viewModel.state.value.editingTheme)
        }

    @Test
    fun testDeleteThemeWorkflow() =
        runTest {
            val theme = ThemeModel(id = "th_del", name = "Theme to Delete")
            repository.insertTheme(theme)
            assertEquals(1, viewModel.themes.first().size)

            viewModel.processIntent(ThemesViewModel.Intent.AttemptDeleteTheme(theme))
            assertEquals("th_del", viewModel.state.value.deletingTheme?.id)

            viewModel.processIntent(ThemesViewModel.Intent.ConfirmDeleteTheme)
            assertNull(viewModel.state.value.deletingTheme)
            assertTrue(viewModel.themes.first().isEmpty())
        }

    @Test
    fun testCancelDeleteTheme() =
        runTest {
            val theme = ThemeModel(id = "th_keep", name = "Keep Me")
            repository.insertTheme(theme)

            viewModel.processIntent(ThemesViewModel.Intent.AttemptDeleteTheme(theme))
            assertNotNull(viewModel.state.value.deletingTheme)

            viewModel.processIntent(ThemesViewModel.Intent.CancelDeleteTheme)
            assertNull(viewModel.state.value.deletingTheme)
            assertEquals(1, viewModel.themes.first().size)
        }

    @Test
    fun testCyclePreventionSelfParent() =
        runTest {
            val theme = ThemeModel(id = "th_cycle_1", name = "Self Parent Theme")
            repository.insertTheme(theme)

            val invalid = theme.copy(parentThemeId = "th_cycle_1")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(invalid))

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("own parent", ignoreCase = true))

            val persisted = repository.getThemeById("th_cycle_1")
            assertNull(persisted?.parentThemeId)
        }

    @Test
    fun testCyclePreventionDescendantParent() =
        runTest {
            val root = ThemeModel(id = "root", name = "Root Theme")
            val child = ThemeModel(id = "child", name = "Child Theme", parentThemeId = "root")
            val grandchild = ThemeModel(id = "grandchild", name = "Grandchild Theme", parentThemeId = "child")
            repository.insertTheme(root)
            repository.insertTheme(child)
            repository.insertTheme(grandchild)

            // Attempt to make root a child of grandchild (creating cycle: grandchild -> root -> child -> grandchild)
            val invalidRoot = root.copy(parentThemeId = "grandchild")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(invalidRoot))

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("circular hierarchy", ignoreCase = true))

            val persistedRoot = repository.getThemeById("root")
            assertNull(persistedRoot?.parentThemeId)
        }

    @Test
    fun testEmptyNameValidation() =
        runTest {
            val invalid = ThemeModel(id = "th_empty", name = "   ")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(invalid))

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("cannot be empty", ignoreCase = true))
            assertTrue(viewModel.themes.first().isEmpty())
        }

    @Test
    fun testDuplicateNameValidation() =
        runTest {
            val existing = ThemeModel(id = "th_exist", name = "Existing Name")
            repository.insertTheme(existing)

            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            val duplicate = ThemeModel(id = "", name = "EXISTING NAME")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(duplicate))

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("already exists", ignoreCase = true))
            assertEquals(1, viewModel.themes.first().size)
        }

    @Test
    fun testClearErrorIntent() =
        runTest {
            val invalid = ThemeModel(id = "th_err", name = "")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(invalid))
            assertNotNull(viewModel.state.value.appError)

            viewModel.processIntent(ThemesViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)
        }

    @Test
    fun testGetDescendantThemeIdsResolution() {
        val root = ThemeModel(id = "root", name = "Root")
        val childA = ThemeModel(id = "childA", name = "Child A", parentThemeId = "root")
        val childB = ThemeModel(id = "childB", name = "Child B", parentThemeId = "root")
        val grandchildA1 = ThemeModel(id = "gcA1", name = "Grandchild A1", parentThemeId = "childA")
        val otherRoot = ThemeModel(id = "otherRoot", name = "Other Root")

        val allThemes = listOf(root, childA, childB, grandchildA1, otherRoot)

        val rootDescendants = getDescendantThemeIds("root", allThemes)
        assertEquals(setOf("childA", "childB", "gcA1"), rootDescendants)

        val childADescendants = getDescendantThemeIds("childA", allThemes)
        assertEquals(setOf("gcA1"), childADescendants)

        val childBDescendants = getDescendantThemeIds("childB", allThemes)
        assertTrue(childBDescendants.isEmpty())

        val otherRootDescendants = getDescendantThemeIds("otherRoot", allThemes)
        assertTrue(otherRootDescendants.isEmpty())
    }

    @Test
    fun testSetAddingThemeClearsEditingTheme() =
        runTest {
            val dummy = ThemeModel(id = "th_1", name = "Aviation")
            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(dummy))
            assertEquals(dummy, viewModel.state.value.editingTheme)
            assertFalse(viewModel.state.value.isAddingTheme)

            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            assertTrue(viewModel.state.value.isAddingTheme)
            assertNull(viewModel.state.value.editingTheme)
        }

    @Test
    fun testSetEditingThemeClearsAddingTheme() =
        runTest {
            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            assertTrue(viewModel.state.value.isAddingTheme)

            val dummy = ThemeModel(id = "th_1", name = "Aviation")
            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(dummy))
            assertEquals(dummy, viewModel.state.value.editingTheme)
            assertFalse(viewModel.state.value.isAddingTheme)
        }

    @Test
    fun testConfirmDeleteClearsEditingThemeIfDeleted() =
        runTest {
            val theme = ThemeModel(id = "th_del_edit", name = "Delete While Editing")
            repository.insertTheme(theme)

            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(theme))
            assertEquals(theme, viewModel.state.value.editingTheme)

            viewModel.processIntent(ThemesViewModel.Intent.AttemptDeleteTheme(theme))
            viewModel.processIntent(ThemesViewModel.Intent.ConfirmDeleteTheme)

            assertNull(viewModel.state.value.deletingTheme)
            assertNull(viewModel.state.value.editingTheme)
            assertTrue(viewModel.themes.first().isEmpty())
        }

    @Test
    fun testUpdateThemeWithoutChangingName() =
        runTest {
            val theme = ThemeModel(id = "th_keep_name", name = "Same Name", description = "Old Desc")
            repository.insertTheme(theme)

            viewModel.processIntent(ThemesViewModel.Intent.SetEditingTheme(theme))
            val updated = theme.copy(description = "Updated Desc")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(updated))

            assertNull(viewModel.state.value.appError)
            val current = viewModel.themes.first()
            assertEquals(1, current.size)
            assertEquals("Same Name", current[0].name)
            assertEquals("Updated Desc", current[0].description)
        }

    @Test
    fun testParentMustExistValidation() =
        runTest {
            val invalid = ThemeModel(id = "th_orphan", name = "Orphan", parentThemeId = "non_existent_parent")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(invalid))

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("does not exist", ignoreCase = true))
            assertTrue(viewModel.themes.first().isEmpty())
        }

    @Test
    fun testAddThemeAlwaysGeneratesNewIdEvenIfThemeModelHadId() =
        runTest {
            val existing = ThemeModel(id = "existing_id", name = "Existing Theme")
            repository.insertTheme(existing)

            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            // Passing a ThemeModel that happens to have existing_id, but isAdding is true
            val newThemeWithStaleId = ThemeModel(id = "existing_id", name = "Brand New Theme")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(newThemeWithStaleId))

            assertNull(viewModel.state.value.appError)
            val all = viewModel.themes.first()
            assertEquals(2, all.size)
            val brandNew = all.find { it.name == "Brand New Theme" }
            assertNotNull(brandNew)
            assertTrue(brandNew.id != "existing_id")
            val original = all.find { it.name == "Existing Theme" }
            assertNotNull(original)
            assertEquals("existing_id", original.id)
        }

    @Test
    fun testWhitespaceTrimmedNameDuplicateDetection() =
        runTest {
            val existing = ThemeModel(id = "th_space", name = "Aviation")
            repository.insertTheme(existing)

            viewModel.processIntent(ThemesViewModel.Intent.SetAddingTheme(true))
            val duplicateWithSpaces = ThemeModel(id = "", name = "  aviation  ")
            viewModel.processIntent(ThemesViewModel.Intent.SaveTheme(duplicateWithSpaces))

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("already exists", ignoreCase = true))
            assertEquals(1, viewModel.themes.first().size)
        }
}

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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ExportDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var variantsRepository: VariantsRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var viewModel: CatalogViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database,
                CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        val settings = MapSettings()
        settingsRepository = SettingsRepository(settings)
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        variantsRepository = VariantsRepository(database, testDispatcher)
        imageRepository = ImageRepository(database, testDispatcher)

        viewModel =
            CatalogViewModel(
                repository = repository,
                categoriesRepository = categoriesRepository,
                settingsRepository = settingsRepository,
                exportUseCases = null,
                searchUseCases = null,
                imageManagementUseCases = null,
                coreSchemaManager =
                    CoreSchemaManager(
                        databaseSettingsRepository,
                        settingsRepository,
                    ),
            )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testExportDialog_initialStateRendersCorrectly() {
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = {},
                onExportRequested = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Export Data").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current View", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("All Items", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("CSV").assertIsDisplayed()
        composeTestRule.onNodeWithText("JSON").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun testExportDialog_cancelInvokesDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = { dismissed = true },
                onExportRequested = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testExportDialog_closeButtonInvokesDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = { dismissed = true },
                onExportRequested = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithContentDescription("Close").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testExportDialog_switchFormatToJsonDisplaysJsonOptions() {
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = {},
                onExportRequested = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("JSON").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("JSON Archive Options").assertIsDisplayed()
        composeTestRule.onNodeWithText("Include Images").assertIsDisplayed()
        composeTestRule.onNodeWithText("Include Section Definitions").assertIsDisplayed()
        composeTestRule.onNodeWithText("Include Relevant Sets").assertIsDisplayed()
    }

    @Test
    fun testExportDialog_scopeSelectionToggles() {
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = {},
                onExportRequested = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("All Items", substring = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Current View", substring = true).performClick()
        composeTestRule.waitForIdle()
    }
}

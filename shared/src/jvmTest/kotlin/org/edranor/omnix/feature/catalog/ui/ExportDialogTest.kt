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
import androidx.compose.ui.test.performScrollTo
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

    @Test
    fun testExportDialog_copyrightOptionsAndPublicSharePreset() {
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = {},
                onExportRequested = { _, _ -> },
            )
        }

        // Visible for default CSV format
        composeTestRule.onNodeWithText("Copyright & Third-Party Data").assertIsDisplayed()
        composeTestRule.onNodeWithText("Include Catalog References").assertIsDisplayed()
        composeTestRule.onNodeWithText("Include External Source References").assertIsDisplayed()
        composeTestRule.onNodeWithText("Include Descriptions & Notes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Public Share Preset").assertIsDisplayed()

        // Clicking Public Share Preset toggles to Include All and shows re-import notice
        composeTestRule.onNodeWithText("Public Share Preset").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Include All").assertIsDisplayed()
        composeTestRule.onNodeWithText("Re-import note:", substring = true).assertIsDisplayed()

        // Switching to JSON reveals Catalog Guide Valuations while preserving preset state
        composeTestRule.onNodeWithText("JSON").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Include All").assertExists()
        composeTestRule.onNodeWithText("Include Catalog Guide Valuations").assertExists()
    }

    @Test
    fun testExportDialog_manualCsvUncheckSyncsPublicSharePresetButton() {
        composeTestRule.setContent {
            ExportDialog(
                viewModel = viewModel,
                onDismiss = {},
                onExportRequested = { _, _ -> },
            )
        }

        // Default CSV mode shows Public Share Preset
        composeTestRule.onNodeWithText("Public Share Preset").assertIsDisplayed()

        // Manually unchecking all 3 visible CSV copyright checkboxes flips preset button to Include All
        composeTestRule.onNodeWithText("Include Catalog References").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Include External Source References").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Include Descriptions & Notes").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Include All").performScrollTo().assertIsDisplayed()

        // Switching to JSON detects that JSON-only flags are still included and offers Public Share Preset
        composeTestRule.onNodeWithText("JSON").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Public Share Preset").assertExists()
    }

    @Test
    fun testExportDialog_hiddenJsonIncludeImagesDoesNotLeakIntoCsv() {
        val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
        val item =
            org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                id = "item_csv_leak_1",
                categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catId),
                title = "Penny Black",
                issueYear = 1840,
                details = mapOf("Colors" to "Black", "Images" to "10001.jpg"),
            )
        repository.insertReferenceItem(item)

        val csvExporter =
            org.edranor.omnix.exporter.CsvExporter(
                categoriesRepository = categoriesRepository,
                countriesRepository = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                dataSourcesRepository = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                publishersRepository = org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                databaseSettingsRepository = databaseSettingsRepository,
            )
        val exportUseCases =
            org.edranor.omnix.feature.catalog.domain.usecase.ExportUseCases(
                repository = repository,
                csvExporter = csvExporter,
                jsonExporter = null,
            )
        val vmWithExport =
            CatalogViewModel(
                repository = repository,
                categoriesRepository = categoriesRepository,
                settingsRepository = settingsRepository,
                exportUseCases = exportUseCases,
                searchUseCases = null,
                imageManagementUseCases = null,
                coreSchemaManager = CoreSchemaManager(databaseSettingsRepository, settingsRepository),
            )
        vmWithExport.setActiveCategory(catId)

        var exportedContent: String? = null
        var exportedFilename: String? = null

        composeTestRule.setContent {
            ExportDialog(
                viewModel = vmWithExport,
                onDismiss = {},
                onExportRequested = { content, filename ->
                    exportedContent = content
                    exportedFilename = filename
                },
            )
        }

        // Switch to JSON, uncheck ONLY Include Images (via row label), then switch back to CSV and export
        composeTestRule.onNodeWithText("JSON").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Include Images").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("CSV").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Export (", substring = true).performClick()
        composeTestRule.waitForIdle()

        val csv = exportedContent
        val filename = exportedFilename
        assertTrue(csv != null && csv.contains("10001.jpg"), "Hidden JSON includeImages=false must not strip CSV Images detail")
        assertTrue(
            filename != null && !filename.contains("_redacted") && !filename.contains("_public"),
            "Full CSV export filename must not have redaction suffix, got: $filename",
        )
    }
}

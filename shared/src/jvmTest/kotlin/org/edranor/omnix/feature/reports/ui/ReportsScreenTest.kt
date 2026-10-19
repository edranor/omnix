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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.reports.data.BuiltInReports
import org.edranor.omnix.feature.reports.data.ReportsRepositoryImpl
import org.edranor.omnix.feature.reports.domain.GenerateReportUseCase
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.presentation.ReportsViewModel
import org.edranor.omnix.feature.reports.ui.dialogs.TemplateEditorDialog
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ReportsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testReportCardDisplaysDetailsAndActions() {
        var runClicked = false
        var editTemplateClicked = false
        var cloneClicked = false
        var favoriteClicked = false

        composeTestRule.setContent {
            ReportCard(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                onRun = { runClicked = true },
                onEdit = {},
                onClone = { cloneClicked = true },
                onToggleFavorite = { favoriteClicked = true },
                onDelete = {},
            )
        }

        // Verify title and badges are displayed
        composeTestRule.onNodeWithText("Self-Contained Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("System").assertIsDisplayed()
        composeTestRule.onNodeWithText("Single File").assertIsDisplayed()
        composeTestRule.onNodeWithText("HTML").assertIsDisplayed()
        // Category pill is omitted because group headers display the category
        composeTestRule.onNodeWithText("Catalog & Web Showcase").assertDoesNotExist()

        // Click Run Report...
        composeTestRule.onNodeWithContentDescription("Run Report...").assertIsDisplayed().performClick()
        assertTrue(runClicked)

        // View Template and Edit buttons should NOT exist for system report
        composeTestRule.onNodeWithText("View Template").assertDoesNotExist()
        composeTestRule.onNodeWithText("Edit Template").assertDoesNotExist()
        composeTestRule.onNodeWithText("Edit Details").assertDoesNotExist()
        composeTestRule.onNodeWithText("Edit Report").assertDoesNotExist()

        // Click Clone
        composeTestRule.onNodeWithContentDescription("Clone as Custom Report").assertIsDisplayed().performClick()
        assertTrue(cloneClicked)

        // Click Favorite
        composeTestRule.onNodeWithContentDescription("Favorite").assertIsDisplayed().performClick()
        assertTrue(favoriteClicked)
    }

    @Test
    fun testCustomReportCardDisplaysEditReport() {
        var editClicked = false

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_1",
                name = "My Custom HTML Report",
                isSystem = false,
            )

        composeTestRule.setContent {
            ReportCard(
                report = customReport,
                isRunning = false,
                onRun = {},
                onEdit = { editClicked = true },
                onClone = {},
                onToggleFavorite = {},
                onDelete = {},
            )
        }

        // Verify Edit Report button is present and clickable
        composeTestRule.onNodeWithContentDescription("Edit Report").assertIsDisplayed().performClick()
        assertTrue(editClicked)

        // Card should not have separate Edit Template or Edit Details buttons
        composeTestRule.onNodeWithText("Edit Template").assertDoesNotExist()
        composeTestRule.onNodeWithText("Edit Details").assertDoesNotExist()
    }

    @Test
    fun testReportEditorDialogSavesUpdatedReportAndOpensTemplateEditor() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        composeTestRule.setContent {
            ReportEditorDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isNew = false,
                categories = emptyList(),
                savedDatasets = emptyList(),
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Edit Report: Self-Contained Web Showcase").assertIsDisplayed()

        // Initially no changes made -> Save Changes must be disabled
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()

        // Modify report name -> Save Changes becomes enabled
        composeTestRule.onNodeWithText("Self-Contained Web Showcase")
            .performTextReplacement("My Modified Web Showcase")
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()

        // Verify Edit Template... button exists and opens the dedicated template editor
        composeTestRule.onNodeWithText("Edit Template...").assertIsDisplayed().performClick()

        // Dedicated editor is displayed with Save Template initially disabled (no changes made yet)
        composeTestRule.onNodeWithText("Edit Template: My Modified Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Template").assertIsDisplayed().assertIsNotEnabled()

        // Click Item Variables dropdown button and pick Acquired From to make changes
        composeTestRule.onNodeWithText("Item Variables").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Acquired From").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()

        // Save report
        composeTestRule.onNodeWithText("Save Changes").assertIsDisplayed().performClick()

        val resultReport = assertNotNull(savedReport)
        assertEquals("My Modified Web Showcase", resultReport.name)
        assertTrue(resultReport.templateContent.contains("{{ item.acquiredFrom }}"))
    }

    @Test
    fun testCuratedFormatChecklistSelectAllAndDefaultOnly() {
        var selectedFormats = setOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF)
        var defaultFormat = ReportOutputFormat.HTML

        composeTestRule.setContent {
            org.edranor.omnix.feature.reports.ui.components.CuratedFormatChecklist(
                selectedFormats = selectedFormats,
                onFormatsChanged = { selectedFormats = it },
                defaultFormat = defaultFormat,
                onDefaultFormatChanged = { defaultFormat = it },
            )
        }

        // Verify Supported Output Formats checklist header and buttons are displayed
        composeTestRule.onNodeWithText("Supported Output Formats").assertIsDisplayed()
        composeTestRule.onNodeWithText("Select All").assertIsDisplayed().assertIsEnabled().performClick()
        val expectedAll = ReportOutputFormat.entries.filter { it != ReportOutputFormat.PLUGIN }.toSet()
        assertEquals(expectedAll, selectedFormats)

        // Re-compose with all formats selected
        composeTestRule.setContent {
            org.edranor.omnix.feature.reports.ui.components.CuratedFormatChecklist(
                selectedFormats = selectedFormats,
                onFormatsChanged = { selectedFormats = it },
                defaultFormat = defaultFormat,
                onDefaultFormatChanged = { defaultFormat = it },
            )
        }

        // Select All should now be disabled since all formats are enabled
        composeTestRule.onNodeWithText("Select All").assertIsNotEnabled()

        // Click Default Only
        composeTestRule.onNodeWithText("Default Only").assertIsEnabled().performClick()
        assertEquals(setOf(ReportOutputFormat.HTML), selectedFormats)
    }

    @Test
    fun testReportTemplateEditorDialogViewSystemReport() {
        var cloneClicked = false
        var dismissClicked = false

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                onSave = {},
                onCloneAndEdit = { cloneClicked = true },
                onDismiss = { dismissClicked = true },
            )
        }

        // Verify title indicates View Template and System badge is shown
        composeTestRule.onNodeWithText("View Template: Self-Contained Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("System (Built-in)").assertIsDisplayed()
        composeTestRule.onNodeWithText("HTML").assertIsDisplayed()

        // System reports are read-only: toolbar dropdowns should NOT exist
        composeTestRule.onNodeWithText("Item Variables").assertDoesNotExist()

        // Verify Clone & Edit button is available and works
        composeTestRule.onNodeWithText("Clone & Edit").assertIsDisplayed().performClick()
        assertTrue(cloneClicked)

        // Close dialog directly visible
        composeTestRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testReportTemplateEditorDialogEditCustomReport() {
        var savedContent: String? = null
        var dismissClicked = false

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_xyz",
                name = "My Custom Web Showcase",
                templateContent = "<h1>Initial Template</h1>",
                isSystem = false,
            )

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = customReport,
                onSave = { savedContent = it },
                onCloneAndEdit = null,
                onDismiss = { dismissClicked = true },
            )
        }

        // Verify title indicates Edit Template
        composeTestRule.onNodeWithText("Edit Template: My Custom Web Showcase").assertIsDisplayed()

        // Save Template button is initially disabled because no changes were made
        composeTestRule.onNodeWithText("Save Template").assertIsDisplayed().assertIsNotEnabled()

        // Click Item Variables dropdown button and select Acquired From
        composeTestRule.onNodeWithText("Item Variables").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Acquired From").assertIsDisplayed().performClick()

        // Now Save Template is enabled and works
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()
        assertEquals("<h1>Initial Template</h1>{{ item.acquiredFrom }}", savedContent)

        // Verify Cancel button is directly visible
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testRunReportDialogDisplaysDetailsAndActions() {
        var dismissClicked = false

        val sampleResult =
            ReportExecutionResult(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                renderedContent = "<html><body><h1>Line 1</h1>\n<h2>Line 2</h2></body></html>",
                outputFormat = ReportOutputFormat.HTML,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                generatedFilePath = "/tmp/sample_showcase.html",
                generatedDirectoryPath = null,
                itemCount = 15,
                generatedAt = "2026-09-25 09:00",
            )

        composeTestRule.setContent {
            RunReportDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                executionResult = sampleResult,
                savedDatasets = emptyList(),
                selectedDatasetOverrideId = null,
                executedDatasetOverrideId = null,
                onSelectDatasetOverride = {},
                onRun = { _, _, _, _, _, _ -> },
                onOpenInBrowser = {},
                onOpenFolder = {},
                onDismiss = { dismissClicked = true },
            )
        }

        // Verify title, summary info, and file path
        composeTestRule.onNodeWithText("Run Report: Self-Contained Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dataset Override").assertIsDisplayed()
        composeTestRule.onNodeWithText("Generated 15 items").assertIsDisplayed()
        composeTestRule.onNodeWithText("/tmp/sample_showcase.html").assertIsDisplayed()

        // Preview snippet, window buttons, and Save As button should no longer exist
        composeTestRule.onNodeWithText("Output Preview (Snippet)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Open Preview Window").assertDoesNotExist()
        composeTestRule.onNodeWithText("Preview Window").assertDoesNotExist()
        composeTestRule.onNodeWithText("Save As...").assertDoesNotExist()

        // Edit generated file button should not exist
        composeTestRule.onNodeWithContentDescription("Edit Generated File").assertDoesNotExist()

        // When dataset override hasn't changed, Re-run Report button is disabled, but View in Browser is enabled
        composeTestRule.onNodeWithText("Re-run Report").assertIsDisplayed().assertIsNotEnabled()
        composeTestRule.onNodeWithText("View in Browser").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithText("Out of date").assertDoesNotExist()

        // Click Close
        composeTestRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testRunReportDialogRerunEnabledWhenDatasetChanged() {
        var runClicked = false

        val sampleResult =
            ReportExecutionResult(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                renderedContent = "<html></html>",
                outputFormat = ReportOutputFormat.HTML,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                generatedFilePath = "/tmp/sample_showcase.html",
                generatedDirectoryPath = null,
                itemCount = 10,
                generatedAt = "2026-09-25 09:00",
            )

        composeTestRule.setContent {
            RunReportDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                executionResult = sampleResult,
                savedDatasets = emptyList(),
                selectedDatasetOverrideId = "override_dataset_1",
                executedDatasetOverrideId = null,
                onSelectDatasetOverride = {},
                onRun = { _, _, _, _, _, _ -> runClicked = true },
                onOpenInBrowser = {},
                onOpenFolder = {},
                onDismiss = {},
            )
        }

        // When dataset override changed from executed dataset override:
        // - Re-run Report button is enabled
        // - View in Browser button is disabled
        // - "Out of date" badge is displayed
        composeTestRule.onNodeWithText("Re-run Report").assertIsDisplayed().assertIsEnabled().performClick()
        assertTrue(runClicked)

        composeTestRule.onNodeWithText("View in Browser").assertIsDisplayed().assertIsNotEnabled()
        composeTestRule.onNodeWithText("Out of date").assertIsDisplayed()
    }

    @Test
    fun testRunReportDialogPreRunMode() {
        var runClicked = false
        var dismissClicked = false

        composeTestRule.setContent {
            RunReportDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                executionResult = null,
                savedDatasets = emptyList(),
                selectedDatasetOverrideId = null,
                executedDatasetOverrideId = null,
                onSelectDatasetOverride = {},
                onRun = { _, _, _, _, _, _ -> runClicked = true },
                onOpenInBrowser = {},
                onOpenFolder = {},
                onDismiss = { dismissClicked = true },
            )
        }

        // Verify title and dataset override picker are displayed
        composeTestRule.onNodeWithText("Run Report: Self-Contained Web Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dataset Override").assertIsDisplayed()

        // Summary details, browser, and folder buttons should NOT exist before running
        composeTestRule.onNodeWithText("View in Browser").assertDoesNotExist()
        composeTestRule.onNodeWithText("Open Folder").assertDoesNotExist()
        composeTestRule.onNodeWithText("View Report").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Edit Generated File").assertDoesNotExist()

        // Primary action button should say "Run Report" (not "Re-run Report") and be enabled
        composeTestRule.onNodeWithText("Run Report").assertIsDisplayed().assertIsEnabled().performClick()
        assertTrue(runClicked)

        // Close button works
        composeTestRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testRunReportDialogCuratedFormatSelectionAndHybridResults() {
        var selectedFormat: ReportOutputFormat? = null
        var runClicked = false

        val sampleResult =
            ReportExecutionResult(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                renderedContent = "catalog_code,name,year\nUS-01,Inverted Jenny,1918\nGB-01,Penny Black,1840",
                outputFormat = ReportOutputFormat.CSV,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                generatedFilePath = "/tmp/sample_inventory.csv",
                generatedDirectoryPath = null,
                itemCount = 2,
                generatedAt = "2026-10-18 12:00",
            )

        composeTestRule.setContent {
            RunReportDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                executionResult = sampleResult,
                savedDatasets = emptyList(),
                selectedDatasetOverrideId = null,
                selectedFormatOverride = selectedFormat,
                executedFormatOverride = ReportOutputFormat.CSV,
                onSelectDatasetOverride = {},
                onSelectFormatOverride = { selectedFormat = it },
                onRun = { _, _, _, _, _, _ -> runClicked = true },
                onOpenInBrowser = {},
                onOpenFolder = {},
                onDismiss = {},
            )
        }

        // Verify Output Format selector is visible
        composeTestRule.onNodeWithText("Output Format").assertIsDisplayed()

        // Verify summary banner and hybrid results card
        composeTestRule.onNodeWithText("Generated 2 items").assertIsDisplayed()
        composeTestRule.onNodeWithText("/tmp/sample_inventory.csv").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy Path").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy Output").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show in Folder").assertIsDisplayed()

        // In-dialog preview has been removed per design; verify single-file View Report button is displayed but disabled when out of date
        composeTestRule.onNodeWithText("CSV Preview").assertDoesNotExist()
        composeTestRule.onNodeWithText("View Report").assertIsDisplayed().assertIsNotEnabled()

        // Switch to a new format (PDF)
        composeTestRule.setContent {
            RunReportDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML,
                isRunning = false,
                executionResult = sampleResult,
                savedDatasets = emptyList(),
                selectedDatasetOverrideId = null,
                selectedFormatOverride = ReportOutputFormat.PDF,
                executedFormatOverride = ReportOutputFormat.CSV,
                onSelectDatasetOverride = {},
                onSelectFormatOverride = { selectedFormat = it },
                onRun = { _, _, _, _, _, _ -> runClicked = true },
                onOpenInBrowser = {},
                onOpenFolder = {},
                onDismiss = {},
            )
        }

        // When format changed from executed format:
        // - "Out of date" badge is displayed
        // - Header shows "Override" badge
        // - Dynamic action button displays "Generate as PDF" and is enabled
        composeTestRule.onNodeWithText("Out of date").assertIsDisplayed()
        composeTestRule.onNodeWithText("Override").assertIsDisplayed()
        composeTestRule.onNodeWithText("Generate as PDF").assertIsDisplayed().assertIsEnabled().performClick()
        assertTrue(runClicked)
    }

    @Test
    fun testTemplateEditorDialogWideModeAndActions() {
        var saveClicked = false
        var dismissClicked = false
        var updatedContent = ""

        composeTestRule.setContent {
            TemplateEditorDialog(
                templateFilename = "test_template.jinja",
                content = "<h1>Original Wide Content</h1>",
                onContentChange = { updatedContent = it },
                onSave = { saveClicked = true },
                onDismiss = { dismissClicked = true },
                title = "Edit File: test_report.html",
            )
        }

        // Verify title, content, close button, cancel, and save buttons
        composeTestRule.onNodeWithText("Edit File: test_report.html").assertIsDisplayed()
        composeTestRule.onNodeWithText("<h1>Original Wide Content</h1>").assertIsDisplayed()

        // Verify Save button
        composeTestRule.onNodeWithText("Save").assertIsDisplayed().performClick()
        assertTrue(saveClicked)

        // Verify Cancel button
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testReportTemplateEditorDialogToolbarDropdownsAndExternalEditor() {
        var savedContent = ""
        var dismissClicked = false
        var externalEditorOpenedWithContent = ""
        var reloadedCounter = 0

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_test",
                name = "Custom Showcase",
                isSystem = false,
                templateContent = "Header | Footer",
            )

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = customReport,
                onSave = { savedContent = it },
                onDismiss = { dismissClicked = true },
                externalEditorPath = "/usr/bin/code",
                onOpenExternalEditor = { content ->
                    externalEditorOpenedWithContent = content
                    "/tmp/sample_template.html"
                },
                onReloadExternalEditor = { _ ->
                    reloadedCounter++
                    "Reloaded External Content $reloadedCounter"
                },
            )
        }

        // Verify title and toolbar buttons
        composeTestRule.onNodeWithText("Edit Template: Custom Showcase").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Variables").assertIsDisplayed()
        composeTestRule.onNodeWithText("Report & Summary").assertIsDisplayed()
        composeTestRule.onNodeWithText("Template Logic").assertIsDisplayed()
        composeTestRule.onNodeWithText("Edit in External Editor").assertIsDisplayed()

        // Verify Save Template is initially disabled (no changes made yet)
        composeTestRule.onNodeWithText("Save Template").assertIsDisplayed().assertIsNotEnabled()

        // Open Template Logic dropdown and pick {% for item in items %}
        composeTestRule.onNodeWithText("Template Logic").performClick()
        composeTestRule.onNodeWithText("Loop Items (for item in items)").assertIsDisplayed().performClick()

        // Verify Save Template is now enabled and clicked
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()
        assertTrue(savedContent.contains("for item in items"))

        // Test External Editor Launch
        composeTestRule.onNodeWithText("Edit in External Editor").performClick()
        assertEquals(savedContent, externalEditorOpenedWithContent)

        // Reload from file button is now displayed and functional
        composeTestRule.onNodeWithText("Reload from File").assertIsDisplayed().performClick()
        assertEquals(1, reloadedCounter)

        // Save Template after reload
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()
        assertEquals("Reloaded External Content 1", savedContent)

        // Cancel button works
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)
    }

    @Test
    fun testReportTemplateEditorDialogCursorInsertion() {
        var savedContent = ""

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_cursor",
                name = "Custom Showcase",
                isSystem = false,
                templateContent = "AAA BBB",
            )

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = customReport,
                onSave = { savedContent = it },
                onDismiss = {},
            )
        }

        // Insert item.acquiredFrom
        composeTestRule.onNodeWithText("Item Variables").performClick()
        composeTestRule.onNodeWithText("Acquired From").performClick()

        composeTestRule.onNodeWithText("Save Template").performClick()
        assertEquals("AAA BBB{{ item.acquiredFrom }}", savedContent)
    }

    @Test
    fun testReportTemplateEditorDialogExportAndImportCustomReport() {
        var savedContent = ""
        var exportedContent: String? = null
        var exportedFileName: String? = null
        var importCallback: ((String?) -> Unit)? = null

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_export_import",
                name = "Catalog Completion & Gap Checklist (Copy)",
                isSystem = false,
                templateContent = "<div>Original Custom Content</div>",
            )

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = customReport,
                onSave = { savedContent = it },
                onDismiss = {},
                onExportTemplate = { content, defaultName ->
                    exportedContent = content
                    exportedFileName = defaultName
                },
                onImportTemplate = { callback ->
                    importCallback = callback
                },
            )
        }

        // Verify both Export and Import buttons are displayed
        composeTestRule.onNodeWithText("Export Template...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Template...").assertIsDisplayed()

        // 1. Test Export Template
        composeTestRule.onNodeWithText("Export Template...").performClick()
        assertEquals("<div>Original Custom Content</div>", exportedContent)
        assertEquals("catalog_completion_gap_checklist_copy_template.html", exportedFileName)

        // 2. Test Import Template
        composeTestRule.onNodeWithText("Import Template...").performClick()
        assertNotNull(importCallback)

        // Simulate importing new content from a file
        importCallback("<div>Imported Shared Design</div>")

        // Save Template button should now be enabled
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()
        assertEquals("<div>Imported Shared Design</div>", savedContent)
    }

    @Test
    fun testReportTemplateEditorDialogSystemReportExportOnly() {
        var exportedContent: String? = null
        var exportedFileName: String? = null

        val systemReport = BuiltInReports.WEB_SHOWCASE_HTML

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = systemReport,
                onSave = {},
                onDismiss = {},
                onExportTemplate = { content, defaultName ->
                    exportedContent = content
                    exportedFileName = defaultName
                },
                onImportTemplate = { _ -> },
            )
        }

        // Export Template should be available on built-in / system reports
        composeTestRule.onNodeWithText("Export Template...").assertIsDisplayed().performClick()
        assertEquals(systemReport.templateContent, exportedContent)
        assertTrue(exportedFileName?.contains("template.html") == true)

        // Import Template must NOT be available on read-only system reports
        composeTestRule.onNodeWithText("Import Template...").assertDoesNotExist()
    }

    @Test
    fun testReportTemplateEditorDialogInsertBoilerplateDirectlyWhenEmpty() {
        var savedContent = ""

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_empty",
                name = "Empty Template Report",
                isSystem = false,
                outputFormat = ReportOutputFormat.CSV,
                templateContent = "",
            )

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = customReport,
                onSave = { savedContent = it },
                onDismiss = {},
            )
        }

        // Save Template button should initially be disabled because content is unchanged
        composeTestRule.onNodeWithText("Save Template").assertIsNotEnabled()

        // Click Insert Boilerplate - should directly insert CSV starter template without confirmation prompt
        composeTestRule.onNodeWithText("Insert Boilerplate").assertIsDisplayed().performClick()

        // Confirmation prompt should NOT exist
        composeTestRule.onNodeWithText("Insert Boilerplate Template?").assertDoesNotExist()

        // Save Template button should now be enabled
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()

        // Verify CSV boilerplate was saved
        val expected = org.edranor.omnix.feature.reports.domain.StarterReportTemplates.getStarterTemplate(ReportOutputFormat.CSV)
        assertEquals(expected, savedContent)
        assertTrue(savedContent.contains("for item in items"))
        assertTrue(savedContent.contains("item.catalogCode"))
    }

    @Test
    fun testReportTemplateEditorDialogInsertBoilerplateWithConfirmationWhenNotEmpty() {
        var savedContent = ""

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_nonempty",
                name = "Non-empty Template Report",
                isSystem = false,
                outputFormat = ReportOutputFormat.HTML,
                templateContent = "<div>Existing Work in Progress</div>",
            )

        composeTestRule.setContent {
            ReportTemplateEditorDialog(
                report = customReport,
                onSave = { savedContent = it },
                onDismiss = {},
            )
        }

        // Save Template button is initially disabled
        composeTestRule.onNodeWithText("Save Template").assertIsNotEnabled()

        // Click Insert Boilerplate -> confirmation dialog should appear
        composeTestRule.onNodeWithText("Insert Boilerplate").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Insert Boilerplate Template?").assertIsDisplayed()

        // Click Keep Current on confirmation dialog -> content should remain untouched, dialog dismissed
        composeTestRule.onNodeWithText("Keep Current").performClick()
        composeTestRule.onNodeWithText("Insert Boilerplate Template?").assertDoesNotExist()
        composeTestRule.onNodeWithText("Save Template").assertIsNotEnabled()

        // Click Insert Boilerplate again and confirm Replace
        composeTestRule.onNodeWithText("Insert Boilerplate").performClick()
        composeTestRule.onNodeWithText("Insert Boilerplate Template?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Replace").performClick()

        // Dialog dismissed, Save Template is now enabled
        composeTestRule.onNodeWithText("Insert Boilerplate Template?").assertDoesNotExist()
        composeTestRule.onNodeWithText("Save Template").assertIsEnabled().performClick()

        val expected = org.edranor.omnix.feature.reports.domain.StarterReportTemplates.getStarterTemplate(ReportOutputFormat.HTML)
        assertEquals(expected, savedContent)
        assertTrue(savedContent.contains("report title="))
        assertTrue(savedContent.contains("for item in items"))
    }

    @Test
    fun testReportEditorDialogAutoPopulatesBoilerplateOnSaveWhenBlank() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        val customReport =
            BuiltInReports.WEB_SHOWCASE_HTML.copy(
                id = "custom_report_new",
                name = "New Markdown Report",
                isSystem = false,
                outputFormat = ReportOutputFormat.MARKDOWN,
                templateContent = "",
            )

        composeTestRule.setContent {
            ReportEditorDialog(
                report = customReport,
                isNew = true,
                categories = emptyList(),
                savedDatasets = emptyList(),
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        // Verify "Insert Boilerplate" is not in this dialog (it belongs in the dedicated template editor)
        composeTestRule.onNodeWithText("Insert Boilerplate").assertDoesNotExist()

        // Save new report via "Create Report" with blank template
        composeTestRule.onNodeWithText("Create Report").assertIsEnabled().performClick()

        // Verify the saved report auto-populated the Markdown starter boilerplate
        val result = assertNotNull(savedReport)
        assertTrue(result.templateContent.contains("report title="))
        assertTrue(result.templateContent.contains("for item in items"))
    }

    @Test
    fun testReportEditorDialogTabSwitchingAndTriggerSelection() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        composeTestRule.setContent {
            ReportEditorDialog(
                report = BuiltInReports.WEB_SHOWCASE_HTML.copy(triggerEvents = emptyList()),
                isNew = false,
                categories = emptyList(),
                savedDatasets = emptyList(),
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        // Initially on Basic tab
        composeTestRule.onNodeWithText("Basic").assertIsDisplayed()
        composeTestRule.onNodeWithText("Supported Formats").assertIsDisplayed()
        composeTestRule.onNodeWithText("Data").assertIsDisplayed()
        composeTestRule.onNodeWithText("Triggers").assertIsDisplayed()
        composeTestRule.onNodeWithText("Report Name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Data Scope (Target Type)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Trigger completion hooks").assertDoesNotExist()

        // Switch to Supported Formats tab
        composeTestRule.onNodeWithText("Supported Formats").performClick()
        composeTestRule.onNodeWithText("Select All").assertIsDisplayed()
        composeTestRule.onNodeWithText("Default Only").assertIsDisplayed()
        composeTestRule.onNodeWithText("Report Name").assertDoesNotExist()

        // Switch to Data tab
        composeTestRule.onNodeWithText("Data").performClick()
        composeTestRule.onNodeWithText("Data Scope (Target Type)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Report Name").assertDoesNotExist()
        composeTestRule.onNodeWithText("Trigger completion hooks").assertDoesNotExist()

        // Switch to Triggers tab
        composeTestRule.onNodeWithText("Triggers").performClick()
        composeTestRule.onNodeWithText("Automated Triggers (Run on Events)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Report Name").assertDoesNotExist()
        composeTestRule.onNodeWithText("Data Scope (Target Type)").assertDoesNotExist()

        // Switch to Permissions tab
        composeTestRule.onNodeWithText("Permissions").performClick()
        composeTestRule.onNodeWithText("Trigger completion hooks").assertIsDisplayed()
        composeTestRule.onNodeWithText("Allow execution from plugins and scripts").assertIsDisplayed()

        // Switch back to Triggers tab
        composeTestRule.onNodeWithText("Triggers").performClick()

        // Toggle a trigger checkbox (e.g. Catalog Item Created / Updated)
        composeTestRule.onNodeWithText("Catalog Item Created / Updated").performScrollTo().performClick()

        // Tab header should now reflect the badge count "Triggers (1)"
        composeTestRule.onNodeWithText("Triggers (1)").assertIsDisplayed()

        // Switch back to Basic tab
        composeTestRule.onNodeWithText("Basic").performClick()
        composeTestRule.onNodeWithText("Report Name").assertIsDisplayed()

        // Save Changes
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled().performClick()

        val result = assertNotNull(savedReport)
        assertTrue(result.triggerEvents.contains("CATALOG_CHANGED"))
    }

    @Test
    fun testReportEditorDialogTriggerDelayCustomOption() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        composeTestRule.setContent {
            ReportEditorDialog(
                report =
                    BuiltInReports.WEB_SHOWCASE_HTML.copy(
                        triggerEvents = listOf("CATALOG_CHANGED"),
                        triggerDelaySeconds = 2,
                    ),
                isNew = false,
                categories = emptyList(),
                savedDatasets = emptyList(),
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        // Switch to Triggers tab
        composeTestRule.onNodeWithText("Triggers (1)").performClick()
        composeTestRule.onNodeWithText("2 seconds (Default)").performScrollTo().assertIsDisplayed().performClick()

        // Click dropdown and pick Custom...
        composeTestRule.onNodeWithText("Custom...").performClick()

        // Seconds field appears, input 12 seconds
        composeTestRule.onNodeWithText("Seconds").performScrollTo().assertIsDisplayed().performTextReplacement("12")

        // Switch to Basic tab and save changes
        composeTestRule.onNodeWithText("Basic").performClick()
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled().performClick()

        val result = assertNotNull(savedReport)
        assertEquals(12, result.triggerDelaySeconds)
    }

    @Test
    fun testReportEditorDialogTriggerCompletionHooksAndDataTab() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        composeTestRule.setContent {
            ReportEditorDialog(
                report =
                    BuiltInReports.WEB_SHOWCASE_HTML.copy(
                        triggerCompletionHooks = false,
                        sortQuery = "",
                    ),
                isNew = false,
                categories = emptyList(),
                savedDatasets = emptyList(),
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        // 1. Data tab has sort order and data scope
        composeTestRule.onNodeWithText("Data").performClick()
        composeTestRule.onNodeWithText("Default Sort Order (Optional)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Default Sort Order (Optional)").performTextReplacement("catalog_code DESC")

        // 2. Permissions tab has Trigger completion hooks
        composeTestRule.onNodeWithText("Permissions").performClick()
        composeTestRule.onNodeWithText("Trigger completion hooks").performScrollTo().assertIsDisplayed().performClick()

        // 3. Save Changes
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled().performClick()

        val result = assertNotNull(savedReport)
        assertTrue(result.triggerCompletionHooks)
        assertEquals("catalog_code DESC", result.sortQuery)
    }

    @Test
    fun testAllReportTypesHaveValidIcons() {
        org.edranor.omnix.feature.reports.domain.ReportType.entries.forEach { type ->
            val icon = getReportTypeIcon(type)
            assertTrue(icon.name.isNotBlank())
        }
    }

    @Test
    fun testReportEditorDialogSpecificSetSelectionViaPicker() {
        var savedReport: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel? = null

        val sampleSets =
            listOf(
                CollectibleSetModel(
                    id = "set-gb-1",
                    name = "Penny Black 1840",
                    categoryId = "cat-1",
                    countryId = "c-gb",
                    countryDisplayName = "Great Britain",
                    memberItemsCount = 4,
                ),
                CollectibleSetModel(
                    id = "set-us-1",
                    name = "Inverted Jenny 1918",
                    categoryId = "cat-1",
                    countryId = "c-us",
                    countryDisplayName = "United States",
                    memberItemsCount = 1,
                ),
            )

        composeTestRule.setContent {
            ReportEditorDialog(
                report =
                    BuiltInReports.WEB_SHOWCASE_HTML.copy(
                        targetType = ReportTargetType.SET,
                        targetSetId = null,
                    ),
                isNew = false,
                categories = emptyList(),
                savedDatasets = emptyList(),
                collectibleSets = sampleSets,
                onSave = { savedReport = it },
                onDismiss = {},
            )
        }

        // Switch to Data tab
        composeTestRule.onNodeWithText("Data").performClick()
        composeTestRule.onNodeWithText("Browse Sets...").assertIsDisplayed().performClick()

        // Verify SetPickerDialog opens and shows both sets
        composeTestRule.onNodeWithText("Select Collectible Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Penny Black 1840").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inverted Jenny 1918").assertIsDisplayed()

        // Filter by Country dropdown
        composeTestRule.onNodeWithText("All Countries").performClick()
        composeTestRule.onNodeWithText("Great Britain").performClick()

        // Penny Black should remain, Inverted Jenny should be filtered out
        composeTestRule.onNodeWithText("Penny Black 1840").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inverted Jenny 1918").assertDoesNotExist()

        // Select Penny Black
        composeTestRule.onNodeWithText("Penny Black 1840").performClick()

        // Verify picker closed and Target Set field now shows the selected set
        composeTestRule.onNodeWithText("Penny Black 1840 (Great Britain)").assertIsDisplayed()

        // Save Changes
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled().performClick()

        val result = assertNotNull(savedReport)
        assertEquals("set-gb-1", result.targetSetId)
    }

    @Test
    fun testRunReportDialogSpecificSetSelectionViaPicker() {
        var runTargetSetId: String? = null

        val sampleSets =
            listOf(
                CollectibleSetModel(
                    id = "set-gb-1",
                    name = "Penny Black 1840",
                    categoryId = "cat-1",
                    countryId = "c-gb",
                    countryDisplayName = "Great Britain",
                    memberItemsCount = 4,
                ),
                CollectibleSetModel(
                    id = "set-us-1",
                    name = "Inverted Jenny 1918",
                    categoryId = "cat-1",
                    countryId = "c-us",
                    countryDisplayName = "United States",
                    memberItemsCount = 1,
                ),
            )

        composeTestRule.setContent {
            RunReportDialog(
                report =
                    BuiltInReports.WEB_SHOWCASE_HTML.copy(
                        targetType = ReportTargetType.SET,
                        targetSetId = null,
                    ),
                isRunning = false,
                executionResult = null,
                savedDatasets = emptyList(),
                selectedDatasetOverrideId = null,
                collectibleSets = sampleSets,
                onSelectDatasetOverride = {},
                onRun = { _, _, _, _, targetSetIdOverride, _ ->
                    runTargetSetId = targetSetIdOverride
                },
                onOpenInBrowser = {},
                onOpenFolder = {},
                onDismiss = {},
            )
        }

        // Browse Sets button should be displayed
        composeTestRule.onNodeWithText("Browse Sets...").assertIsDisplayed().performClick()

        // Verify SetPickerDialog opens and shows sets
        composeTestRule.onNodeWithText("Select Collectible Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Penny Black 1840").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inverted Jenny 1918").assertIsDisplayed()

        // Filter by Country dropdown
        composeTestRule.onNodeWithText("All Countries").performClick()
        composeTestRule.onNodeWithText("United States").performClick()

        // Inverted Jenny should remain, Penny Black should be filtered out
        composeTestRule.onNodeWithText("Inverted Jenny 1918").assertIsDisplayed()
        composeTestRule.onNodeWithText("Penny Black 1840").assertDoesNotExist()

        // Select Inverted Jenny
        composeTestRule.onNodeWithText("Inverted Jenny 1918").performClick()

        // Verify picker closed and Target Set field now shows the selected set
        composeTestRule.onNodeWithText("Inverted Jenny 1918 (United States)").assertIsDisplayed()

        // Run Report
        composeTestRule.onNodeWithText("Run Report").assertIsEnabled().performClick()

        assertEquals("set-us-1", runTargetSetId)
    }

    private fun createTestReportsViewModel(
        database: OmnixDatabase,
        driver: JdbcSqliteDriver,
    ): ReportsViewModel {
        val testDispatcher = UnconfinedTestDispatcher()
        val reportsRepository = ReportsRepositoryImpl(database, testDispatcher)
        val categoriesRepository =
            CategoriesRepository(
                database = database,
                categoryGradingDefaultsManager = org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                databaseSettingsRepository = null,
                dispatcher = testDispatcher,
            )
        val inventoryRepo = InventoryRepositoryImpl(database, testDispatcher, driver)
        val refItemsRepo = ReferenceItemsRepository(database, driver, testDispatcher)
        val savedDatasetsRepo = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database, testDispatcher)
        val collectibleSetRepo =
            org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(
                database = database,
                dispatcher = testDispatcher,
                savedDatasetsRepository = savedDatasetsRepo,
                referenceItemsRepository = refItemsRepo,
            )
        val generateReportUseCase =
            GenerateReportUseCase(
                inventoryRepository = inventoryRepo,
                referenceItemsRepository = refItemsRepo,
                savedDatasetsRepository = savedDatasetsRepo,
                collectibleSetRepository = collectibleSetRepo,
                currenciesRepository = null,
                imageRepository = null,
                externalToolsLauncher = ExternalToolsLauncher(),
                dispatcher = testDispatcher,
            )
        return ReportsViewModel(
            reportsRepository = reportsRepository,
            generateReportUseCase = generateReportUseCase,
            categoriesRepository = categoriesRepository,
            externalToolsLauncher = ExternalToolsLauncher(),
            savedDatasetsRepository = savedDatasetsRepo,
            collectibleSetRepository = collectibleSetRepo,
        )
    }

    @Test
    fun testReportsScreenHeaderAndSidebarNavigation() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        try {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val viewModel = createTestReportsViewModel(database, driver)

            var drawerOpened = false
            var backClicked = false

            composeTestRule.setContent {
                ReportsScreen(
                    onBack = { backClicked = true },
                    onOpenDrawer = { drawerOpened = true },
                    backLabel = "Back",
                    viewModel = viewModel,
                )
            }

            // Verify header has Main Menu button and clicking it triggers onOpenDrawer
            composeTestRule.onNodeWithContentDescription("Main Menu").assertIsDisplayed().performClick()
            assertTrue(drawerOpened)

            // Verify sidebar has "Back" item and clicking it triggers onBack
            composeTestRule.onNodeWithText("Back").assertIsDisplayed().performClick()
            assertTrue(backClicked)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun testReportsScreenCustomBackLabelAndDirectBackNavigation() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        try {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val viewModel = createTestReportsViewModel(database, driver)

            var backClicked = false

            composeTestRule.setContent {
                ReportsScreen(
                    onBack = { backClicked = true },
                    onOpenDrawer = null,
                    backLabel = "Back",
                    viewModel = viewModel,
                )
            }

            // When onOpenDrawer is null, top bar shows the back arrow with tooltip backLabel
            composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
            assertTrue(backClicked)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

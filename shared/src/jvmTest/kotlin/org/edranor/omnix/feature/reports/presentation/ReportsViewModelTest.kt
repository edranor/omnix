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

package org.edranor.omnix.feature.reports.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.reports.data.BuiltInReports
import org.edranor.omnix.feature.reports.data.ReportsRepositoryImpl
import org.edranor.omnix.feature.reports.domain.GenerateReportUseCase
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportType
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var reportsRepository: ReportsRepositoryImpl
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var inventoryRepository: InventoryRepositoryImpl
    private lateinit var generateReportUseCase: GenerateReportUseCase
    private lateinit var savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
    private lateinit var collectibleSetRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: ReportsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        // Seed sample category
        database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

        reportsRepository = ReportsRepositoryImpl(database, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database = database,
                categoryGradingDefaultsManager = org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                databaseSettingsRepository = null,
                dispatcher = testDispatcher,
            )

        inventoryRepository = InventoryRepositoryImpl(database, testDispatcher, driver)
        val refItemsRepo = ReferenceItemsRepository(database, driver, testDispatcher)
        savedDatasetsRepository = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database, testDispatcher)
        collectibleSetRepository =
            org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(
                database = database,
                dispatcher = testDispatcher,
                savedDatasetsRepository = savedDatasetsRepository,
                referenceItemsRepository = refItemsRepo,
            )

        generateReportUseCase =
            GenerateReportUseCase(
                inventoryRepository = inventoryRepository,
                referenceItemsRepository = refItemsRepo,
                savedDatasetsRepository = savedDatasetsRepository,
                collectibleSetRepository = collectibleSetRepository,
                currenciesRepository = null,
                imageRepository = null,
                externalToolsLauncher = ExternalToolsLauncher(),
                dispatcher = testDispatcher,
            )

        settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
        viewModel =
            ReportsViewModel(
                reportsRepository = reportsRepository,
                generateReportUseCase = generateReportUseCase,
                categoriesRepository = categoriesRepository,
                externalToolsLauncher = ExternalToolsLauncher(),
                savedDatasetsRepository = savedDatasetsRepository,
                collectibleSetRepository = collectibleSetRepository,
                settingsRepository = settingsRepository,
            )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.coroutineContext[Job]?.cancelChildren()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitialStateSeedsSystemReports() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, state.allReports.size)
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, state.filteredReports.size)
            assertEquals(2, state.categories.size)
        }

    @Test
    fun testSearchQueryFiltering() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.setSearchQuery("Self-Contained")
            var filtered = viewModel.state.value.filteredReports
            assertEquals(1, filtered.size)
            assertEquals("Self-Contained Web Showcase", filtered[0].name)

            viewModel.setSearchQuery("NonExistentXYZ")
            filtered = viewModel.state.value.filteredReports
            assertTrue(filtered.isEmpty())

            viewModel.setSearchQuery("")
            filtered = viewModel.state.value.filteredReports
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, filtered.size)
        }

    @Test
    fun testReportTypeFiltering() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.selectReportType(ReportType.VALUATION)
            var filtered = viewModel.state.value.filteredReports
            assertTrue(filtered.all { it.reportType == ReportType.VALUATION })

            viewModel.selectReportType(ReportType.WANTLIST)
            filtered = viewModel.state.value.filteredReports
            assertTrue(filtered.all { it.reportType == ReportType.WANTLIST })

            viewModel.selectReportType(null)
            filtered = viewModel.state.value.filteredReports
            assertEquals(BuiltInReports.ALL_SYSTEM_REPORTS.size, filtered.size)
        }

    @Test
    fun testRunReportSuccess() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val report = viewModel.state.value.allReports.first { it.id == "sys_rep_web_showcase" }
            viewModel.runReport(report)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isRunningReport)
            val execResult = assertNotNull(state.executionResult)
            assertEquals("Self-Contained Web Showcase", execResult.report.name)
            assertNull(state.errorMessage)

            // Dismiss result
            viewModel.dismissExecutionResult()
            assertNull(viewModel.state.value.executionResult)

            // Clean up written file
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testCloneReport() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val original = viewModel.state.value.allReports.first { it.id == "sys_rep_web_showcase" }
            viewModel.cloneReport(original)
            advanceUntilIdle()

            val state = viewModel.state.value
            val cloned = state.allReports.find { it.name == "Self-Contained Web Showcase (Copy)" }
            assertNotNull(cloned)
            assertFalse(cloned.isSystem)
            assertFalse(cloned.isFavorite)
        }

    @Test
    fun testCreateEditSaveAndDeleteReport() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.startCreateReport()
            assertTrue(viewModel.state.value.isCreatingReport)
            assertNotNull(viewModel.state.value.editingReport)
            assertEquals("", viewModel.state.value.editingReport!!.templateContent)

            val custom =
                viewModel.state.value.editingReport!!.copy(
                    name = "My Custom Checklist",
                    description = "Custom description",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent = "<p>My Checklist</p>",
                )
            viewModel.saveReport(custom)
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingReport)
            assertFalse(viewModel.state.value.isCreatingReport)

            val created = viewModel.state.value.allReports.find { it.name == "My Custom Checklist" }
            assertNotNull(created)
            assertEquals("Custom description", created.description)

            // Delete created report
            viewModel.deleteReport(created.id)
            advanceUntilIdle()

            val afterDelete = viewModel.state.value.allReports.find { it.id == created.id }
            assertNull(afterDelete)
        }

    @Test
    fun testToggleFavorite() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val target = viewModel.state.value.allReports.first()
            val wasFav = target.isFavorite

            viewModel.toggleFavorite(target.id)
            advanceUntilIdle()

            val updated = viewModel.state.value.allReports.first { it.id == target.id }
            assertEquals(!wasFav, updated.isFavorite)
        }

    @Test
    fun testSelectCategoryFiltersReports() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.selectCategory("cat_stamps")
            assertEquals("cat_stamps", viewModel.state.value.selectedCategoryId)

            viewModel.selectCategory(null)
            assertNull(viewModel.state.value.selectedCategoryId)
        }

    @Test
    fun testOpenRunReportAndDismissRunReportDialog() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val report = viewModel.state.value.allReports.first { it.id == "sys_rep_web_showcase" }
            // Opening the dialog enters configure mode: executionResult is null (no eager run)
            viewModel.openRunReport(report)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(report.id, state.runReportDialog?.id)
            assertNull(state.executionResult)

            // Running the report populates executionResult
            viewModel.runReport(report)
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.executionResult)

            viewModel.dismissRunReportDialog()
            assertNull(viewModel.state.value.runReportDialog)
            assertNull(viewModel.state.value.executionResult)
            assertNull(viewModel.state.value.selectedDatasetOverrideId)
        }

    @Test
    fun testSelectDatasetOverride() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.selectDatasetOverride("ds_custom_1")
            assertEquals("ds_custom_1", viewModel.state.value.selectedDatasetOverrideId)

            viewModel.selectDatasetOverride(null)
            assertNull(viewModel.state.value.selectedDatasetOverrideId)
        }

    @Test
    fun testRunReportWithDatasetOverride() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val report = viewModel.state.value.allReports.first { it.id == "sys_rep_web_showcase" }
            viewModel.runReport(report, datasetIdOverride = "ds_override_xyz")
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals("ds_override_xyz", state.selectedDatasetOverrideId)
            assertEquals(report.id, state.runReportDialog?.id)
            assertNotNull(state.executionResult)
        }

    @Test
    fun testDismissInternalFileEditor() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.dismissInternalFileEditor()
            assertNull(viewModel.state.value.editingFileResult)
            assertNull(viewModel.state.value.editingFileContent)
        }

    @Test
    fun testStartEditTemplateAndDismiss() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val report = viewModel.state.value.allReports.first()
            assertNull(viewModel.state.value.editingTemplateReport)

            viewModel.startEditTemplate(report)
            assertEquals(report.id, viewModel.state.value.editingTemplateReport?.id)

            viewModel.dismissTemplateEditor()
            assertNull(viewModel.state.value.editingTemplateReport)
        }

    @Test
    fun testSaveTemplateContentUpdatesReport() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val customReport =
                ReportDefinitionModel(
                    id = "custom_test_report_id",
                    categoryId = null,
                    name = "Custom Template Test",
                    description = "Description",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent = "<h1>Old Template</h1>",
                    isSystem = false,
                )
            reportsRepository.saveReportDefinition(customReport)
            advanceUntilIdle()

            viewModel.startEditTemplate(customReport)
            viewModel.saveTemplateContent(customReport, "<h1>Updated Template Content</h1>")
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingTemplateReport)
            val updated = reportsRepository.getReportDefinitionById("custom_test_report_id")
            assertNotNull(updated)
            assertEquals("<h1>Updated Template Content</h1>", updated.templateContent)
        }

    @Test
    fun testCloneAndEditTemplate() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val systemReport = viewModel.state.value.allReports.first { it.isSystem }
            viewModel.cloneAndEditTemplate(systemReport)
            advanceUntilIdle()

            val editing = viewModel.state.value.editingTemplateReport
            assertNotNull(editing)
            assertFalse(editing.isSystem)
            assertTrue(editing.name.contains("(Custom)"))
            assertEquals(systemReport.templateContent, editing.templateContent)
        }

    @Test
    fun testOpenFileInEditorAndSaveEditedFile() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val tempFile = File.createTempFile("test_report_file", ".html")
            tempFile.deleteOnExit()
            tempFile.writeText("<h1>Original Content</h1>")

            val sampleResult =
                ReportExecutionResult(
                    report = viewModel.state.value.allReports.first(),
                    renderedContent = "<h1>Original Content</h1>",
                    outputFormat = ReportOutputFormat.HTML,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    generatedFilePath = tempFile.absolutePath,
                    generatedDirectoryPath = null,
                    itemCount = 5,
                    generatedAt = "2026-09-26 12:00",
                )

            // When no external editor is configured, openFileInEditor falls back to internal editor
            viewModel.openFileInEditor(sampleResult)
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.editingFileResult)
            assertEquals("<h1>Original Content</h1>", viewModel.state.value.editingFileContent)

            // Test saving edited file content
            viewModel.saveEditedFile(sampleResult, "<h1>Updated Content</h1>")
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingFileResult)
            assertNull(viewModel.state.value.editingFileContent)
            assertEquals("<h1>Updated Content</h1>", viewModel.state.value.executionResult?.renderedContent)

            // Test dismiss internal file editor
            viewModel.dismissInternalFileEditor()
            assertNull(viewModel.state.value.editingFileResult)
        }

    @Test
    fun testReportsAreGroupedAndSortedAlphabeticallyWithinGroups() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val filtered = viewModel.state.value.filteredReports

            // Verify that for each group (reportType), reports are sorted alphabetically by name
            val grouped = filtered.groupBy { it.reportType }
            for ((type, reportsInGroup) in grouped) {
                val names = reportsInGroup.map { it.name.lowercase() }
                assertEquals(
                    names.sorted(),
                    names,
                    "Reports within group '$type' must be sorted alphabetically by name",
                )
            }

            // Verify specific groups have correct alphabetical ordering
            val inventoryNames = filtered.filter { it.reportType == ReportType.INVENTORY }.map { it.name }
            assertEquals("Album & Stockbook Index Sheet", inventoryNames.first())
            assertEquals("Stock Book Row & Pocket Labels", inventoryNames.last())

            val valuationNames = filtered.filter { it.reportType == ReportType.VALUATION }.map { it.name }
            assertEquals("Executive Collection KPI Dashboard", valuationNames.first())
            assertEquals("Portfolio Valuation & Insurance Schedule", valuationNames.last())
        }

    @Test
    fun testOpenRunReportInitializesTargetScopeAndSortQueryFromReport() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val setModel =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_123",
                    categoryId = "cat_stamps",
                    name = "Test Set 123",
                )
            collectibleSetRepository.saveSet(setModel)

            val customReport =
                ReportDefinitionModel(
                    id = "custom_set_report",
                    name = "Set Audit",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent = "Header",
                    targetType = ReportTargetType.SET,
                    targetSetId = "set_123",
                    sortQuery = "title ASC",
                )
            reportsRepository.saveReportDefinition(customReport)
            advanceUntilIdle()

            viewModel.openRunReport(customReport)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(customReport.id, state.runReportDialog?.id)
            assertEquals(ReportTargetType.SET, state.selectedTargetTypeOverride)
            assertEquals("set_123", state.selectedTargetSetIdOverride)
            assertEquals("title ASC", state.selectedSortQueryOverride)
            assertNull(state.selectedDatasetOverrideId)
        }

    @Test
    fun testSelectTargetScopeAndSortOverrides() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.selectTargetTypeOverride(ReportTargetType.ALL_SETS)
            assertEquals(ReportTargetType.ALL_SETS, viewModel.state.value.selectedTargetTypeOverride)

            viewModel.selectTargetSetIdOverride("set_alpha")
            assertEquals("set_alpha", viewModel.state.value.selectedTargetSetIdOverride)

            viewModel.selectSortQueryOverride("current_value DESC")
            assertEquals("current_value DESC", viewModel.state.value.selectedSortQueryOverride)

            viewModel.dismissRunReportDialog()
            advanceUntilIdle()

            assertNull(viewModel.state.value.runReportDialog)
            assertNull(viewModel.state.value.selectedTargetTypeOverride)
            assertNull(viewModel.state.value.selectedTargetSetIdOverride)
            assertNull(viewModel.state.value.selectedSortQueryOverride)
        }

    @Test
    fun testRunReportPassesTargetAndSortOverrides() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val report = viewModel.state.value.allReports.first { it.id == "sys_rep_web_showcase" }
            viewModel.runReport(
                report = report,
                targetTypeOverride = ReportTargetType.GLOBAL,
                targetSetIdOverride = "set_none",
                sortQueryOverride = "title DESC",
            )
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(ReportTargetType.GLOBAL, state.executedTargetTypeOverride)
            assertEquals("set_none", state.executedTargetSetIdOverride)
            assertEquals("title DESC", state.executedSortQueryOverride)
            assertNotNull(state.executionResult)
        }

    @Test
    fun testFilterByFavorites() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val all = viewModel.state.value.allReports
            assertTrue(all.isNotEmpty())
            val target = all.first()

            assertFalse(viewModel.state.value.showOnlyFavorites)

            viewModel.toggleFavorite(target.id)
            advanceUntilIdle()

            val updatedAll = viewModel.state.value.allReports
            val favReport = updatedAll.first { it.id == target.id }
            assertTrue(favReport.isFavorite)

            viewModel.selectFavoritesOnly(true)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.showOnlyFavorites)
            assertNull(state.selectedReportType)
            assertTrue(state.filteredReports.isNotEmpty())
            assertTrue(state.filteredReports.all { it.isFavorite })
            assertTrue(state.filteredReports.any { it.id == target.id })

            viewModel.selectReportType(null)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showOnlyFavorites)
        }

    @Test
    fun testSelectFormatOverrideAndExecuteWithFormatOverride() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val target = viewModel.state.value.allReports.first { it.outputFormat == ReportOutputFormat.HTML }
            viewModel.selectFormatOverride(ReportOutputFormat.CSV)
            assertEquals(ReportOutputFormat.CSV, viewModel.state.value.selectedFormatOverride)

            viewModel.runReport(report = target)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(ReportOutputFormat.CSV, state.executedFormatOverride)
            val execResult = assertNotNull(state.executionResult)
            assertEquals(ReportOutputFormat.CSV, execResult.outputFormat)

            // Clean up generated file
            execResult.generatedFilePath?.let { File(it).delete() }

            viewModel.dismissRunReportDialog()
            advanceUntilIdle()
            assertNull(viewModel.state.value.selectedFormatOverride)
            assertNull(viewModel.state.value.executedFormatOverride)
        }

    @Test
    fun testLargeReportWarningAndConfirmationFlow() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            // Seed 105 inventory items
            val items: List<InventoryItemModel> =
                (1..105).map { i ->
                    InventoryItemModel(
                        id = "item_bulk_$i",
                        referenceItemId = null,
                        conditionId = null,
                        status = InventoryStatus.OWNED,
                        customAttributes = "{}",
                    )
                }
            inventoryRepository.insertInventoryItems(items)

            val target = viewModel.state.value.allReports.first { it.id == "sys_rep_inventory_manifest" }

            // Running with GLOBAL scope should trigger large report warning (> 100 items)
            viewModel.runReport(
                report = target,
                targetTypeOverride = ReportTargetType.GLOBAL,
            )
            advanceUntilIdle()

            val state = viewModel.state.value
            val warning = assertNotNull(state.pendingLargeReportWarning)
            assertEquals(105, warning.itemCount)
            assertEquals(ReportTargetType.GLOBAL, warning.targetType)
            assertEquals(500, warning.threshold)
            assertNull(state.executionResult, "Report should not execute until user confirms")

            // Test dismiss warning
            viewModel.dismissLargeReportWarning()
            assertNull(viewModel.state.value.pendingLargeReportWarning)
            assertNull(viewModel.state.value.executionResult)

            // Re-trigger warning
            viewModel.runReport(
                report = target,
                targetTypeOverride = ReportTargetType.GLOBAL,
            )
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.pendingLargeReportWarning)

            // Confirm run
            viewModel.confirmRunLargeReport()
            advanceUntilIdle()

            val confirmedState = viewModel.state.value
            assertNull(confirmedState.pendingLargeReportWarning)
            val execResult = assertNotNull(confirmedState.executionResult)
            execResult.generatedFilePath?.let { File(it).delete() }

            viewModel.dismissRunReportDialog()
        }

    @Test
    fun testCancelRunningReport() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            viewModel.cancelRunningReport()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isRunningReport)
            assertNull(state.runningReportName)
            assertEquals("Report generation stopped.", state.errorMessage)
        }

    @Test
    fun testLargeReportWarningDisabledInSettingsSkipsWarning() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            // Seed items > 100
            val items =
                (1..105).map { idx ->
                    org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                        id = "inv_setting_$idx",
                        referenceItemId = null,
                        conditionId = null,
                        status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                        customAttributes = "{}",
                    )
                }
            inventoryRepository.insertInventoryItems(items)

            val target = viewModel.state.value.allReports.first { it.id == "sys_rep_inventory_manifest" }

            // Disable warning in settings
            settingsRepository.updateLargeReportWarningEnabled(false)

            viewModel.runReport(
                report = target,
                targetTypeOverride = ReportTargetType.GLOBAL,
            )
            advanceUntilIdle()

            val state = viewModel.state.value
            assertNull(state.pendingLargeReportWarning, "Warning should be skipped when disabled in settings")
            val execResult = assertNotNull(state.executionResult)
            execResult.generatedFilePath?.let { File(it).delete() }

            viewModel.dismissRunReportDialog()
        }

    @Test
    fun testLargeReportThresholdCustomizedInSettings() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            // Seed 105 items
            val items =
                (1..105).map { idx ->
                    org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                        id = "inv_threshold_$idx",
                        referenceItemId = null,
                        conditionId = null,
                        status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                        customAttributes = "{}",
                    )
                }
            inventoryRepository.insertInventoryItems(items)

            val target = viewModel.state.value.allReports.first { it.id == "sys_rep_inventory_manifest" }

            // Set high threshold (1000 items -> wide scope threshold is 200)
            settingsRepository.updateLargeReportThreshold(1000)

            viewModel.runReport(
                report = target,
                targetTypeOverride = ReportTargetType.GLOBAL,
            )
            advanceUntilIdle()

            val state = viewModel.state.value
            assertNull(state.pendingLargeReportWarning, "105 items should not trigger warning when threshold is 1000")
            val execResult = assertNotNull(state.executionResult)
            execResult.generatedFilePath?.let { File(it).delete() }

            viewModel.dismissRunReportDialog()
        }
}

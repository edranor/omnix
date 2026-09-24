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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.PebbleTemplateEngine
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.reports.data.BuiltInReports
import org.edranor.omnix.feature.reports.data.ReportsRepositoryImpl
import org.edranor.omnix.feature.reports.domain.GenerateReportUseCase
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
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
    private lateinit var generateReportUseCase: GenerateReportUseCase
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

        val inventoryRepo = InventoryRepositoryImpl(database, testDispatcher, driver)
        val refItemsRepo = ReferenceItemsRepository(database, driver, testDispatcher)

        generateReportUseCase =
            GenerateReportUseCase(
                inventoryRepository = inventoryRepo,
                referenceItemsRepository = refItemsRepo,
                savedDatasetsRepository = null,
                currenciesRepository = null,
                imageRepository = null,
                templateEngine = PebbleTemplateEngine(),
                externalToolsLauncher = ExternalToolsLauncher(),
                dispatcher = testDispatcher,
            )

        viewModel =
            ReportsViewModel(
                reportsRepository = reportsRepository,
                generateReportUseCase = generateReportUseCase,
                categoriesRepository = categoriesRepository,
                externalToolsLauncher = ExternalToolsLauncher(),
                savedDatasetsRepository = null,
            )
    }

    @After
    fun tearDown() {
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
    fun testSaveAsDelegatesToExportCallback() =
        runTest(testDispatcher) {
            advanceUntilIdle()

            val report = viewModel.state.value.allReports.first()
            val fakeResult =
                org.edranor.omnix.feature.reports.domain.ReportExecutionResult(
                    report = report,
                    renderedContent = "<html>Report Content</html>",
                    generatedFilePath = "/fake/path/report.html",
                    generatedDirectoryPath = null,
                    outputFormat = ReportOutputFormat.HTML,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    itemCount = 5,
                    generatedAt = "2026-09-24 17:30",
                )

            var exportedContent: String? = null
            var exportedFilename: String? = null

            viewModel.saveAs(fakeResult) { content, fileName ->
                exportedContent = content
                exportedFilename = fileName
            }

            assertEquals("<html>Report Content</html>", exportedContent)
            assertEquals("report.html", exportedFilename)
        }
}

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

package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ExecuteToolUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var toolExecutor: ToolExecutor
    private lateinit var useCase: ExecuteToolUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        toolExecutor = ToolExecutor(ExternalToolsLauncher())
        useCase = ExecuteToolUseCase(toolExecutor, repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testExecuteTool_webUrl() =
        runTest(testDispatcher) {
            val tool =
                CustomTool(
                    id = "tool1",
                    name = "Plugin Tool",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "",
                    arguments = "",
                )
            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Stamp",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )

            val result = useCase.execute(tool, item)
            assertEquals("Plugin returned no output.", result.errorMessage)
            assertNull(result.displayMessage)
            assertNull(result.updatedItem)
        }

    @Test
    fun testExecuteBulk_webUrl() =
        runTest(testDispatcher) {
            val tool =
                CustomTool(
                    id = "tool1",
                    name = "Search Web",
                    type = CustomToolType.WEB_URL,
                    path = "https://google.com/search",
                    arguments = "q={title}",
                )
            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Stamp",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )

            val bulkResult = useCase.executeBulk(tool, listOf(item))
            assertEquals(0, bulkResult.updatedCount)
            assertNull(bulkResult.errorMessage)
        }

    @Test
    fun testExecuteTool_localPlugin_denominationNameMapping() =
        runTest(testDispatcher) {
            val countryId = repository.getOrCreateCountryId("Great Britain")
            val item =
                ReferenceItemModel(
                    id = "item_denom",
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId(countryId),
                    title = "Post-1970 Penny",
                    issueYear = 1971,
                    faceValueNum = null,
                    denominationId = null,
                    details = emptyMap(),
                )
            repository.insertReferenceItem(item)

            val tempFile = java.io.File.createTempFile("test_plugin", ".py")
            tempFile.writeText(
                "import json\nprint(json.dumps({'action':'UPDATE_ITEM','updates':{'denomination_name':'British new pence','denomination_symbol':'p'}}))",
            )
            tempFile.deleteOnExit()

            val tool =
                CustomTool(
                    id = "tool3",
                    name = "Denom Plugin",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = tempFile.absolutePath,
                )

            val result = useCase.execute(tool, item)
            assertNull(result.errorMessage, "Expected no error, but got: ${result.errorMessage}")
            val updatedItem = result.updatedItem
            kotlin.test.assertNotNull(updatedItem)
            kotlin.test.assertNotNull(updatedItem.denominationId)

            // Verify it was actually created
            val denoms = repository.getDenominationsByCountryId(countryId)
            kotlin.test.assertTrue(denoms.contains("British new pence"))
        }

    @Test
    fun testExecuteTool_triggersConfiguredReports() =
        runTest(testDispatcher) {
            val item =
                ReferenceItemModel(
                    id = "item_report_test",
                    title = "Test Item",
                    issueYear = 2020,
                    details = emptyMap(),
                )
            repository.insertReferenceItem(item)

            val reportsRepo = org.edranor.omnix.feature.reports.data.ReportsRepositoryImpl(database, testDispatcher)
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl(database, testDispatcher, driver)

            val report =
                org.edranor.omnix.feature.reports.domain.ReportDefinitionModel(
                    id = "rep_plugin_target",
                    code = "PLUGIN_TARGET_CODE",
                    categoryId = "cat_general",
                    name = "Plugin Triggered Report",
                    description = "Description",
                    reportType = org.edranor.omnix.feature.reports.domain.ReportType.CUSTOM,
                    executionMode = org.edranor.omnix.feature.reports.domain.ReportExecutionMode.SINGLE_FILE,
                    outputFormat = org.edranor.omnix.feature.reports.domain.ReportOutputFormat.HTML,
                    templateContent = "<h1>Generated by Plugin</h1>",
                )
            reportsRepo.saveReportDefinition(report)

            val triggeredReportIds = mutableListOf<String>()
            val fakeGenerateReportUseCase =
                object : org.edranor.omnix.feature.reports.domain.GenerateReportUseCase(
                    inventoryRepository = inventoryRepo,
                    referenceItemsRepository = repository,
                    templateEngine = org.edranor.omnix.core.utils.PebbleTemplateEngine(),
                ) {
                    override suspend fun invoke(
                        report: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel,
                        categoryId: String?,
                        targetPageSetId: String?,
                        customParameters: Map<String, Any?>,
                        datasetIdOverride: String?,
                        triggerCompletionHooksOverride: Boolean?,
                    ): Result<org.edranor.omnix.feature.reports.domain.ReportExecutionResult> {
                        triggeredReportIds.add(report.id)
                        return Result.success(
                            org.edranor.omnix.feature.reports.domain.ReportExecutionResult(
                                report = report,
                                renderedContent = "<h1>Fake</h1>",
                                outputFormat = report.outputFormat,
                                executionMode = report.executionMode,
                                generatedFilePath = "/tmp/fake.html",
                                generatedDirectoryPath = null,
                                itemCount = 1,
                                generatedAt = "2026-09-30",
                            ),
                        )
                    }
                }

            val useCaseWithReports =
                ExecuteToolUseCase(
                    toolExecutor = toolExecutor,
                    repository = repository,
                    reportsRepository = reportsRepo,
                    generateReportUseCase = fakeGenerateReportUseCase,
                )

            // 1. Trigger by code
            val tempFileByCode = java.io.File.createTempFile("test_plugin_rep_code", ".py")
            tempFileByCode.writeText(
                "import json\nprint(json.dumps({'action':'UPDATE_ITEM','updates':{'title':'Title by Code'},'trigger_reports':['PLUGIN_TARGET_CODE']}))",
            )
            tempFileByCode.deleteOnExit()

            val toolByCode =
                CustomTool(
                    id = "tool_report_code",
                    name = "Report Trigger by Code",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = tempFileByCode.absolutePath,
                )

            val resultByCode = useCaseWithReports.execute(toolByCode, item)
            assertNull(resultByCode.errorMessage)
            assertEquals("Title by Code", resultByCode.updatedItem?.title)
            assertEquals(listOf("Plugin Triggered Report"), resultByCode.triggeredReports)
            assertEquals(listOf("rep_plugin_target"), triggeredReportIds)

            // 2. Trigger by name
            triggeredReportIds.clear()
            val tempFileByName = java.io.File.createTempFile("test_plugin_rep_name", ".py")
            tempFileByName.writeText(
                "import json\nprint(json.dumps({'action':'UPDATE_ITEM','updates':{'title':'Title by Name'},'trigger_reports':['Plugin Triggered Report']}))",
            )
            tempFileByName.deleteOnExit()

            val toolByName =
                CustomTool(
                    id = "tool_report_name",
                    name = "Report Trigger by Name",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = tempFileByName.absolutePath,
                )

            val resultByName = useCaseWithReports.execute(toolByName, item)
            assertNull(resultByName.errorMessage)
            assertEquals("Title by Name", resultByName.updatedItem?.title)
            assertEquals(listOf("Plugin Triggered Report"), resultByName.triggeredReports)
            assertEquals(listOf("rep_plugin_target"), triggeredReportIds)

            // 3. Trigger by id (backward compatibility)
            triggeredReportIds.clear()
            val tempFileById = java.io.File.createTempFile("test_plugin_rep_id", ".py")
            tempFileById.writeText(
                "import json\nprint(json.dumps({'action':'UPDATE_ITEM','updates':{'title':'Title by ID'},'trigger_reports':['rep_plugin_target']}))",
            )
            tempFileById.deleteOnExit()

            val toolById =
                CustomTool(
                    id = "tool_report_id",
                    name = "Report Trigger by ID",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = tempFileById.absolutePath,
                )

            val resultById = useCaseWithReports.execute(toolById, item)
            assertNull(resultById.errorMessage)
            assertEquals("Title by ID", resultById.updatedItem?.title)
            assertEquals(listOf("Plugin Triggered Report"), resultById.triggeredReports)
            assertEquals(listOf("rep_plugin_target"), triggeredReportIds)
        }
}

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
import org.edranor.omnix.core.utils.testPythonExecutable
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
                    path = testPythonExecutable,
                    arguments = "\"${tempFile.absolutePath}\"",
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
            val capturedCustomParameters = mutableListOf<Map<String, Any?>>()
            val fakeGenerateReportUseCase =
                object : org.edranor.omnix.feature.reports.domain.GenerateReportUseCase(
                    inventoryRepository = inventoryRepo,
                    referenceItemsRepository = repository,
                ) {
                    override suspend fun invoke(
                        report: org.edranor.omnix.feature.reports.domain.ReportDefinitionModel,
                        categoryId: String?,
                        targetPageSetId: String?,
                        customParameters: Map<String, Any?>,
                        datasetIdOverride: String?,
                        triggerCompletionHooksOverride: Boolean?,
                        targetTypeOverride: org.edranor.omnix.feature.reports.domain.ReportTargetType?,
                        targetSetIdOverride: String?,
                        sortQueryOverride: String?,
                        pluginIdOverride: String?,
                    ): Result<org.edranor.omnix.feature.reports.domain.ReportExecutionResult> {
                        triggeredReportIds.add(report.id)
                        capturedCustomParameters.add(customParameters)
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
                    path = testPythonExecutable,
                    arguments = "\"${tempFileByCode.absolutePath}\"",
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
                    path = testPythonExecutable,
                    arguments = "\"${tempFileByName.absolutePath}\"",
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
                    path = testPythonExecutable,
                    arguments = "\"${tempFileById.absolutePath}\"",
                )

            val resultById = useCaseWithReports.execute(toolById, item)
            assertNull(resultById.errorMessage)
            assertEquals("Title by ID", resultById.updatedItem?.title)
            assertEquals(listOf("Plugin Triggered Report"), resultById.triggeredReports)
            assertEquals(listOf("rep_plugin_target"), triggeredReportIds)

            // 4. Trigger with custom parameters
            triggeredReportIds.clear()
            capturedCustomParameters.clear()
            val tempFileWithParams = java.io.File.createTempFile("test_plugin_rep_params", ".py")
            tempFileWithParams.writeText(
                "import json\nprint(json.dumps({'action':'UPDATE_ITEM','updates':{'title':'With Params'},'trigger_reports':[{'report':'PLUGIN_TARGET_CODE','parameters':{'redact_financials':False,'custom_flag':'yes'}}] ,'report_parameters':{'global_key':'global_val'}}))",
            )
            tempFileWithParams.deleteOnExit()

            val toolWithParams =
                CustomTool(
                    id = "tool_report_params",
                    name = "Report Trigger with Params",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = testPythonExecutable,
                    arguments = "\"${tempFileWithParams.absolutePath}\"",
                )

            val resultWithParams = useCaseWithReports.execute(toolWithParams, item)
            assertNull(resultWithParams.errorMessage)
            assertEquals(listOf("Plugin Triggered Report"), resultWithParams.triggeredReports)
            assertEquals(1, capturedCustomParameters.size)
            assertEquals(false, capturedCustomParameters[0]["redact_financials"])
            assertEquals("yes", capturedCustomParameters[0]["custom_flag"])
            assertEquals("global_val", capturedCustomParameters[0]["global_key"])

            // 5. Report with allowPluginTrigger = false is blocked
            triggeredReportIds.clear()
            capturedCustomParameters.clear()
            val blockedReport =
                org.edranor.omnix.feature.reports.domain.ReportDefinitionModel(
                    id = "rep_blocked",
                    code = "BLOCKED_REP",
                    name = "Blocked Report",
                    templateContent = "<h1>Blocked</h1>",
                    allowPluginTrigger = false,
                )
            reportsRepo.saveReportDefinition(blockedReport)

            val tempFileBlocked = java.io.File.createTempFile("test_plugin_rep_blocked", ".py")
            tempFileBlocked.writeText(
                "import json\nprint(json.dumps({'action':'UPDATE_ITEM','updates':{'title':'Blocked'},'trigger_reports':['BLOCKED_REP']}))",
            )
            tempFileBlocked.deleteOnExit()

            val toolBlocked =
                CustomTool(
                    id = "tool_report_blocked",
                    name = "Report Trigger Blocked",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = testPythonExecutable,
                    arguments = "\"${tempFileBlocked.absolutePath}\"",
                )

            val resultBlocked = useCaseWithReports.execute(toolBlocked, item)
            assertNull(resultBlocked.errorMessage)
            // Blocked report must NOT be executed
            assertTrue(resultBlocked.triggeredReports.isEmpty())
            assertTrue(triggeredReportIds.isEmpty())
        }

    @Test
    fun testExecuteTool_localPlugin_preservesQuotedArguments() =
        runTest(testDispatcher) {
            val item =
                ReferenceItemModel(
                    id = "item_quoted_args",
                    title = "Initial Title",
                    issueYear = 2026,
                    faceValueNum = null,
                    denominationId = null,
                    details = emptyMap(),
                )
            repository.insertReferenceItem(item)

            val tempFile = java.io.File.createTempFile("test_plugin_args", ".py")
            tempFile.writeText(
                "import sys, json\n" +
                    "arg = sys.argv[1] if len(sys.argv) > 1 else ''\n" +
                    "print(json.dumps({'action':'UPDATE_ITEM','updates':{'title': arg}}))\n",
            )
            tempFile.deleteOnExit()

            val tool =
                CustomTool(
                    id = "tool_quoted_args",
                    name = "Quoted Arguments Runner",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = testPythonExecutable,
                    arguments = "\"${tempFile.absolutePath}\" \"Preserved Argument With Spaces\"",
                )

            val result = useCase.execute(tool, item)
            assertNull(result.errorMessage)
            assertNotNull(result.updatedItem)
            assertEquals("Preserved Argument With Spaces", result.updatedItem.title)
        }

    @Test
    fun testExecuteBulk_noOpUpdatesDoNotCountAsUpdated() =
        runTest(testDispatcher) {
            val item =
                ReferenceItemModel(
                    id = "item_noop",
                    title = "Existing Title",
                    issueYear = 1937,
                    faceValue = "2/6",
                    faceValueNum = 30.0,
                    denominationId = null,
                    details = mapOf("_override_currency_prefix" to "£"),
                )
            repository.insertReferenceItem(item)

            val tempFile = java.io.File.createTempFile("test_noop_plugin", ".py")
            tempFile.writeText(
                "import json\n" +
                    "print(json.dumps({'action':'UPDATE_ITEMS','bulkUpdates':{'item_noop':{'title':'Existing Title','face_value':'2/6','face_value_num':'30.0','_override_currency_prefix':'£'}}}))\n",
            )
            tempFile.deleteOnExit()

            val tool =
                CustomTool(
                    id = "tool_noop",
                    name = "NoOp Plugin",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = testPythonExecutable,
                    arguments = "\"${tempFile.absolutePath}\"",
                )

            val bulkResult = useCase.executeBulk(tool, listOf(item))
            assertNull(bulkResult.errorMessage)
            assertEquals(0, bulkResult.updatedCount, "Expected 0 updated items for no-op changes")
        }

    @Test
    fun testExecuteToolVisualSearchReturnsPayload() =
        runTest(testDispatcher) {
            val searchEngine = ImageSimilaritySearchEngine(database)
            val customToolExecutor =
                object : ToolExecutor(ExternalToolsLauncher()) {
                    override suspend fun execute(
                        tool: CustomTool,
                        item: ReferenceItemModel,
                    ): org.edranor.omnix.core.domain.tools.PluginResponse {
                        return org.edranor.omnix.core.domain.tools.PluginResponse(
                            success = true,
                            action = "IMAGE_SEARCH",
                            queryImageBase64 = "data:image/jpeg;base64,dGVzdA==",
                            phash = 12345678L,
                            dhash = 87654321L,
                            displayMessage = "Visual features extracted successfully.",
                        )
                    }
                }
            val customUseCase =
                ExecuteToolUseCase(
                    toolExecutor = customToolExecutor,
                    repository = repository,
                    imageSimilaritySearchEngine = searchEngine,
                )

            val tool =
                CustomTool(
                    id = "visual_search",
                    name = "Visual Search",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "image_search_bridge.py",
                    arguments = "",
                )

            val item =
                ReferenceItemModel(
                    id = "item_visual_1",
                    categoryId = null,
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Visual Test Stamp",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val result = customUseCase.execute(tool, item)

            assertNotNull(result.visualSearchPayload)
            assertEquals(12345678L, result.visualSearchPayload.queryPhash)
            assertEquals(87654321L, result.visualSearchPayload.queryDhash)
            assertEquals("data:image/jpeg;base64,dGVzdA==", result.visualSearchPayload.queryImageBase64)
        }

    @Test
    fun testParsePluginResponseWithLeadingLibraryWarnings() {
        val executor = ToolExecutor(ExternalToolsLauncher())
        val noisyOutput =
            listOf(
                "Gtk-Message: 12:34:56.789: Failed to load module \"canberra-gtk-module\"",
                "[WARN:0@0.123] global cap_v4l.cpp:1134 cv::videoInput::open VIDEOIO: can't open camera",
                "{\"success\": true, \"action\": \"IMAGE_SEARCH\", \"queryImageBase64\": \"data:image/jpeg;base64,YWJj\", " +
                    "\"phash\": 999999, \"dhash\": 888888, \"displayMessage\": \"Features extracted\"}",
            ).joinToString("\n")

        val parsed = executor.parsePluginResponse(noisyOutput)
        assertTrue(parsed.success == true)
        assertEquals("IMAGE_SEARCH", parsed.action)
        assertEquals(999999L, parsed.phash)
        assertEquals(888888L, parsed.dhash)
        assertEquals("data:image/jpeg;base64,YWJj", parsed.queryImageBase64)
    }

    @Test
    fun testParsePluginResponseWithNullOrEmptyOutput() {
        val executor = ToolExecutor(ExternalToolsLauncher())
        val nullResponse = executor.parsePluginResponse(null)
        assertEquals(false, nullResponse.success)
        assertEquals("Plugin returned no output.", nullResponse.errorMessage)

        val emptyResponse = executor.parsePluginResponse("   \n  ")
        assertEquals(false, emptyResponse.success)
        assertEquals("Plugin returned no output.", emptyResponse.errorMessage)
    }

    @Test
    fun testExecutePluginDoesNotFailOnBrokenPipe() {
        val launcher = ExternalToolsLauncher()
        // Run a command that immediately exits and prints JSON without reading standard input
        val largeStdin = "x".repeat(100_000)
        val output =
            launcher.executePlugin(
                testPythonExecutable,
                listOf("-c", "import json; print(json.dumps({'success': True}))"),
                largeStdin,
                null,
            )
        assertNotNull(output)
        assertTrue(output.contains("{\"success\": true}"))
    }

    @Test
    fun testRepeatVisualSearch() =
        runTest {
            val searchEngine = ImageSimilaritySearchEngine(database)
            val customUseCase =
                ExecuteToolUseCase(
                    toolExecutor = toolExecutor,
                    repository = repository,
                    imageSimilaritySearchEngine = searchEngine,
                )

            val payload =
                org.edranor.omnix.feature.catalog.domain.VisualSearchPayload(
                    queryImageBase64 = "data:image/jpeg;base64,YWJj",
                    queryPhash = 12345678L,
                    queryDhash = 87654321L,
                    matches = emptyList(),
                )

            val repeated = customUseCase.repeatVisualSearch(payload)
            assertNotNull(repeated)
            assertEquals(12345678L, repeated.queryPhash)
            assertEquals(87654321L, repeated.queryDhash)
            assertEquals("data:image/jpeg;base64,YWJj", repeated.queryImageBase64)
        }

    @Test
    fun testExecuteToolAiIdentificationReturnsResult() =
        runTest(testDispatcher) {
            val tempFile = java.io.File.createTempFile("test_ai_plugin", ".py")
            tempFile.writeText(
                """
                import json
                print(json.dumps({
                    "success": True,
                    "action": "AI_IDENTIFY",
                    "query_image_base64": "data:image/jpeg;base64,dGVzdA==",
                    "ai_identification": {
                        "country": "Great Britain",
                        "year": "1940",
                        "denomination": "3d",
                        "series": "Stamp Centenary Issue",
                        "catalog_number": "SG 484",
                        "color": "Deep violet",
                        "confidence": "HIGH"
                    },
                    "displayMessage": "Identified stamp with Gemini AI: Great Britain (1940) 3d"
                }))
                """.trimIndent(),
            )
            tempFile.deleteOnExit()

            val tool =
                CustomTool(
                    id = "gemini_tool",
                    name = "Gemini AI Stamp Identifier",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = testPythonExecutable,
                    arguments = "\"${tempFile.absolutePath}\"",
                )

            val result = useCase.executeBulk(tool, emptyList())

            val ident = assertNotNull(result.aiIdentification)
            assertEquals("Great Britain", ident.country)
            assertEquals("1940", ident.year)
            assertEquals("3d", ident.denomination)
            assertEquals("SG 484", ident.catalogNumber)
            assertEquals("data:image/jpeg;base64,dGVzdA==", result.aiQueryImageBase64)
            assertEquals("Identified stamp with Gemini AI: Great Britain (1940) 3d", result.displayMessage)
        }

    @Test
    fun testToolExecutor_resolvesItemPrimaryImageAndPassesBase64ToPlugin() =
        runTest(testDispatcher) {
            val imageRepo = org.edranor.omnix.feature.catalog.data.ImageRepository(database, testDispatcher)
            val testBytes = byteArrayOf(0x01, 0x02, 0x03, 0x04)
            imageRepo.insertImage(
                itemId = "item_with_img",
                imageData = testBytes,
                imageId = "img_blob_abc",
                isPrimary = true,
            )

            val tempFile = java.io.File.createTempFile("test_echo_plugin", ".py")
            tempFile.writeText(
                """
                import sys, json
                data = json.loads(sys.stdin.read())
                print(json.dumps({
                    "success": True,
                    "action": "ECHO",
                    "displayMessage": data.get("imageBase64", "missing")
                }))
                """.trimIndent(),
            )
            tempFile.deleteOnExit()

            val tool =
                CustomTool(
                    id = "echo_tool",
                    name = "Echo Tool",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = testPythonExecutable,
                    arguments = "\"${tempFile.absolutePath}\"",
                )

            val item =
                ReferenceItemModel(
                    id = "item_with_img",
                    title = "Item With Image",
                    primaryImage = "db://image/img_blob_abc",
                )

            val customExecutor =
                ToolExecutor(
                    launcher = ExternalToolsLauncher(),
                    imageRepository = imageRepo,
                )

            val response = customExecutor.execute(tool, item)
            assertNotNull(response)
            assertTrue(response.success == true)
            @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
            val expectedB64 = kotlin.io.encoding.Base64.encode(testBytes)
            assertEquals(expectedB64, response.displayMessage)
        }
}

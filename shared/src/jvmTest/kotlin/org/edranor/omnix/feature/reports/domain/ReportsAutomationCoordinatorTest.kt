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

package org.edranor.omnix.feature.reports.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.events.DefaultOmnixEventBus
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl
import org.edranor.omnix.feature.reports.data.ReportsRepositoryImpl
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsAutomationCoordinatorTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var eventBus: DefaultOmnixEventBus
    private lateinit var reportsRepository: ReportsRepositoryImpl
    private lateinit var generateReportUseCase: GenerateReportUseCase
    private lateinit var coordinator: ReportsAutomationCoordinator
    private val generatedFiles = mutableListOf<File>()

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        eventBus = DefaultOmnixEventBus()
        reportsRepository = ReportsRepositoryImpl(database, testDispatcher)

        val inventoryRepo = InventoryRepositoryImpl(database, testDispatcher, driver)
        val refItemsRepo = ReferenceItemsRepository(database, driver, testDispatcher)

        generateReportUseCase =
            GenerateReportUseCase(
                inventoryRepository = inventoryRepo,
                referenceItemsRepository = refItemsRepo,
                externalToolsLauncher = ExternalToolsLauncher(),
                eventBus = eventBus,
                dispatcher = testDispatcher,
            )

        // Seed sample category
        database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)

        coordinator =
            ReportsAutomationCoordinator(
                eventBus = eventBus,
                reportsRepository = reportsRepository,
                generateReportUseCase = generateReportUseCase,
                dispatcher = testDispatcher,
                debounceMs = 1000L,
            )
        coordinator.start()
    }

    @After
    fun tearDown() {
        coordinator.stop()
        testDispatcher.scheduler.advanceUntilIdle()
        driver.close()
        for (f in generatedFiles) {
            if (f.exists()) f.delete()
        }
    }

    @Test
    fun testMatchedEventExecutesConfiguredReportAfterDebounce() =
        runTest(testDispatcher) {
            val completedReports = mutableListOf<OmnixEvent.ReportCompleted>()
            val job =
                eventBus.events
                    .onEach { event ->
                        if (event is OmnixEvent.ReportCompleted) {
                            completedReports.add(event)
                            if (event.outputPath.isNotBlank()) {
                                generatedFiles.add(File(event.outputPath))
                            }
                        }
                    }
                    .launchIn(this)

            val report =
                ReportDefinitionModel(
                    id = "auto_report_catalog_1",
                    categoryId = "cat_stamps",
                    name = "Catalog Auto Showcase",
                    description = "Description",
                    reportType = ReportType.CATALOG,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent =
                        """
                        report title="Catalog Auto Showcase"
                        paragraph "Catalog Auto Run"
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.CATALOG_CHANGED.id),
                )
            reportsRepository.saveReportDefinition(report)
            advanceUntilIdle()

            // Emit matching domain event: ItemUpdated
            eventBus.emit(OmnixEvent.ItemUpdated("item_123"))

            // Advance time within debounce window (500ms < 1000ms debounce)
            advanceTimeBy(500L)
            runCurrent()
            assertTrue(completedReports.isEmpty(), "Report should not execute before debounce window expires")

            // Advance past debounce window (total 1100ms > 1000ms)
            advanceTimeBy(600L)
            advanceUntilIdle()

            assertEquals(1, completedReports.size)
            assertEquals("auto_report_catalog_1", completedReports[0].reportId)
            assertTrue(completedReports[0].success)

            job.cancel()
        }

    @Test
    fun testRapidEventsAreDebouncedIntoSingleExecution() =
        runTest(testDispatcher) {
            val completedReports = mutableListOf<OmnixEvent.ReportCompleted>()
            val job =
                eventBus.events
                    .onEach { event ->
                        if (event is OmnixEvent.ReportCompleted) {
                            completedReports.add(event)
                            if (event.outputPath.isNotBlank()) {
                                generatedFiles.add(File(event.outputPath))
                            }
                        }
                    }
                    .launchIn(this)

            val report =
                ReportDefinitionModel(
                    id = "auto_report_inventory_1",
                    categoryId = "cat_stamps",
                    name = "Inventory Auto Report",
                    description = "Description",
                    reportType = ReportType.INVENTORY,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent =
                        """
                        report title="Inventory Auto Report"
                        table
                            column "id"
                            column "status"
                            row ["inv_1", "OWNED"]
                        end
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.INVENTORY_CHANGED.id),
                )
            reportsRepository.saveReportDefinition(report)
            advanceUntilIdle()

            // Fire 5 rapid inventory events
            eventBus.emit(OmnixEvent.InventoryItemAcquired("inv_1"))
            advanceTimeBy(200L)
            eventBus.emit(OmnixEvent.InventoryStatusChanged("inv_1", newStatus = "OWNED"))
            advanceTimeBy(200L)
            eventBus.emit(OmnixEvent.ItemLocationChanged("inv_1", newLocationId = "loc_vault"))
            advanceTimeBy(200L)
            eventBus.emit(OmnixEvent.InventoryItemDisposed("inv_2", salePrice = 10.0))
            advanceTimeBy(200L)
            eventBus.emit(OmnixEvent.InventoryItemAcquired("inv_3"))

            // Advance past quiet window (1100ms)
            advanceTimeBy(1100L)
            advanceUntilIdle()

            // Despite 5 events, report executes exactly once due to debouncing
            assertEquals(1, completedReports.size)
            assertEquals("auto_report_inventory_1", completedReports[0].reportId)

            job.cancel()
        }

    @Test
    fun testUnmatchedEventDoesNotTriggerReport() =
        runTest(testDispatcher) {
            val completedReports = mutableListOf<OmnixEvent.ReportCompleted>()
            val job =
                eventBus.events
                    .onEach { event ->
                        if (event is OmnixEvent.ReportCompleted) {
                            completedReports.add(event)
                        }
                    }
                    .launchIn(this)

            val report =
                ReportDefinitionModel(
                    id = "auto_report_import_only",
                    categoryId = "cat_stamps",
                    name = "Import Report Only",
                    description = "Description",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent =
                        """
                        report title="Import Report Only"
                        paragraph "Import Done"
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.IMPORT_COMPLETED.id),
                )
            reportsRepository.saveReportDefinition(report)
            advanceUntilIdle()

            // Emit unrelated events (ItemUpdated, ImageChanged)
            eventBus.emit(OmnixEvent.ItemUpdated("item_456"))
            eventBus.emit(OmnixEvent.ImageChanged("hash_abc"))

            advanceTimeBy(2000L)
            advanceUntilIdle()

            assertTrue(completedReports.isEmpty(), "Report should not execute for unrelated events")

            job.cancel()
        }

    @Test
    fun testPerReportTriggerDelayExecution() =
        runTest(testDispatcher) {
            coordinator.stop()
            val customCoordinator =
                ReportsAutomationCoordinator(
                    eventBus = eventBus,
                    reportsRepository = reportsRepository,
                    generateReportUseCase = generateReportUseCase,
                    dispatcher = testDispatcher,
                )
            customCoordinator.start()

            val completedReports = mutableListOf<OmnixEvent.ReportCompleted>()
            val job =
                eventBus.events
                    .onEach { event ->
                        if (event is OmnixEvent.ReportCompleted) {
                            completedReports.add(event)
                            if (event.outputPath.isNotBlank()) {
                                generatedFiles.add(File(event.outputPath))
                            }
                        }
                    }
                    .launchIn(this)

            val fastReport =
                ReportDefinitionModel(
                    id = "fast_report",
                    categoryId = "cat_stamps",
                    name = "Fast Report",
                    reportType = ReportType.CUSTOM,
                    templateContent =
                        """
                        report title="Fast Report"
                        paragraph "Fast"
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.CATALOG_CHANGED.id),
                    triggerDelaySeconds = 1,
                )
            val slowReport =
                ReportDefinitionModel(
                    id = "slow_report",
                    categoryId = "cat_stamps",
                    name = "Slow Report",
                    reportType = ReportType.CUSTOM,
                    templateContent =
                        """
                        report title="Slow Report"
                        paragraph "Slow"
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.CATALOG_CHANGED.id),
                    triggerDelaySeconds = 4,
                )
            reportsRepository.saveReportDefinition(fastReport)
            reportsRepository.saveReportDefinition(slowReport)
            advanceUntilIdle()

            eventBus.emit(OmnixEvent.ItemUpdated("item_test"))

            // Advance 1.5s: fast report (1s delay) has executed, slow report (4s delay) has not
            advanceTimeBy(1500L)
            runCurrent()
            assertEquals(1, completedReports.size)
            assertEquals("fast_report", completedReports[0].reportId)

            // Advance another 3s (total 4.5s): slow report now executes
            advanceTimeBy(3000L)
            advanceUntilIdle()
            assertEquals(2, completedReports.size)
            assertEquals("slow_report", completedReports[1].reportId)

            job.cancel()
            customCoordinator.stop()
        }

    @Test
    fun testStopAndRestartCoordinatorResumesListening() =
        runTest(testDispatcher) {
            val completedReports = mutableListOf<OmnixEvent.ReportCompleted>()
            val job =
                eventBus.events
                    .onEach { event ->
                        if (event is OmnixEvent.ReportCompleted) {
                            completedReports.add(event)
                            if (event.outputPath.isNotBlank()) {
                                generatedFiles.add(File(event.outputPath))
                            }
                        }
                    }
                    .launchIn(this)

            val report =
                ReportDefinitionModel(
                    id = "auto_report_restart_test",
                    categoryId = "cat_stamps",
                    name = "Restart Test Report",
                    reportType = ReportType.CUSTOM,
                    templateContent =
                        """
                        report title="Restart Test Report"
                        paragraph "Restart"
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.CATALOG_CHANGED.id),
                    triggerDelaySeconds = 1,
                )
            reportsRepository.saveReportDefinition(report)
            advanceUntilIdle()

            // Stop the coordinator (simulating dispose in Compose lifecycle)
            coordinator.stop()
            advanceUntilIdle()

            // Events emitted while stopped should not trigger reports
            eventBus.emit(OmnixEvent.ItemUpdated("item_stopped"))
            advanceTimeBy(2000L)
            advanceUntilIdle()
            assertEquals(0, completedReports.size)

            // Restart the coordinator (simulating re-entry in Compose lifecycle)
            coordinator.start()
            advanceUntilIdle()

            // New events should trigger report successfully
            eventBus.emit(OmnixEvent.ItemUpdated("item_restarted"))
            advanceTimeBy(1500L)
            advanceUntilIdle()

            assertEquals(1, completedReports.size)
            assertEquals("auto_report_restart_test", completedReports[0].reportId)
            assertTrue(completedReports[0].success)

            job.cancel()
        }

    @Test
    fun testEventContextParametersPassedToAutomatedReport() =
        runTest(testDispatcher) {
            val completedReports = mutableListOf<OmnixEvent.ReportCompleted>()
            val job =
                eventBus.events
                    .onEach { event ->
                        if (event is OmnixEvent.ReportCompleted) {
                            completedReports.add(event)
                            if (event.outputPath.isNotBlank()) {
                                generatedFiles.add(File(event.outputPath))
                            }
                        }
                    }
                    .launchIn(this)

            val report =
                ReportDefinitionModel(
                    id = "auto_report_params_test",
                    categoryId = "cat_stamps",
                    name = "Params Test Report",
                    reportType = ReportType.CUSTOM,
                    templateContent =
                        """
                        report title="Params Test Report"
                        paragraph "Event: {parameters.trigger_event_type}, Item: {parameters.trigger_item_id}"
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                    triggerEvents = listOf(ReportTriggerEvents.CATALOG_CHANGED.id),
                    triggerDelaySeconds = 1,
                )
            reportsRepository.saveReportDefinition(report)
            advanceUntilIdle()

            // Emit matching domain event with itemId
            eventBus.emit(OmnixEvent.ItemUpdated("item_param_123"))
            advanceTimeBy(1500L)
            advanceUntilIdle()

            assertEquals(1, completedReports.size)
            assertEquals("auto_report_params_test", completedReports[0].reportId)
            assertTrue(completedReports[0].success)

            val generatedFile = File(completedReports[0].outputPath)
            assertTrue(generatedFile.exists())
            val fileContent = generatedFile.readText()
            assertTrue(fileContent.contains("Event: ItemUpdated"))
            assertTrue(fileContent.contains("Item: item_param_123"))

            job.cancel()
        }
}

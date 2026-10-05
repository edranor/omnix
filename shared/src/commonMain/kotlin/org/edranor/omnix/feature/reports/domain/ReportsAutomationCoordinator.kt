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

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.reports.data.ReportsRepository

/**
 * Coordinates automated report generation triggered by application domain lifecycle events.
 *
 * Listens to [OmnixEventBus], maps domain events to configured reports via [ReportsRepository],
 * debounces rapid successive events, and invokes [GenerateReportUseCase] automatically.
 */
class ReportsAutomationCoordinator(
    private val eventBus: OmnixEventBus,
    private val reportsRepository: ReportsRepository,
    private val generateReportUseCase: GenerateReportUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val debounceMs: Long? = null,
) {
    private var scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val debounceJobs = mutableMapOf<String, Job>()
    private val mutex = Mutex()
    private var listeningJob: Job? = null

    /**
     * Starts listening to domain events and scheduling automated report executions.
     */
    fun start() {
        if (listeningJob != null) return

        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + dispatcher)
        }

        listeningJob =
            eventBus.events
                .onEach { event -> handleEvent(event) }
                .launchIn(scope)
    }

    /**
     * Stops listening and cancels any pending debounced report runs.
     */
    fun stop() {
        listeningJob?.cancel()
        listeningJob = null
        debounceJobs.values.forEach { it.cancel() }
        debounceJobs.clear()
    }

    private suspend fun handleEvent(event: OmnixEvent) {
        // Prevent recursive loops from report completion events
        if (event is OmnixEvent.ReportCompleted) {
            return
        }

        val eventIds = ReportTriggerEvents.getMatchingEventIds(event)
        if (eventIds.isEmpty()) return

        val reportIds =
            eventIds
                .flatMap { reportsRepository.getReportIdsForTriggerEvent(it) }
                .distinct()
        if (reportIds.isEmpty()) return

        val eventParams = buildEventParameters(event)

        mutex.withLock {
            for (reportId in reportIds) {
                debounceJobs[reportId]?.cancel()
                debounceJobs[reportId] =
                    scope.launch {
                        val report = reportsRepository.getReportDefinitionById(reportId)
                        val delayDuration = debounceMs ?: ((report?.triggerDelaySeconds ?: 2).toLong() * 1000L)
                        if (delayDuration > 0L) {
                            delay(delayDuration)
                        }
                        if (report != null) {
                            val result = generateReportUseCase(report, customParameters = eventParams)
                            result.onSuccess { execResult ->
                                val path = execResult.generatedFilePath ?: execResult.generatedDirectoryPath
                                OmnixLogger.i("ReportsAutomationCoordinator", "Automatically generated report '${report.name}' -> $path")
                            }.onFailure { ex ->
                                OmnixLogger.e("ReportsAutomationCoordinator", "Failed to generate report '${report.name}': ${ex.message}", ex)
                            }
                        }
                        mutex.withLock {
                            debounceJobs.remove(reportId)
                        }
                    }
            }
        }
    }

    private fun buildEventParameters(event: OmnixEvent): Map<String, Any?> {
        val eventType = event::class.simpleName ?: "Event"
        val params =
            mutableMapOf<String, Any?>(
                "trigger_event_type" to eventType,
                "triggerEventType" to eventType,
            )
        when (event) {
            is OmnixEvent.ItemUpdated -> {
                params["trigger_item_id"] = event.itemId
                params["triggerItemId"] = event.itemId
                if (event.categoryId != null) {
                    params["trigger_category_id"] = event.categoryId
                    params["triggerCategoryId"] = event.categoryId
                }
            }
            is OmnixEvent.ItemImported -> {
                params["trigger_item_id"] = event.itemId
                params["triggerItemId"] = event.itemId
                if (event.categoryId != null) {
                    params["trigger_category_id"] = event.categoryId
                    params["triggerCategoryId"] = event.categoryId
                }
            }
            is OmnixEvent.ImageChanged -> {
                params["trigger_image_hash"] = event.hash
                params["triggerImageHash"] = event.hash
                if (event.referenceItemId != null) {
                    params["trigger_item_id"] = event.referenceItemId
                    params["triggerItemId"] = event.referenceItemId
                }
            }
            is OmnixEvent.DatabaseBackupCompleted -> {
                params["trigger_backup_path"] = event.backupFilePath
                params["triggerBackupPath"] = event.backupFilePath
            }
            is OmnixEvent.ImportBatchCompleted -> {
                params["trigger_import_count"] = event.itemsImportedCount
                params["triggerImportCount"] = event.itemsImportedCount
                params["trigger_data_source"] = event.dataSource
                params["triggerDataSource"] = event.dataSource
            }
            is OmnixEvent.BulkImagesImported -> {
                params["trigger_matched_count"] = event.matchedItemsCount
                params["triggerMatchedCount"] = event.matchedItemsCount
                params["trigger_total_images_count"] = event.totalImagesCount
                params["triggerTotalImagesCount"] = event.totalImagesCount
            }
            else -> {}
        }
        return params
    }
}

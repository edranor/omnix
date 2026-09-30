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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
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
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val debounceJobs = mutableMapOf<String, Job>()
    private val mutex = Mutex()
    private var listeningJob: Job? = null

    /**
     * Starts listening to domain events and scheduling automated report executions.
     */
    fun start() {
        if (listeningJob != null) return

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
        scope.cancel()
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
                            runCatching {
                                generateReportUseCase(report)
                            }
                        }
                        mutex.withLock {
                            debounceJobs.remove(reportId)
                        }
                    }
            }
        }
    }
}

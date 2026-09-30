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

package org.edranor.omnix.core.domain.tools

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.core.utils.PlatformProcessLauncher

/**
 * Coordinates event-driven invocation of external plugins registered with specific [ToolHook] triggers.
 *
 * @param eventBus The application event bus emitting domain events.
 * @param toolsManager Manager providing configured custom tools.
 * @param processLauncher Platform launcher for spawning external child processes.
 * @param databasePathProvider Provider function returning the active database file path.
 * @param debounceMs Milliseconds to debounce rapid event cascades (e.g. bulk image imports).
 * @param dispatcher Coroutine dispatcher for background event collection and process launching.
 */
@OptIn(FlowPreview::class)
class PluginHookCoordinator(
    private val eventBus: OmnixEventBus,
    private val toolsManager: CustomToolsManager,
    private val processLauncher: PlatformProcessLauncher,
    private val databasePathProvider: () -> String? = { null },
    private val debounceMs: Long = 1500L,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val scope = CoroutineScope(dispatcher + SupervisorJob())
    private var collectionJob: Job? = null

    /**
     * Starts listening to domain events and triggering matching hooked plugins.
     */
    fun start() {
        if (collectionJob != null) return

        collectionJob =
            scope.launch {
                launch {
                    eventBus.events
                        .filterIsInstance<OmnixEvent.ImageChanged>()
                        .debounce(debounceMs)
                        .collect { dispatchImageChangedHook() }
                }

                launch {
                    eventBus.events
                        .filterIsInstance<OmnixEvent.ItemImported>()
                        .debounce(debounceMs)
                        .collect { dispatchItemImportedHook(it) }
                }

                launch {
                    eventBus.events
                        .filterIsInstance<OmnixEvent.ItemUpdated>()
                        .debounce(debounceMs)
                        .collect { dispatchItemUpdatedHook(it) }
                }

                launch {
                    eventBus.events
                        .filterIsInstance<OmnixEvent.ReportCompleted>()
                        .collect { dispatchReportCompletedHook(it) }
                }

                launch {
                    eventBus.events
                        .filterIsInstance<OmnixEvent.DatabaseBackupCompleted>()
                        .collect { dispatchBackupCompletedHook(it) }
                }
            }
    }

    private fun dispatchToolsForHook(
        hook: ToolHook,
        extraArgs: List<String> = emptyList(),
    ) {
        val hookedTools =
            toolsManager.getTools().filter {
                it.type == CustomToolType.LOCAL_PLUGIN && it.hook == hook
            }

        val dbPath = databasePathProvider()
        for (tool in hookedTools) {
            val args = mutableListOf<String>()
            if (tool.arguments.isNotBlank()) {
                args.addAll(tool.arguments.trim().split("\\s+".toRegex()))
            }
            args.addAll(extraArgs)
            if (dbPath != null && !args.contains(dbPath)) {
                args.add(dbPath)
            }
            processLauncher.launchCommand(tool.path, args)
        }
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_IMAGE_CHANGED] hook.
     */
    fun dispatchImageChangedHook() {
        dispatchToolsForHook(ToolHook.ON_IMAGE_CHANGED)
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_ITEM_IMPORTED] hook.
     */
    fun dispatchItemImportedHook(event: OmnixEvent.ItemImported) {
        dispatchToolsForHook(ToolHook.ON_ITEM_IMPORTED, listOf(event.itemId))
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_ITEM_UPDATED] hook.
     */
    fun dispatchItemUpdatedHook(event: OmnixEvent.ItemUpdated) {
        dispatchToolsForHook(ToolHook.ON_ITEM_UPDATED, listOf(event.itemId))
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_REPORT_COMPLETED] hook.
     */
    fun dispatchReportCompletedHook(event: OmnixEvent.ReportCompleted) {
        dispatchToolsForHook(ToolHook.ON_REPORT_COMPLETED, listOf(event.reportId, event.outputPath))
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_BACKUP_COMPLETED] hook.
     */
    fun dispatchBackupCompletedHook(event: OmnixEvent.DatabaseBackupCompleted) {
        dispatchToolsForHook(ToolHook.ON_BACKUP_COMPLETED, listOf(event.backupFilePath))
    }

    /**
     * Stops event collection and cleans up background jobs.
     */
    fun stop() {
        collectionJob?.cancel()
        collectionJob = null
    }
}

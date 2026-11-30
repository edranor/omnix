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
import org.edranor.omnix.core.utils.tokenizeCommandLine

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
                        .collect { dispatchImageChangedHook(it) }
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
        eventName: String? = null,
        extraEnv: Map<String, String> = emptyMap(),
    ) {
        val hookedTools =
            toolsManager.getTools().filter {
                it.type == CustomToolType.LOCAL_PLUGIN && it.hook == hook
            }

        val dbPath = databasePathProvider()
        val hookEventName = eventName ?: hook.name
        val environment =
            buildMap {
                put("OMNIX_EVENT_NAME", hookEventName)
                put("OMNIX_HOOK_NAME", hook.name)
                putAll(extraEnv)
            }

        for (tool in hookedTools) {
            val args = mutableListOf<String>()
            if (tool.arguments.isNotBlank()) {
                var replacedArgs =
                    tool.arguments.trim()
                        .replace("{event}", hookEventName)
                        .replace("{event_name}", hookEventName)
                        .replace("{hook}", hook.name)
                        .replace("{hook_name}", hook.name)
                for ((key, value) in extraEnv) {
                    val token = "{" + key.removePrefix("OMNIX_").lowercase() + "}"
                    replacedArgs = replacedArgs.replace(token, value)
                }
                args.addAll(tokenizeCommandLine(replacedArgs))
            }
            args.addAll(extraArgs)
            if (dbPath != null && !args.contains(dbPath)) {
                args.add(dbPath)
            }
            processLauncher.launchCommand(tool.path, args, environment)
        }
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_IMAGE_CHANGED] hook.
     */
    fun dispatchImageChangedHook(event: OmnixEvent.ImageChanged? = null) {
        val env =
            buildMap {
                if (event != null) {
                    put("OMNIX_IMAGE_HASH", event.hash)
                    event.referenceItemId?.let { put("OMNIX_ITEM_ID", it) }
                    event.inventoryItemId?.let { put("OMNIX_INVENTORY_ID", it) }
                }
            }
        dispatchToolsForHook(
            hook = ToolHook.ON_IMAGE_CHANGED,
            eventName = "IMAGE_CHANGED",
            extraEnv = env,
        )
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_ITEM_IMPORTED] hook.
     */
    fun dispatchItemImportedHook(event: OmnixEvent.ItemImported) {
        val env =
            buildMap {
                put("OMNIX_ITEM_ID", event.itemId)
                event.categoryId?.let { put("OMNIX_CATEGORY_ID", it) }
            }
        dispatchToolsForHook(
            hook = ToolHook.ON_ITEM_IMPORTED,
            extraArgs = listOf(event.itemId),
            eventName = "ITEM_IMPORTED",
            extraEnv = env,
        )
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_ITEM_UPDATED] hook.
     */
    fun dispatchItemUpdatedHook(event: OmnixEvent.ItemUpdated) {
        val env =
            buildMap {
                put("OMNIX_ITEM_ID", event.itemId)
                event.categoryId?.let { put("OMNIX_CATEGORY_ID", it) }
            }
        dispatchToolsForHook(
            hook = ToolHook.ON_ITEM_UPDATED,
            extraArgs = listOf(event.itemId),
            eventName = "ITEM_UPDATED",
            extraEnv = env,
        )
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_REPORT_COMPLETED] hook.
     */
    fun dispatchReportCompletedHook(event: OmnixEvent.ReportCompleted) {
        val env =
            mapOf(
                "OMNIX_REPORT_ID" to event.reportId,
                "OMNIX_OUTPUT_PATH" to event.outputPath,
                "OMNIX_REPORT_SUCCESS" to event.success.toString(),
            )
        dispatchToolsForHook(
            hook = ToolHook.ON_REPORT_COMPLETED,
            extraArgs = listOf(event.reportId, event.outputPath),
            eventName = "REPORT_COMPLETED",
            extraEnv = env,
        )
    }

    /**
     * Dispatches any tools configured with the [ToolHook.ON_BACKUP_COMPLETED] hook.
     */
    fun dispatchBackupCompletedHook(event: OmnixEvent.DatabaseBackupCompleted) {
        val env =
            mapOf(
                "OMNIX_BACKUP_PATH" to event.backupFilePath,
                "OMNIX_BACKUP_SIZE" to event.fileSizeBytes.toString(),
            )
        dispatchToolsForHook(
            hook = ToolHook.ON_BACKUP_COMPLETED,
            extraArgs = listOf(event.backupFilePath),
            eventName = "BACKUP_COMPLETED",
            extraEnv = env,
        )
    }

    /**
     * Stops event collection and cleans up background jobs.
     */
    fun stop() {
        collectionJob?.cancel()
        collectionJob = null
    }
}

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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.events.DefaultOmnixEventBus
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PluginHookCoordinatorTest {
    private class FakeProcessLauncher : PlatformProcessLauncher {
        val launchedCommands = mutableListOf<Pair<String, List<String>>>()
        val launchedEnvironments = mutableListOf<Map<String, String>>()

        override fun launchTextEditor(
            editorPath: String,
            filePath: String,
        ): Boolean = true

        override fun launchUrl(url: String): Boolean = true

        override fun launchCommand(
            executable: String,
            args: List<String>,
            environment: Map<String, String>,
        ): Boolean {
            launchedCommands.add(executable to args)
            launchedEnvironments.add(environment)
            return true
        }

        override fun executePlugin(
            executable: String,
            args: List<String>,
            stdin: String,
            workingDir: String?,
        ): String? = null
    }

    @Test
    fun testImageChangedTriggersHookedPlugin() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val hookedTool =
                CustomTool(
                    id = "indexer-tool",
                    name = "Auto Indexer",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "indexer.py",
                    hook = ToolHook.ON_IMAGE_CHANGED,
                )
            toolsManager.saveTools(listOf(hookedTool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    debounceMs = 50L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(OmnixEvent.ImageChanged(hash = "hash_123", referenceItemId = "ref_1"))
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()

            assertEquals(1, launcher.launchedCommands.size)
            assertEquals("python3", launcher.launchedCommands[0].first)
            assertTrue(launcher.launchedCommands[0].second.contains("/path/to/test.db"))

            coordinator.stop()
        }

    @Test
    fun testRapidImageChangesAreDebounced() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo =
                org.edranor.omnix.data.repository.SettingsRepository(
                    com.russhwolf.settings.MapSettings(),
                )
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val hookedTool =
                CustomTool(
                    id = "indexer-tool",
                    name = "Auto Indexer",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "",
                    hook = ToolHook.ON_IMAGE_CHANGED,
                )
            toolsManager.saveTools(listOf(hookedTool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    debounceMs = 100L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            // Emit 5 events rapidly (every 20ms)
            for (i in 1..5) {
                eventBus.emit(OmnixEvent.ImageChanged(hash = "hash_$i"))
                testScheduler.advanceTimeBy(20L)
            }

            // Still debouncing, no command launched yet
            assertEquals(0, launcher.launchedCommands.size)

            // Advance past debounce window
            testScheduler.advanceTimeBy(150L)
            testScheduler.runCurrent()

            // Should be batched into a single invocation
            assertEquals(1, launcher.launchedCommands.size)

            coordinator.stop()
        }

    @Test
    fun testManualToolsAreNotTriggeredByEvents() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo =
                org.edranor.omnix.data.repository.SettingsRepository(
                    com.russhwolf.settings.MapSettings(),
                )
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val manualTool =
                CustomTool(
                    id = "manual-tool",
                    name = "Manual Tool",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "echo",
                    arguments = "test",
                    hook = ToolHook.MANUAL,
                )
            toolsManager.saveTools(listOf(manualTool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    debounceMs = 50L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(OmnixEvent.ImageChanged(hash = "hash_123"))
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()

            assertEquals(0, launcher.launchedCommands.size)

            coordinator.stop()
        }

    @Test
    fun testReportCompletedTriggersHookedPlugin() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val publishTool =
                CustomTool(
                    id = "publish-tool",
                    name = "Publisher",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "publish.py",
                    hook = ToolHook.ON_REPORT_COMPLETED,
                )
            toolsManager.saveTools(listOf(publishTool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(
                OmnixEvent.ReportCompleted(
                    reportId = "web_showcase",
                    outputPath = "/generated/showcase.html",
                    success = true,
                ),
            )
            testScheduler.runCurrent()

            assertEquals(1, launcher.launchedCommands.size)
            assertEquals("python3", launcher.launchedCommands[0].first)
            assertTrue(launcher.launchedCommands[0].second.contains("/generated/showcase.html"))
            assertTrue(launcher.launchedCommands[0].second.contains("/path/to/test.db"))

            coordinator.stop()
        }

    @Test
    fun testItemUpdatedTriggersHookedPlugin() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val syncTool =
                CustomTool(
                    id = "sync-tool",
                    name = "Sync Item",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "node",
                    arguments = "sync.js",
                    hook = ToolHook.ON_ITEM_UPDATED,
                )
            toolsManager.saveTools(listOf(syncTool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    debounceMs = 50L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(OmnixEvent.ItemUpdated(itemId = "item_456"))
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()

            assertEquals(1, launcher.launchedCommands.size)
            assertEquals("node", launcher.launchedCommands[0].first)
            assertTrue(launcher.launchedCommands[0].second.contains("item_456"))

            coordinator.stop()
        }

    @Test
    fun testEventNamePassedInEnvironmentAndArguments() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val toolWithTokens =
                CustomTool(
                    id = "token-tool",
                    name = "Token Plugin",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "script.py --event {event}",
                    hook = ToolHook.ON_BACKUP_COMPLETED,
                )
            toolsManager.saveTools(listOf(toolWithTokens))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    debounceMs = 50L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(
                OmnixEvent.DatabaseBackupCompleted(
                    backupFilePath = "/backups/backup_1.sqlite",
                    fileSizeBytes = 1024L,
                ),
            )
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()

            assertEquals(1, launcher.launchedCommands.size)
            val args = launcher.launchedCommands[0].second
            // Verified that {event} was replaced with BACKUP_COMPLETED
            assertTrue(args.contains("--event"))
            assertTrue(args.contains("BACKUP_COMPLETED"))

            // Verified environment contains OMNIX_EVENT_NAME and OMNIX_HOOK_NAME and backup metadata
            assertEquals(1, launcher.launchedEnvironments.size)
            val env = launcher.launchedEnvironments[0]
            assertEquals("BACKUP_COMPLETED", env["OMNIX_EVENT_NAME"])
            assertEquals("ON_BACKUP_COMPLETED", env["OMNIX_HOOK_NAME"])
            assertEquals("/backups/backup_1.sqlite", env["OMNIX_BACKUP_PATH"])
            assertEquals("1024", env["OMNIX_BACKUP_SIZE"])

            coordinator.stop()
        }

    @Test
    fun testItemUpdatedPassesEventMetadataInEnvironment() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val tool =
                CustomTool(
                    id = "item-tool",
                    name = "Item Plugin",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "event_hook_tester.py --item {item_id}",
                    hook = ToolHook.ON_ITEM_UPDATED,
                )
            toolsManager.saveTools(listOf(tool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { "/path/to/test.db" },
                    debounceMs = 50L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(OmnixEvent.ItemUpdated(itemId = "item_123", categoryId = "cat_456"))
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()

            assertEquals(1, launcher.launchedCommands.size)
            val args = launcher.launchedCommands[0].second
            assertTrue(args.contains("--item"))
            assertTrue(args.contains("item_123"))

            assertEquals(1, launcher.launchedEnvironments.size)
            val env = launcher.launchedEnvironments[0]
            assertEquals("ITEM_UPDATED", env["OMNIX_EVENT_NAME"])
            assertEquals("ON_ITEM_UPDATED", env["OMNIX_HOOK_NAME"])
            assertEquals("item_123", env["OMNIX_ITEM_ID"])
            assertEquals("cat_456", env["OMNIX_CATEGORY_ID"])

            coordinator.stop()
        }

    @Test
    fun testPluginHookArgumentsRespectQuotes() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val toolsManager = CustomToolsManager(settingsRepo)
            val launcher = FakeProcessLauncher()

            val tool =
                CustomTool(
                    id = "quoted-tool",
                    name = "Quoted Arguments Tool",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "plugin.py --dir \"My Collection\" --filter 'rare coins'",
                    hook = ToolHook.ON_ITEM_UPDATED,
                )
            toolsManager.saveTools(listOf(tool))

            val coordinator =
                PluginHookCoordinator(
                    eventBus = eventBus,
                    toolsManager = toolsManager,
                    processLauncher = launcher,
                    databasePathProvider = { null },
                    debounceMs = 50L,
                    dispatcher = testDispatcher,
                )

            coordinator.start()
            testScheduler.runCurrent()

            eventBus.emit(OmnixEvent.ItemUpdated(itemId = "item_123"))
            testScheduler.advanceTimeBy(100L)
            testScheduler.runCurrent()

            assertEquals(1, launcher.launchedCommands.size)
            val args = launcher.launchedCommands[0].second
            assertEquals(listOf("plugin.py", "--dir", "My Collection", "--filter", "rare coins", "item_123"), args)

            coordinator.stop()
        }
}

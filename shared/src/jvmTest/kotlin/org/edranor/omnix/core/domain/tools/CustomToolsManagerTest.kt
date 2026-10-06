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

import com.russhwolf.settings.MapSettings
import org.edranor.omnix.data.repository.SettingsRepository
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CustomToolsManagerTest {
    @Test
    fun testInitialLoad_emptySettings() {
        val settingsRepo = SettingsRepository(MapSettings())
        val manager = CustomToolsManager(settingsRepo)

        assertTrue(manager.getTools().isEmpty())
        assertTrue(manager.tools.value.isEmpty())
    }

    @Test
    fun testInitialLoad_invalidJsonFallback() {
        val mapSettings = MapSettings()
        mapSettings.putString("custom_tools_json", "broken json {")
        val settingsRepo = SettingsRepository(mapSettings)
        val manager = CustomToolsManager(settingsRepo)

        assertTrue(manager.getTools().isEmpty())
    }

    @Test
    fun testAddTool_persistsAndUpdatesFlow() {
        val settingsRepo = SettingsRepository(MapSettings())
        val manager = CustomToolsManager(settingsRepo)

        val tool1 =
            CustomTool(
                id = "tool_1",
                name = "Google Search",
                type = CustomToolType.WEB_URL,
                path = "https://google.com/search",
                arguments = "?q={title}",
            )
        manager.addTool(tool1)

        assertEquals(1, manager.getTools().size)
        assertEquals(tool1, manager.getTools()[0])
        assertEquals(tool1, manager.tools.value[0])

        // Verify loaded in new manager instance from persisted settings
        val newManager = CustomToolsManager(settingsRepo)
        assertEquals(1, newManager.getTools().size)
        assertEquals(tool1, newManager.getTools()[0])
    }

    @Test
    fun testUpdateTool_modifiesExistingTool() {
        val settingsRepo = SettingsRepository(MapSettings())
        val manager = CustomToolsManager(settingsRepo)

        val tool1 =
            CustomTool(
                id = "tool_1",
                name = "Google Search",
                type = CustomToolType.WEB_URL,
                path = "https://google.com/search",
                arguments = "?q={title}",
            )
        manager.addTool(tool1)

        val updatedTool = tool1.copy(name = "Updated Google Search", arguments = "?q={title}&lang=en")
        manager.updateTool(updatedTool)

        assertEquals(1, manager.getTools().size)
        assertEquals("Updated Google Search", manager.getTools()[0].name)
        assertEquals("?q={title}&lang=en", manager.getTools()[0].arguments)
    }

    @Test
    fun testUpdateTool_nonExistentIdDoesNotModify() {
        val settingsRepo = SettingsRepository(MapSettings())
        val manager = CustomToolsManager(settingsRepo)

        val tool1 =
            CustomTool(
                id = "tool_1",
                name = "Tool 1",
                type = CustomToolType.LOCAL_APP,
                path = "/bin/tool",
                arguments = "",
            )
        manager.addTool(tool1)

        val nonExistent =
            CustomTool(
                id = "tool_2",
                name = "Tool 2",
                type = CustomToolType.LOCAL_APP,
                path = "/bin/tool2",
                arguments = "",
            )
        manager.updateTool(nonExistent)

        assertEquals(1, manager.getTools().size)
        assertEquals("Tool 1", manager.getTools()[0].name)
    }

    @Test
    fun testRemoveTool_removesAndPersists() {
        val settingsRepo = SettingsRepository(MapSettings())
        val manager = CustomToolsManager(settingsRepo)

        val tool1 = CustomTool(id = "tool_1", name = "Tool 1", type = CustomToolType.WEB_URL, path = "", arguments = "")
        val tool2 = CustomTool(id = "tool_2", name = "Tool 2", type = CustomToolType.LOCAL_PLUGIN, path = "", arguments = "")
        manager.addTool(tool1)
        manager.addTool(tool2)

        assertEquals(2, manager.getTools().size)

        manager.removeTool("tool_1")

        assertEquals(1, manager.getTools().size)
        assertEquals("tool_2", manager.getTools()[0].id)
        assertEquals(1, manager.tools.value.size)
    }

    @Test
    fun testMobileBridgeRowMenuMigration() {
        val mapSettings = MapSettings()
        val oldJson =
            """
            [
                {
                    "id": "builtin_mobile_bridge",
                    "name": "Mobile Camera Bridge",
                    "type": "LOCAL_PLUGIN",
                    "path": "/path/to/python",
                    "arguments": "capture_image.py",
                    "showInToolbar": true,
                    "showInRowMenu": true
                }
            ]
            """.trimIndent()
        mapSettings.putString("custom_tools_json", oldJson)
        val settingsRepo = SettingsRepository(mapSettings)

        val manager = CustomToolsManager(settingsRepo)

        val tools = manager.getTools()
        assertEquals(1, tools.size)
        assertEquals(false, tools[0].showInRowMenu)
        assertEquals("true", settingsRepo.getSetting("custom_tools_capture_image_row_menu_migrated", "false"))
    }

    @Test
    fun testVisibilityContextsMigration() {
        val mapSettings = MapSettings()
        // Pre-set capture image migration to true so only visibility contexts migration runs
        mapSettings.putString("custom_tools_capture_image_row_menu_migrated", "true")
        val oldJson =
            """
            [
                {
                    "id": "builtin_mobile_bridge",
                    "name": "Mobile Camera Bridge",
                    "type": "LOCAL_PLUGIN",
                    "path": "/path/to/python",
                    "arguments": "mobile_bridge/capture_image.py",
                    "showInRowMenu": true,
                    "showInTableContext": false,
                    "showInDetailContext": true
                },
                {
                    "id": "builtin_british_penny_fix",
                    "name": "British Penny Fixer",
                    "type": "LOCAL_PLUGIN",
                    "path": "python3",
                    "arguments": "british_penny_fix.py",
                    "showInRowMenu": true,
                    "showInTableContext": false,
                    "showInDetailContext": true
                },
                {
                    "id": "builtin_image_indexer",
                    "name": "Image Feature Indexer",
                    "type": "LOCAL_PLUGIN",
                    "path": "python3",
                    "arguments": "image_indexer.py --sync",
                    "showInRowMenu": false,
                    "showInTableContext": false,
                    "showInDetailContext": true
                }
            ]
            """.trimIndent()
        mapSettings.putString("custom_tools_json", oldJson)
        val settingsRepo = SettingsRepository(mapSettings)

        val manager = CustomToolsManager(settingsRepo)

        val tools = manager.getTools()
        assertEquals(3, tools.size)

        val mobileBridge = tools.first { it.id == "builtin_mobile_bridge" }
        assertEquals(false, mobileBridge.showInRowMenu)
        assertEquals(true, mobileBridge.showInTableContext)
        assertEquals(false, mobileBridge.showInDetailContext)

        val pennyFix = tools.first { it.id == "builtin_british_penny_fix" }
        assertEquals(true, pennyFix.showInRowMenu)
        assertEquals(true, pennyFix.showInTableContext)
        assertEquals(true, pennyFix.showInDetailContext)

        val indexer = tools.first { it.id == "builtin_image_indexer" }
        assertEquals(false, indexer.showInRowMenu)
        assertEquals(false, indexer.showInTableContext)
        assertEquals(false, indexer.showInDetailContext)

        assertEquals("true", settingsRepo.getSetting("custom_tools_visibility_contexts_migrated_v1", "false"))
    }

    @Test
    fun testCustomToolSerialization_visibilityContexts() {
        val tool =
            CustomTool(
                id = "custom_1",
                name = "My Custom Tool",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "run.py",
                arguments = "--item {id}",
                showInRowMenu = true,
                showInTableContext = true,
                showInDetailContext = false,
            )

        val json =
            kotlinx.serialization.json.Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
            }

        val serialized = json.encodeToString(CustomTool.serializer(), tool)
        val deserialized = json.decodeFromString(CustomTool.serializer(), serialized)

        assertEquals(tool.id, deserialized.id)
        assertEquals(tool.name, deserialized.name)
        assertEquals(true, deserialized.showInRowMenu)
        assertEquals(true, deserialized.showInRowContext)
        assertEquals(true, deserialized.showInTableContext)
        assertEquals(false, deserialized.showInDetailContext)

        // Test backward compatibility deserializing older JSON format with only showInRowMenu
        val olderJson =
            """
            {
                "id": "old_tool",
                "name": "Old Tool",
                "type": "LOCAL_PLUGIN",
                "path": "test.py",
                "arguments": "",
                "showInRowMenu": false
            }
            """.trimIndent()
        val fromOlder = json.decodeFromString(CustomTool.serializer(), olderJson)
        assertEquals(false, fromOlder.showInRowMenu)
        assertEquals(false, fromOlder.showInRowContext)
        assertEquals(false, fromOlder.showInTableContext) // default false
        assertEquals(true, fromOlder.showInDetailContext) // default true
    }
}

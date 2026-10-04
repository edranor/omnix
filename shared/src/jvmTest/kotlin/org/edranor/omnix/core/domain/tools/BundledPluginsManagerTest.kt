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

import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.utils.FileSystemManager
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BundledPluginsManagerTest {
    private lateinit var tempDir: File
    private lateinit var testFileSystemManager: FileSystemManager
    private lateinit var manager: BundledPluginsManager

    @BeforeTest
    fun setup() {
        tempDir = Files.createTempDirectory("bundled_plugins_test").toFile()
        testFileSystemManager =
            object : FileSystemManager {
                override fun listTemplates(directoryPath: String): List<String> = emptyList()

                override fun listJsonFiles(directoryPath: String): List<String> = emptyList()

                override fun deleteFile(
                    directoryPath: String,
                    filename: String,
                ): Boolean = File(directoryPath, filename).delete()

                override fun readTextFile(
                    directoryPath: String,
                    filename: String,
                ): String? {
                    val file = File(directoryPath, filename)
                    return if (file.exists()) file.readText() else null
                }

                override fun writeTextFile(
                    directoryPath: String,
                    filename: String,
                    content: String,
                ): Boolean {
                    return try {
                        val file = File(directoryPath, filename)
                        file.parentFile?.mkdirs()
                        file.writeText(content)
                        true
                    } catch (e: Exception) {
                        false
                    }
                }

                override fun writeBinaryFile(
                    directoryPath: String,
                    filename: String,
                    content: ByteArray,
                ): Boolean {
                    return try {
                        val file = File(directoryPath, filename)
                        file.parentFile?.mkdirs()
                        file.writeBytes(content)
                        true
                    } catch (e: Exception) {
                        false
                    }
                }

                override fun fileExists(
                    directoryPath: String,
                    filename: String,
                ): Boolean = File(directoryPath, filename).exists()

                override fun getImportDir(): String = tempDir.absolutePath

                override fun getExportDir(): String = tempDir.absolutePath

                override fun getLayoutsDir(): String = tempDir.absolutePath

                override fun getReferenceDataDir(): String = tempDir.absolutePath

                override fun getTempDir(): String = tempDir.absolutePath

                override fun getGeneratedReportsDir(): String = tempDir.absolutePath

                override fun getDefaultTemplatesDir(): String = tempDir.absolutePath

                override fun getDefaultPluginsDir(): String = tempDir.absolutePath
            }
        manager = BundledPluginsManager(testFileSystemManager)
    }

    @AfterTest
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun testGetAvailablePlugins_loadsManifest() =
        runTest {
            val plugins = manager.getAvailablePlugins()
            assertTrue(plugins.isNotEmpty(), "Manifest should contain bundled plugins")
            assertTrue(plugins.size >= 5, "Expected at least 5 core plugins in manifest")

            val ids = plugins.map { it.id }
            assertTrue(ids.contains("builtin_mobile_bridge"))
            assertTrue(ids.contains("builtin_event_hook_tester"))
            assertTrue(ids.contains("builtin_british_penny_fix"))
            assertTrue(ids.contains("builtin_pre_decimal_converter"))
            assertTrue(ids.contains("builtin_image_search"))
            assertTrue(ids.contains("builtin_gemini_search"))
            assertTrue(ids.contains("builtin_image_indexer"))
            assertTrue(ids.contains("builtin_sample_plugin"))

            val mobileBridge = plugins.first { it.id == "builtin_mobile_bridge" }
            assertEquals("Mobile Camera Bridge", mobileBridge.name)
            assertEquals("mobile_bridge/capture_image.py", mobileBridge.arguments)
            assertTrue(mobileBridge.files.contains("mobile_bridge/capture_image.py"))
            assertTrue(mobileBridge.files.contains("mobile_bridge/omnix_bridge.py"))
            assertTrue(mobileBridge.files.contains("mobile_bridge/requirements.txt"))
            assertTrue(mobileBridge.files.contains("mobile_bridge/README.md"))
        }

    @Test
    fun testExtractPlugins_extractsAllFilesToPluginsDirectory() =
        runTest {
            val count = manager.extractPlugins(overwrite = false)
            assertTrue(count > 0, "Should have extracted files to plugins directory")

            val eventHookFile = File(tempDir, "event_hook_tester.py")
            assertTrue(eventHookFile.exists(), "event_hook_tester.py should exist")
            assertTrue(eventHookFile.readText().contains("Omnix Event Plugin Triggered"))

            val mobileBridgeDir = File(tempDir, "mobile_bridge")
            assertTrue(mobileBridgeDir.exists(), "mobile_bridge directory should exist")

            val captureImageFile = File(mobileBridgeDir, "capture_image.py")
            assertTrue(captureImageFile.exists(), "capture_image.py should exist")

            val reqsFile = File(mobileBridgeDir, "requirements.txt")
            assertTrue(reqsFile.exists(), "requirements.txt should exist")
            assertTrue(reqsFile.readText().contains("fastapi"))

            val imageIndexerFile = File(tempDir, "image_indexer.py")
            assertTrue(imageIndexerFile.exists(), "image_indexer.py should exist")

            val imageSearchBridgeFile = File(tempDir, "image_search_bridge.py")
            assertTrue(imageSearchBridgeFile.exists(), "image_search_bridge.py should exist")

            val geminiSearchBridgeFile = File(tempDir, "gemini_search_bridge.py")
            assertTrue(geminiSearchBridgeFile.exists(), "gemini_search_bridge.py should exist")

            val readmeFile = File(tempDir, "README.md")
            assertTrue(readmeFile.exists(), "README.md should exist")
            assertTrue(readmeFile.readText().contains("Omnix Local Plugins"))

            val samplesDir = File(tempDir, "samples")
            assertTrue(samplesDir.exists(), "samples directory should exist")
            assertTrue(File(samplesDir, "sample_plugin.py").exists(), "samples/sample_plugin.py should exist")
            assertTrue(File(samplesDir, "sample_plugin.js").exists(), "samples/sample_plugin.js should exist")
            assertTrue(File(samplesDir, "sample_plugin.sh").exists(), "samples/sample_plugin.sh should exist")
        }

    @Test
    fun testExtractPlugins_idempotentAndRespectsOverwrite() =
        runTest {
            // First extraction
            val firstCount = manager.extractPlugins(overwrite = false)
            assertTrue(firstCount > 0)

            // Second extraction with overwrite = false should extract 0 files
            val secondCount = manager.extractPlugins(overwrite = false)
            assertEquals(0, secondCount, "Second extraction without overwrite should skip existing files")

            // Modify a file
            val targetFile = File(tempDir, "samples/sample_plugin.py")
            targetFile.writeText("# Custom user modification")
            assertEquals("# Custom user modification", targetFile.readText())

            // Re-extract without overwrite: modification preserved
            manager.extractPlugins(overwrite = false)
            assertEquals("# Custom user modification", targetFile.readText())

            // Re-extract with overwrite = true: restored to factory default
            val overwrittenCount = manager.extractPlugins(overwrite = true)
            assertTrue(overwrittenCount > 0)
            assertTrue(targetFile.readText().contains("Omnix Python Plugin Sample"))
        }

    @Test
    fun testCreateCustomTool_and_isPluginInstalled() =
        runTest {
            val plugins = manager.getAvailablePlugins()
            val eventHook = plugins.first { it.id == "builtin_event_hook_tester" }

            val customTool = manager.createCustomTool(eventHook)
            assertNotNull(customTool)
            assertEquals("builtin_event_hook_tester", customTool.id)
            assertEquals("Event Hook Tester", customTool.name)
            assertEquals(CustomToolType.LOCAL_PLUGIN, customTool.type)
            assertEquals("python3", customTool.path)
            assertEquals(ToolHook.ON_ITEM_UPDATED, customTool.hook)
            assertTrue(customTool.showInRowMenu)

            // Check isPluginInstalled
            assertFalse(manager.isPluginInstalled(eventHook, emptyList()))
            assertTrue(manager.isPluginInstalled(eventHook, listOf(customTool)))

            val mobileBridge = plugins.first { it.id == "builtin_mobile_bridge" }
            assertFalse(mobileBridge.showInRowMenu, "Mobile Camera Bridge must not show in row context menu")
            val customMobileTool = manager.createCustomTool(mobileBridge)
            assertFalse(customMobileTool.showInRowMenu)
        }

    @Test
    fun testGetAvailablePlugins_handlesErrorGracefully() =
        runTest {
            val brokenManager =
                BundledPluginsManager(
                    fileSystemManager = testFileSystemManager,
                    manifestResourcePath = "files/plugins/non_existent.json",
                )
            val result = brokenManager.getAvailablePlugins()
            assertTrue(result.isEmpty(), "Should return empty list on resource error")
        }
}

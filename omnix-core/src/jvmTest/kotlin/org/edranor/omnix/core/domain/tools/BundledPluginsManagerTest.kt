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
            assertTrue(plugins.size >= 4, "Expected at least 4 core plugins in manifest")

            val ids = plugins.map { it.id }
            assertTrue(ids.contains("builtin_event_hook_tester"))
            assertTrue(ids.contains("builtin_image_indexer"))
            assertTrue(ids.contains("builtin_image_exporter"))
            assertTrue(ids.contains("builtin_sample_plugin"))
            assertTrue(ids.contains("builtin_react_exporter"))

            val reactExporter = plugins.first { it.id == "builtin_react_exporter" }
            assertEquals("React TSX Component", reactExporter.name)
            assertEquals("node", reactExporter.executable)
            assertEquals("react_exporter.js", reactExporter.arguments)
            assertEquals(ToolHook.REPORT_EXPORTER, reactExporter.hook)
            assertEquals(".tsx", reactExporter.outputExtension)
            assertFalse(reactExporter.showInTableContext)
            assertFalse(reactExporter.showInRowMenu)
            assertFalse(reactExporter.showInDetailContext)
            assertTrue(reactExporter.isReportExporter)
            assertTrue(reactExporter.files.contains("react_exporter.js"))
        }

    @Test
    fun testExtractPlugins_extractsAllFilesToPluginsDirectory() =
        runTest {
            val count = manager.extractPlugins(overwrite = false)
            assertTrue(count > 0, "Should have extracted files to plugins directory")

            val eventHookFile = File(tempDir, "event_hook_tester.py")
            assertTrue(eventHookFile.exists(), "event_hook_tester.py should exist")
            assertTrue(eventHookFile.readText().contains("Omnix Event Plugin Triggered"))

            val imageIndexerFile = File(tempDir, "image_indexer.py")
            assertTrue(imageIndexerFile.exists(), "image_indexer.py should exist")

            val imageExporterFile = File(tempDir, "image_exporter.py")
            assertTrue(imageExporterFile.exists(), "image_exporter.py should exist")
            assertTrue(imageExporterFile.readText().contains("Omnix Image Disk Exporter Plugin"))

            val reactExporterFile = File(tempDir, "react_exporter.js")
            assertTrue(reactExporterFile.exists(), "react_exporter.js should exist")
            assertTrue(reactExporterFile.readText().contains("Omnix React TSX Component Exporter Plugin"))

            val ebayOmcFile = File(tempDir, "ebay_to_omc.py")
            assertTrue(ebayOmcFile.exists(), "ebay_to_omc.py should exist")
            assertTrue(ebayOmcFile.readText().contains("omnix_market_comps_v1"))

            val ebaySearchFile = File(tempDir, "ebay_sold_search.py")
            assertTrue(ebaySearchFile.exists(), "ebay_sold_search.py should exist")
            assertTrue(ebaySearchFile.readText().contains("LH_Sold=1"))

            val ebayCommonFile = File(tempDir, "ebay_catalog_common.py")
            assertTrue(ebayCommonFile.exists(), "ebay_catalog_common.py should exist")
            assertTrue(ebayCommonFile.readText().contains("PUBLISHER_ALIASES"))

            val omcCommonFile = File(tempDir, "omc_common.py")
            assertTrue(omcCommonFile.exists(), "omc_common.py should exist")
            assertTrue(omcCommonFile.readText().contains("omnix_market_comps_v1"))

            val sanFile = File(tempDir, "san_to_omc.py")
            assertTrue(sanFile.exists(), "san_to_omc.py should exist")
            assertTrue(sanFile.readText().contains("omnix-san-to-omc"))

            val delcampeFile = File(tempDir, "delcampe_to_omc.py")
            assertTrue(delcampeFile.exists(), "delcampe_to_omc.py should exist")
            assertTrue(delcampeFile.readText().contains("omnix-delcampe-to-omc"))

            val numisbidsFile = File(tempDir, "numisbids_to_omc.py")
            assertTrue(numisbidsFile.exists(), "numisbids_to_omc.py should exist")
            assertTrue(numisbidsFile.readText().contains("omnix-numisbids-to-omc"))

            val sixbidFile = File(tempDir, "sixbid_to_omc.py")
            assertTrue(sixbidFile.exists(), "sixbid_to_omc.py should exist")
            assertTrue(sixbidFile.readText().contains("omnix-sixbid-to-omc"))

            val csvFile = File(tempDir, "csv_to_omc.py")
            assertTrue(csvFile.exists(), "csv_to_omc.py should exist")
            assertTrue(csvFile.readText().contains("omnix-csv-to-omc"))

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

            val imageIndexer = plugins.first { it.id == "builtin_image_indexer" }
            assertFalse(imageIndexer.showInRowMenu, "Image Feature Indexer must not show in row context menu")
            val customIndexerTool = manager.createCustomTool(imageIndexer)
            assertFalse(customIndexerTool.showInRowMenu)

            val reactPlugin = plugins.first { it.id == "builtin_react_exporter" }
            val customReactTool = manager.createCustomTool(reactPlugin)
            assertEquals("React TSX Component", customReactTool.name)
            assertEquals(ToolHook.REPORT_EXPORTER, customReactTool.hook)
            assertEquals(".tsx", customReactTool.outputExtension)
            assertFalse(customReactTool.showInRowMenu)
            assertFalse(customReactTool.showInTableContext)
            assertFalse(customReactTool.showInDetailContext)
            assertTrue(customReactTool.isReportExporter)

            val upaPlugin = plugins.first { it.id == "builtin_upa_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, upaPlugin.hook)
            assertTrue(upaPlugin.inputFields.isNotEmpty(), "UPA plugin should declare declarative inputFields")
            val customUpaTool = manager.createCustomTool(upaPlugin)
            assertEquals(upaPlugin.inputFields, customUpaTool.inputFields)
            assertTrue(customUpaTool.isStandaloneRunnable)

            val ebayPlugin = plugins.first { it.id == "builtin_ebay_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, ebayPlugin.hook)
            assertTrue(ebayPlugin.files.contains("ebay_to_omc.py"))
            assertTrue(ebayPlugin.files.contains("ebay_catalog_common.py"))
            assertTrue(ebayPlugin.inputFields.any { it.key == "input_path" })
            assertTrue(ebayPlugin.inputFields.any { it.key == "output_path" })
            val customEbayTool = manager.createCustomTool(ebayPlugin)
            assertEquals(ebayPlugin.inputFields, customEbayTool.inputFields)
            assertTrue(customEbayTool.isStandaloneRunnable)

            val ebaySearchPlugin = plugins.first { it.id == "builtin_ebay_sold_search" }
            assertEquals(ToolHook.MANUAL, ebaySearchPlugin.hook)
            assertTrue(ebaySearchPlugin.showInTableContext)
            assertTrue(ebaySearchPlugin.showInRowMenu)
            assertTrue(ebaySearchPlugin.showInDetailContext)
            assertTrue(ebaySearchPlugin.files.contains("ebay_sold_search.py"))
            assertTrue(ebaySearchPlugin.files.contains("ebay_catalog_common.py"))

            val sanPlugin = plugins.first { it.id == "builtin_san_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, sanPlugin.hook)
            assertTrue(sanPlugin.files.contains("san_to_omc.py"))
            assertTrue(sanPlugin.files.contains("omc_common.py"))
            assertTrue(sanPlugin.files.contains("ebay_catalog_common.py"))
            assertTrue(sanPlugin.inputFields.any { it.key == "input_path" })

            val delcampePlugin = plugins.first { it.id == "builtin_delcampe_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, delcampePlugin.hook)
            assertTrue(delcampePlugin.files.contains("delcampe_to_omc.py"))
            assertTrue(delcampePlugin.files.contains("omc_common.py"))
            assertTrue(delcampePlugin.files.contains("ebay_catalog_common.py"))

            val numisbidsPlugin = plugins.first { it.id == "builtin_numisbids_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, numisbidsPlugin.hook)
            assertTrue(numisbidsPlugin.files.contains("numisbids_to_omc.py"))
            assertTrue(numisbidsPlugin.files.contains("omc_common.py"))

            val sixbidPlugin = plugins.first { it.id == "builtin_sixbid_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, sixbidPlugin.hook)
            assertTrue(sixbidPlugin.files.contains("sixbid_to_omc.py"))
            assertTrue(sixbidPlugin.files.contains("omc_common.py"))

            val csvPlugin = plugins.first { it.id == "builtin_csv_to_omc" }
            assertEquals(ToolHook.OMC_EXTRACTOR, csvPlugin.hook)
            assertTrue(csvPlugin.files.contains("csv_to_omc.py"))
            assertTrue(csvPlugin.files.contains("omc_common.py"))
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

    @Test
    fun testBundledPluginsManager_whenPluginsNotSupported_returnsEmptyAndExtractsZero() =
        runTest {
            val unsupportedManager =
                BundledPluginsManager(
                    fileSystemManager = testFileSystemManager,
                    supportsPlugins = false,
                )
            val available = unsupportedManager.getAvailablePlugins()
            assertTrue(available.isEmpty(), "Should return empty list when platform does not support plugins")

            val extractedCount = unsupportedManager.extractPlugins(overwrite = true)
            assertEquals(0, extractedCount, "Should extract 0 files when platform does not support plugins")
        }
}

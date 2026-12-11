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

package org.edranor.omnix.feature.settings.presentation

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CustomToolsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var tempDir: File
    private lateinit var testFileSystemManager: FileSystemManager
    private lateinit var bundledPluginsManager: BundledPluginsManager
    private lateinit var toolsManager: CustomToolsManager
    private lateinit var viewModel: CustomToolsViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        tempDir = Files.createTempDirectory("custom_tools_vm_test").toFile()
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
                    val file = File(directoryPath, filename)
                    file.parentFile?.mkdirs()
                    file.writeText(content)
                    return true
                }

                override fun writeBinaryFile(
                    directoryPath: String,
                    filename: String,
                    content: ByteArray,
                ): Boolean {
                    val file = File(directoryPath, filename)
                    file.parentFile?.mkdirs()
                    file.writeBytes(content)
                    return true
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

        val settingsRepo = SettingsRepository(MapSettings())
        toolsManager = CustomToolsManager(settingsRepo)
        bundledPluginsManager = BundledPluginsManager(testFileSystemManager, dispatcher = testDispatcher)
        viewModel = CustomToolsViewModel(toolsManager, bundledPluginsManager)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        tempDir.deleteRecursively()
    }

    @Test
    fun testInitialState_loadsAvailablePluginsAndExtracts() =
        runTest(testDispatcher) {
            testScheduler.runCurrent()

            val state = viewModel.state.value
            assertTrue(state.availableBuiltInPlugins.isNotEmpty())
            assertTrue(state.tools.isEmpty())

            // Verify files were extracted to directory
            assertTrue(File(tempDir, "event_hook_tester.py").exists())
            assertTrue(File(tempDir, "image_indexer.py").exists())
        }

    @Test
    fun testInstallBuiltInPlugin_addsToolToManager() =
        runTest(testDispatcher) {
            testScheduler.runCurrent()

            val plugin =
                BuiltInPluginDefinition(
                    id = "test_builtin",
                    name = "Test Plugin",
                    description = "Test description",
                    executable = "python3",
                    arguments = "test.py",
                    hook = ToolHook.MANUAL,
                    showInRowMenu = true,
                )

            viewModel.processIntent(CustomToolsIntent.InstallBuiltInPlugin(plugin))
            testScheduler.runCurrent()

            val state = viewModel.state.value
            assertEquals(1, state.tools.size)
            assertEquals("Test Plugin", state.tools[0].name)
            assertEquals("test.py", state.tools[0].arguments)
            assertEquals(true, state.tools[0].showInRowMenu)
            assertEquals(false, state.tools[0].showInTableContext)
            assertEquals(true, state.tools[0].showInDetailContext)
        }

    @Test
    fun testExtractPlugins_and_clearMessage() =
        runTest(testDispatcher) {
            testScheduler.runCurrent()

            viewModel.processIntent(CustomToolsIntent.ExtractPlugins(overwrite = true))
            testScheduler.runCurrent()

            val message = viewModel.state.value.extractionMessage
            assertNotNull(message)
            assertTrue(message.contains("Restored"))

            viewModel.processIntent(CustomToolsIntent.ClearExtractionMessage)
            assertNull(viewModel.state.value.extractionMessage)
        }

    @Test
    fun testStandaloneRunnable_and_resolveInputFields_forBundledOmcPreprocessor() =
        runTest(testDispatcher) {
            testScheduler.runCurrent()

            val upaPlugin = viewModel.state.value.availableBuiltInPlugins.first { it.id == "builtin_upa_to_omc" }
            viewModel.processIntent(CustomToolsIntent.InstallBuiltInPlugin(upaPlugin))
            testScheduler.runCurrent()

            val installed = viewModel.state.value.tools.first { it.id == "builtin_upa_to_omc" }
            assertTrue(viewModel.isStandaloneRunnable(installed))
            assertFalse(installed.supportsItemContext)
            val fields = viewModel.resolveInputFields(installed)
            assertTrue(fields.any { it.key == "catalogue_pdf" })
            assertTrue(fields.any { it.key == "results_pdf" })
            assertTrue(fields.any { it.key == "output_path" })

            val manualTool =
                CustomTool(
                    id = "manual_only",
                    name = "Manual Tool",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "manual.py",
                    hook = ToolHook.MANUAL,
                )
            assertFalse(viewModel.isStandaloneRunnable(manualTool))
            assertTrue(manualTool.supportsItemContext)
        }

    @Test
    fun testRunStandalonePlugin_invokesLauncher() =
        runTest(testDispatcher) {
            var capturedStdin = ""
            val fakeLauncher =
                object : PlatformProcessLauncher {
                    override val canExecutePlugins: Boolean = true

                    override fun launchTextEditor(
                        editorPath: String,
                        filePath: String,
                    ): Boolean = false

                    override fun launchUrl(url: String): Boolean = false

                    override fun launchCommand(
                        executable: String,
                        args: List<String>,
                        environment: Map<String, String>,
                    ): Boolean = false

                    override fun executePlugin(
                        executable: String,
                        args: List<String>,
                        stdin: String,
                        workingDir: String?,
                    ): String {
                        capturedStdin = stdin
                        return """{"status":"ok","message":"Generated OMC","output_path":"/tmp/test.omc.json"}"""
                    }
                }
            val vm = CustomToolsViewModel(toolsManager, bundledPluginsManager, fakeLauncher, testFileSystemManager)
            testScheduler.runCurrent()

            val upaPlugin = vm.state.value.availableBuiltInPlugins.first { it.id == "builtin_upa_to_omc" }
            val tool = bundledPluginsManager.createCustomTool(upaPlugin)
            val fields = vm.resolveInputFields(tool)
            val result =
                vm.runStandalonePlugin(
                    tool = tool,
                    fields = fields,
                    inputValues =
                        mapOf(
                            "catalogue_pdf" to "/tmp/cat.pdf",
                            "results_pdf" to "/tmp/res.pdf",
                            "output_path" to "/tmp/test.omc.json",
                        ),
                )

            assertTrue(result.isOk)
            assertEquals("Generated OMC", result.message)
            assertEquals("/tmp/test.omc.json", result.outputPath)
            assertTrue(capturedStdin.contains("\"omit_inline_json\":true"))
        }
}

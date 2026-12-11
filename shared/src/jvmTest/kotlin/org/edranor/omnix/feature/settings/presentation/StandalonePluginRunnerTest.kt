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

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.core.domain.tools.BuiltInPluginDefinition
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StandalonePluginRunnerTest {
    @Test
    fun testExtractJsonObjectPayload_stripsLeadingDiagnosticLines() {
        val raw = "Warning: font substitution\n{\"status\":\"ok\",\"message\":\"Done\",\"warnings\":[]}\n"
        assertEquals("""{"status":"ok","message":"Done","warnings":[]}""", extractJsonObjectPayload(raw))
    }

    @Test
    fun testSuggestPluginOutputPath_stripsExtensionAndCatalogueSuffix() {
        assertEquals(
            "/home/user/UPA103/UPA103.omc.json",
            suggestPluginOutputPath("/home/user/UPA103/UPA103-Catalogue.pdf", ".omc.json"),
        )
        assertEquals(
            "auction104.omc.json",
            suggestPluginOutputPath("auction104.PDF", "omc.json"),
        )
    }

    @Test
    fun testReplaceDirectoryInPath_preservesFilename() {
        assertEquals(
            "/tmp/out/UPA103.omc.json",
            replaceDirectoryInPath("/home/user/UPA103.omc.json", "/tmp/out"),
        )
        assertEquals(
            "/tmp/out/output.omc.json",
            replaceDirectoryInPath("", "/tmp/out", "output.omc.json"),
        )
    }

    @Test
    fun testBuildPluginStdinPayload_setsTypedFieldsAndOmitInlineJson() {
        val fields =
            listOf(
                PluginInputField(key = "catalogue_pdf", label = "Catalogue", type = PluginInputField.TYPE_FILE),
                PluginInputField(key = "output_path", label = "Output", type = PluginInputField.TYPE_OUTPUT_FILE),
                PluginInputField(key = "include_all", label = "Include All", type = PluginInputField.TYPE_BOOLEAN, required = false),
                PluginInputField(key = "optional_note", label = "Note", type = PluginInputField.TYPE_TEXT, required = false),
            )
        val jsonStr =
            buildPluginStdinPayload(
                fields = fields,
                values =
                    mapOf(
                        "catalogue_pdf" to " /tmp/cat.pdf ",
                        "output_path" to "/tmp/out.omc.json",
                        "include_all" to "true",
                        "optional_note" to "   ",
                    ),
            )
        val obj = Json.parseToJsonElement(jsonStr).jsonObject
        assertEquals("/tmp/cat.pdf", obj["catalogue_pdf"]?.jsonPrimitive?.content)
        assertEquals("/tmp/out.omc.json", obj["output_path"]?.jsonPrimitive?.content)
        assertEquals(true, obj["include_all"]?.jsonPrimitive?.boolean)
        assertEquals(true, obj["omit_inline_json"]?.jsonPrimitive?.boolean)
        assertNull(obj["optional_note"])
    }

    @Test
    fun testResolveEffectivePluginInputFields_fallsBackToBundledDefinition() {
        val bundled =
            listOf(
                BuiltInPluginDefinition(
                    id = "builtin_demo",
                    name = "Demo",
                    description = "Desc",
                    arguments = "demo.py --ipc",
                    hook = ToolHook.OMC_EXTRACTOR,
                    inputFields = listOf(PluginInputField(key = "in", label = "Input", type = PluginInputField.TYPE_FILE)),
                ),
            )
        val persistedToolWithoutFields =
            CustomTool(
                id = "builtin_demo",
                name = "Demo",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "demo.py --ipc",
                hook = ToolHook.OMC_EXTRACTOR,
            )
        val resolved = resolveEffectivePluginInputFields(persistedToolWithoutFields, bundled)
        assertEquals(1, resolved.size)
        assertEquals("in", resolved.first().key)
    }

    @Test
    fun testProbePluginInputFields_replacesIpcWithDescribeAndParsesSchema() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            var capturedArgs: List<String>? = null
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
                        capturedArgs = args
                        return """{"inputs":[{"key":"source_csv","label":"Auction CSV","type":"file","required":true}]}"""
                    }
                }
            val tool =
                CustomTool(
                    id = "custom_csv_omc",
                    name = "Custom CSV Preprocessor",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "my_csv_to_omc.py --ipc",
                    hook = ToolHook.OMC_EXTRACTOR,
                )

            val discovered =
                probePluginInputFields(
                    tool = tool,
                    processLauncher = fakeLauncher,
                    fileSystemManager = null,
                    bundledPluginsManager = null,
                    settingsRepository = null,
                    tokenizeCommandLine = ::tokenizeCommandLine,
                    dispatcher = dispatcher,
                )

            assertEquals(listOf("my_csv_to_omc.py", "--describe"), capturedArgs)
            assertEquals(1, discovered.size)
            assertEquals("source_csv", discovered.first().key)
            assertEquals("Auction CSV", discovered.first().label)
        }

    @Test
    fun testExecuteStandalonePlugin_parsesOkAndErrorResponses() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            var nextStdout = """{"status":"ok","message":"Parsed 10 lots","output_path":"/tmp/out.omc.json","warnings":["Minor note"]}"""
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
                    ): String = nextStdout
                }
            val tool =
                CustomTool(
                    id = "custom_omc",
                    name = "Test Preprocessor",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "test.py --ipc",
                    hook = ToolHook.OMC_EXTRACTOR,
                )

            val ok =
                executeStandalonePlugin(
                    tool = tool,
                    fields = listOf(PluginInputField(key = "output_path", label = "Output", type = PluginInputField.TYPE_OUTPUT_FILE)),
                    inputValues = mapOf("output_path" to "/tmp/out.omc.json"),
                    processLauncher = fakeLauncher,
                    fileSystemManager = null,
                    bundledPluginsManager = null,
                    settingsRepository = null,
                    tokenizeCommandLine = ::tokenizeCommandLine,
                    dispatcher = dispatcher,
                )
            assertTrue(ok.isOk)
            assertEquals("Parsed 10 lots", ok.message)
            assertEquals("/tmp/out.omc.json", ok.outputPath)
            assertEquals(listOf("Minor note"), ok.warnings)

            nextStdout = """{"status":"error","error":"Missing PDF file"}"""
            val fail =
                executeStandalonePlugin(
                    tool = tool,
                    fields = emptyList(),
                    inputValues = emptyMap(),
                    processLauncher = fakeLauncher,
                    fileSystemManager = null,
                    bundledPluginsManager = null,
                    settingsRepository = null,
                    tokenizeCommandLine = ::tokenizeCommandLine,
                    dispatcher = dispatcher,
                )
            assertFalse(fail.isOk)
            assertEquals("Missing PDF file", fail.error)
        }
}

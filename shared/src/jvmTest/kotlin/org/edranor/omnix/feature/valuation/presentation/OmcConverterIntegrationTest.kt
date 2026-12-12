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

package org.edranor.omnix.feature.valuation.presentation

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.PluginInputField
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OmcConverterIntegrationTest {
    private val stubValuationRepository: ValuationRepository =
        java.lang.reflect.Proxy.newProxyInstance(
            ValuationRepository::class.java.classLoader,
            arrayOf(ValuationRepository::class.java),
        ) { _, _, _ -> throw UnsupportedOperationException("Not used in converter test") } as ValuationRepository

    @Test
    fun testOmcImportHandler_resolvesAndRunsConverterPlugin() =
        runTest {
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
                        return """{"status":"ok","message":"Converted 25 lots","output_path":"/tmp/sale.omc.json"}"""
                    }
                }

            val handler =
                OmcImportHandler(
                    scope = this,
                    stateProvider = { ValuationToolsUiState() },
                    inventoryProvider = { emptyList() },
                    compsProvider = { emptyList() },
                    conditionsProvider = { emptyMap() },
                    protectedIdsProvider = { emptySet() },
                    valuationRepository = stubValuationRepository,
                    collectibleSetRepository = null,
                    processLauncher = fakeLauncher,
                    onCommitted = {},
                )

            val tool =
                CustomTool(
                    id = "custom_auction_converter",
                    name = "Auction Converter",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "converter.py --ipc",
                    hook = ToolHook.OMC_EXTRACTOR,
                    inputFields =
                        listOf(
                            PluginInputField(key = "source_file", label = "Source File", type = PluginInputField.TYPE_FILE),
                            PluginInputField(key = "output_path", label = "Output", type = PluginInputField.TYPE_OUTPUT_FILE),
                        ),
                )

            val fields = handler.resolveConverterInputFields(tool)
            assertEquals(2, fields.size)
            val result =
                handler.runConverterPlugin(
                    tool = tool,
                    fields = fields,
                    inputValues =
                        mapOf(
                            "source_file" to "/tmp/source.pdf",
                            "output_path" to "/tmp/sale.omc.json",
                        ),
                )

            assertTrue(result.isOk)
            assertEquals("Converted 25 lots", result.message)
            assertEquals("/tmp/sale.omc.json", result.outputPath)
            assertTrue(capturedStdin.contains("/tmp/source.pdf"))
            assertTrue(capturedStdin.contains("\"omit_inline_json\":true"))
        }

    @Test
    fun testObserveOmcConverters_filtersOnlyLocalOmcExtractorPlugins() =
        runTest {
            val toolsManager = CustomToolsManager(SettingsRepository(MapSettings()))
            toolsManager.addTool(
                CustomTool(
                    id = "manual_plugin",
                    name = "Manual Plugin",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "manual.py",
                    hook = ToolHook.MANUAL,
                ),
            )
            toolsManager.addTool(
                CustomTool(
                    id = "omc_plugin",
                    name = "Auction OMC Converter",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "auction_to_omc.py --ipc",
                    hook = ToolHook.OMC_EXTRACTOR,
                ),
            )

            val stateFlow = MutableStateFlow(ValuationToolsUiState())
            OmcImportCoordinator.observeOmcConverters(backgroundScope, stateFlow, toolsManager, null)
            testScheduler.runCurrent()

            assertEquals(1, stateFlow.value.omcConverterPlugins.size)
            assertEquals("omc_plugin", stateFlow.value.omcConverterPlugins.first().id)
        }

    @Test
    fun testLaunchEbaySoldSearch_honorsCustomToolArgsAppendsPublisherAndReturnsDisplayMessage() =
        runTest {
            var capturedExec = ""
            var capturedArgs = emptyList<String>()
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
                        capturedExec = executable
                        capturedArgs = args
                        capturedStdin = stdin
                        return """{"success":true,"action":"NONE","displayMessage":"Opened eBay Sold for Great Britain SG 509."}"""
                    }
                }

            val toolsManager = CustomToolsManager(SettingsRepository(MapSettings()))
            toolsManager.addTool(
                CustomTool(
                    id = "builtin_ebay_sold_search",
                    name = "eBay Multi-Item Sold Search",
                    type = CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "ebay_sold_search.py --site ebay.co.uk --batch-size 12",
                    hook = ToolHook.MANUAL,
                ),
            )

            val handler =
                OmcImportHandler(
                    scope = this,
                    stateProvider = { ValuationToolsUiState() },
                    inventoryProvider = { emptyList() },
                    compsProvider = { emptyList() },
                    conditionsProvider = { emptyMap() },
                    protectedIdsProvider = { emptySet() },
                    valuationRepository = stubValuationRepository,
                    collectibleSetRepository = null,
                    processLauncher = fakeLauncher,
                    customToolsManager = toolsManager,
                    onCommitted = {},
                )

            val item =
                ReferenceItemModel(
                    id = "ref-509",
                    title = "2s6d yellow-green",
                    countryName = "Great Britain",
                    catalogCode = "GB 509",
                )
            val msg = handler.launchEbaySoldSearch(listOf(item), preferredPublisherCode = "SG")

            assertEquals("Opened eBay Sold for Great Britain SG 509.", msg)
            assertEquals("python3", capturedExec)
            assertEquals(
                listOf("ebay_sold_search.py", "--site", "ebay.co.uk", "--batch-size", "12", "--publisher", "SG"),
                capturedArgs,
            )
            assertTrue(capturedStdin.contains("\"id\":\"ref-509\""))
            assertTrue(capturedStdin.contains("\"catalogCode\":\"GB 509\""))
        }

    @Test
    fun testResolveFilteredQuickPricingItems_respectsOwnedOnlyAndMissingBaselineFilters() {
        val ownedWithoutBaseline = ReferenceItemModel(id = "ref-1", title = "Stamp 1", catalogCode = "SG 1")
        val ownedWithBaseline = ReferenceItemModel(id = "ref-2", title = "Stamp 2", catalogCode = "SG 2")
        val unownedWithoutBaseline = ReferenceItemModel(id = "ref-3", title = "Stamp 3", catalogCode = "SG 3")

        val state =
            ValuationToolsUiState(
                quickPricingResults = listOf(ownedWithoutBaseline, ownedWithBaseline, unownedWithoutBaseline),
                ownedReferenceItemIds = setOf("ref-1", "ref-2"),
                baselinesByRefId =
                    mapOf(
                        "ref-2" to
                            listOf(
                                CatalogBaselineModel(
                                    referenceItemId = "ref-2",
                                    marketState = "used",
                                    catalogValue = 5.0,
                                    currencyCode = "GBP",
                                    catalogSource = "Catalog 2026",
                                ),
                            ),
                    ),
                quickPricingGrid =
                    QuickPricingGridState(
                        ownedOnly = true,
                        missingBaselineOnly = true,
                        targetState = "used",
                    ),
            )

        val filtered = resolveFilteredQuickPricingItems(state)
        assertEquals(listOf("ref-1"), filtered.map { it.id })
    }

    @Test
    fun testLaunchEbaySoldSearchByIds_fetchesItemsBeyondInMemoryPreviewCap() =
        runTest {
            var capturedStdin = ""
            val cachedItem = ReferenceItemModel(id = "ref-cached", title = "Cached Stamp", catalogCode = "GB 509")
            val remoteItem = ReferenceItemModel(id = "ref-beyond-2000", title = "Beyond Cap Stamp", catalogCode = "GB 510")

            val fakeRefRepo =
                java.lang.reflect.Proxy.newProxyInstance(
                    ReferenceItemsRepository::class.java.classLoader,
                    arrayOf(ReferenceItemsRepository::class.java),
                ) { _, method, args ->
                    if (method.name == "getReferenceItemsByIds") {
                        @Suppress("UNCHECKED_CAST")
                        val requested = args?.firstOrNull() as? List<String> ?: emptyList()
                        flowOf(listOf(remoteItem).filter { it.id in requested })
                    } else {
                        throw UnsupportedOperationException("Unexpected method ${method.name}")
                    }
                } as ReferenceItemsRepository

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
                        return """{"success":true,"action":"NONE","displayMessage":"Opened eBay Sold for 2 items."}"""
                    }
                }

            val handler =
                OmcImportHandler(
                    scope = this,
                    stateProvider = { ValuationToolsUiState(referenceItems = listOf(cachedItem)) },
                    inventoryProvider = { emptyList() },
                    compsProvider = { emptyList() },
                    conditionsProvider = { emptyMap() },
                    protectedIdsProvider = { emptySet() },
                    valuationRepository = stubValuationRepository,
                    collectibleSetRepository = null,
                    referenceItemsRepository = fakeRefRepo,
                    processLauncher = fakeLauncher,
                    onCommitted = {},
                )

            val msg = handler.launchEbaySoldSearchByIds(listOf("ref-cached", "ref-beyond-2000"))

            assertEquals("Opened eBay Sold for 2 items.", msg)
            assertTrue(capturedStdin.contains("\"id\":\"ref-cached\""))
            assertTrue(capturedStdin.contains("\"id\":\"ref-beyond-2000\""))
        }

    @Test
    fun testLaunchEbaySoldSearch_fallsBackToDefaultPluginsDirWhenScriptMissingFromCustomPluginsLocation() =
        runTest {
            val capturedWorkingDirs = mutableListOf<String?>()
            var customHasScript = false

            val fakeFs =
                object : FileSystemManager {
                    override fun listTemplates(directoryPath: String): List<String> = emptyList()

                    override fun listJsonFiles(directoryPath: String): List<String> = emptyList()

                    override fun deleteFile(
                        directoryPath: String,
                        filename: String,
                    ): Boolean = false

                    override fun readTextFile(
                        directoryPath: String,
                        filename: String,
                    ): String? = null

                    override fun writeTextFile(
                        directoryPath: String,
                        filename: String,
                        content: String,
                    ): Boolean = true

                    override fun writeBinaryFile(
                        directoryPath: String,
                        filename: String,
                        content: ByteArray,
                    ): Boolean = true

                    override fun fileExists(
                        directoryPath: String,
                        filename: String,
                    ): Boolean =
                        when (directoryPath) {
                            "/custom/plugins" -> customHasScript && filename == "ebay_sold_search.py"
                            "/default/plugins" -> filename == "ebay_sold_search.py"
                            else -> false
                        }

                    override fun getImportDir(): String = "/tmp"

                    override fun getExportDir(): String = "/tmp"

                    override fun getLayoutsDir(): String = "/tmp"

                    override fun getReferenceDataDir(): String = "/tmp"

                    override fun getTempDir(): String = "/tmp"

                    override fun getGeneratedReportsDir(): String = "/tmp"

                    override fun getDefaultTemplatesDir(): String = "/tmp"

                    override fun getDefaultPluginsDir(): String = "/default/plugins"
                }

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
                        capturedWorkingDirs.add(workingDir)
                        return """{"success":true,"action":"NONE","displayMessage":"OK"}"""
                    }
                }

            val settingsRepo = SettingsRepository(MapSettings())
            settingsRepo.updatePluginsLocation("/custom/plugins")

            val handler =
                OmcImportHandler(
                    scope = this,
                    stateProvider = { ValuationToolsUiState() },
                    inventoryProvider = { emptyList() },
                    compsProvider = { emptyList() },
                    conditionsProvider = { emptyMap() },
                    protectedIdsProvider = { emptySet() },
                    valuationRepository = stubValuationRepository,
                    collectibleSetRepository = null,
                    processLauncher = fakeLauncher,
                    fileSystemManager = fakeFs,
                    settingsRepository = settingsRepo,
                    onCommitted = {},
                )

            val item = ReferenceItemModel(id = "ref-509", title = "GB 509", catalogCode = "GB 509")

            // 1. Custom pluginsLocation does not contain ebay_sold_search.py -> falls back to defaultPluginsDir
            handler.launchEbaySoldSearch(listOf(item))
            assertEquals(listOf<String?>("/default/plugins"), capturedWorkingDirs)

            // 2. When custom pluginsLocation DOES contain ebay_sold_search.py -> uses custom dir
            customHasScript = true
            handler.launchEbaySoldSearch(listOf(item))
            assertEquals(listOf<String?>("/default/plugins", "/custom/plugins"), capturedWorkingDirs)
        }
}

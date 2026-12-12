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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.core.utils.FileSystemManager
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.CompValuationDriftItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EbaySoldSearchLauncherTest {
    @Test
    fun testExecuteEbaySoldSearchPlugin_honorsCustomToolArgsAppendsPublisherAndReturnsDisplayMessage() =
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

            val item =
                ReferenceItemModel(
                    id = "ref-509",
                    title = "2s6d yellow-green",
                    countryName = "Great Britain",
                    catalogCode = "GB 509",
                )
            val msg =
                executeEbaySoldSearchPlugin(
                    items = listOf(item),
                    preferredPublisherCode = "SG",
                    deps = EbaySoldSearchDeps(processLauncher = fakeLauncher, customToolsManager = toolsManager),
                )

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
    fun testExecuteEbaySoldSearchByIds_fetchesItemsBeyondInMemoryPreviewCap() =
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

            val msg =
                executeEbaySoldSearchByIds(
                    referenceItemIds = listOf("ref-cached", "ref-beyond-2000"),
                    state = ValuationToolsUiState(referenceItems = listOf(cachedItem)),
                    deps = EbaySoldSearchDeps(referenceItemsRepository = fakeRefRepo, processLauncher = fakeLauncher),
                )

            assertEquals("Opened eBay Sold for 2 items.", msg)
            assertTrue(capturedStdin.contains("\"id\":\"ref-cached\""))
            assertTrue(capturedStdin.contains("\"id\":\"ref-beyond-2000\""))
        }

    @Test
    fun testExecuteEbaySoldSearchPlugin_fallsBackToDefaultPluginsDirWhenScriptMissingFromCustomPluginsLocation() =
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
            val item = ReferenceItemModel(id = "ref-509", title = "GB 509", catalogCode = "GB 509")

            val deps =
                EbaySoldSearchDeps(
                    processLauncher = fakeLauncher,
                    fileSystemManager = fakeFs,
                    settingsRepository = settingsRepo,
                )
            executeEbaySoldSearchPlugin(items = listOf(item), deps = deps)
            assertEquals(listOf<String?>("/default/plugins"), capturedWorkingDirs)

            customHasScript = true
            executeEbaySoldSearchPlugin(items = listOf(item), deps = deps)
            assertEquals(listOf<String?>("/default/plugins", "/custom/plugins"), capturedWorkingDirs)
        }

    @Test
    fun testResolveMarketCompsEbaySearchScopes_deduplicatesStaleExcludesLoggedOwnedAndResolvesPublisher() {
        val refOwnedMissing = ReferenceItemModel(id = "ref-missing", title = "Missing Comp", catalogCode = "SG 1")
        val refOwnedLogged = ReferenceItemModel(id = "ref-logged", title = "Logged Comp", catalogCode = "SG 2")
        val staleRow1 =
            CompValuationDriftItem(
                referenceItemId = "ref-logged",
                title = "Logged Comp",
                catalogCode = "SG 2",
                marketState = "used",
                compCount = 1,
                medianValue = 5.0,
                currencyCode = "GBP",
                latestSaleDate = "2023-01-01",
                isStaleComps = true,
                ownedInventoryItemId = "inv-1",
                currentValuation = 5.0,
                isLockedOrProtected = false,
            )
        val staleRow2SameRef = staleRow1.copy(marketState = "mint_unhinged")

        val state =
            ValuationToolsUiState(
                publishers = listOf(PublisherModel(id = "pub-sg", code = "SG", name = "Stanley Gibbons")),
                quickPricingGrid = QuickPricingGridState(selectedPublisherId = "pub-sg", ownedOnly = true),
                quickPricingResults = listOf(refOwnedMissing, refOwnedLogged),
                ownedReferenceItemIds = setOf("ref-missing", "ref-logged"),
                compSummaries = listOf(staleRow1, staleRow2SameRef),
            )

        val scopes = resolveMarketCompsEbaySearchScopes(state)
        assertEquals(listOf("ref-missing", "ref-logged"), scopes.filteredQuickPricingItems.map { it.id })
        assertEquals(listOf("ref-missing"), scopes.ownedMissingCompIds)
        assertEquals(listOf("ref-logged"), scopes.staleCompRefIds)
        assertEquals("SG", scopes.activeQuickPricingPublisherCode)
    }
}

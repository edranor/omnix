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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.ToolHook
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.settings.presentation.StandalonePluginRunResult
import org.edranor.omnix.feature.valuation.domain.CompValuationDriftItem
import org.edranor.omnix.feature.valuation.domain.OmcImportPreview
import org.edranor.omnix.feature.valuation.presentation.QuickPricingGridState
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MarketCompsAndSpotTabTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun ebaySoldSearchMenu_passesPublisherOnlyForQuickPricingFilterNotCrossCollectionScopes() {
        val quickPricingCalls = mutableListOf<Pair<List<ReferenceItemModel>, String?>>()
        val byIdCalls = mutableListOf<Pair<List<String>, String?>>()

        val ref1 = ReferenceItemModel(id = "ref-1", title = "GB 509", catalogCode = "SG 509")
        val ref2 = ReferenceItemModel(id = "ref-2", title = "US Morgan Dollar", catalogCode = "KM 110")
        val staleComp =
            CompValuationDriftItem(
                referenceItemId = "ref-stale",
                title = "Old Stamp",
                catalogCode = "Sc 100",
                marketState = "used",
                compCount = 2,
                medianValue = 10.0,
                currencyCode = "GBP",
                latestSaleDate = "2023-01-01",
                isStaleComps = true,
                ownedInventoryItemId = "inv-1",
                currentValuation = 10.0,
                isLockedOrProtected = false,
            )

        val state =
            ValuationToolsUiState(
                publishers = listOf(PublisherModel(id = "pub-sg", code = "SG", name = "Stanley Gibbons")),
                quickPricingGrid = QuickPricingGridState(selectedPublisherId = "pub-sg"),
                quickPricingResults = listOf(ref1),
                ownedReferenceItemIds = setOf("ref-1", "ref-2"),
                compSummaries = listOf(staleComp),
            )

        composeTestRule.setContent {
            MaterialTheme {
                MarketCompsAndSpotTab(
                    state = state,
                    onFetchSpotRatesOnline = {},
                    onApplyCompMedian = {},
                    onOpenReferenceItem = {},
                    ebaySoldSearchCallbacks =
                        EbaySoldSearchCallbacks(
                            onSearchItems = { items, pubCode -> quickPricingCalls.add(items to pubCode) },
                            onSearchItemIds = { ids, pubCode -> byIdCalls.add(ids to pubCode) },
                        ),
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Catalog Pricing Filter SHOULD pass activeQuickPricingPublisherCode ("SG")
        composeTestRule.onNodeWithText("Search eBay Sold").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Catalog Pricing Filter (1)").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, quickPricingCalls.size)
        assertEquals("SG", quickPricingCalls.single().second)

        // 2. Owned Missing Comps MUST pass null publisher (collection-wide)
        composeTestRule.onNodeWithText("Search eBay Sold").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Owned Missing Comps (2)").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, byIdCalls.size)
        assertEquals(listOf("ref-1", "ref-2"), byIdCalls[0].first)
        assertNull(byIdCalls[0].second, "Cross-collection Owned Missing Comps must not inherit Tab 3 publisher")

        // 3. Stale Comps >24m MUST pass null publisher (collection-wide)
        composeTestRule.onNodeWithText("Search eBay Sold").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Stale Comps >24m (1)").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, byIdCalls.size)
        assertEquals(listOf("ref-stale"), byIdCalls[1].first)
        assertNull(byIdCalls[1].second, "Cross-collection Stale Comps must not inherit Tab 3 publisher")
    }

    @Test
    fun topLevelActionButtons_usePlainCollectorLabels() {
        val converter =
            CustomTool(
                id = "builtin_ebay_to_omc",
                name = "eBay Sold (HTML / CSV) to OMC Converter",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "python3",
                arguments = "ebay_to_omc.py --ipc",
                hook = ToolHook.OMC_EXTRACTOR,
            )
        val state = ValuationToolsUiState(omcConverterPlugins = listOf(converter))

        composeTestRule.setContent {
            MaterialTheme {
                MarketCompsAndSpotTab(
                    state = state,
                    onFetchSpotRatesOnline = {},
                    onApplyCompMedian = {},
                    onOpenReferenceItem = {},
                    omcImportCallbacks =
                        OmcImportDialogCallbacks(
                            onReadFile = { null },
                            onPreviewOmc = { _, _ ->
                                OmcImportPreview(
                                    sourceName = "test",
                                    eventDate = "2026-01-01",
                                    currency = "GBP",
                                    totalEntriesInFeed = 0,
                                    singleMatches = emptyList(),
                                    setMatches = emptyList(),
                                    unmatchedRows = emptyList(),
                                )
                            },
                            onPreviewInventoryApply = { _, _ -> emptyList() },
                            onCommitAndApply = { _, _, _ -> },
                            onDismiss = {},
                        ),
                    omcConverterCallbacks =
                        OmcConverterCallbacks(
                            resolveInputFields = { emptyList() },
                            onRunConverter = { _, _, _, _ ->
                                StandalonePluginRunResult(isOk = true, message = "ok")
                            },
                        ),
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Import Sold Prices").assertIsDisplayed()
        composeTestRule.onNodeWithText("Convert Auction / eBay File").assertIsDisplayed()
    }
}

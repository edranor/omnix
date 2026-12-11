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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ValuationToolsTabsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun triageTab_showsApplyBulkFloorButtonAndAppliesEnteredValue() {
        var appliedFloor: Double? = null
        var appliedCurrency: String? = null
        var appliedNotes: String? = null

        val items =
            listOf(
                TriageItem(
                    category = TriageCategory.BULK_CANDIDATE,
                    inventoryItemId = "inv-1",
                    referenceItemId = "ref-1",
                    title = "Common Stamp 1",
                    catalogCode = "SG 101",
                    conditionCode = "Used",
                    currencyCode = "GBP",
                    purchasePrice = null,
                    currentValue = null,
                    suggestedFloorValue = null,
                    reason = "Unvalued common item eligible for bulk floor",
                ),
                TriageItem(
                    category = TriageCategory.BULK_CANDIDATE,
                    inventoryItemId = "inv-2",
                    referenceItemId = "ref-2",
                    title = "Common Stamp 2",
                    catalogCode = "SG 102",
                    conditionCode = "Used",
                    currencyCode = "GBP",
                    purchasePrice = null,
                    currentValue = null,
                    suggestedFloorValue = null,
                    reason = "Unvalued common item eligible for bulk floor",
                ),
            )
        val bulkRule =
            ValuationRuleModel(
                id = "rule-1",
                name = "Modern Bulk",
                ruleType = ValuationRuleType.BULK_FLOOR,
                fixedFloorValue = 0.08,
                currencyCode = "GBP",
                priority = 10,
            )

        composeTestRule.setContent {
            MaterialTheme {
                ValuationTriageTab(
                    triageItems = items,
                    baseCurrency = "GBP",
                    rules = listOf(bulkRule),
                    callbacks =
                        TriageCallbacks(
                            onApplyMeltFloor = {},
                            onApplyAllMeltFloors = {},
                            onApplyBulkFloorToCandidates = { floor, currency, notes ->
                                appliedFloor = floor
                                appliedCurrency = currency
                                appliedNotes = notes
                            },
                            onSetInlineValue = { _, _ -> },
                            onMarkReviewed = {},
                            onOpenRulesTab = {},
                            onOpenReferenceItem = {},
                        ),
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Apply Bulk Floor (2)").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Apply to 2 Items").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(0.08, appliedFloor)
        assertEquals("GBP", appliedCurrency)
        assertEquals("Bulk floor rule: Modern Bulk", appliedNotes)
    }

    @Test
    fun rulesTab_newBulkFloorRuleDefaultsMaxCatalogToBlankAndShowsEmptyHint() {
        var savedRule: ValuationRuleModel? = null
        val state =
            ValuationToolsUiState(
                baseCurrency = "GBP",
                rules =
                    listOf(
                        ValuationRuleModel(
                            id = "existing-1",
                            name = "Catalog 30%",
                            ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                            multiplier = 0.30,
                            currencyCode = "GBP",
                            priority = 10,
                        ),
                    ),
                batchPreviewItems = emptyList(),
            )

        composeTestRule.setContent {
            MaterialTheme {
                ValuationRulesBatchTab(
                    state = state,
                    onSaveRule = { savedRule = it },
                    onDeleteRule = {},
                    onApplySelected = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Empty-preview hint explains why 0 items matched
        composeTestRule
            .onNodeWithText(
                "No owned items currently match your rules with a value change. Check that rule scope (Category, Country, Year, Market State) matches your inventory—and for Bulk Floor rules, leave Max Catalog blank to match items without a catalog baseline.",
            ).assertIsDisplayed()

        // Add Rule -> Bulk Floor defaults Max Catalog to blank (null) so unpriced items match
        composeTestRule.onNodeWithText("Add Rule").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Rule Name (e.g. GB Classic 35%)").performTextInput("Unpriced Common Floor")
        composeTestRule.onNodeWithText("Bulk Floor").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Max Catalog (optional)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Rule").performClick()
        composeTestRule.waitForIdle()

        val rule = assertNotNull(savedRule)
        assertEquals(ValuationRuleType.BULK_FLOOR, rule.ruleType)
        assertEquals(0.05, rule.fixedFloorValue)
        assertNull(rule.maxCatalogThreshold, "New Bulk Floor rule should leave Max Catalog blank by default")
        assertEquals(1, rule.priority, "Catch-all Bulk Floor rule should default to priority 1 (below % of Catalog)")
        composeTestRule.onAllNodesWithText("Add Valuation Rule").assertCountEquals(0)
    }
}

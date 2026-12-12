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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.valuation.domain.ValuationPortfolioSummary
import org.edranor.omnix.ui.navigation.ValuationWorkbenchTab
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValuationGettingStartedCardTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun shouldShowValuationGettingStarted_hidesWhenValuedOrDismissed() {
        assertTrue(shouldShowValuationGettingStarted(ValuationPortfolioSummary(valuedCount = 0), isDismissed = false))
        assertFalse(shouldShowValuationGettingStarted(ValuationPortfolioSummary(valuedCount = 1), isDismissed = false))
        assertFalse(shouldShowValuationGettingStarted(ValuationPortfolioSummary(valuedCount = 0), isDismissed = true))
    }

    @Test
    fun gettingStartedCard_jumpsToTabsAndTriggersDismiss() {
        val selectedTabs = mutableListOf<ValuationWorkbenchTab>()
        var dismissed = false

        composeTestRule.setContent {
            MaterialTheme {
                ValuationGettingStartedCard(
                    onSelectTab = { selectedTabs.add(it) },
                    onDismiss = { dismissed = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("How Valuation Assistant Works").assertIsDisplayed()
        composeTestRule.onNodeWithText("1. Enter or Scan Catalog Prices").performClick()
        composeTestRule.onNodeWithText("2. Import Sold Prices").performClick()
        composeTestRule.onNodeWithText("3. Apply Valuation Rules").performClick()
        composeTestRule.onNodeWithContentDescription("Dismiss getting started guide").performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            listOf(
                ValuationWorkbenchTab.CATALOG_PRICING,
                ValuationWorkbenchTab.COMPARABLE_SALES,
                ValuationWorkbenchTab.RULES_AND_BATCH,
            ),
            selectedTabs,
        )
        assertTrue(dismissed)
    }
}

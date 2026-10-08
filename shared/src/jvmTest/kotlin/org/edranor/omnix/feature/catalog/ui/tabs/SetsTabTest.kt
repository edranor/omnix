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

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

class SetsTabTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSetsTab_emptyState_showsNoCollectibleSetsMessageAndAddButton() {
        var addClicked = false
        composeTestRule.setContent {
            SetsTab(
                parentSets = emptyList(),
                parentSetAllocatedValues = emptyMap(),
                onAddToSet = { addClicked = true },
            )
        }

        composeTestRule.onNodeWithText("No Collectible Sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("This item is not currently a member of any collectible sets or series.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Set").assertIsDisplayed().performClick()
        assertTrue(addClicked)
    }

    @Test
    fun testSetsTab_withParentSets_rendersSetDetailsAndAllocatedValuation() {
        val testSet =
            CollectibleSetModel(
                id = "set-1",
                categoryId = "cat-stamps",
                categoryName = "Stamps",
                countryName = "Great Britain",
                name = "Basic",
                setType = "SERIES",
                description = "Standard definitive issue set",
                startYear = 1937,
                endYear = 1952,
                memberItemsCount = 58,
                latestValuationPrice = 250.0,
                latestValuationCurrency = "GBP",
            )

        composeTestRule.setContent {
            SetsTab(
                parentSets = listOf(testSet),
                parentSetAllocatedValues = mapOf("set-1" to 12.5),
            )
        }

        composeTestRule.onNodeWithText("Parent Collectible Sets (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Basic").assertIsDisplayed()
        composeTestRule.onNodeWithText("SERIES • Stamps • Great Britain • 1937–1952 • 58 items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Allocated Value").assertIsDisplayed()
        composeTestRule.onNodeWithText("GBP 12.5").assertIsDisplayed()
        composeTestRule.onNodeWithText("Standard definitive issue set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total Set Valuation: GBP 250.0").assertIsDisplayed()
    }

    @Test
    fun testSetsTab_withCountryDisplayName_rendersCountryDisplayNameOverCountryName() {
        val testSet =
            CollectibleSetModel(
                id = "set-2",
                categoryId = "cat-stamps",
                categoryName = "Stamps",
                countryName = "United Kingdom of Great Britain & Northern Ireland",
                countryDisplayName = "GB",
                name = "Wilding",
                setType = "SERIES",
                description = "Wilding definitive issue",
                startYear = 1952,
                endYear = 1967,
                memberItemsCount = 20,
            )

        composeTestRule.setContent {
            SetsTab(
                parentSets = listOf(testSet),
            )
        }

        composeTestRule.onNodeWithText("Wilding").assertIsDisplayed()
        composeTestRule.onNodeWithText("SERIES • Stamps • GB • 1952–1967 • 20 items").assertIsDisplayed()
    }
}

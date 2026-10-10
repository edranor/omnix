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

package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SetsNavigationSidebarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSetsNavigationSidebar_rendersBackAsFirstItem_andNoSectionsTitle() {
        var backClicked = false

        composeTestRule.setContent {
            SetsNavigationSidebar(
                countries = emptyList(),
                countryGroups = emptyList(),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSets = emptyList(),
                allSections = emptyList(),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
                onBack = { backClicked = true },
                backLabel = "Back",
            )
        }

        // Verify "Back" is displayed and clickable
        composeTestRule.onNodeWithText("Back").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(backClicked)

        // Verify compact search placeholder "Filter sets..." is displayed
        composeTestRule.onNodeWithText("Filter sets...").assertIsDisplayed()

        // Verify "All Sets" root tree item is displayed
        composeTestRule.onNodeWithText("All Sets").assertIsDisplayed()

        // Verify confusing "Sections" header title is NOT present
        composeTestRule.onNodeWithText("Sections").assertDoesNotExist()
    }

    @Test
    fun testSetsNavigationSidebar_customBackLabel_BackToInventory() {
        var backClicked = false

        composeTestRule.setContent {
            SetsNavigationSidebar(
                countries = emptyList(),
                countryGroups = emptyList(),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSets = emptyList(),
                allSections = emptyList(),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
                onBack = { backClicked = true },
                backLabel = "Back to Inventory",
            )
        }

        composeTestRule.onNodeWithText("Back to Inventory").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(backClicked)
    }
}

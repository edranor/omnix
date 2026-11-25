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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CatalogNavigationSidebarHeaderTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testViewSidebarIcon_togglesCollapsedStateWhenClicked() {
        var collapseCallCount = 0

        composeTestRule.setContent {
            CatalogNavigationSidebar(
                countries = emptyList(),
                countryGroups = emptyList(),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSections = emptyList(),
                totalItemsCount = 0,
                itemCountsByCountry = emptyMap(),
                itemCountsBySection = emptyMap(),
                itemCountsByCountryAndSection = emptyMap(),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
                onCloseSidebar = { collapseCallCount++ },
                title = "Countries / Sections",
            )
        }

        // Verify title is rendered
        composeTestRule.onNodeWithText("Countries / Sections").assertIsDisplayed()

        // Two collapse buttons are present: the ViewSidebar icon on the left, and the chevron on the right
        val collapseButtons = composeTestRule.onAllNodesWithContentDescription("Collapse sidebar")
        collapseButtons.assertCountEquals(2)

        // Click the first one (the ViewSidebar icon to the left of the title)
        collapseButtons[0].performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, collapseCallCount)

        // Click the second one (the chevron icon to the right)
        collapseButtons[1].performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, collapseCallCount)
    }

    @Test
    fun testViewSidebarIcon_notClickableWhenOnCloseSidebarIsNull() {
        composeTestRule.setContent {
            CatalogNavigationSidebar(
                countries = emptyList(),
                countryGroups = emptyList(),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSections = emptyList(),
                totalItemsCount = 0,
                itemCountsByCountry = emptyMap(),
                itemCountsBySection = emptyMap(),
                itemCountsByCountryAndSection = emptyMap(),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
                onCloseSidebar = null,
                title = "Countries / Sections",
            )
        }

        // With onCloseSidebar == null, no collapse buttons should exist
        val collapseButtons = composeTestRule.onAllNodesWithContentDescription("Collapse sidebar")
        collapseButtons.assertCountEquals(0)
    }

    @Test
    fun testAllItemsLabelAndCategoryScopedCountDisplayed() {
        composeTestRule.setContent {
            CatalogNavigationSidebar(
                countries = emptyList(),
                countryGroups = emptyList(),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSections = emptyList(),
                totalItemsCount = 45,
                itemCountsByCountry = emptyMap(),
                itemCountsBySection = emptyMap(),
                itemCountsByCountryAndSection = emptyMap(),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
                allItemsLabel = "All Banknotes",
            )
        }

        composeTestRule.onNodeWithText("All Banknotes").assertIsDisplayed()
        composeTestRule.onNodeWithText("45").assertIsDisplayed()
    }
}

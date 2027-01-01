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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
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

    @Test
    fun testCatalogNavigationSidebar_filterMatchesGroupScopedSectionInsideCountryGroup() {
        val gb = CountryModel(id = "co_gb", name = "Great Britain", code = "GB", displayName = "Great Britain")
        val commonwealth =
            CountryGroupModel(
                id = "grp_cw",
                name = "British Commonwealth",
                memberCountryIds = listOf("co_gb"),
            )
        val groupKgvi =
            CatalogSectionModel(
                id = "sec_cw_kgvi",
                categoryId = "cat_stamps",
                name = "King George VI",
                startYear = 1936L,
                endYear = 1952L,
                countryGroupId = "grp_cw",
            )

        composeTestRule.setContent {
            CatalogNavigationSidebar(
                countries = listOf(gb),
                countryGroups = listOf(commonwealth),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSections = listOf(groupKgvi),
                totalItemsCount = 12,
                itemCountsByCountry = mapOf("co_gb" to 12L),
                itemCountsBySection = mapOf("sec_cw_kgvi" to 12L),
                itemCountsByCountryAndSection = mapOf(("co_gb" to "sec_cw_kgvi") to 12L),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
            )
        }

        // Filter by the group-scoped section name (not matching the group or country name)
        composeTestRule.onNode(hasSetTextAction()).performTextInput("King George")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("King George VI").assertIsDisplayed()
        composeTestRule.onNodeWithText("(1936)").assertIsDisplayed()
    }

    @Test
    fun testCatalogNavigationSidebar_showsUnassignedSectionWithPreservedItemLinks() {
        val gb = CountryModel(id = "co_gb", name = "Great Britain", code = "GB", displayName = "Great Britain")
        val unassignedKgvi =
            CatalogSectionModel(
                id = "sec_unassigned_kgvi",
                categoryId = "cat_stamps",
                name = "King George VI",
                startYear = 1936L,
                endYear = 1952L,
                appliesToAllCountries = false,
            )

        composeTestRule.setContent {
            CatalogNavigationSidebar(
                countries = listOf(gb),
                countryGroups = emptyList(),
                selectedCountryId = "co_gb",
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSections = listOf(unassignedKgvi),
                totalItemsCount = 5,
                itemCountsByCountry = mapOf("co_gb" to 5L),
                itemCountsBySection = mapOf("sec_unassigned_kgvi" to 5L),
                itemCountsByCountryAndSection = mapOf(("co_gb" to "sec_unassigned_kgvi") to 5L),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("King George VI").assertIsDisplayed()
    }

    @Test
    fun testCatalogNavigationSidebar_preservesSeparateFilterTextPerMode() {
        val gb = CountryModel(id = "co_gb", name = "Great Britain", code = "GB", displayName = "Great Britain")
        val fr = CountryModel(id = "co_fr", name = "France", code = "FR", displayName = "France")
        val birds = ThemeModel(id = "th_birds", name = "Birds")
        val trains = ThemeModel(id = "th_trains", name = "Trains")

        var mode by mutableStateOf(CatalogSidebarMode.GEOGRAPHIC)

        composeTestRule.setContent {
            CatalogNavigationSidebar(
                countries = listOf(gb, fr),
                countryGroups = emptyList(),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSections = emptyList(),
                totalItemsCount = 10,
                itemCountsByCountry = mapOf("co_gb" to 6L, "co_fr" to 4L),
                itemCountsBySection = emptyMap(),
                itemCountsByCountryAndSection = emptyMap(),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
                sidebarMode = mode,
                onSidebarModeChange = { mode = it },
                themes = listOf(birds, trains),
                selectedThemeId = null,
                onSelectTheme = {},
            )
        }

        // Filter in Geographic mode
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Great")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("France").assertDoesNotExist()

        // Switch to Thematic mode: filter should be empty and all themes visible
        mode = CatalogSidebarMode.THEMATIC
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Filter themes...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Birds").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trains").assertIsDisplayed()

        // Filter in Thematic mode
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Bird")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Birds").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trains").assertDoesNotExist()

        // Switch back to Geographic mode: previous country filter is preserved
        mode = CatalogSidebarMode.GEOGRAPHIC
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("France").assertDoesNotExist()
    }
}

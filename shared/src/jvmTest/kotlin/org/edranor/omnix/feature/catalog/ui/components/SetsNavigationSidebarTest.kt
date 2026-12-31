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
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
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

    @Test
    fun testSetsNavigationSidebar_filterMatchesGroupScopedSectionInsideCountryGroup() {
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
        val setResult =
            SetCompletenessResult(
                set =
                    CollectibleSetModel(
                        id = "set_1940",
                        categoryId = "cat_stamps",
                        countryId = "co_gb",
                        name = "1940 Centenary",
                        startYear = 1940L,
                    ),
                totalItemsCount = 6,
                ownedItemsCount = 3,
                isComplete = false,
                ownedItemIds = emptySet(),
                missingItemIds = emptySet(),
                setValuation = null,
                effectiveValuation = null,
                currency = "GBP",
            )

        composeTestRule.setContent {
            SetsNavigationSidebar(
                countries = listOf(gb),
                countryGroups = listOf(commonwealth),
                selectedCountryId = null,
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSets = listOf(setResult),
                allSections = listOf(groupKgvi),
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
        composeTestRule.onNodeWithText("King George VI (1936)").assertIsDisplayed()
    }

    @Test
    fun testSetsNavigationSidebar_showsUnassignedSectionWithPreservedSetLinks() {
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
        val setResult =
            SetCompletenessResult(
                set =
                    CollectibleSetModel(
                        id = "set_1940",
                        categoryId = "cat_stamps",
                        countryId = "co_gb",
                        sectionId = "sec_unassigned_kgvi",
                        name = "1940 Centenary",
                        startYear = 1940L,
                    ),
                totalItemsCount = 6,
                ownedItemsCount = 3,
                isComplete = false,
                ownedItemIds = emptySet(),
                missingItemIds = emptySet(),
                setValuation = null,
                effectiveValuation = null,
                currency = "GBP",
            )

        composeTestRule.setContent {
            SetsNavigationSidebar(
                countries = listOf(gb),
                countryGroups = emptyList(),
                selectedCountryId = "co_gb",
                selectedCountryGroupId = null,
                selectedSectionId = null,
                allSets = listOf(setResult),
                allSections = listOf(unassignedKgvi),
                onSelectAll = {},
                onSelectCountry = {},
                onSelectCountryGroup = {},
                onSelectSection = { _, _ -> },
            )
        }

        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("King George VI (1936)").assertIsDisplayed()
    }
}

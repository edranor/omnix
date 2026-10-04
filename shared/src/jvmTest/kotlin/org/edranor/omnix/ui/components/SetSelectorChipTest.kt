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

package org.edranor.omnix.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SetSelectorChipTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleSet1 =
        CollectibleSetModel(
            id = "set-1",
            categoryId = "cat-1",
            name = "1935 Silver Jubilee",
            description = "King George V Silver Jubilee omnibus set",
            memberItemsCount = 4,
            categoryName = "Stamps",
        )

    private val sampleSet2 =
        CollectibleSetModel(
            id = "set-2",
            categoryId = "cat-1",
            name = "Wilding Definitives",
            description = "Queen Elizabeth II Wilding portraits",
            memberItemsCount = 18,
            categoryName = "Stamps",
        )

    @Test
    fun testSetSelectorChip_displaysAllSetsWhenNoFilter() {
        var manageSetsClicked = false

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(sampleSet1, sampleSet2),
                searchQuery = "",
                onSetSearchQuery = {},
                onNavigateToSets = { manageSetsClicked = true },
            )
        }

        // Pill should show "All Sets"
        composeTestRule.onNodeWithText("All Sets").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear set filter").assertDoesNotExist()

        // Clicking pill opens dropdown
        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("1935 Silver Jubilee").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wilding Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manage Sets...").assertIsDisplayed()

        // Clicking Manage Sets...
        composeTestRule.onNodeWithText("Manage Sets...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(manageSetsClicked)
    }

    @Test
    fun testSetSelectorChip_setActive_displaysPillAndDropdownArrow() {
        var queryResult = "set:\"1935 Silver Jubilee\""

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(sampleSet1, sampleSet2),
                searchQuery = queryResult,
                onSetSearchQuery = { queryResult = it },
            )
        }

        // Pill should show set name with count and dropdown arrow (no X icon)
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee (4)").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear set filter").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Select set").assertIsDisplayed()

        // Opening dropdown and selecting "All sets" clears the filter
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee (4)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All sets").performClick()
        composeTestRule.waitForIdle()

        assertEquals("", queryResult)
    }

    @Test
    fun testSetSelectorChip_dropdownSelectsDifferentSet() {
        var selectedQuery = ""

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(sampleSet1, sampleSet2),
                searchQuery = "set:\"1935 Silver Jubilee\"",
                onSetSearchQuery = { selectedQuery = it },
            )
        }

        // Click to open dropdown
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee (4)").performClick()
        composeTestRule.waitForIdle()

        // Select Wilding Definitives
        composeTestRule.onNodeWithText("Wilding Definitives").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set:\"Wilding Definitives\"", selectedQuery)
    }

    @Test
    fun testSetSelectorChip_clearViaDropdownAllSets() {
        var selectedQuery = "year:1935 AND set:\"1935 Silver Jubilee\""

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(sampleSet1, sampleSet2),
                searchQuery = selectedQuery,
                onSetSearchQuery = { selectedQuery = it },
            )
        }

        // Click to open dropdown
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee (4)").performClick()
        composeTestRule.waitForIdle()

        // Select All sets
        composeTestRule.onNodeWithText("All sets").performClick()
        composeTestRule.waitForIdle()

        assertEquals("year:1935", selectedQuery)
    }

    @Test
    fun testSetSelectorChip_appendsToExistingQuery() {
        var updatedQuery = ""

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(sampleSet1, sampleSet2),
                searchQuery = "country:GB",
                onSetSearchQuery = { updatedQuery = it },
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1935 Silver Jubilee").performClick()
        composeTestRule.waitForIdle()

        assertEquals("country:GB AND set:\"1935 Silver Jubilee\"", updatedQuery)
    }

    @Test
    fun testRemoveSetFilter_variousCombinations() {
        assertEquals(
            "face_value_num < 24",
            removeSetFilter("set:\"KGVI - Definitives\" AND face_value_num < 24"),
        )
        assertEquals(
            "face_value_num < 24",
            removeSetFilter("face_value_num < 24 AND set:\"KGVI - Definitives\""),
        )
        assertEquals(
            "face_value_num < 24",
            removeSetFilter("(set:\"KGVI - Definitives\") AND face_value_num < 24"),
        )
        assertEquals(
            "face_value_num < 24",
            removeSetFilter("face_value_num < 24 AND (set:\"KGVI - Definitives\")"),
        )
        assertEquals(
            "",
            removeSetFilter("set:\"KGVI - Definitives\""),
        )
        assertEquals(
            "",
            removeSetFilter("(set:\"KGVI - Definitives\")"),
        )
        assertEquals(
            "year:1950",
            removeSetFilter("set_id:123 AND year:1950"),
        )
        assertEquals(
            "country:GB AND year:1946",
            removeSetFilter("country:GB AND set:\"Victory\" AND year:1946"),
        )
        assertEquals(
            "",
            removeSetFilter(""),
        )
    }

    @Test
    fun testCombineQueryWithSet_variousCombinations() {
        assertEquals(
            "face_value_num < 24 AND set:\"KGVI\"",
            combineQueryWithSet("face_value_num < 24", "set:\"KGVI\""),
        )
        assertEquals(
            "set:\"KGVI\"",
            combineQueryWithSet("", "set:\"KGVI\""),
        )
        assertEquals(
            "set:\"KGVI\"",
            combineQueryWithSet("   ", "set:\"KGVI\""),
        )
        assertEquals(
            "face_value_num < 24",
            combineQueryWithSet("face_value_num < 24", null),
        )
        assertEquals(
            "face_value_num < 24",
            combineQueryWithSet("face_value_num < 24", ""),
        )
        assertEquals(
            "",
            combineQueryWithSet("", null),
        )
    }

    @Test
    fun testSetSelectorChip_filtersByCountryAndSection() {
        val sec1 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-1",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Definitives",
                startYear = 1950,
                endYear = 1960,
            )
        val sec2 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-2",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Commemoratives",
                startYear = 1930,
                endYear = 1940,
            )

        val setDefinitive =
            sampleSet2.copy(
                sectionId = "sec-1",
                countryId = "c1",
            )
        val setCommemorative =
            sampleSet1.copy(
                sectionId = "sec-2",
                countryId = "c1",
            )

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(setDefinitive, setCommemorative),
                searchQuery = "",
                onSetSearchQuery = {},
                countryId = "c1",
                sectionId = "sec-1",
                availableSections = listOf(sec1, sec2),
                sectionResolutionEngine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine(),
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Wilding Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("1935 Silver Jubilee").assertDoesNotExist()
    }
}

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

        // Pill should show set name with prefix, clear button, and dropdown arrow
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear set filter").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Select set").assertIsDisplayed()

        // Clicking the pill opens dropdown, selecting "All sets" clears the filter
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee").performClick()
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
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee").performClick()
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
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee").performClick()
        composeTestRule.waitForIdle()

        // Select All sets
        composeTestRule.onNodeWithText("All sets").performClick()
        composeTestRule.waitForIdle()

        assertEquals("year:1935", selectedQuery)
    }

    @Test
    fun testSetSelectorChip_clearButtonClick_clearsSetFilterDirectly() {
        var selectedQuery = "year:1935 AND set:\"1935 Silver Jubilee\""
        var selectedSet: CollectibleSetModel? = sampleSet1

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(sampleSet1, sampleSet2),
                searchQuery = selectedQuery,
                selectedSetId = selectedSet?.id,
                onSelectSet = { selectedSet = it },
                onSetSearchQuery = { selectedQuery = it },
            )
        }

        // Pill should show "Set: 1935 Silver Jubilee" and clear button
        composeTestRule.onNodeWithText("Set: 1935 Silver Jubilee").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear set filter").assertIsDisplayed()

        // Clicking the clear button directly clears the set filter without opening dropdown
        composeTestRule.onNodeWithContentDescription("Clear set filter").performClick()
        composeTestRule.waitForIdle()

        assertEquals(null, selectedSet)
        assertEquals("year:1935", selectedQuery)
        // Menu should not be open
        composeTestRule.onNodeWithText("Manage Sets...").assertDoesNotExist()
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

    @Test
    fun testSetSelectorChip_unassignedCountryFilteredOutWhenCountrySelected() {
        val sec1 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-1",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Definitives",
                startYear = 1950,
                endYear = 1960,
            )

        // Set with no country and no section
        val setUnassigned =
            sampleSet1.copy(
                id = "set-unassigned",
                name = "Unassigned Stamp Set",
                countryId = null,
                sectionId = null,
            )
        // Set with no country but explicit section belonging to c1
        val setExplicitSec =
            sampleSet2.copy(
                id = "set-explicit-sec",
                name = "Explicit Section Set",
                countryId = null,
                sectionId = "sec-1",
            )
        // Set explicitly belonging to c1
        val setC1 =
            sampleSet1.copy(
                id = "set-c1",
                name = "C1 Stamp Set",
                countryId = "c1",
                sectionId = null,
            )

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(setUnassigned, setExplicitSec, setC1),
                searchQuery = "",
                onSetSearchQuery = {},
                countryId = "c1",
                sectionId = null,
                availableSections = listOf(sec1),
                sectionResolutionEngine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine(),
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        // C1 set and explicit section set in c1 should be visible
        composeTestRule.onNodeWithText("C1 Stamp Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Explicit Section Set").assertIsDisplayed()

        // Unassigned set with no connection to c1 should NOT be displayed
        composeTestRule.onNodeWithText("Unassigned Stamp Set").assertDoesNotExist()
    }

    @Test
    fun testSetSelectorChip_groupsBySection_whenAllSectionsActive() {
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

        val set1 = sampleSet1.copy(id = "s1", name = "Jubilee 1935", sectionId = "sec-2", countryId = "c1")
        val set2 = sampleSet2.copy(id = "s2", name = "Castles 1955", sectionId = "sec-1", countryId = "c1")

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(set1, set2),
                searchQuery = "",
                countryId = "c1",
                sectionId = null,
                availableSections = listOf(sec1, sec2),
                sectionResolutionEngine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine(),
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        // Section headers with counts should be displayed
        composeTestRule.onNodeWithText("Definitives (1950–1960)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Commemoratives (1930–1940)").assertIsDisplayed()

        // Sets under those sections should be visible (<= 15 sets are auto-expanded)
        composeTestRule.onNodeWithText("Castles 1955").assertIsDisplayed()
        composeTestRule.onNodeWithText("Jubilee 1935").assertIsDisplayed()
    }

    @Test
    fun testSetSelectorChip_collapsesAndExpandsSectionHeader() {
        val sec1 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-1",
                categoryId = "cat-1",
                countryId = "c1",
                name = "Definitives",
            )
        val set1 = sampleSet1.copy(id = "s1", name = "Wilding Definitives", sectionId = "sec-1", countryId = "c1")

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(set1),
                searchQuery = "",
                countryId = "c1",
                sectionId = null,
                availableSections = listOf(sec1),
                sectionResolutionEngine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine(),
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("Wilding Definitives").assertIsDisplayed()

        // Click header to collapse
        composeTestRule.onNodeWithText("Definitives").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Wilding Definitives").assertDoesNotExist()

        // Click header again to re-expand
        composeTestRule.onNodeWithText("Definitives").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Wilding Definitives").assertIsDisplayed()
    }

    @Test
    fun testSetSelectorChip_browseAllSets_opensSetPickerDialog() {
        val sets =
            (1..16).map { i ->
                CollectibleSetModel(
                    id = "set-$i",
                    categoryId = "cat-1",
                    name = "Set Number $i",
                    memberItemsCount = i.toLong(),
                )
            }

        var selectedSet: CollectibleSetModel? = null

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = sets,
                searchQuery = "",
                onSelectSet = { selectedSet = it },
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        // With 16 sets (>= 15), Browse All Sets... should appear
        composeTestRule.onNodeWithText("Browse All Sets...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Browse All Sets...").performClick()
        composeTestRule.waitForIdle()

        // SetPickerDialog should now be visible
        composeTestRule.onNodeWithText("Select Collectible Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Set Number 5").assertIsDisplayed()

        // Select a set in the dialog
        composeTestRule.onNodeWithText("Set Number 5").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set-5", selectedSet?.id)
    }

    @Test
    fun testSetPickerDialog_filtersBySectionChipAndSelectsAllSets() {
        val sec1 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-1",
                categoryId = "cat-1",
                name = "George VI",
            )
        val sec2 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-2",
                categoryId = "cat-1",
                name = "Elizabeth II",
            )

        val set1 = sampleSet1.copy(id = "s1", name = "1937 Coronation", sectionId = "sec-1")
        val set2 = sampleSet2.copy(id = "s2", name = "1953 Coronation", sectionId = "sec-2")

        var selectedSetId: String? = "s1"
        var dismissed = false

        composeTestRule.setContent {
            SetPickerDialog(
                collectibleSets = listOf(set1, set2),
                selectedSetId = selectedSetId,
                availableSections = listOf(sec1, sec2),
                onSelectSet = { set -> selectedSetId = set?.id },
                onDismissRequest = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Select Collectible Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937 Coronation").assertIsDisplayed()
        composeTestRule.onNodeWithText("1953 Coronation").assertIsDisplayed()

        // Filter by Elizabeth II chip
        composeTestRule.onNodeWithText("Elizabeth II").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1953 Coronation").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937 Coronation").assertDoesNotExist()

        // Select All Sets (Clear filter)
        composeTestRule.onNodeWithText("All Sets (Clear filter)").performClick()
        composeTestRule.waitForIdle()

        assertEquals(null, selectedSetId)
        assertTrue(dismissed)
    }

    @Test
    fun testSetPickerDialog_sidebarSectionNavigationAndFooterCount() {
        val sec1 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-1",
                categoryId = "cat-1",
                name = "George VI",
            )
        val sec2 =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec-2",
                categoryId = "cat-1",
                name = "Elizabeth II",
            )

        val set1 = sampleSet1.copy(id = "s1", name = "1937 Coronation", sectionId = "sec-1")
        val set2 = sampleSet2.copy(id = "s2", name = "1953 Coronation", sectionId = "sec-2")
        val set3 = sampleSet2.copy(id = "s3", name = "1953 Wildings", sectionId = "sec-2")

        composeTestRule.setContent {
            SetPickerDialog(
                collectibleSets = listOf(set1, set2, set3),
                selectedSetId = null,
                availableSections = listOf(sec1, sec2),
                onSelectSet = {},
                onDismissRequest = {},
            )
        }

        // Sidebar headers and items
        composeTestRule.onNodeWithText("SECTIONS").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Sections").assertIsDisplayed()
        composeTestRule.onNodeWithText("George VI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Elizabeth II").assertIsDisplayed()

        // Footer count
        composeTestRule.onNodeWithText("Showing 3 of 3 sets").assertIsDisplayed()

        // Filter to Elizabeth II in sidebar
        composeTestRule.onNodeWithText("Elizabeth II").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Showing 2 of 3 sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("1953 Coronation").assertIsDisplayed()
        composeTestRule.onNodeWithText("1953 Wildings").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937 Coronation").assertDoesNotExist()

        // Click All Sections to reset filter
        composeTestRule.onNodeWithText("All Sections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Showing 3 of 3 sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937 Coronation").assertIsDisplayed()
    }

    @Test
    fun testSetSelectorChip_whenSetSelectedAndOnSelectSetProvided_allSetsClearsBothSetAndSearchQuery() {
        val kgviArmsSet =
            CollectibleSetModel(
                id = "set-arms",
                categoryId = "cat-1",
                name = "KGVI - Arms",
                memberItemsCount = 6,
            )

        var selectedSet: CollectibleSetModel? = kgviArmsSet
        var query = "set:\"KGVI - Arms\""

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(kgviArmsSet),
                searchQuery = query,
                selectedSetId = selectedSet?.id,
                onSelectSet = { selectedSet = it },
                onSetSearchQuery = { query = it },
            )
        }

        // Chip should show the active set
        composeTestRule.onNodeWithText("Set: KGVI - Arms").assertIsDisplayed()

        // Click to open dropdown
        composeTestRule.onNodeWithText("Set: KGVI - Arms").performClick()
        composeTestRule.waitForIdle()

        // Click "All sets"
        composeTestRule.onNodeWithText("All sets").performClick()
        composeTestRule.waitForIdle()

        // Both onSelectSet(null) and onSetSearchQuery("") should have fired
        assertEquals(null, selectedSet)
        assertEquals("", query)
    }

    @Test
    fun testRemoveSetFilter_withHyphenatedNameAndActiveSet() {
        val armsSet =
            CollectibleSetModel(
                id = "set-arms-123",
                categoryId = "cat-1",
                name = "KGVI - Arms",
            )

        assertEquals("", removeSetFilter("set:\"KGVI - Arms\"", armsSet))
        assertEquals("", removeSetFilter("set:KGVI - Arms", armsSet))
        assertEquals("", removeSetFilter("set_id:\"set-arms-123\"", armsSet))
        assertEquals("year:1951", removeSetFilter("year:1951 AND set:\"KGVI - Arms\"", armsSet))
    }

    @Test
    fun testSetSelectorChip_groupsSetsUnderGroupScopedSectionAndFiltersByCountryGroup() {
        val commonwealth =
            org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                id = "grp_cw",
                name = "British Commonwealth",
                memberCountryIds = listOf("co_gb"),
            )
        val groupKgvi =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec_cw_kgvi",
                categoryId = "cat-1",
                name = "King George VI",
                startYear = 1936L,
                endYear = 1952L,
                countryGroupId = "grp_cw",
            )
        val gbSet =
            CollectibleSetModel(
                id = "set-gb-1940",
                categoryId = "cat-1",
                countryId = "co_gb",
                name = "1940 Stamp Centenary",
                startYear = 1940L,
                memberItemsCount = 6,
            )
        val usSet =
            CollectibleSetModel(
                id = "set-us-1940",
                categoryId = "cat-1",
                countryId = "co_us",
                name = "1940 Famous Americans",
                startYear = 1940L,
                memberItemsCount = 35,
            )

        composeTestRule.setContent {
            SetSelectorChip(
                collectibleSets = listOf(gbSet, usSet),
                searchQuery = "",
                countryGroupId = "grp_cw",
                availableSections = listOf(groupKgvi),
                countryGroups = listOf(commonwealth),
            )
        }

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        // GB set should group under the group-scoped King George VI section header, and US set should be filtered out
        composeTestRule.onNodeWithText("King George VI (1936–1952)").assertIsDisplayed()
        composeTestRule.onNodeWithText("1940 Stamp Centenary").assertIsDisplayed()
        composeTestRule.onNodeWithText("1940 Famous Americans").assertDoesNotExist()
    }
}

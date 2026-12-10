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
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DatasetSelectorChipTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleDataset1 =
        SavedDatasetModel(
            id = "ds-1",
            categoryId = "cat-1",
            name = "Penny Black Study",
            queryString = "title:Penny Black",
            sortQuery = "year:asc",
            createdAt = "2026-01-01T00:00:00Z",
        )

    private val sampleDataset2 =
        SavedDatasetModel(
            id = "ds-2",
            categoryId = "cat-1",
            name = "Rare Issues",
            queryString = "rarity:rare",
            sortQuery = null,
            createdAt = "2026-01-02T00:00:00Z",
        )

    @Test
    fun testDatasetSelectorChip_displaysAllItemsWhenNoFilterAndNoSavedDatasets() {
        var manageDatasetsOpened = false

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = emptyList(),
                searchQuery = "",
                totalCount = 0L,
                onSetSearchQuery = {},
                onShowSaveDataset = {},
                onShowManageDatasets = { manageDatasetsOpened = true },
            )
        }

        // "Filter: All Items" pill should be displayed even with no saved datasets
        composeTestRule.onNodeWithText("Filter: All Items").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear dataset").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Clear filter").assertDoesNotExist()

        // Clicking the pill should open the dropdown menu
        composeTestRule.onNodeWithText("Filter: All Items").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manage Saved Filters...").assertIsDisplayed()

        // Clicking Manage Saved Filters... triggers callback
        composeTestRule.onNodeWithText("Manage Saved Filters...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(manageDatasetsOpened)
    }

    @Test
    fun testDatasetSelectorChip_savedDatasetActive_displaysPillAndClears() {
        var querySet = ""

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1, sampleDataset2),
                searchQuery = "title:Penny Black",
                totalCount = 42L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Verify dataset name displayed and clear button exists
        composeTestRule.onNodeWithText("Filter: Penny Black Study").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear filter").assertIsDisplayed()

        // Open menu and select All items
        composeTestRule.onNodeWithText("Filter: Penny Black Study").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All items").performClick()
        composeTestRule.waitForIdle()
        assertEquals("", querySet)
    }

    @Test
    fun testDatasetSelectorChip_clearButtonClick_clearsFilterDirectly() {
        var querySet = "title:Penny Black AND set:\"Victory\""

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1, sampleDataset2),
                searchQuery = querySet,
                totalCount = 42L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Verify dataset name displayed and clear button exists
        composeTestRule.onNodeWithText("Filter: Penny Black Study").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear filter").assertIsDisplayed()

        // Clicking the clear button clears the filter while preserving cascading set filter
        composeTestRule.onNodeWithContentDescription("Clear filter").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set:\"Victory\"", querySet)
        // Menu should not be open
        composeTestRule.onNodeWithText("Manage Saved Filters...").assertDoesNotExist()
    }

    @Test
    fun testDatasetSelectorChip_savedDatasetActive_dropdownSelectsDifferentDataset() {
        var selectedQuery = ""
        var selectedSort: String? = null

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1, sampleDataset2),
                searchQuery = "title:Penny Black",
                totalCount = 42L,
                onSetSearchQuery = { selectedQuery = it },
                onSetSortQuery = { selectedSort = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Open menu by clicking on the chip
        composeTestRule.onNodeWithText("Filter: Penny Black Study").performClick()
        composeTestRule.waitForIdle()

        // Dropdown menu should show All items, Penny Black Study, Rare Issues, Save, Manage
        composeTestRule.onNodeWithText("All items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rare Issues").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Current Filter...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manage Saved Filters...").assertIsDisplayed()

        // Click Rare Issues
        composeTestRule.onNodeWithText("Rare Issues").performClick()
        composeTestRule.waitForIdle()
        assertEquals("rarity:rare", selectedQuery)
        assertEquals("", selectedSort)
    }

    @Test
    fun testDatasetSelectorChip_adHocFilterActive_displaysFilteredCountAndOptions() {
        var querySet = "active"
        var saveDatasetOpened = false

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "year:1840",
                totalCount = 15L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = { saveDatasetOpened = true },
                onShowManageDatasets = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: Filtered (15)").assertIsDisplayed()

        // Open menu
        composeTestRule.onNodeWithText("Filter: Filtered (15)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save as Filter...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Filter").assertIsDisplayed()
        composeTestRule.onNodeWithText("All items").assertIsDisplayed()

        // Click Save as Filter...
        composeTestRule.onNodeWithText("Save as Filter...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(saveDatasetOpened)

        // Clear filter via Clear Filter menu item
        composeTestRule.onNodeWithText("Filter: Filtered (15)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear Filter").performClick()
        composeTestRule.waitForIdle()
        assertEquals("", querySet)
    }

    @Test
    fun testDatasetSelectorChip_adHocFilterActive_selectsAllItemsClearsFilter() {
        var querySet = "active"

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "year:1840",
                totalCount = 15L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Open menu
        composeTestRule.onNodeWithText("Filter: Filtered (15)").performClick()
        composeTestRule.waitForIdle()

        // "All items" should be listed in the dropdown
        composeTestRule.onNodeWithText("All items").assertIsDisplayed()
        composeTestRule.onNodeWithText("All items").performClick()
        composeTestRule.waitForIdle()

        assertEquals("", querySet)
    }

    @Test
    fun testDatasetSelectorChip_allItemsSourceSelector_whenSavedDatasetsExist() {
        var selectedQuery = ""
        var selectedSort: String? = null

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "",
                totalCount = 100L,
                onSetSearchQuery = { selectedQuery = it },
                onSetSortQuery = { selectedSort = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Displays subtle "Filter: All Items" selector
        composeTestRule.onNodeWithText("Filter: All Items").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear dataset").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Clear filter").assertDoesNotExist()

        // Open dropdown
        composeTestRule.onNodeWithText("Filter: All Items").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Penny Black Study").assertIsDisplayed()
        composeTestRule.onNodeWithText("Penny Black Study").performClick()
        composeTestRule.waitForIdle()

        assertEquals("title:Penny Black", selectedQuery)
        assertEquals("year:asc", selectedSort)
    }

    @Test
    fun testDatasetSelectorChip_savedDatasetActive_selectsAllItemsClearsSearchOnlyAndPreservesSort() {
        var querySet = "title:Penny Black"
        var sortSet: String? = "catalog_code:asc"

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "title:Penny Black",
                totalCount = 42L,
                onSetSearchQuery = { querySet = it },
                onSetSortQuery = { sortSet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Open menu and select All items
        composeTestRule.onNodeWithText("Filter: Penny Black Study").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All items").performClick()
        composeTestRule.waitForIdle()

        // Search query should be cleared to show all items
        assertEquals("", querySet)
        // Sort order should be preserved
        assertEquals("catalog_code:asc", sortSet)
    }

    @Test
    fun testDatasetSelectorChip_whenOnlySetIsSelected_displaysAllItemsAndPreservesSetOnAllItems() {
        var querySet = "set:\"Victory\""

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "set:\"Victory\"",
                totalCount = 2L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // When only a set is selected, dataset chip should display "Filter: All Items" (not "Filter: Filtered (2)")
        composeTestRule.onNodeWithText("Filter: All Items").assertIsDisplayed()

        // Clicking pill opens dropdown menu
        composeTestRule.onNodeWithText("Filter: All Items").performClick()
        composeTestRule.waitForIdle()

        // Clear Filter should NOT exist because no dataset filter is active
        composeTestRule.onNodeWithText("Clear Filter").assertDoesNotExist()

        // Selecting All items preserves the set filter
        composeTestRule.onNodeWithText("All items").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set:\"Victory\"", querySet)
    }

    @Test
    fun testDatasetSelectorChip_whenFilterAndSetBothSelected_clearFilterPreservesSet() {
        var querySet = "color:red AND set:\"Victory\""

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "color:red AND set:\"Victory\"",
                totalCount = 1L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        // Pill should show Filter: Filtered (1)
        composeTestRule.onNodeWithText("Filter: Filtered (1)").assertIsDisplayed()

        // Open menu and click Clear Filter
        composeTestRule.onNodeWithText("Filter: Filtered (1)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Clear Filter").performClick()
        composeTestRule.waitForIdle()

        // Set selection should be preserved
        assertEquals("set:\"Victory\"", querySet)
    }

    @Test
    fun testDatasetSelectorChip_whenSetSelected_selectingDatasetCombinesWithSet() {
        var querySet = "set:\"Victory\""

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = listOf(sampleDataset1),
                searchQuery = "set:\"Victory\"",
                totalCount = 2L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: All Items").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Penny Black Study").performClick()
        composeTestRule.waitForIdle()

        assertEquals("title:Penny Black AND set:\"Victory\"", querySet)
    }

    @Test
    fun testDatasetSelectorChip_clearFilterPreservesCountrySectionAndSet() {
        var querySet = "color:red AND country:\"Great Britain\" AND section:\"KGVI\" AND set:\"Victory\""

        composeTestRule.setContent {
            DatasetSelectorChip(
                savedDatasets = emptyList(),
                searchQuery = querySet,
                totalCount = 3L,
                onSetSearchQuery = { querySet = it },
                onShowSaveDataset = {},
                onShowManageDatasets = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: Filtered (3)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear Filter").performClick()
        composeTestRule.waitForIdle()

        assertEquals("country:\"Great Britain\" AND section:\"KGVI\" AND set:\"Victory\"", querySet)
    }
}

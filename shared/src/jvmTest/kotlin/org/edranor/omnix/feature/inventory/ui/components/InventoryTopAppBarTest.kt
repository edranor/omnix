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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class InventoryTopAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testInventoryTopAppBar_displaysDatasetSelectorChip_andClearsQuery() {
        var queryCleared = false
        val sampleDataset =
            SavedDatasetModel(
                id = "ds-inv-1",
                categoryId = "cat-1",
                name = "Mint Condition",
                queryString = "condition:MNH",
                sortQuery = null,
                createdAt = "2026-01-01T00:00:00Z",
            )
        val sampleDataset2 =
            SavedDatasetModel(
                id = "ds-inv-2",
                categoryId = "cat-1",
                name = "Used Condition",
                queryString = "condition:USED",
                sortQuery = null,
                createdAt = "2026-01-01T00:00:00Z",
            )

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = listOf(sampleDataset, sampleDataset2),
                searchQuery = "condition:MNH",
                sortQuery = "",
                totalCount = 28L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = { if (it.isEmpty()) queryCleared = true },
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
            )
        }

        // Title displays clean screen name
        composeTestRule.onNodeWithText("Inventory").assertIsDisplayed()

        // Dataset chip displays name and count
        composeTestRule.onNodeWithText("Filter: Mint Condition").assertIsDisplayed()

        // Open dataset dropdown and select All items to clear dataset
        composeTestRule.onNodeWithText("Filter: Mint Condition").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All items").performClick()
        composeTestRule.waitForIdle()
        assertTrue(queryCleared)
    }

    @Test
    fun testInventoryTopAppBar_displaysSetSelectorChip_andFiltersBySet() {
        var querySet = ""
        val sampleSet =
            CollectibleSetModel(
                id = "set-1",
                categoryId = "cat-1",
                name = "Wilding Definitives",
                memberItemsCount = 18,
            )
        val sampleSet2 =
            CollectibleSetModel(
                id = "set-2",
                categoryId = "cat-1",
                name = "Castles",
                memberItemsCount = 10,
            )

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 18L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = { querySet = it },
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
                collectibleSets = listOf(sampleSet, sampleSet2),
            )
        }

        // Chip shows All Sets
        composeTestRule.onNodeWithText("All Sets").assertIsDisplayed()

        // Open menu and select Wilding Definitives
        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Wilding Definitives").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set:\"Wilding Definitives\"", querySet)
    }

    @Test
    fun testInventoryTopAppBar_hidesChips_whenEmpty() {
        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 10L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
                collectibleSets = emptyList(),
                countries = emptyList(),
                catalogSections = emptyList(),
            )
        }

        composeTestRule.onNodeWithText("Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Countries").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Sections").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Sets").assertDoesNotExist()
        composeTestRule.onNodeWithText("Filter: All Items").assertDoesNotExist()
    }

    @Test
    fun testInventoryTopAppBar_displaysDatasetSelectorChip_whenSingleSavedDatasetExists() {
        var appliedQuery = ""
        val sampleDataset =
            SavedDatasetModel(
                id = "ds-1",
                categoryId = "cat-1",
                name = "Mint",
                queryString = "condition:MNH",
                sortQuery = null,
                createdAt = null,
            )

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                sortQuery = "",
                totalCount = 10L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = { appliedQuery = it },
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: All Items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filter: All Items").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mint").performClick()
        composeTestRule.waitForIdle()
        assertEquals("condition:MNH", appliedQuery)
    }

    @Test
    fun testInventoryTopAppBar_allowsSavingFilter_whenNoSavedDatasetsAndFilterActive() {
        var saveClicked = false

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "condition:MNH",
                sortQuery = "",
                totalCount = 7L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = { saveClicked = true },
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Filter: Filtered (7)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Filter: Filtered (7)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save as Filter...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(saveClicked)
    }

    @Test
    fun testInventoryTopAppBar_moreOptionsExposesManageSavedFilters_whenEmpty() {
        var manageClicked = false

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 0L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = { manageClicked = true },
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Manage Saved Filters...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manage Saved Filters...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(manageClicked)
    }

    @Test
    fun testInventoryTopAppBar_hidesCategoryCountryAndSection_butDisplaysSet() {
        val sampleSet = CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "Wilding Definitives")
        val sampleCountry = org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "c1", name = "Great Britain", code = "GB")
        val sampleSection =
            org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                id = "sec1",
                categoryId = "cat-1",
                countryId = "c1",
                name = "KGVI",
            )

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 10L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
                collectibleSets = listOf(sampleSet),
                selectedSetId = "set-1",
                countries = listOf(sampleCountry),
                selectedCountryId = "c1",
                catalogSections = listOf(sampleSection),
                selectedSectionId = "sec1",
            )
        }

        composeTestRule.onNodeWithText("Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain").assertDoesNotExist()
        composeTestRule.onNodeWithText("KGVI").assertDoesNotExist()
        composeTestRule.onNodeWithText("Set: Wilding Definitives").assertIsDisplayed()
    }

    @Test
    fun testInventoryTopAppBar_rendersSidebarToggle_whenCallbackProvided() {
        var toggled = false
        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = emptyList(),
                activeCategoryId = null,
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 0L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
                onToggleSidebar = { toggled = true },
                isSidebarActive = true,
            )
        }

        composeTestRule.onNodeWithContentDescription("Hide Sections sidebar").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Hide Sections sidebar").performClick()
        assertTrue(toggled)
    }

    @Test
    fun testInventoryTopAppBar_hidesSectionAndSetChips_whenEmpty() {
        val sampleCountry = org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "c1", name = "Great Britain", code = "GB")

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 10L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
                collectibleSets = emptyList(),
                selectedSetId = null,
                countries = listOf(sampleCountry),
                selectedCountryId = "c1",
                catalogSections = emptyList(),
                selectedSectionId = null,
            )
        }

        composeTestRule.onNodeWithText("Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Sections").assertDoesNotExist()
        composeTestRule.onNodeWithText("All Sets").assertDoesNotExist()
    }

    @Test
    fun testInventoryTopAppBar_switchesLayoutMode_viaSegmentedControl() {
        var selectedMode: org.edranor.omnix.ui.components.table.LayoutMode? = null
        val sampleCategory =
            CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null)

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(sampleCategory),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 10L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                layoutMode = org.edranor.omnix.ui.components.table.LayoutMode.TABLE,
                onSetLayoutMode = { selectedMode = it },
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
            )
        }

        // Verify segment buttons are displayed
        composeTestRule.onNodeWithContentDescription("Table View").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Card View").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Gallery View").assertIsDisplayed()

        // Click Card View segment
        composeTestRule.onNodeWithContentDescription("Card View").performClick()
        composeTestRule.waitForIdle()
        assertEquals(org.edranor.omnix.ui.components.table.LayoutMode.CARD, selectedMode)

        // Click Gallery View segment
        composeTestRule.onNodeWithContentDescription("Gallery View").performClick()
        composeTestRule.waitForIdle()
        assertEquals(org.edranor.omnix.ui.components.table.LayoutMode.GALLERY, selectedMode)
    }

    @Test
    fun testInventoryTopAppBar_displaysPurchaseAsLot_andTriggersCallback() {
        var acquireLotClicked = false
        val sampleSet = CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "1935 Silver Jubilee")

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories = listOf(CategoryModel(id = "cat-1", name = "Stamps")),
                activeCategoryId = "cat-1",
                savedDatasets = emptyList(),
                searchQuery = "",
                sortQuery = "",
                totalCount = 5L,
                customTools = emptyList(),
                onOpenDrawer = {},
                onQuickSwitch = {},
                onSetActiveCategory = {},
                onSetSearchQuery = {},
                onSetSortQuery = {},
                onShowManageDatasets = {},
                onShowSaveDataset = {},
                onToggleSearchBar = {},
                onToggleSortBar = {},
                onToggleSettingsPanel = {},
                onSetLayoutMode = {},
                onShowAcquireLot = { acquireLotClicked = true },
                onShowBulkStatus = {},
                onShowBulkTransferLocation = {},
                onBulkAddToPageSet = {},
                onExecuteBulkTool = {},
                onShowBulkDelete = {},
                collectibleSets = listOf(sampleSet),
                selectedSetId = "set-1",
            )
        }

        // Open More Options menu
        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()

        // Verify "Purchase Set as Lot..." is displayed when a set is selected
        composeTestRule.onNodeWithText("Purchase Set as Lot...").assertIsDisplayed()

        // Click it
        composeTestRule.onNodeWithText("Purchase Set as Lot...").performClick()
        composeTestRule.waitForIdle()
        assertTrue(acquireLotClicked)
    }
}

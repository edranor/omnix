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

        composeTestRule.setContent {
            InventoryTopAppBar(
                categories =
                    listOf(
                        CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                    ),
                activeCategoryId = "cat-1",
                savedDatasets = listOf(sampleDataset),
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

        // Title displays clean category name
        composeTestRule.onNodeWithText("Inventory - Stamps").assertIsDisplayed()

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
                collectibleSets = listOf(sampleSet),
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
}

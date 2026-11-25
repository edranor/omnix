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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.flow.MutableSharedFlow
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewState
import org.edranor.omnix.feature.catalog.presentation.NavigationState
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.table.LayoutState
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReferenceItemDetailsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun renderScreen(initialTab: ItemDetailsTab) {
        val testItem = ReferenceItemModel(id = "item-test", title = "Test Item")
        val viewState = ItemDetailsViewState(item = testItem)

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = {},
                        initialTab = initialTab,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }
    }

    @Test
    fun testReferenceItemDetailsScreen_initialTabInventory_selectsInventoryTab() {
        renderScreen(initialTab = ItemDetailsTab.Inventory)

        composeTestRule.onNodeWithText("Inventory").assertIsDisplayed().assertIsSelected()
        composeTestRule.onNodeWithText("Details").assertIsDisplayed().assertIsNotSelected()
        composeTestRule.onNodeWithText("No inventory items found.").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemDetailsScreen_initialTabDetails_selectsDetailsTab() {
        renderScreen(initialTab = ItemDetailsTab.Details)

        composeTestRule.onNodeWithText("Details").assertIsSelected()
        composeTestRule.onNodeWithText("Inventory").assertIsNotSelected()
    }

    @Test
    fun testReferenceItemDetailsScreen_dynamicInitialTabChange_updatesSelectedTab() {
        var initialTab by mutableStateOf(ItemDetailsTab.Details)
        val testItem = ReferenceItemModel(id = "item-test", title = "Test Item")
        val viewState = ItemDetailsViewState(item = testItem)

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = {},
                        initialTab = initialTab,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        composeTestRule.onNodeWithText("Details").assertIsSelected()
        composeTestRule.onNodeWithText("Inventory").assertIsNotSelected()

        initialTab = ItemDetailsTab.Inventory

        composeTestRule.onNodeWithText("Inventory").assertIsSelected()
        composeTestRule.onNodeWithText("Details").assertIsNotSelected()
    }

    @Test
    fun testReferenceItemDetailsScreen_navigatingToDifferentItem_resetsInitialTab() {
        var currentItemId by mutableStateOf("item-1")
        val testItem = ReferenceItemModel(id = "item-1", title = "Test Item 1")
        val viewState = ItemDetailsViewState(item = testItem)

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = currentItemId,
                        onBack = {},
                        initialTab = ItemDetailsTab.Inventory,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        composeTestRule.onNodeWithText("Inventory").assertIsSelected()

        // User manually switches to Details tab
        composeTestRule.onNodeWithText("Details").performClick()
        composeTestRule.onNodeWithText("Details").assertIsSelected()
        composeTestRule.onNodeWithText("Inventory").assertIsNotSelected()

        // Navigation occurs to a new item that also specifies initialTab = Inventory
        currentItemId = "item-2"

        // The new item's initial tab must take effect rather than retaining Details from item-1
        composeTestRule.onNodeWithText("Inventory").assertIsSelected()
        composeTestRule.onNodeWithText("Details").assertIsNotSelected()
    }

    @Test
    fun testReferenceItemDetailsScreen_bottomAppBar_displaysDatasetAndNavControls() {
        val testItem = ReferenceItemModel(id = "item-2", title = "Test Item 2")
        val navState =
            NavigationState(
                currentIndex = 1,
                total = 5,
                itemIds = listOf("item-1", "item-2", "item-3", "item-4", "item-5"),
            )
        val viewState =
            ItemDetailsViewState(
                item = testItem,
                navigationState = navState,
            )
        val dataset =
            SavedDatasetModel(
                id = "ds-1",
                categoryId = "cat-stamps",
                name = "Rare Stamps",
                queryString = "status=rare",
                sortQuery = null,
                target = "CATALOG",
                createdAt = "2026-01-01T00:00:00Z",
            )
        val category =
            CategoryModel(
                id = "cat-stamps",
                code = "ST",
                name = "Stamps",
                displayName = null,
                schemaDefinition = "[]",
                inventorySchemaDefinition = "[]",
                defaultCatalogId = null,
            )
        val intentsReceived = mutableListOf<ItemDetailsViewModel.Intent>()

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = {},
                        initialTab = ItemDetailsTab.Details,
                        searchQuery = "status=rare",
                        activeCategoryId = "cat-stamps",
                        activeDatabaseName = "Philately",
                        categories =
                            listOf(
                                category,
                                CategoryModel(
                                    id = "cat-coins",
                                    name = "Coins",
                                    code = "coins",
                                    schemaDefinition = "[]",
                                    defaultCatalogId = null,
                                ),
                            ),
                        savedDatasets = listOf(dataset),
                        totalCount = 5,
                        databaseTotalItems = 100,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = { intentsReceived.add(it) },
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        // Verify dataset and category name displayed in bottom app bar
        composeTestRule.onNodeWithText("Database:Philately").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps › Rare Stamps").assertIsDisplayed()

        // Verify navigation status text
        composeTestRule.onNodeWithText("2 of 5").assertIsDisplayed()

        // Verify Previous button click sends NavigateToPrevious
        composeTestRule.onNodeWithContentDescription("Previous").assertIsDisplayed().performClick()
        assertEquals(true, intentsReceived.any { it is ItemDetailsViewModel.Intent.NavigateToPrevious })

        // Verify Next button click sends NavigateToNext
        composeTestRule.onNodeWithContentDescription("Next").assertIsDisplayed().performClick()
        assertEquals(true, intentsReceived.any { it is ItemDetailsViewModel.Intent.NavigateToNext })
    }

    @Test
    fun testReferenceItemDetailsScreen_bottomAppBar_resolvesDatasetByMatchingSortQuery() {
        val testItem = ReferenceItemModel(id = "item-10", title = "Test Item 10")
        val navState = NavigationState(currentIndex = 0, total = 3, itemIds = listOf("item-10", "item-11", "item-12"))
        val viewState = ItemDetailsViewState(item = testItem, navigationState = navState)

        val datasetAsc =
            SavedDatasetModel(
                id = "ds-asc",
                categoryId = "cat-coins",
                name = "Silver Coins Ascending",
                queryString = "metal=silver",
                sortQuery = "year ASC",
                target = "CATALOG",
                createdAt = "2026-01-01T00:00:00Z",
            )
        val datasetDesc =
            SavedDatasetModel(
                id = "ds-desc",
                categoryId = "cat-coins",
                name = "Silver Coins Descending",
                queryString = "metal=silver",
                sortQuery = "year DESC",
                target = "CATALOG",
                createdAt = "2026-01-02T00:00:00Z",
            )
        val category =
            CategoryModel(
                id = "cat-coins",
                code = "CO",
                name = "Coins",
                displayName = null,
                schemaDefinition = "[]",
                inventorySchemaDefinition = "[]",
                defaultCatalogId = null,
            )

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = {},
                        initialTab = ItemDetailsTab.Details,
                        searchQuery = "metal=silver",
                        sortQuery = "year DESC",
                        activeCategoryId = "cat-coins",
                        activeDatabaseName = "Numismatics",
                        categories =
                            listOf(
                                category,
                                CategoryModel(
                                    id = "cat-stamps",
                                    name = "Stamps",
                                    code = "stamps",
                                    schemaDefinition = "[]",
                                    defaultCatalogId = null,
                                ),
                            ),
                        savedDatasets = listOf(datasetAsc, datasetDesc),
                        totalCount = 3,
                        databaseTotalItems = 50,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        // Verify it matches datasetDesc ("Silver Coins Descending") rather than the first matching query string datasetAsc
        composeTestRule.onNodeWithText("Database:Numismatics").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coins › Silver Coins Descending").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemDetailsScreen_setsTab_showsParentSetsAndDoesNotShowInDetailsTab() {
        val testItem = ReferenceItemModel(id = "item-sets-test", title = "King George VI and Queen Elizabeth")
        val testSet =
            org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                id = "set-basic",
                categoryId = "cat-stamps",
                name = "Basic",
                setType = "SERIES",
            )
        val viewState =
            ItemDetailsViewState(
                item = testItem,
                parentSets = listOf(testSet),
            )

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = {},
                        initialTab = ItemDetailsTab.Details,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        // On Details tab, "Parent Collectible Sets" card should NOT be present
        composeTestRule.onNodeWithText("Details").assertIsSelected()
        composeTestRule.onNodeWithText("Parent Collectible Sets").assertDoesNotExist()

        // Sidebar menu should display "Sets" with badge "1"
        composeTestRule.onNodeWithText("1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sets").assertIsDisplayed().performClick()

        // Inside Sets tab, the set should be displayed
        composeTestRule.onNodeWithText("Parent Collectible Sets (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Basic").assertIsDisplayed()
    }

    @Test
    fun testReferenceItemDetailsScreen_sidebarBack_triggersOnBack() {
        var backCalled = false
        val testItem = ReferenceItemModel(id = "item-test", title = "Test Item")
        val viewState = ItemDetailsViewState(item = testItem)

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = { backCalled = true },
                        initialTab = ItemDetailsTab.Details,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        composeTestRule.onNodeWithText("Back").assertIsDisplayed().performClick()
        assertTrue(backCalled)
    }

    @Test
    fun testReferenceItemDetailsScreen_variantsTab_clickVariantNavigatesToDetailsAndLoadsItem() {
        val testItem = ReferenceItemModel(id = "item-base", title = "Base Stamp", catalogCode = "SG 1")
        val variantItem = ReferenceItemModel(id = "item-variant", title = "Blue Shade Variant", catalogCode = "SG 1a")
        var loadedItemId: String? = null

        val viewState =
            ItemDetailsViewState(
                item = testItem,
                majorVariants = listOf(testItem, variantItem),
            )

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = {},
                        initialTab = ItemDetailsTab.Details,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = { intent ->
                            if (intent is ItemDetailsViewModel.Intent.LoadItem) {
                                loadedItemId = intent.id
                            }
                        },
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        // Initially on Details tab
        composeTestRule.onNodeWithText("Details").assertIsSelected()

        // Switch to Variants tab
        composeTestRule.onNodeWithText("Variants").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Variants").assertIsSelected()

        // The variant item should be displayed in the list
        composeTestRule.onNodeWithText("SG 1a Blue Shade Variant").assertIsDisplayed().performClick()

        // Should have dispatched LoadItem for the clicked variant
        assertEquals("item-variant", loadedItemId)

        // Should have automatically switched tab back to Details
        composeTestRule.onNodeWithText("Details").assertIsSelected()
    }

    @Test
    fun testReferenceItemDetailsScreen_variantsTab_backReturnsToOriginalItemAndVariantsTab() {
        val testItem = ReferenceItemModel(id = "item-base", title = "Base Stamp", catalogCode = "SG 1")
        val variantItem = ReferenceItemModel(id = "item-variant", title = "Blue Shade Variant", catalogCode = "SG 1a")
        val intents = mutableListOf<ItemDetailsViewModel.Intent>()
        var backExitCalled = false

        val viewState =
            ItemDetailsViewState(
                item = testItem,
                majorVariants = listOf(testItem, variantItem),
            )

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = testItem.id,
                        onBack = { backExitCalled = true },
                        initialTab = ItemDetailsTab.Details,
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = { intents.add(it) },
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        // Switch to Variants tab
        composeTestRule.onNodeWithText("Variants").performClick()
        composeTestRule.onNodeWithText("Variants").assertIsSelected()

        // Click the variant item to navigate to its details
        composeTestRule.onNodeWithText("SG 1a Blue Shade Variant").performClick()
        assertTrue(intents.any { it is ItemDetailsViewModel.Intent.LoadItem && it.id == "item-variant" })
        composeTestRule.onNodeWithText("Details").assertIsSelected()

        // Now click "Back" on the sidebar
        composeTestRule.onNodeWithText("Back").performClick()

        // Verify that onBack (exit) was NOT called, but LoadItem("item-base") was dispatched
        // and selected tab was restored to Variants
        assertFalse(backExitCalled)
        assertEquals("item-base", (intents.last() as ItemDetailsViewModel.Intent.LoadItem).id)
        composeTestRule.onNodeWithText("Variants").assertIsSelected()

        // Clicking "Back" again now exits to catalog
        composeTestRule.onNodeWithText("Back").performClick()
        assertTrue(backExitCalled)
    }

    @Test
    fun testReferenceItemDetailsScreen_viewInInventory_usesExactInventoryIdQuery() {
        var capturedInvId: String? = null
        var capturedCategoryId: String? = null
        var capturedQuery: String? = null

        val bulgariaCoin =
            ReferenceItemModel(
                id = "ref-bg-1962-1st",
                categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-coins"),
                title = "1 Stotinka",
                catalogCode = "WCC: km59",
            )
        val viewState =
            ItemDetailsViewState(
                item = bulgariaCoin,
                inventorySummary =
                    listOf(
                        org.edranor.omnix.feature.inventory.domain.InventorySummaryModel(
                            id = "inv-bg-1962-1",
                            status = "OWNED",
                        ),
                    ),
            )

        composeTestRule.setContent {
            ReferenceItemDetailsScreen(
                navigationContext =
                    ItemDetailsNavigationContext(
                        itemId = bulgariaCoin.id,
                        onBack = {},
                        initialTab = ItemDetailsTab.Inventory,
                        onViewInInventory = { invId, categoryId, query ->
                            capturedInvId = invId
                            capturedCategoryId = categoryId
                            capturedQuery = query
                        },
                    ),
                displayState =
                    ItemDetailsDisplayState(
                        state = viewState,
                        layoutState = LayoutState(),
                    ),
                layoutActions =
                    ItemDetailsLayoutActions(
                        onUpdateDetailSettings = {},
                        onUpdateEditSettings = {},
                        onReloadLayout = {},
                        onResetToBlueprint = {},
                        onSetActiveCategory = {},
                        onUpdateShowCatalogsAsTab = {},
                        onUpdateShowTagsAsTab = {},
                    ),
                actions =
                    ItemDetailsActions(
                        onIntent = {},
                        uiEvents = MutableSharedFlow(),
                        onLoadImageBlob = { null },
                        onGetOrphanKeys = { emptyList() },
                        onSearchReferenceItem = { _, _ -> emptyList() },
                    ),
            )
        }

        composeTestRule.onNodeWithContentDescription("View in Inventory").assertIsDisplayed().performClick()

        assertEquals("inv-bg-1962-1", capturedInvId)
        assertEquals("cat-coins", capturedCategoryId)
        assertEquals("id:\"inv-bg-1962-1\"", capturedQuery)
    }
}

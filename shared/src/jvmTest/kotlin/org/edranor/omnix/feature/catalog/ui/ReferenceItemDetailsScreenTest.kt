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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.flow.MutableSharedFlow
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewState
import org.edranor.omnix.ui.components.table.LayoutState
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.junit.Rule
import kotlin.test.Test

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
}

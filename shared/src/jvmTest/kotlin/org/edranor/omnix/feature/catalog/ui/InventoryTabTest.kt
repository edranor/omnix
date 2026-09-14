@file:Suppress("ktlint:standard:max-line-length")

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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.ui.tabs.InventoryTab
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InventoryTabTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testInventoryTab_emptyState_showsAddButtonAndTriggersCallback() {
        var addClicked = false

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = emptyList(),
                onEditItem = {},
                onAddToCollection = { addClicked = true },
            )
        }

        composeTestRule.onNodeWithText("No inventory items found.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Collection").assertIsDisplayed()

        composeTestRule.onNodeWithText("Add to Collection").performClick()
        assertTrue(addClicked)
    }

    @Test
    fun testInventoryTab_withItems_showsAddButtonAndTriggersCallback() {
        var addClicked = false
        var editedItemId: String? = null

        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-123",
                    conditionCode = "VF",
                    status = "OWNED",
                    purchasePrice = 25.0,
                    acquisitionDate = "2024-05-10",
                    locationName = "Binder A",
                    quantity = 2.0,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = { editedItemId = it },
                onAddToCollection = { addClicked = true },
            )
        }

        composeTestRule.onNodeWithText("Status: OWNED").assertIsDisplayed()
        composeTestRule.onNodeWithText("Condition: VF").assertIsDisplayed()
        composeTestRule.onNodeWithText("Location: Binder A (Qty: 2.0)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Purchase Price: 25.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Acquired: 2024-05-10").assertIsDisplayed()

        composeTestRule.onNodeWithText("Add to Collection").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Collection").performClick()
        assertTrue(addClicked)

        composeTestRule.onNodeWithContentDescription("Edit Item").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Edit Item").performClick()
        assertEquals("inv-123", editedItemId)
    }

    @Test
    fun testInventoryTab_supportsAddInstanceCallback() {
        var addInstanceClicked = false

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = emptyList(),
                onEditItem = {},
                onAddInstance = { addInstanceClicked = true },
            )
        }

        composeTestRule.onNodeWithText("Add to Collection").performClick()
        assertTrue(addInstanceClicked)
    }

    @Test
    fun testInventoryTab_populatedState_supportsAddInstanceCallback() {
        var addInstanceClicked = false
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-456",
                    conditionCode = "MNH",
                    status = "OWNED",
                    purchasePrice = 100.0,
                    acquisitionDate = "2024-01-01",
                    locationName = "Safe",
                    quantity = 1.0,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onAddInstance = { addInstanceClicked = true },
            )
        }

        composeTestRule.onNodeWithText("Add to Collection").performClick()
        assertTrue(addInstanceClicked)
    }
}

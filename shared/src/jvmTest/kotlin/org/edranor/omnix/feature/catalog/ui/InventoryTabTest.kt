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
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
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

        composeTestRule.onNodeWithContentDescription("No photo attached").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Edit Item").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Edit Item").performClick()
        assertEquals("inv-123", editedItemId)
    }

    @Test
    fun testInventoryTab_withPhoto_displaysPhotoThumbnail() {
        val testImage = BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB)
        val baos = ByteArrayOutputStream()
        ImageIO.write(testImage, "png", baos)
        val testBytes = baos.toByteArray()

        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-photo",
                    conditionCode = "VF",
                    status = "OWNED",
                    locationName = "Box 1",
                    primaryImageHash = "hash-123",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onLoadImageBlob = { testBytes },
            )
        }

        composeTestRule.onNodeWithContentDescription("Inventory Copy Photo").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_withPhotoFailedLoad_displaysFallbackIcon() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-photo-missing",
                    conditionCode = "VF",
                    status = "OWNED",
                    locationName = "Box 1",
                    primaryImageHash = "hash-missing",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onLoadImageBlob = { null },
            )
        }

        composeTestRule.onNodeWithContentDescription("No photo attached").assertIsDisplayed()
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

    @Test
    fun testInventoryTab_withFinancialsAndRealizedDisposition_displaysAllDetails() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-sold-item",
                    conditionCode = "VF",
                    status = "SOLD",
                    purchasePrice = 50.0,
                    acquisitionDate = "2023-01-10",
                    locationName = "Archive Box",
                    quantity = 1.0,
                    currentValue = 120.0,
                    acquiredFrom = "Dealer Bob",
                    soldPrice = 110.0,
                    soldDate = "2024-04-15",
                    dispositionNotes = "Sold to Alice",
                    realizedGainLoss = 60.0,
                    unrealizedGainLoss = 70.0,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onAddToCollection = {},
            )
        }

        composeTestRule.onNodeWithText("Status: SOLD").assertIsDisplayed()
        composeTestRule.onNodeWithText("Purchase Price: 50.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current Value: 120.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Source: Dealer Bob").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sold Price: 110.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sold Date: 2024-04-15").assertIsDisplayed()
        composeTestRule.onNodeWithText("Disposition: Sold to Alice").assertIsDisplayed()
        composeTestRule.onNodeWithText("Realized Gain/Loss: +60.0").assertIsDisplayed()
    }
}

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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.tabs.InventoryTab
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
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
        composeTestRule.onNodeWithText("Purchase Price: 25.00").assertIsDisplayed()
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
    fun testInventoryTab_withoutCopyPhoto_fallsBackToCatalogImage() {
        val testImage = BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB)
        val baos = ByteArrayOutputStream()
        ImageIO.write(testImage, "png", baos)
        val testBytes = baos.toByteArray()

        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-no-photo",
                    conditionCode = "VF",
                    status = "OWNED",
                    locationName = "Box 1",
                    primaryImageHash = null,
                ),
            )

        val catalogItem =
            ReferenceItemModel(
                id = "cat-item-1",
                title = "Penny Black",
                primaryImage = "db://image/cat-img-123",
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onLoadImageBlob = { id -> if (id == "cat-img-123") testBytes else null },
                catalogItem = catalogItem,
            )
        }

        composeTestRule.onNodeWithContentDescription("Catalog Reference Photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catalog").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_withoutCopyPhoto_withoutCatalogImage_displaysFallbackIcon() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-no-photo-no-cat",
                    conditionCode = "VF",
                    status = "OWNED",
                    locationName = "Box 1",
                    primaryImageHash = null,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                catalogItem = null,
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
        composeTestRule.onNodeWithText("Purchase Price: 50.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Current Value: 120.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Source: Dealer Bob").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sold Price: 110.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sold Date: 2024-04-15").assertIsDisplayed()
        composeTestRule.onNodeWithText("Disposition: Sold to Alice").assertIsDisplayed()
        composeTestRule.onNodeWithText("Realized Gain/Loss: +60.00 (+120.0%)").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_conditionFormatting_bothCodeAndName_distinct() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-cond-1",
                    conditionCode = "VF",
                    conditionName = "Very Fine",
                    status = "OWNED",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Condition: VF • Very Fine").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_conditionFormatting_bothCodeAndName_identical() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-cond-2",
                    conditionCode = "Mint",
                    conditionName = "Mint",
                    status = "OWNED",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Condition: Mint").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_conditionFormatting_onlyConditionName() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-cond-3",
                    conditionCode = null,
                    conditionName = "Near Mint",
                    status = "OWNED",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Condition: Near Mint").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_dynamicAttributes_rendersMatchingNonBlankSchemaFields() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-dyn-1",
                    status = "OWNED",
                    customAttributes = """{"centering":"95/100","cert_no":"CERT-8842","empty_field":""}""",
                ),
            )

        val schema =
            listOf(
                FieldDefinition(name = "centering", label = "Centering Grade"),
                FieldDefinition(name = "cert_no", label = "Certificate Number"),
                FieldDefinition(name = "empty_field", label = "Empty Field"),
                FieldDefinition(name = "missing_field", label = "Missing Field"),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                inventorySchema = schema,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Centering Grade: 95/100").assertIsDisplayed()
        composeTestRule.onNodeWithText("Certificate Number: CERT-8842").assertIsDisplayed()
        composeTestRule.onNodeWithText("Empty Field:").assertDoesNotExist()
        composeTestRule.onNodeWithText("Missing Field:").assertDoesNotExist()
    }

    @Test
    fun testInventoryTab_collectorNotes_rendersAtBottomFullWidth() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-notes-1",
                    status = "OWNED",
                    customAttributes = """{"notes":"Acquired from private collector in Zurich"}""",
                ),
                InventorySummaryModel(
                    id = "inv-notes-2",
                    status = "OWNED",
                    customAttributes = """{"NOTE":"Passed down through family estate"}""",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Notes: Acquired from private collector in Zurich").assertIsDisplayed()
        composeTestRule.onNodeWithText("Notes: Passed down through family estate").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_multiPhotoIndicator_displaysBadgeAndTriggersOnImageClick() {
        val testImage = BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB)
        val baos = ByteArrayOutputStream()
        ImageIO.write(testImage, "png", baos)
        val testBytes = baos.toByteArray()

        var clickedImageHash: String? = null
        var clickedItemId: String? = null

        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-multi-photos",
                    status = "OWNED",
                    primaryImageHash = "hash-multi-1",
                    imageCount = 4L,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onLoadImageBlob = { testBytes },
                onImageClick = { hash, id ->
                    clickedImageHash = hash
                    clickedItemId = id
                },
            )
        }

        // Multi-photo count indicator overlay pill
        composeTestRule.onNodeWithText("📷 4").assertIsDisplayed()

        // Thumbnail is clickable
        composeTestRule.onNodeWithContentDescription("Inventory Copy Photo").performClick()
        assertEquals("hash-multi-1", clickedImageHash)
        assertEquals("inv-multi-photos", clickedItemId)
    }

    @Test
    fun testInventoryTab_financialRoi_unrealizedAndLoss() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-unrealized",
                    status = "OWNED",
                    purchasePrice = 100.0,
                    currentValue = 150.0,
                    unrealizedGainLoss = 50.0,
                ),
                InventorySummaryModel(
                    id = "inv-loss",
                    status = "SOLD",
                    purchasePrice = 200.0,
                    soldPrice = 150.0,
                    realizedGainLoss = -50.0,
                ),
                InventorySummaryModel(
                    id = "inv-zero-purchase",
                    status = "OWNED",
                    purchasePrice = 0.0,
                    currentValue = 80.0,
                    unrealizedGainLoss = 80.0,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Unrealized Gain/Loss: +50.00 (+50.0%)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Realized Gain/Loss: -50.00 (-25.0%)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Unrealized Gain/Loss: +80.00").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_financialRoi_fractionalCentsAndRoundingPrecision() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-precision-gain",
                    status = "OWNED",
                    purchasePrice = 100.0,
                    currentValue = 129.99,
                    unrealizedGainLoss = 29.99,
                ),
                InventorySummaryModel(
                    id = "inv-precision-loss",
                    status = "SOLD",
                    purchasePrice = 100.0,
                    soldPrice = 70.01,
                    realizedGainLoss = -29.99,
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
            )
        }

        // Must accurately format 29.99 without floating point truncation to 29.98
        composeTestRule.onNodeWithText("Unrealized Gain/Loss: +29.99 (+30.0%)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Realized Gain/Loss: -29.99 (-30.0%)").assertIsDisplayed()
    }

    @Test
    fun testInventoryTab_dynamicAttributes_spaceUnderscoreMatchingAndIgnoredFields() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-dyn-space",
                    status = "OWNED",
                    customAttributes = """{"grading company":"NGC","cert_no":"5678","secret_key":"hidden123"}""",
                ),
            )

        val schema =
            listOf(
                FieldDefinition(name = "grading_company", label = "Grading Company"),
                // blank label falls back to name
                FieldDefinition(name = "cert_no", label = ""),
                FieldDefinition(name = "secret_key", label = "Secret Key", ignored = true),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                inventorySchema = schema,
                onEditItem = {},
            )
        }

        composeTestRule.onNodeWithText("Grading Company: NGC").assertIsDisplayed()
        composeTestRule.onNodeWithText("cert_no: 5678").assertIsDisplayed()
        composeTestRule.onNodeWithText("Secret Key:").assertDoesNotExist()
        composeTestRule.onNodeWithText("hidden123").assertDoesNotExist()
    }

    @Test
    fun testInventoryTab_viewInInventory_triggersCallback() {
        var viewedInventoryItemId: String? = null
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-test-view-1",
                    status = "OWNED",
                ),
            )

        composeTestRule.setContent {
            InventoryTab(
                inventorySummary = items,
                onEditItem = {},
                onViewInInventory = { viewedInventoryItemId = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("View in Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("View in Inventory").performClick()
        assertEquals("inv-test-view-1", viewedInventoryItemId)
    }

    @Test
    fun testInventoryTab_cardFieldsFlowByColumnInsteadOfRow() {
        val items =
            listOf(
                InventorySummaryModel(
                    id = "inv-flow-test",
                    status = "OWNED",
                    conditionCode = "VF",
                    locationName = "Box 1",
                    financialDetails =
                        FinancialDetails(
                            purchasePrice = 10.0,
                            currentValue = 25.0,
                            costAdditional = 2.0,
                        ),
                    acquiredFrom = "Shop A",
                ),
            )

        composeTestRule.setContent {
            Box(modifier = Modifier.width(900.dp)) {
                InventoryTab(
                    inventorySummary = items,
                    onEditItem = {},
                )
            }
        }

        val conditionPos = composeTestRule.onNodeWithText("Condition: VF").getBoundsInRoot()
        val locationPos = composeTestRule.onNodeWithText("Location: Box 1 (Qty: 1)").getBoundsInRoot()
        val purchasePricePos = composeTestRule.onNodeWithText("Purchase Price: 10.00").getBoundsInRoot()

        // In column-first flow:
        // Column 0 has Condition (top) and Location (bottom)
        assertEquals(conditionPos.left, locationPos.left)
        assertTrue(locationPos.top > conditionPos.top)

        // Column 1 has Purchase Price (to the right of Condition in Column 0, at the top)
        assertTrue(purchasePricePos.left > conditionPos.left)
        assertEquals(conditionPos.top, purchasePricePos.top)
    }
}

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
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.components.ItemDetailsHeader
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ItemDetailsHeaderTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testItemDetailsHeader_rendersAddToCollectionButton() {
        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Add to Collection").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Add to Wishlist").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Edit").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Detail Layout Settings").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun testItemDetailsHeader_clickingAddToCollection_triggersCallback() {
        var addToCollectionClicked = false

        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = { addToCollectionClicked = true },
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Add to Collection").performClick()
        assertTrue(addToCollectionClicked)
    }

    @Test
    fun testItemDetailsHeader_cameraButton_triggersCallback() {
        var cameraClicked = false

        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onCameraClicked = { cameraClicked = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.onNodeWithText("Mobile Camera Capture").assertIsDisplayed().performClick()
        assertTrue(cameraClicked)
    }

    @Test
    fun testItemDetailsHeader_otherButtons_triggerCallbacks() {
        var wishlistClicked = false
        var editClicked = false
        var settingsClicked = false

        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = {},
                onWishlistClicked = { wishlistClicked = true },
                onEditClicked = { editClicked = true },
                onSettingsClicked = { settingsClicked = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("Add to Wishlist").performClick()
        assertTrue(wishlistClicked)

        composeTestRule.onNodeWithContentDescription("Edit").performClick()
        assertTrue(editClicked)

        composeTestRule.onNodeWithContentDescription("Detail Layout Settings").performClick()
        assertTrue(settingsClicked)
    }

    @Test
    fun testItemDetailsHeader_nullItem_displaysFallbackTitle() {
        composeTestRule.setContent {
            ItemDetailsHeader(
                item = null,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("Item Details").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_fullItem_displaysCodeTitleAndSubtitle() {
        val testItem =
            ReferenceItemModel(
                id = "item-1",
                title = "King George VI",
                catalogCode = "GB 476",
                countryName = "Great Britain",
                issueYear = 1939L,
                faceValue = "2/6d Brown",
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("GB 476 - King George VI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain • 1939 • 2/6d Brown").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_titleOnly_displaysTitleWithoutHyphen() {
        val testItem =
            ReferenceItemModel(
                id = "item-2",
                title = "King George VI",
                catalogCode = null,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("King George VI").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_catalogCodeOnly_displaysCatalogCode() {
        val testItem =
            ReferenceItemModel(
                id = "item-3",
                title = "",
                catalogCode = "GB 476",
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("GB 476").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_issueDateFallback_displaysIssueDateInSubtitle() {
        val testItem =
            ReferenceItemModel(
                id = "item-4",
                title = "Washington",
                catalogCode = "US 100",
                countryName = "United States",
                issueYear = null,
                issueDate = "1923-01-15",
                faceValue = "2c",
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("US 100 - Washington").assertIsDisplayed()
        composeTestRule.onNodeWithText("United States • 1923-01-15 • 2c").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_countryShortNameFallback_displaysShortName() {
        val testItem =
            ReferenceItemModel(
                id = "item-5",
                title = "Penny Black",
                catalogCode = "GB 1",
                countryName = null,
                countryShortName = "UK",
                issueYear = 1840L,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("GB 1 - Penny Black").assertIsDisplayed()
        composeTestRule.onNodeWithText("UK • 1840").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_countryDisplayNamePreferredOverCountryName() {
        val testItem =
            ReferenceItemModel(
                id = "item-pref",
                title = "Penny Black",
                catalogCode = "GB 1",
                countryName = "United Kingdom of Great Britain & Northern Ireland",
                countryShortName = "Great Britain",
                issueYear = 1840L,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("GB 1 - Penny Black").assertIsDisplayed()
        composeTestRule.onNodeWithText("Great Britain • 1840").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_denominationFormattedFaceValue_displaysFormattedValue() {
        val testItem =
            ReferenceItemModel(
                id = "item-6",
                title = "Lincoln Memorial",
                catalogCode = "US 123",
                countryName = "United States",
                issueYear = 1959L,
                faceValue = "5",
                denominationSymbol = "$",
                denominationIsSymbolPrefix = true,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("US 123 - Lincoln Memorial").assertIsDisplayed()
        composeTestRule.onNodeWithText("United States • 1959 • $5").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_blankTitleAndBlankCatalogCode_displaysItemDetailsFallback() {
        val testItem =
            ReferenceItemModel(
                id = "item-7",
                title = "   ",
                catalogCode = "   ",
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("Item Details").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_whitespaceTrimming_displaysTrimmedTitleAndCode() {
        val testItem =
            ReferenceItemModel(
                id = "item-8",
                title = "  Trimmed Title  ",
                catalogCode = "  CODE 99  ",
                countryName = "  Country  ",
                faceValue = "  10c  ",
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("CODE 99 - Trimmed Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Country • 10c").assertIsDisplayed()
    }

    @Test
    fun testItemDetailsHeader_noMetadata_omitsSubtitle() {
        val testItem =
            ReferenceItemModel(
                id = "item-9",
                title = "Item Without Metadata",
                catalogCode = "NOMETA",
                countryName = null,
                countryShortName = null,
                issueYear = null,
                issueDate = null,
                faceValue = null,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
            )
        }

        composeTestRule.onNodeWithText("NOMETA - Item Without Metadata").assertIsDisplayed()
        composeTestRule.onNodeWithText("•").assertDoesNotExist()
    }

    @Test
    fun testItemDetailsHeader_moreOptions_displaysAndExecutesTools() {
        var executedTool: CustomTool? = null
        val testTool =
            CustomTool(
                id = "test_tool_1",
                name = "Test Custom Plugin",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "plugin.py",
                arguments = "",
                showInRowMenu = true,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
                tools = listOf(testTool),
                onExecuteTool = { executedTool = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.onNodeWithText("Tools").assertIsDisplayed()
        composeTestRule.onNodeWithText("Test Custom Plugin").assertIsDisplayed().performClick()

        assertEquals("test_tool_1", executedTool?.id)
    }

    @Test
    fun testItemDetailsHeader_moreOptions_filtersByDetailContext() {
        val toolInDetail =
            CustomTool(
                id = "detail_tool",
                name = "Detail Tool",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "plugin1.py",
                arguments = "",
                showInRowMenu = true,
                showInTableContext = true,
                showInDetailContext = true,
            )
        val toolNotInDetail =
            CustomTool(
                id = "table_only_tool",
                name = "Table Only Tool",
                type = CustomToolType.LOCAL_PLUGIN,
                path = "plugin2.py",
                arguments = "",
                showInRowMenu = true,
                showInTableContext = true,
                showInDetailContext = false,
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
                tools = listOf(toolInDetail, toolNotInDetail),
                onExecuteTool = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.onNodeWithText("Detail Tool").assertIsDisplayed()
        composeTestRule.onNodeWithText("Table Only Tool").assertDoesNotExist()
    }

    @Test
    fun testItemDetailsHeader_moreOptions_allRowMenuOptionsDisplayed() {
        var addToAlbumCalled = false
        var addToSetCalled = false
        val testItem =
            ReferenceItemModel(
                id = "item-full",
                title = "Full Test Item",
                details = mapOf("ExternalUrl" to "https://colnect.com/stamp/123"),
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
                onAddToAlbum = { addToAlbumCalled = true },
                onAddToSet = { addToSetCalled = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()

        composeTestRule.onNodeWithText("Open in Browser").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Wishlist").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Set...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add to Page Set").assertIsDisplayed().performClick()
        assertTrue(addToAlbumCalled)
    }

    @Test
    fun testItemDetailsHeader_moreOptions_deleteConfirmation() {
        var deleteCalled = false
        val testItem =
            ReferenceItemModel(
                id = "item-del",
                title = "Deletable Item",
            )

        composeTestRule.setContent {
            ItemDetailsHeader(
                item = testItem,
                onAddToCollectionClicked = {},
                onWishlistClicked = {},
                onEditClicked = {},
                onSettingsClicked = {},
                onBackClicked = {},
                onDelete = { deleteCalled = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.onNodeWithText("Delete").performClick()

        composeTestRule.onNodeWithText("Confirm Deletion").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Are you sure you want to delete 'Deletable Item'? This action cannot be undone.",
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()

        composeTestRule.onNodeWithText("Delete").performClick()
        assertTrue(deleteCalled)
    }

    @Test
    fun testItemDetailsHeader_openInBrowser_setsActiveItemOnTracker() {
        val tracker = DefaultActiveItemTracker()
        val mockUriHandler =
            object : androidx.compose.ui.platform.UriHandler {
                var lastOpenedUri: String? = null

                override fun openUri(uri: String) {
                    lastOpenedUri = uri
                }
            }

        val testItem =
            ReferenceItemModel(
                id = "item-test-browser",
                title = "Browser Item",
                catalogCode = "BI-100",
                details = mapOf("ExternalUrl" to "https://colnect.com/stamp/123"),
            )

        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalUriHandler provides mockUriHandler,
            ) {
                ItemDetailsHeader(
                    item = testItem,
                    onAddToCollectionClicked = {},
                    onWishlistClicked = {},
                    onEditClicked = {},
                    onSettingsClicked = {},
                    activeItemTracker = tracker,
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.onNodeWithText("Open in Browser").assertIsDisplayed().performClick()

        val active = tracker.activeItem.value
        kotlin.test.assertNotNull(active)
        assertEquals("item-test-browser", active.id)
        assertEquals("Browser Item", active.title)
        assertEquals("BI-100", active.catalogCode)
        assertEquals("https://colnect.com/stamp/123", mockUriHandler.lastOpenedUri)
    }
}

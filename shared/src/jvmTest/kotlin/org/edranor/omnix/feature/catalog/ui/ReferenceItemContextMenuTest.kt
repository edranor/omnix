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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ReferenceItemContextMenuTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testReferenceItemContextMenu_openInBrowser_setsActiveItemOnTracker() {
        val tracker = DefaultActiveItemTracker()
        val mockUriHandler =
            object : UriHandler {
                var lastOpenedUri: String? = null

                override fun openUri(uri: String) {
                    lastOpenedUri = uri
                }
            }

        val testItem =
            ReferenceItemModel(
                id = "catalog-row-item-1",
                title = "1935 Silver Jubilee",
                catalogCode = "SG-456",
                categoryId = CategoryId("stamps"),
                details = mapOf("ExternalUrl" to "https://colnect.com/en/stamps/stamp/123-Silver_Jubilee"),
            )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides mockUriHandler) {
                ReferenceItemContextMenu(
                    item = testItem,
                    activeItemTracker = tracker,
                )
            }
        }

        // Click the three dots more options button
        composeTestRule.onNodeWithContentDescription("More options").assertIsDisplayed().performClick()

        // Click Open in Browser
        composeTestRule.onNodeWithText("Open in Browser").assertIsDisplayed().performClick()

        val active = tracker.activeItem.value
        assertNotNull(active)
        assertEquals("catalog-row-item-1", active.id)
        assertEquals("1935 Silver Jubilee", active.title)
        assertEquals("SG-456", active.catalogCode)
        assertEquals("stamps", active.categoryId)
    }

    @Test
    fun testReferenceItemContextMenu_triggersCallbacks() {
        var viewCalled = false
        var deleteCalled = false
        val testItem =
            ReferenceItemModel(
                id = "catalog-row-item-2",
                title = "Penny Red",
            )

        composeTestRule.setContent {
            ReferenceItemContextMenu(
                item = testItem,
                onView = { viewCalled = true },
                onDelete = { deleteCalled = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.onNodeWithText("Detail").assertIsDisplayed().performClick()
        assertTrue(viewCalled)

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Confirm Deletion").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").performClick()
        assertTrue(deleteCalled)
    }

    @Test
    fun testReferenceItemContextMenu_removeFromSet_triggersCallback() {
        var removeFromSetCalled = false
        val testItem =
            ReferenceItemModel(
                id = "catalog-row-item-3",
                title = "Penny Black",
            )

        composeTestRule.setContent {
            ReferenceItemContextMenu(
                item = testItem,
                onRemoveFromSet = { removeFromSetCalled = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.onNodeWithText("Remove from Set").assertIsDisplayed().performClick()
        assertTrue(removeFromSetCalled)
    }

    @Test
    fun testReferenceItemContextMenu_publishToStorefront_triggersCallback() {
        var publishCalled = false
        val testItem =
            ReferenceItemModel(
                id = "catalog-row-item-4",
                title = "1902 Edward VII Shilling",
            )

        composeTestRule.setContent {
            ReferenceItemContextMenu(
                item = testItem,
                onPublishToStorefront = { publishCalled = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.onNodeWithText("Publish to Storefront...").assertIsDisplayed().performClick()
        assertTrue(publishCalled)
    }
}

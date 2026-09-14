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
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.ui.components.ItemDetailsHeader
import org.junit.Rule
import kotlin.test.Test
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
        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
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
    fun testItemDetailsHeader_otherButtons_triggerCallbacks() {
        var wishlistClicked = false
        var editClicked = false
        var settingsClicked = false
        var backClicked = false

        composeTestRule.setContent {
            ItemDetailsHeader(
                onAddToCollectionClicked = {},
                onWishlistClicked = { wishlistClicked = true },
                onEditClicked = { editClicked = true },
                onSettingsClicked = { settingsClicked = true },
                onBackClicked = { backClicked = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("Add to Wishlist").performClick()
        assertTrue(wishlistClicked)

        composeTestRule.onNodeWithContentDescription("Edit").performClick()
        assertTrue(editClicked)

        composeTestRule.onNodeWithContentDescription("Detail Layout Settings").performClick()
        assertTrue(settingsClicked)

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backClicked)
    }
}

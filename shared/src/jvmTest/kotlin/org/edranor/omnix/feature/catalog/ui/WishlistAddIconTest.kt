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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Rule
import kotlin.test.Test

class WishlistAddIconTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testWishlistAddIcon_rendersWithContentDescription() {
        val testContentDescription = "Add to wishlist"

        composeTestRule.setContent {
            WishlistAddIcon(contentDescription = testContentDescription)
        }

        // Verify the icon can be found by its content description and is displayed
        composeTestRule.onNodeWithContentDescription(testContentDescription).assertIsDisplayed()
    }
}

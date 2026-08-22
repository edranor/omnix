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

package org.edranor.omnix.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import kotlin.test.Test

class CodeWithInfoPopupTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCodeWithInfoPopup_rendersTextAndIcon() {
        composeTestRule.setContent {
            CodeWithInfoPopup(
                text = "Primary Text",
                infoText = "Tooltip information",
            )
        }

        // Verify primary text is displayed
        composeTestRule.onNodeWithText("Primary Text").assertIsDisplayed()

        // Verify info icon is displayed
        composeTestRule.onNodeWithContentDescription("Info").assertIsDisplayed()
    }

    @Test
    fun testCodeWithInfoPopup_hidesIconWhenRequested() {
        composeTestRule.setContent {
            CodeWithInfoPopup(
                text = "Primary Text",
                infoText = "Tooltip information",
                showIcon = false,
            )
        }

        // Verify primary text is displayed
        composeTestRule.onNodeWithText("Primary Text").assertIsDisplayed()

        // Verify info icon is NOT displayed
        composeTestRule.onNodeWithContentDescription("Info").assertDoesNotExist()
    }
}

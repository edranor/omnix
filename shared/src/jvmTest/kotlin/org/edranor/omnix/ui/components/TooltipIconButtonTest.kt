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

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

class TooltipIconButtonTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTooltipIconButton_onClick() {
        var clicked = false

        composeTestRule.setContent {
            TooltipIconButton(
                text = "Save",
                onClick = { clicked = true },
                modifier = Modifier.testTag("tooltip_button"),
                icon = { Text("Icon") },
            )
        }

        // Verify the button is displayed
        composeTestRule.onNodeWithTag("tooltip_button").assertIsDisplayed()

        // Perform click
        composeTestRule.onNodeWithTag("tooltip_button").performClick()

        // Verify click registered
        assertTrue(clicked, "Button should trigger onClick when clicked")
    }
}

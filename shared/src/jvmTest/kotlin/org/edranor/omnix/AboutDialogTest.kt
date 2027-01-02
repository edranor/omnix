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

package org.edranor.omnix

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.core.AppInfo
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class AboutDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun aboutDialog_displaysVersionSchemaCreditsAndDismissesOnOk() {
        var dismissCount = 0

        composeRule.setContent {
            MaterialTheme {
                AboutDialog(onDismiss = { dismissCount++ })
            }
        }

        composeRule.onNodeWithText("About Omnix").assertIsDisplayed()
        composeRule.onNodeWithText("Omnix").assertIsDisplayed()
        composeRule.onNodeWithText("Version ${AppInfo.APP_VERSION}").assertIsDisplayed()
        composeRule.onNodeWithText("Database Schema v${AppInfo.SCHEMA_VERSION}").assertIsDisplayed()
        composeRule.onNodeWithText("Open Source & Third-Party Software:").assertIsDisplayed()
        composeRule.onNodeWithText("• AlbumEasy (Bundu Technology Ltd.)").assertIsDisplayed()
        composeRule.onNodeWithText("Licensed under GNU GPL v3").assertIsDisplayed()

        composeRule.onNodeWithText("OK").performClick()
        assertEquals(1, dismissCount)
    }
}

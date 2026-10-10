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

package org.edranor.omnix.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FileExportSuccessDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testFileExportSuccessDialog_displaysDetailsAndDismisses() {
        var dismissed = false

        composeTestRule.setContent {
            FileExportSuccessDialog(
                title = "Export Complete",
                message = "Data has been successfully exported to:",
                filePath = "/home/user/exports/catalog.json",
                onDismiss = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Export Complete").assertIsDisplayed()
        composeTestRule.onNodeWithText("Data has been successfully exported to:").assertIsDisplayed()
        composeTestRule.onNodeWithText("/home/user/exports/catalog.json").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").assertIsDisplayed().performClick()

        assertTrue(dismissed)
    }

    @Test
    fun testFileExportSuccessDialog_openFolderButtonInvokesCallback() {
        var folderOpened = false

        composeTestRule.setContent {
            FileExportSuccessDialog(
                title = "Backup Complete",
                message = "Database has been successfully backed up to:",
                filePath = "/home/user/backups/omnix.db",
                onDismiss = {},
                onOpenFolder = { folderOpened = true },
            )
        }

        composeTestRule.onNodeWithText("Backup Complete").assertIsDisplayed()
        composeTestRule.onNodeWithText("Open Folder").assertIsDisplayed().performClick()

        assertTrue(folderOpened)
    }
}

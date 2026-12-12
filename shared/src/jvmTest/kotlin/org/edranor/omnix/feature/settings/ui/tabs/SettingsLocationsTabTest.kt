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

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.junit.Rule
import org.junit.Test

class SettingsLocationsTabTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun workflowOverrides_startsCollapsedAndExpandsToShowCatalogScansAndCompsDownloads() {
        val state =
            SettingsViewState(
                defaultImportLocation = "/data/imports",
                compsDownloadsLocation = "/home/user/Downloads",
            )

        composeTestRule.setContent {
            MaterialTheme {
                SettingsLocationsTab(
                    state = state,
                    onSelectDirectory = { _, _, _ -> },
                    onUpdateDefaultDatabaseLocation = {},
                    onUpdateDefaultBackupLocation = {},
                    onUpdateDefaultImportLocation = {},
                    onUpdateCatalogScansLocation = {},
                    onUpdateCompsDownloadsLocation = {},
                    onUpdateDefaultExportLocation = {},
                    onUpdateEditorDocumentsLocation = {},
                    onUpdateAlbumEasyOutputLocation = {},
                    onUpdateDefaultLayoutsLocation = {},
                    onUpdateTemplatesLocation = {},
                    onUpdateReferenceDataLocation = {},
                    onUpdatePluginsLocation = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Collapsed by default: summary row visible with 1 customized override, inner rows hidden
        composeTestRule.onNodeWithText("Workflow Overrides").assertIsDisplayed()
        composeTestRule.onNodeWithText("Optional per-workflow folders (1 customized)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catalog Scans Location").assertDoesNotExist()
        composeTestRule.onNodeWithText("Market Comps / Downloads Location").assertDoesNotExist()

        // Expand section
        composeTestRule.onNodeWithText("Workflow Overrides").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Catalog Scans Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("Default (/data/imports)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Market Comps / Downloads Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("/home/user/Downloads").assertIsDisplayed()
    }

    @Test
    fun workflowOverrides_whenNoneCustomized_showsInheritingSubtitle() {
        composeTestRule.setContent {
            MaterialTheme {
                SettingsLocationsTab(
                    state = SettingsViewState(),
                    onSelectDirectory = { _, _, _ -> },
                    onUpdateDefaultDatabaseLocation = {},
                    onUpdateDefaultBackupLocation = {},
                    onUpdateDefaultImportLocation = {},
                    onUpdateCatalogScansLocation = {},
                    onUpdateCompsDownloadsLocation = {},
                    onUpdateDefaultExportLocation = {},
                    onUpdateEditorDocumentsLocation = {},
                    onUpdateAlbumEasyOutputLocation = {},
                    onUpdateDefaultLayoutsLocation = {},
                    onUpdateTemplatesLocation = {},
                    onUpdateReferenceDataLocation = {},
                    onUpdatePluginsLocation = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithText("Optional per-workflow folders (inheriting Incoming Imports)")
            .assertIsDisplayed()
    }
}

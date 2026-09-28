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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PageEditorTopAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorTopAppBar_progressModeToggleTriggersCallback() {
        var toggleCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = {},
                onOpenPage = {},
                onEditTemplate = {},
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
                onApplyAutoLayout = {},
                onAddCatalogItem = {},
                onAddTextArea = {},
                onAddHorizontalSpacer = {},
                onAddVerticalSpacer = {},
                onAddLineBreak = {},
                progressModeEnabled = false,
                onToggleProgressMode = { toggleCount++ },
            )
        }

        // When disabled, button tooltip/content description is "Show Progress Mode"
        composeTestRule.onNodeWithContentDescription("Show Progress Mode").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Show Progress Mode").performClick()
        assertEquals(1, toggleCount)
    }

    @Test
    fun testPageEditorTopAppBar_progressModeEnabledLabel() {
        var toggleCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = {},
                onOpenPage = {},
                onEditTemplate = {},
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
                onApplyAutoLayout = {},
                onAddCatalogItem = {},
                onAddTextArea = {},
                onAddHorizontalSpacer = {},
                onAddVerticalSpacer = {},
                onAddLineBreak = {},
                progressModeEnabled = true,
                onToggleProgressMode = { toggleCount++ },
            )
        }

        // When enabled, button tooltip/content description is "Hide Progress Mode"
        composeTestRule.onNodeWithContentDescription("Hide Progress Mode").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Hide Progress Mode").performClick()
        assertEquals(1, toggleCount)
    }

    @Test
    fun testPageEditorTopAppBar_specimenPhotosToggle() {
        var specimenToggleCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = {},
                onOpenPage = {},
                onEditTemplate = {},
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
                onApplyAutoLayout = {},
                onAddCatalogItem = {},
                onAddTextArea = {},
                onAddHorizontalSpacer = {},
                onAddVerticalSpacer = {},
                onAddLineBreak = {},
                progressModeEnabled = false,
                showSpecimenPhotos = false,
                onToggleProgressMode = {},
                onToggleShowSpecimenPhotos = { specimenToggleCount++ },
            )
        }

        composeTestRule.onNodeWithContentDescription("Display Specimen Photos").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Display Specimen Photos").performClick()
        assertEquals(1, specimenToggleCount)
    }

    @Test
    fun testPageEditorTopAppBar_autoLayoutButtonClick() {
        var autoLayoutCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = {},
                onOpenPage = {},
                onEditTemplate = {},
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
                onApplyAutoLayout = { autoLayoutCount++ },
                onAddCatalogItem = {},
                onAddTextArea = {},
                onAddHorizontalSpacer = {},
                onAddVerticalSpacer = {},
                onAddLineBreak = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Auto-Layout").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Auto-Layout").performClick()
        assertEquals(1, autoLayoutCount)
    }

    @Test
    fun testPageEditorTopAppBar_editTemplateButtonClick() {
        var editTemplateCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = {},
                onOpenPage = {},
                onEditTemplate = { editTemplateCount++ },
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
                onApplyAutoLayout = {},
                onAddCatalogItem = {},
                onAddTextArea = {},
                onAddHorizontalSpacer = {},
                onAddVerticalSpacer = {},
                onAddLineBreak = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Edit Template").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Edit Template").performClick()
        assertEquals(1, editTemplateCount)

        composeTestRule.onNodeWithContentDescription("Edit Template (External)").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Edit Template (Internal)").assertDoesNotExist()
    }
}

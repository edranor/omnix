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
import org.edranor.omnix.feature.reports.domain.PageModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PageEditorTopAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorTopAppBar_backButtonClick() {
        var backCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = { backCount++ },
                onOpenPage = {},
                onEditTemplate = {},
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Back to Page Set").assertIsDisplayed().performClick()
        assertEquals(1, backCount)
    }

    @Test
    fun testPageEditorTopAppBar_pageNavigationButtons() {
        var openedPageId: String? = null
        val pages =
            listOf(
                PageModel(id = "p1", pageSetId = "ps1", sequence = 1, name = "Page 1"),
                PageModel(id = "p2", pageSetId = "ps1", sequence = 2, name = "Page 2"),
                PageModel(id = "p3", pageSetId = "ps1", sequence = 3, name = "Page 3"),
            )

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = pages,
                currentPageId = "p2",
                onBack = {},
                onOpenPage = { openedPageId = it },
                onEditTemplate = {},
                onReloadTemplate = {},
                onOpenPageSetSettings = {},
                onOpenPageAttributes = {},
                onOpenInAlbumEasy = {},
                onGeneratePdf = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Previous Page").assertIsDisplayed().performClick()
        assertEquals("p1", openedPageId)

        composeTestRule.onNodeWithContentDescription("Next Page").assertIsDisplayed().performClick()
        assertEquals("p3", openedPageId)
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
            )
        }

        composeTestRule.onNodeWithContentDescription("Edit Template").assertIsDisplayed().performClick()
        assertEquals(1, editTemplateCount)
    }

    @Test
    fun testPageEditorTopAppBar_actionButtons() {
        var reloadCount = 0
        var settingsCount = 0
        var attributesCount = 0
        var albumEasyCount = 0
        var pdfCount = 0

        composeTestRule.setContent {
            PageEditorTopAppBar(
                pages = emptyList(),
                currentPageId = "p1",
                onBack = {},
                onOpenPage = {},
                onEditTemplate = {},
                onReloadTemplate = { reloadCount++ },
                onOpenPageSetSettings = { settingsCount++ },
                onOpenPageAttributes = { attributesCount++ },
                onOpenInAlbumEasy = { albumEasyCount++ },
                onGeneratePdf = { pdfCount++ },
            )
        }

        composeTestRule.onNodeWithContentDescription("Reload Template").assertIsDisplayed().performClick()
        assertEquals(1, reloadCount)

        composeTestRule.onNodeWithContentDescription("Page Set Settings").assertIsDisplayed().performClick()
        assertEquals(1, settingsCount)

        composeTestRule.onNodeWithContentDescription("Page Attributes").assertIsDisplayed().performClick()
        assertEquals(1, attributesCount)

        composeTestRule.onNodeWithContentDescription("Open in AlbumEasy").assertIsDisplayed().performClick()
        assertEquals(1, albumEasyCount)

        composeTestRule.onNodeWithContentDescription("Generate PDF").assertIsDisplayed().performClick()
        assertEquals(1, pdfCount)
    }

    @Test
    fun testPageEditorTopAppBar_elementsDrawerToggleButton() {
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
                onToggleElementsDrawer = { toggleCount++ },
                isElementsDrawerOpen = false,
            )
        }

        composeTestRule.onNodeWithContentDescription("Show Elements List").assertIsDisplayed().performClick()
        assertEquals(1, toggleCount)
    }

    @Test
    fun testPageEditorTopAppBar_elementsDrawerToggleButton_openState() {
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
                onToggleElementsDrawer = { toggleCount++ },
                isElementsDrawerOpen = true,
            )
        }

        composeTestRule.onNodeWithContentDescription("Hide Elements List").assertIsDisplayed().performClick()
        assertEquals(1, toggleCount)
    }
}

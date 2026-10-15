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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageDetailEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePageSet =
        PageSetModel(
            id = "pset_1",
            name = "Test Set",
            pageWidth = PageSizePreset.US_LETTER.widthMm,
            pageHeight = PageSizePreset.US_LETTER.heightMm,
            topMargin = PageSizePreset.US_LETTER.topMarginMm,
            bottomMargin = PageSizePreset.US_LETTER.bottomMarginMm,
            leftMargin = PageSizePreset.US_LETTER.leftMarginMm,
            rightMargin = PageSizePreset.US_LETTER.rightMarginMm,
            horizontalSpacing = 5.0,
            verticalSpacing = 5.0,
            mountBorderSize = 2.0,
        )

    private val samplePage =
        PageModel(
            id = "p_1",
            pageSetId = "pset_1",
            sequence = 1,
            name = "Page One",
        )

    @Test
    fun testPageDetailEditor_rendersGeneratePdfAndAlbumEasyButtons_andTriggersCallbacks() {
        var generatePdfCalled = false
        var exportAlbumEasyCalled = false

        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
                onGeneratePdf = { generatePdfCalled = true },
                onExportAlbumEasyTxt = { exportAlbumEasyCalled = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("Generate PDF").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Export AlbumEasy (.txt)").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Generate PDF").performClick()
        composeTestRule.waitForIdle()
        assertTrue(generatePdfCalled)

        composeTestRule.onNodeWithContentDescription("Export AlbumEasy (.txt)").performClick()
        composeTestRule.waitForIdle()
        assertTrue(exportAlbumEasyCalled)
    }

    @Test
    fun testPageDetailEditor_saveChangesDisabledInitiallyUntilModified() {
        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        // Save Changes is disabled initially
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()

        // Modify page name
        composeTestRule.onNodeWithText("Page One").performTextReplacement("Page Two")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()

        // Revert page name back to original
        composeTestRule.onNodeWithText("Page Two").performTextReplacement("Page One")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()
    }

    @Test
    fun testPageDetailEditor_saveChangesClick_savesUpdatedPage() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = { savedPage = it },
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Page One").performTextReplacement("Page New")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()
        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Page New", savedPage.name)
    }

    @Test
    fun testPageDetailEditor_editsHeaderTitleSubtitleSectionTitleAndSaves() {
        var savedPage: PageModel? = null
        val pageWithTitles =
            samplePage.copy(
                header = "Initial Header",
                title = "Initial Title",
                subtitle = "Initial Subtitle",
                sectionTitle = "Initial Section",
            )

        composeTestRule.setContent {
            PageDetailEditor(
                page = pageWithTitles,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = { savedPage = it },
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Content").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasText("Initial Header") and hasSetTextAction()).assertIsDisplayed()
        composeTestRule.onNode(hasText("Initial Header") and hasSetTextAction()).performTextReplacement("New Header")
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasText("Initial Title") and hasSetTextAction()).assertIsDisplayed()
        composeTestRule.onNode(hasText("Initial Title") and hasSetTextAction()).performTextReplacement("New Title")
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasText("Initial Subtitle") and hasSetTextAction()).assertIsDisplayed()
        composeTestRule.onNode(hasText("Initial Subtitle") and hasSetTextAction()).performTextReplacement("New Subtitle")
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasText("Initial Section") and hasSetTextAction()).assertIsDisplayed()
        composeTestRule.onNode(hasText("Initial Section") and hasSetTextAction()).performTextReplacement("New Section")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("New Header", savedPage.header)
        assertEquals("New Title", savedPage.title)
        assertEquals("New Subtitle", savedPage.subtitle)
        assertEquals("New Section", savedPage.sectionTitle)
    }

    @Test
    fun testPageDetailEditor_tabNavigation_andPreviewToggle() {
        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        // Initially on General & Layout tab
        composeTestRule.onNodeWithText("General & Layout").assertIsDisplayed()
        composeTestRule.onNodeWithText("Content").assertIsDisplayed()
        composeTestRule.onNodeWithText("Typography & Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Information & Source").assertIsDisplayed()

        // Switch to Content tab
        composeTestRule.onNodeWithText("Content").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Page Headings & Titles").assertIsDisplayed()
        composeTestRule.onNodeWithText("Footers & Footnotes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Content").assertIsDisplayed()

        // Switch to Typography & Spacing tab
        composeTestRule.onNodeWithText("Typography & Spacing").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Page Typography").assertIsDisplayed()
        composeTestRule.onNodeWithText("Spacing Overrides").assertIsDisplayed()

        // Switch to Preview tab
        composeTestRule.onNodeWithText("Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Live Page Preview").assertIsDisplayed()

        // Pop open preview window dialog
        composeTestRule.onNodeWithContentDescription("Open Preview in Separate Window").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close Preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").assertDoesNotExist()
    }

    @Test
    fun testPageDetailEditor_previewToolbarControls_andStampDetailsLoaded() {
        val itemElem =
            org.edranor.omnix.feature.reports.domain.PageElementModel(
                id = "elem_page_stamp",
                pageId = "p_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_stamp_100",
                referenceFaceValue = "5/-",
                referenceYear = 1948,
                referenceTitle = "Silver Wedding",
            )
        val refItem =
            org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                id = "ref_stamp_100",
                title = "Silver Wedding",
                faceValue = "5/-",
                issueYear = 1948,
                details = mapOf("Colors" to "Blue"),
            )

        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
                loadElements = { listOf(itemElem) },
                loadItemDetails = { mapOf("ref_stamp_100" to refItem) },
            )
        }

        // Switch to Preview tab
        composeTestRule.onNodeWithText("Preview").performClick()
        composeTestRule.waitForIdle()

        // Preview toolbar icons
        composeTestRule.onNodeWithContentDescription("Hide Photos").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Spacing Indicators").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Zoom In").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Zoom Out").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Fit to Preview").assertIsDisplayed()

        // Stamp metadata rendered in mount box
        composeTestRule.onNodeWithText("5/-", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Blue", substring = true).assertIsDisplayed()

        // Toggle photos button
        composeTestRule.onNodeWithContentDescription("Hide Photos").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Show Photos").assertIsDisplayed()
    }
}

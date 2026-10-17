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
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.presentation.ItemOwnershipInfo
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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
        composeTestRule.onNodeWithContentDescription("Show Progress Mode").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Hide Photos").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Spacing Indicators").assertDoesNotExist()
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

        // Toggle progress mode button
        composeTestRule.onNodeWithContentDescription("Show Progress Mode").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Hide Progress Mode").assertIsDisplayed()
    }

    @Test
    fun testPageDetailEditor_loadsItemOwnership_andTogglesProgressModeInDialog() {
        var ownershipRequested = false
        val itemElem =
            org.edranor.omnix.feature.reports.domain.PageElementModel(
                id = "elem_page_stamp_own",
                pageId = "p_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_stamp_own",
                referenceFaceValue = "1/-",
                referenceYear = 1935,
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
                loadItemOwnership = {
                    ownershipRequested = true
                    mapOf("ref_stamp_own" to ItemOwnershipInfo(isOwned = true))
                },
            )
        }

        // Switch to Preview tab
        composeTestRule.onNodeWithText("Preview").performClick()
        composeTestRule.waitForIdle()

        assertTrue(ownershipRequested)

        // Open separate window dialog preview
        composeTestRule.onNodeWithContentDescription("Open Preview in Separate Window").performClick()
        composeTestRule.waitForIdle()

        // Verify Progress Mode toggle exists in dialog and can be toggled
        composeTestRule.onAllNodesWithContentDescription("Show Progress Mode").onLast().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Hide Progress Mode").onLast().assertIsDisplayed()

        // Close dialog
        composeTestRule.onNodeWithContentDescription("Close Preview").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun testPageDetailEditor_scopedCandidateSets_displaysMatchingSetAndFallbackSets() {
        val ukCountry =
            CountryModel(
                id = "c_uk",
                name = "United Kingdom of Great Britain & Northern Ireland",
                displayName = "Great Britain",
                code = "GB",
            )
        val kgviSection =
            CatalogSectionModel(
                id = "sec_kgvi",
                categoryId = "cat_stamps",
                countryId = "c_uk",
                name = "King George VI",
                startYear = 1936,
                endYear = 1952,
            )
        val scopedPageSet =
            samplePageSet.copy(
                countryId = "c_uk",
                sectionId = "sec_kgvi",
            )

        val kgviDefinitivesSet =
            CollectibleSetModel(
                id = "set_kgvi_def",
                categoryId = "cat_stamps",
                countryId = "c_uk",
                countryName = "United Kingdom of Great Britain & Northern Ireland",
                sectionId = null,
                name = "King George VI - Definitives",
                startYear = 1937,
                endYear = 1951,
            )

        val franceSet =
            CollectibleSetModel(
                id = "set_france",
                categoryId = "cat_stamps",
                countryId = "c_fr",
                countryName = "France",
                name = "Ceres Issue",
                startYear = 1849,
            )

        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = scopedPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                collectibleSets = listOf(kgviDefinitivesSet, franceSet),
                catalogSections = listOf(kgviSection),
                countries = listOf(ukCountry),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        // Open Source Set dropdown
        composeTestRule.onNodeWithText("Source Set").performClick()
        composeTestRule.waitForIdle()

        // "King George VI - Definitives" is displayed in the matching scoped sets
        composeTestRule.onNodeWithText("King George VI - Definitives").assertIsDisplayed()

        // "All Other Sets" section is also displayed containing other available sets
        composeTestRule.onNodeWithText("All Other Sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ceres Issue").assertIsDisplayed()
    }

    @Test
    fun testPageDetailEditor_searchRefineQueryAndPopulatePageItems() {
        var populatedPageId: String? = null
        var populatedSearchQuery: String? = null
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
                onPopulatePageItems = { pageId, setId, filterId, query, explicitIds, _, _ ->
                    populatedPageId = pageId
                    populatedSearchQuery = query
                },
                fetchMatchCount = { 7 },
                onSearchPickerItems = { _, _ -> emptyList() },
            )
        }

        // "Search / Refine Query" field is displayed
        composeTestRule.onNodeWithText("Search / Refine Query").assertIsDisplayed()
        composeTestRule.onNodeWithText("Populate Page Items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick Items...").assertIsDisplayed()

        // Enter search query
        composeTestRule.onNodeWithText("e.g. year:1935 face_value:1d or keyword (narrows set/filter)")
            .performTextReplacement("year:1937")
        composeTestRule.waitForIdle()

        // Match count indicator badge displays
        composeTestRule.onNodeWithText("7 matching").assertIsDisplayed()

        // Click Populate Page Items (Option B: does not auto-save page attributes)
        composeTestRule.onNodeWithText("Populate Page Items").performClick()
        composeTestRule.waitForIdle()

        assertEquals("p_1", populatedPageId)
        assertEquals("year:1937", populatedSearchQuery)
        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(savedPage)
        assertEquals("year:1937", savedPage.searchQuery)

        // Clear search icon clears text
        composeTestRule.onNodeWithContentDescription("Clear search").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("year:1937").assertDoesNotExist()
    }

    @Test
    fun testPageDetailEditor_pickItemsDialogLauncher() {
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
                onPopulatePageItems = { _, _, _, _, _, _, _ -> },
                onSearchPickerItems = { _, _ -> emptyList() },
            )
        }

        composeTestRule.onNodeWithText("Pick Items...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick Items...").performClick()
        composeTestRule.waitForIdle()

        // CatalogPickerDialog is launched
        composeTestRule.onNodeWithText("Pick Items for Page").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close").assertIsDisplayed()
    }

    @Test
    fun testPageDetailEditor_opensSearchBuilderDialog() {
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

        composeTestRule.onNodeWithContentDescription("Search Builder").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Search Builder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Search Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apply Search").assertIsDisplayed()
    }

    @Test
    fun testPageDetailEditor_sortOrderPresetSelectionAndPopulate() {
        var populatedSortQuery: String? = null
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
                onPopulatePageItems = { _, _, _, _, _, sort, _ ->
                    populatedSortQuery = sort
                },
            )
        }

        // Sort Order field displayed
        composeTestRule.onNodeWithText("Sort Order").assertIsDisplayed()

        // Open Presets dropdown
        composeTestRule.onNodeWithContentDescription("Sort Presets").performClick()
        composeTestRule.waitForIdle()

        // Select Face Value (Low to High) preset
        composeTestRule.onNodeWithText("Face Value (Low to High)").performClick()
        composeTestRule.waitForIdle()

        // Click Populate Page Items
        composeTestRule.onNodeWithText("Populate Page Items").performClick()
        composeTestRule.waitForIdle()

        assertEquals("face_value ASC", populatedSortQuery)
        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(savedPage)
        assertEquals("face_value ASC", savedPage.sortQuery)

        // Clear sort
        composeTestRule.onNodeWithContentDescription("Clear sort").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("face_value ASC").assertDoesNotExist()
    }

    @Test
    fun testPageDetailEditor_opensSortBuilderDialog() {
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

        composeTestRule.onNodeWithContentDescription("Sort Builder").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Sort Builder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sort Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apply Sort").assertIsDisplayed()
    }

    @Test
    fun testPageDetailEditor_layoutHintPresetSelectionAndPopulate() {
        var populatedLayoutHint: String? = null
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
                onPopulatePageItems = { _, _, _, _, _, _, hint ->
                    populatedLayoutHint = hint
                },
            )
        }

        // Layout Hint field displayed
        composeTestRule.onNodeWithText("Layout Hint").assertIsDisplayed()

        // Open Presets dropdown
        composeTestRule.onNodeWithContentDescription("Layout Presets").performClick()
        composeTestRule.waitForIdle()

        // Select Diamond (3, 4, 3) preset
        composeTestRule.onNodeWithText("Diamond (3, 4, 3)").performClick()
        composeTestRule.waitForIdle()

        // Click Populate Page Items (Option B: populates items without auto-saving page attributes)
        composeTestRule.onNodeWithText("Populate Page Items").performClick()
        composeTestRule.waitForIdle()

        assertEquals("3, 4, 3", populatedLayoutHint)
        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(savedPage)
        assertEquals("3, 4, 3", savedPage.layoutHint)

        // Clear layout hint
        composeTestRule.onNodeWithContentDescription("Clear layout hint").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("3, 4, 3").assertDoesNotExist()
    }

    @Test
    fun testPageDetailEditor_whenPageHasItems_changingLayoutHintAutoReappliesLayout() {
        var autoLayoutAppliedHint: String? = "UNINVOKED"
        var savedPage: PageModel? = null

        val itemElements =
            (1..4).map { i ->
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "el_$i",
                    pageId = "p_1",
                    sequence = i.toLong(),
                    elementType = "ITEM",
                    referenceItemId = "ref_$i",
                    referenceFaceValue = "${i}d",
                    referenceYear = 1935,
                )
            }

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
                loadElements = { itemElements },
                onApplyAutoLayout = { _, hint, _ ->
                    autoLayoutAppliedHint = hint
                    listOf(
                        itemElements[0],
                        itemElements[1],
                        org.edranor.omnix.feature.reports.domain.PageElementModel(
                            id = "break_1",
                            pageId = "p_1",
                            sequence = 3L,
                            elementType = "LINE_BREAK",
                        ),
                        itemElements[2],
                        itemElements[3],
                    )
                },
            )
        }

        composeTestRule.waitForIdle()

        // Open Presets dropdown
        composeTestRule.onNodeWithContentDescription("Layout Presets").performClick()
        composeTestRule.waitForIdle()

        // Select Diamond (3, 4, 3) preset
        composeTestRule.onNodeWithText("Diamond (3, 4, 3)").performClick()
        composeTestRule.waitForIdle()

        // Verify onApplyAutoLayout was invoked automatically without clicking "Populate Page Items"
        assertEquals("3, 4, 3", autoLayoutAppliedHint)
        assertNotNull(savedPage)
        assertEquals("3, 4, 3", savedPage.layoutHint)

        // Clear layout hint
        composeTestRule.onNodeWithContentDescription("Clear layout hint").performClick()
        composeTestRule.waitForIdle()
        assertNull(autoLayoutAppliedHint)
    }
}

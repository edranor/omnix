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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.VisualPreviewRowInfo
import org.edranor.omnix.feature.reports.domain.VisualPreviewRowLayoutInfo
import org.edranor.omnix.feature.reports.domain.VisualPreviewRowSlot
import org.edranor.omnix.feature.reports.domain.VisualPreviewSlot
import org.edranor.omnix.feature.reports.domain.findInsertionSlot
import org.edranor.omnix.feature.reports.domain.findNewRowSlot
import org.edranor.omnix.feature.reports.domain.findRowInsertionSlot
import org.edranor.omnix.feature.reports.presentation.ItemOwnershipInfo
import org.edranor.omnix.feature.reports.ui.components.PageVisualPreview
import org.edranor.omnix.feature.reports.ui.components.computePageOverflowInfo
import org.edranor.omnix.feature.reports.ui.components.createMonochromeColorMatrix
import org.edranor.omnix.feature.reports.ui.components.parseAlbumHeader
import org.edranor.omnix.feature.reports.ui.components.parseHasBorder
import org.edranor.omnix.feature.reports.ui.components.parseTemplateFooterFont
import org.edranor.omnix.feature.reports.ui.components.parseTemplateMargins
import org.edranor.omnix.feature.reports.ui.components.parseTemplatePageSize
import org.edranor.omnix.feature.reports.ui.components.parseTemplateSpacing
import org.edranor.omnix.feature.reports.ui.components.resolvePageLayout
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewFontFamily
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewFontStyle
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewFontWeight
import org.edranor.omnix.feature.reports.ui.components.resolvePreviewLetterSpacing
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageVisualPreviewTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePageSet =

        PageSetModel(
            id = "pset_1",
            name = "Stamps of 1920",
            header = "Stamps of 1920",
            templateFilename = null,
            pageWidth = 215.9,
            pageHeight = 279.4,
            topMargin = 20.0,
            bottomMargin = 20.0,
            leftMargin = 20.0,
            rightMargin = 20.0,
            horizontalSpacing = 5.0,
            verticalSpacing = 5.0,
            mountBorderSize = 2.0,
            defaultHeader = null,
            defaultSubHeader = null,
            defaultFooter = null,
        )

    private val samplePage =
        PageModel(
            id = "page_1",
            pageSetId = "pset_1",
            sequence = 1L,
            name = "Page 1",
            datasetId = null,
            templateFilename = null,
            rowSpacing = 6.0,
            fontFamily = "HN",
            fontSize = 10.0,
        )

    @Test
    fun testPageVisualPreview_displaysTextAreaAsFirstItem() {
        val firstTextArea =
            PageElementModel(
                id = "elem_text_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "First Item Text Area Description\nWith multiple lines of content",
                textAlignment = "CENTER",
                fontSize = 12.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = null,
                elements = listOf(firstTextArea),
                itemDetails = emptyMap(),
            )
        }

        // Verify the text content is rendered and displayed without clipping
        composeTestRule
            .onNodeWithText("First Item Text Area Description\nWith multiple lines of content")
            .assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersHeadersAndFooters() {
        val headerElem =
            PageElementModel(
                id = "elem_hdr",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "Album Header",
                fontSize = 14.0,
            )
        val subHeaderElem =
            PageElementModel(
                id = "elem_subhdr",
                pageId = "page_1",
                sequence = 2L,
                elementType = "TEXT",
                textContent = "Commemorative Series",
                fontSize = 12.0,
            )
        val firstTextArea =
            PageElementModel(
                id = "elem_text_1",
                pageId = "page_1",
                sequence = 3L,
                elementType = "TEXT",
                textContent = "Introduction paragraph",
                textAlignment = "LEFT",
                fontSize = 10.0,
            )
        val footerElem =
            PageElementModel(
                id = "elem_ftr",
                pageId = "page_1",
                sequence = 4L,
                elementType = "TEXT",
                textContent = "Page 1 of 10",
                fontSize = 8.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(headerElem, subHeaderElem, firstTextArea, footerElem),
                itemDetails = emptyMap(),
            )
        }

        // Header, subheader, footer, and text area are all rendered and visible
        composeTestRule.onNodeWithText("Album Header").assertIsDisplayed()
        composeTestRule.onNodeWithText("Commemorative Series").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page 1 of 10").assertIsDisplayed()
        composeTestRule.onNodeWithText("Introduction paragraph").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersMultiLineFooter() {
        val multiLineText =
            PageElementModel(
                id = "elem_footer_text",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "Volume 1 • Chapter 3\nPublished by Omnix Philatelic Archive • Page 1",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(multiLineText),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule
            .onNodeWithText("Volume 1 • Chapter 3\nPublished by Omnix Philatelic Archive • Page 1")
            .assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_usesPageDimensionOverrides() {
        val pageWithCustomDimensions =
            samplePage.copy(
                pageWidth = 210.0,
                pageHeight = 297.0,
            )
        val textElem =
            PageElementModel(
                id = "elem_dim",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "A4 Format Page",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = pageWithCustomDimensions,
                elements = listOf(textElem),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.onNodeWithText("A4 Format Page").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersFooterWithBottomVSpacer() {
        val bottomVSpacer =
            PageElementModel(
                id = "elem_spacer_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "VSPACER",
                height = 30.0,
            )
        val footerElem =
            PageElementModel(
                id = "elem_footer",
                pageId = "page_1",
                sequence = 2L,
                elementType = "TEXT",
                textContent = "Dynamic Positioned Footer",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(bottomVSpacer, footerElem),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.onNodeWithText("Dynamic Positioned Footer").assertIsDisplayed()
    }

    @Test
    fun testParseTemplatePageSizeAndMargins() {
        val template =
            """
            ALBUM_TITLE ("My Album")
            ALBUM_PAGES_SIZE (210.0 297.0)
            ALBUM_PAGES_MARGINS (20.0 25.0 15.0 18.0)
            """.trimIndent()

        val dims = parseTemplatePageSize(template)
        assertNotNull(dims)
        assertEquals(210.0, dims.first)
        assertEquals(297.0, dims.second)

        val margins = parseTemplateMargins(template)
        assertNotNull(margins)
        assertEquals(20.0, margins[0]) // left
        assertEquals(25.0, margins[1]) // right
        assertEquals(15.0, margins[2]) // top
        assertEquals(18.0, margins[3]) // bottom
    }

    @Test
    fun testParseAlbumHeaderAndSpacingAndBorder() {
        val template =
            """
            ALBUM_PAGES_HEADER (TB 24 C "Canada")
            ALBUM_PAGES_HEADER_PAD (8.0)
            ALBUM_PAGES_SPACING (6.0 7.5)
            ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)
            """.trimIndent()

        val header = parseAlbumHeader(template)
        assertNotNull(header)
        assertEquals("Canada", header.text)
        assertEquals("TB", header.fontFamily)
        assertEquals(24.0, header.fontSizePt)
        assertEquals("C", header.alignment)
        assertEquals(8.0, header.padMm)

        val spacing = parseTemplateSpacing(template)
        assertNotNull(spacing)
        assertEquals(6.0, spacing.first)
        assertEquals(7.5, spacing.second)

        val hasBorder = parseHasBorder(template)
        assertTrue(hasBorder)
    }

    @Test
    fun testResolvePageLayoutPrecedence() {
        val template =
            """
            ALBUM_PAGES_SIZE (210.0 297.0)
            ALBUM_PAGES_MARGINS (25.0 25.0 15.0 15.0)
            ALBUM_PAGES_SPACING (6.0 8.0)
            ALBUM_PAGES_HEADER (TB 24 C "Canada")
            ALBUM_PAGES_HEADER_PAD (8.0)
            ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)
            """.trimIndent()

        // Page with page-level overrides (including rowSpacing and colSpacing)
        val pageWithOverrides =
            samplePage.copy(
                pageWidth = 220.0,
                pageHeight = 310.0,
                rowSpacing = 12.0,
                colSpacing = 14.0,
            )

        val layout = resolvePageLayout(samplePageSet, pageWithOverrides, template)
        // Page overrides should take precedence for width, height, vSpacing, and hSpacing
        assertEquals(220.0, layout.pageWidthMm)
        assertEquals(310.0, layout.pageHeightMm)
        assertEquals(12.0, layout.vSpacingMm)
        assertEquals(14.0, layout.hSpacingMm)
        // Margins come from template ALBUM_PAGES_MARGINS (left right top bottom)
        assertEquals(25.0, layout.leftMarginMm)
        assertEquals(25.0, layout.rightMarginMm)
        assertEquals(15.0, layout.topMarginMm)
        assertEquals(15.0, layout.bottomMarginMm)
        assertEquals("Canada", layout.albumHeader?.text)
        assertEquals(8.0, layout.albumHeader?.padMm)
        assertTrue(layout.hasBorder)

        // Without colSpacing override, falls back to template's horizontal spacing (6.0)
        val layoutWithoutColSpacing = resolvePageLayout(samplePageSet, pageWithOverrides.copy(colSpacing = null), template)
        assertEquals(6.0, layoutWithoutColSpacing.hSpacingMm)
    }

    @Test
    fun testPageVisualPreview_usesTemplateDimensionsWhenPageSetDimensionsNull() {
        val pageSetWithoutDims = samplePageSet.copy(pageWidth = null, pageHeight = null)
        val template =
            """
            ALBUM_PAGES_SIZE (297.0 210.0)
            ALBUM_PAGES_MARGINS (10.0 10.0 10.0 10.0)
            """.trimIndent()

        val textElem =
            PageElementModel(
                id = "elem_tpl_size",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "Template Defined Page Size",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = pageSetWithoutDims,
                page = samplePage.copy(pageWidth = null, pageHeight = null),
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                templateContent = template,
            )
        }

        composeTestRule.onNodeWithText("Template Defined Page Size").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersSingleLineFooterWithoutClipping() {
        val longSingleLineFooter = "Omnix Philatelic Archive • Comprehensive Series 1920-1925 • Page 1 of 12"
        val textElem =
            PageElementModel(
                id = "elem_single_line",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = longSingleLineFooter,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(textElem),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.onNodeWithText(longSingleLineFooter).assertIsDisplayed()
    }

    @Test
    fun testParseTemplateFooterFont_parsesPageTextAndAlbumFooter() {
        val pageTextTemplate =
            """
            PAGE_TEXT_CENTRE (HN 8.0 "{{ page.footer }}")
            """.trimIndent()
        val parsedPageText = parseTemplateFooterFont(pageTextTemplate)
        assertNotNull(parsedPageText)
        assertEquals("HN", parsedPageText.first)
        assertEquals(8.0, parsedPageText.second)

        val albumFooterTemplate =
            """
            ALBUM_PAGES_FOOTER (TI 9.5 C "Sample")
            """.trimIndent()
        val parsedAlbumFooter = parseTemplateFooterFont(albumFooterTemplate)
        assertNotNull(parsedAlbumFooter)
        assertEquals("TI", parsedAlbumFooter.first)
        assertEquals(9.5, parsedAlbumFooter.second)
    }

    @Test
    fun testResolvePreviewFontProperties_mapsAlbumEasyCodes() {
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("TB"))
        assertEquals(FontFamily.Serif, resolvePreviewFontFamily("TN"))
        assertEquals(FontFamily.SansSerif, resolvePreviewFontFamily("HN"))
        assertEquals(FontFamily.SansSerif, resolvePreviewFontFamily("HB"))
        assertEquals(FontFamily.Monospace, resolvePreviewFontFamily("CN"))

        assertEquals(FontWeight.Bold, resolvePreviewFontWeight("TB"))
        assertEquals(FontWeight.Bold, resolvePreviewFontWeight("HB"))
        assertEquals(FontWeight.Normal, resolvePreviewFontWeight("HN"))
        assertEquals(FontWeight.Normal, resolvePreviewFontWeight("TN"))

        assertEquals(FontStyle.Italic, resolvePreviewFontStyle("TI"))
        assertEquals(FontStyle.Italic, resolvePreviewFontStyle("HI"))
        assertEquals(FontStyle.Normal, resolvePreviewFontStyle("HN"))
        assertEquals(FontStyle.Normal, resolvePreviewFontStyle("TB"))
    }

    @Test
    fun testResolvePreviewLetterSpacing_returnsTighterKerningForSansSerif() {
        assertEquals((-0.02).em, resolvePreviewLetterSpacing("HN", isParagraph = true))
        assertEquals((-0.015).em, resolvePreviewLetterSpacing("HN", isParagraph = false))
        assertEquals((-0.015).em, resolvePreviewLetterSpacing("HB", isParagraph = false))
        assertEquals((-0.015).em, resolvePreviewLetterSpacing("HI", isParagraph = false))
        assertEquals(0.sp, resolvePreviewLetterSpacing("TB", isParagraph = true))
        assertEquals(0.sp, resolvePreviewLetterSpacing("TN", isParagraph = true))
        assertEquals(0.sp, resolvePreviewLetterSpacing("TN", isParagraph = false))
        assertEquals(0.sp, resolvePreviewLetterSpacing("CN", isParagraph = false))

        // Directly with resolved FontFamily
        assertEquals(0.sp, resolvePreviewLetterSpacing(FontFamily.Serif))
        assertEquals(0.sp, resolvePreviewLetterSpacing(FontFamily.Serif, isParagraph = true))
        assertEquals(0.sp, resolvePreviewLetterSpacing(FontFamily.Monospace))
        assertEquals((-0.015).em, resolvePreviewLetterSpacing(FontFamily.SansSerif))
        assertEquals((-0.02).em, resolvePreviewLetterSpacing(FontFamily.SansSerif, isParagraph = true))

        // Custom font resolution (e.g. CF1 mapping to Times New Roman)
        val customTimes = listOf(AlbumEasyCustomFont(alias = "CF1", fontName = "Times New Roman"))
        assertEquals(0.sp, resolvePreviewLetterSpacing("CF1", customFonts = customTimes))
        assertEquals(0.sp, resolvePreviewLetterSpacing("CF1", customFonts = customTimes, isParagraph = true))
        val customSans = listOf(AlbumEasyCustomFont(alias = "CF2", fontName = "Arial"))
        assertEquals((-0.02).em, resolvePreviewLetterSpacing("CF2", customFonts = customSans, isParagraph = true))
    }

    @Test
    fun testPageVisualPreview_renders114CharFooterAndAlbumHeaderAboveBorder() {
        val full114CharFooter =
            "Recess-printed (intaglio) by Waterlow & Sons on paper watermarked with the Royal Cypher (Imperial Crown over G VI R)."
        val template =
            """
            ALBUM_TITLE ("Great Britain")
            ALBUM_PAGES_SIZE (210.0 297.0)
            ALBUM_PAGES_MARGINS (20.0 20.0 20.0 20.0)
            ALBUM_PAGES_SPACING (5.0 5.0)
            ALBUM_PAGES_HEADER (TB 24 C "Great Britain")
            ALBUM_PAGES_HEADER_PAD (8)
            ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)
            """.trimIndent()

        val a4Page =
            samplePage.copy(
                pageWidth = 210.0,
                pageHeight = 297.0,
            )

        val headerElem =
            PageElementModel(
                id = "elem_hdr",
                pageId = a4Page.id,
                sequence = 1L,
                elementType = "TEXT",
                textContent = "High Value Definitives",
                fontSize = 14.0,
            )
        val subHeaderElem =
            PageElementModel(
                id = "elem_subhdr",
                pageId = a4Page.id,
                sequence = 2L,
                elementType = "TEXT",
                textContent = "'Arms' 1939 - 1948",
                fontSize = 12.0,
            )
        val introText =
            PageElementModel(
                id = "elem_intro",
                pageId = a4Page.id,
                sequence = 3L,
                elementType = "TEXT",
                textContent =
                    "Designed by Edmund Dulac (head) and George Kruger Gray (heraldic frames and arms), this series " +
                        "replaced the longstanding King George V \"Seahorses\" design.",
                textAlignment = "CENTER",
                fontFamily = "HN",
                fontSize = 10.0,
            )
        val footerElem =
            PageElementModel(
                id = "elem_ftr",
                pageId = a4Page.id,
                sequence = 4L,
                elementType = "TEXT",
                textContent = full114CharFooter,
                fontSize = 8.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet.copy(pageWidth = 210.0, pageHeight = 297.0),
                page = a4Page,
                elements = listOf(headerElem, subHeaderElem, introText, footerElem),
                itemDetails = emptyMap(),
                templateContent = template,
            )
        }

        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("High Value Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("'Arms' 1939 - 1948").assertIsDisplayed()
        composeTestRule.onNodeWithText(full114CharFooter).assertIsDisplayed()
    }

    @Test
    fun testParseAlbumHeaderWithEscapedQuotes() {
        val template =
            """
            ALBUM_PAGES_HEADER (TB 24.0 C "Great Britain \"Special\" Issue")
            ALBUM_PAGES_HEADER_PAD (8.5)
            """.trimIndent()

        val headerInfo = parseAlbumHeader(template)
        assertNotNull(headerInfo)
        assertEquals("Great Britain \"Special\" Issue", headerInfo.text)
        assertEquals("TB", headerInfo.fontFamily)
        assertEquals(24.0, headerInfo.fontSizePt)
        assertEquals("C", headerInfo.alignment)
        assertEquals(8.5, headerInfo.padMm)
    }

    @Test
    fun testPageVisualPreview_rendersParagraphModeWithJustification() {
        val paragraphText = "Issued between 1937 and 1939, this definitive series spans 14 values from ½d to 1s."
        val paragraphElem =
            PageElementModel(
                id = "elem_para_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "PARAGRAPH",
                textContent = paragraphText,
                textAlignment = "JUSTIFY",
                padding = 5.0,
                vspace = 10.0,
                rightPadding = 5.0,
                fontSize = 11.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(paragraphElem),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.onNodeWithText(paragraphText).assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_paragraphLineWrappingMatchesPdfMetrics() {
        val fullParagraph =
            "Issued to replace the brief 1936 Edward VIII series following the coronation of King George VI. The " +
                "effigy was sculpted in bas-relief by Edmund Dulac after Hugh Cecil’s photographic portrait. The " +
                "frames and lettering for the ½d to 6d values were designed by Eric Gill, incorporating the floral " +
                "emblems of the four home nations, while the 7d to 1s denominations were designed entirely by " +
                "Dulac. Printed by Harrison & Sons in photogravure on paper watermarked Multiple Royal Cypher " +
                "(GVI R and Crown). Replaced in 1941–1942 by the \"Pale Colours\" issue due to wartime ink " +
                "economies."

        val paragraphElem =
            PageElementModel(
                id = "elem_para_full",
                pageId = "page_1",
                sequence = 1L,
                elementType = "PARAGRAPH",
                textContent = fullParagraph,
                textAlignment = "JUSTIFY",
                padding = 0.0,
                vspace = 0.0,
                rightPadding = 0.0,
                fontSize = 10.0,
            )

        val template =
            """
            ALBUM_PAGES_SIZE (210.0 297.0)
            ALBUM_PAGES_MARGINS (20.0 20.0 20.0 20.0)
            ALBUM_PAGES_SPACING (5.0 5.0)
            ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)
            """.trimIndent()

        var capturedLayout: TextLayoutResult? = null

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet =
                    samplePageSet.copy(
                        pageWidth = 210.0,
                        pageHeight = 297.0,
                        leftMargin = 20.0,
                        rightMargin = 20.0,
                        horizontalSpacing = 5.0,
                    ),
                page = samplePage.copy(fontSize = 10.0),
                elements = listOf(paragraphElem),
                itemDetails = emptyMap(),
                templateContent = template,
                onParagraphTextLayout = { capturedLayout = it },
            )
        }

        val layout = capturedLayout ?: error("capturedLayout was null")
        // Verify it wraps into 7 lines exactly matching the AlbumEasy PDF
        assertEquals(7, layout.lineCount)

        // Verify each line matches the exact word boundaries of AlbumEasy PDF
        val line0 = fullParagraph.substring(layout.getLineStart(0), layout.getLineEnd(0)).trim()
        val line1 = fullParagraph.substring(layout.getLineStart(1), layout.getLineEnd(1)).trim()
        val line2 = fullParagraph.substring(layout.getLineStart(2), layout.getLineEnd(2)).trim()
        val line3 = fullParagraph.substring(layout.getLineStart(3), layout.getLineEnd(3)).trim()
        val line4 = fullParagraph.substring(layout.getLineStart(4), layout.getLineEnd(4)).trim()
        val line5 = fullParagraph.substring(layout.getLineStart(5), layout.getLineEnd(5)).trim()
        val line6 = fullParagraph.substring(layout.getLineStart(6), layout.getLineEnd(6)).trim()

        assertTrue(line0.endsWith("The"), "Line 0 should end with 'The', was: '$line0'")
        assertTrue(line1.endsWith("The"), "Line 1 should end with 'The', was: '$line1'")
        assertTrue(line2.endsWith("floral"), "Line 2 should end with 'floral', was: '$line2'")
        assertTrue(line3.endsWith("by"), "Line 3 should end with 'by', was: '$line3'")
        assertTrue(line4.endsWith("Cypher"), "Line 4 should end with 'Cypher', was: '$line4'")
        assertTrue(line5.endsWith("ink"), "Line 5 should end with 'ink', was: '$line5'")
        assertEquals("economies.", line6)
    }

    @Test
    fun testPageVisualPreview_displaysTextBelowStamps() {
        val stampItem =
            ReferenceItemModel(
                id = "ref_item_1",
                title = "King George VI 1d",
                catalogCode = "SG 462",
                issueYear = 1937L,
            )

        val itemElement =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_item_1",
                width = 30.0,
                height = 35.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet.copy(mountColor = "Black"),
                page = samplePage,
                elements = listOf(itemElement),
                itemDetails = mapOf("ref_item_1" to stampItem),
            )
        }

        composeTestRule.onNodeWithText("SG 462").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_displaysStampDetailsWithWhiteMountWhenNoImage() {
        val stampItem =
            ReferenceItemModel(
                id = "ref_item_1",
                title = "King George VI 1d",
                catalogCode = "SG 462",
                issueYear = 1937L,
            )

        val itemElement =
            PageElementModel(
                id = "elem_item_white",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_item_1",
                width = 30.0,
                height = 35.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet.copy(mountColor = "White"),
                page = samplePage,
                elements = listOf(itemElement),
                itemDetails = mapOf("ref_item_1" to stampItem),
            )
        }

        composeTestRule.onNodeWithText("SG 462").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_displaysStampDetailsWithClearMountWhenNoImage() {
        val stampItem =
            ReferenceItemModel(
                id = "ref_item_1",
                title = "King George VI 1d",
                catalogCode = "SG 462",
                issueYear = 1937L,
            )

        val itemElement =
            PageElementModel(
                id = "elem_item_clear",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_item_1",
                width = 30.0,
                height = 35.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet.copy(mountColor = "Clear"),
                page = samplePage,
                elements = listOf(itemElement),
                itemDetails = mapOf("ref_item_1" to stampItem),
            )
        }

        composeTestRule.onNodeWithText("SG 462").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_displaysImageCaptionBelow() {
        val imageElement =
            PageElementModel(
                id = "elem_img_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "IMAGE",
                imagePath = "db://image/wm_1",
                imageCaption = "Crown Watermark Type W1",
                width = 25.0,
                height = 25.0,
                showBorder = true,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet.copy(mountColor = "Clear"),
                page = samplePage,
                elements = listOf(imageElement),
                itemDetails = emptyMap(),
                onLoadImageBlob = { null },
            )
        }

        composeTestRule.onNodeWithText("Crown Watermark Type W1").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersFullPageFlowWithCorrectHeadingsAndParagraph() {
        val titleElem =
            PageElementModel(
                id = "elem_t",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "King George VI 1937-1952",
                fontSize = 20.0,
            )
        val subtitleElem =
            PageElementModel(
                id = "elem_st",
                pageId = "page_1",
                sequence = 2L,
                elementType = "TEXT",
                textContent = "Low Value Definitives 1937-39",
                fontSize = 14.0,
            )
        val vspaceElem =
            PageElementModel(
                id = "elem_vs",
                pageId = "page_1",
                sequence = 3L,
                elementType = "VSPACER",
                height = 10.0,
            )
        val descElem =
            PageElementModel(
                id = "elem_desc",
                pageId = "page_1",
                sequence = 4L,
                elementType = "TEXT",
                textContent = "Designed by Edmund Dulac (head) and Eric Gill (frame)",
                fontSize = 10.0,
            )
        val paraElem =
            PageElementModel(
                id = "elem_p",
                pageId = "page_1",
                sequence = 5L,
                elementType = "PARAGRAPH",
                textContent = "Issued to replace the brief 1936 Edward VIII series.",
                fontSize = 10.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(titleElem, subtitleElem, vspaceElem, descElem, paraElem),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.onNodeWithText("King George VI 1937-1952").assertIsDisplayed()
        composeTestRule.onNodeWithText("Low Value Definitives 1937-39").assertIsDisplayed()
        composeTestRule.onNodeWithText("Designed by Edmund Dulac (head) and Eric Gill (frame)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Issued to replace the brief 1936 Edward VIII series.").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersRowFollowingTextWithSpacingAndCaption() {
        val descElem =
            PageElementModel(
                id = "elem_desc",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "Designed by Edmund Dulac (head) and Eric Gill (frame)",
                fontSize = 10.0,
            )
        val stampItem =
            ReferenceItemModel(
                id = "ref_item_gb471",
                title = "1/2d Pale Green",
                catalogCode = "GB 471",
                issueYear = 1937L,
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_gb471",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_item_gb471",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(descElem, itemElem),
                itemDetails = mapOf("ref_item_gb471" to stampItem),
            )
        }

        composeTestRule.onNodeWithText("Designed by Edmund Dulac (head) and Eric Gill (frame)").assertIsDisplayed()
        composeTestRule.onNodeWithText("GB 471").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersContainer() {
        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = emptyList(),
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.onNodeWithTag("page_visual_preview").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_progressModeRendersMutedMountForMissingItem() {
        val missingStampItem =
            ReferenceItemModel(
                id = "ref_missing",
                title = "Missing 1d Red",
                catalogCode = "GB 100",
                issueYear = 1940L,
            )
        val itemElem =
            PageElementModel(
                id = "elem_missing",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_missing",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_missing" to missingStampItem),
                progressModeEnabled = true,
                itemOwnership = mapOf("ref_missing" to ItemOwnershipInfo(isOwned = false)),
            )
        }

        // Mount and text are rendered
        composeTestRule.onNodeWithText("GB 100").assertIsDisplayed()
        composeTestRule.onNodeWithText("1940").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_rendersSpecimenPhoto_whenProgressModeDisabled() {
        var requestedImageId: String? = null
        val ownedStampItem =
            ReferenceItemModel(
                id = "ref_owned_normal",
                title = "Owned Stamp",
                primaryImage = "db://image/catalog_img",
            )
        val itemElem =
            PageElementModel(
                id = "elem_owned_normal",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_owned_normal",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_owned_normal" to ownedStampItem),
                progressModeEnabled = false,
                showSpecimenPhotos = true,
                itemOwnership =
                    mapOf(
                        "ref_owned_normal" to
                            ItemOwnershipInfo(
                                isOwned = true,
                                specimenImageHash = "specimen_hash_normal",
                            ),
                    ),
                onLoadImageBlob = { id ->
                    requestedImageId = id
                    null
                },
            )
        }

        composeTestRule.waitForIdle()
        assertEquals("specimen_hash_normal", requestedImageId)
    }

    @Test
    fun testPageVisualPreview_rendersSpecimenPhoto_whenOwnedAndSpecimenAvailable() {
        var requestedImageId: String? = null
        val ownedStampItem =
            ReferenceItemModel(
                id = "ref_owned",
                title = "Owned Stamp",
                primaryImage = "db://image/catalog_img",
            )
        val itemElem =
            PageElementModel(
                id = "elem_owned",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_owned",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_owned" to ownedStampItem),
                progressModeEnabled = true,
                showSpecimenPhotos = true,
                itemOwnership =
                    mapOf(
                        "ref_owned" to
                            ItemOwnershipInfo(
                                isOwned = true,
                                specimenImageHash = "specimen_hash_xyz",
                            ),
                    ),
                onLoadImageBlob = { id ->
                    requestedImageId = id
                    null
                },
            )
        }

        composeTestRule.waitForIdle()
        assertEquals("specimen_hash_xyz", requestedImageId)
    }

    @Test
    fun testCreateMonochromeColorMatrix_normalizesIntensityAcrossColors() {
        val matrix = createMonochromeColorMatrix()
        val values = matrix.values

        val weightR = values[0]
        val weightG = values[1]
        val weightB = values[2]
        val offset = values[4]

        assertEquals(0.08f, weightR, 0.0001f)
        assertEquals(0.13f, weightG, 0.0001f)
        assertEquals(0.40f, weightB, 0.0001f)
        assertEquals(81f, offset, 0.001f)

        // Verify ink tone normalization across stamp colors:
        // Deep blue ink (e.g. GB 466, 2½d blue): RGB (25, 35, 80)
        val blueInkIntensity = weightR * 25f + weightG * 35f + weightB * 80f + offset
        // Brown ink (e.g. GB 464, 1½d brown): RGB (130, 70, 50)
        val brownInkIntensity = weightR * 130f + weightG * 70f + weightB * 50f + offset
        // Emerald green ink (e.g. GB 462, ½d green): RGB (45, 145, 45)
        val greenInkIntensity = weightR * 45f + weightG * 145f + weightB * 45f + offset
        // Scarlet red ink (e.g. GB 463, 1d red): RGB (210, 60, 60)
        val redInkIntensity = weightR * 210f + weightG * 60f + weightB * 60f + offset

        // Deep blue, brown, and green converge to within 2 units (~120)
        assertEquals(blueInkIntensity, brownInkIntensity, 2.0f)
        assertEquals(greenInkIntensity, brownInkIntensity, 2.0f)
        // Red is within 10 units (~129)
        assertEquals(redInkIntensity, brownInkIntensity, 10.0f)

        // Verify shadow lift: pitch black (0, 0, 0) maps to offset (81.0f) rather than pure black (0.0f),
        // preventing dark stamps (like ultramarine) from rendering as solid black blobs.
        val blackIntensity = offset
        assertEquals(81.0f, blackIntensity, 0.001f)
    }

    @Test
    fun testPageVisualPreview_doubleClickItem_triggersOnViewItemDetail() {
        var viewedRefId: String? = null
        val stampItem =
            ReferenceItemModel(
                id = "ref_target",
                title = "Target Stamp",
            )
        val itemElem =
            PageElementModel(
                id = "elem_target",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_target",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_target" to stampItem),
                onViewItemDetail = { viewedRefId = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_target").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_item_elem_target").performTouchInput { doubleClick() }
        assertEquals("ref_target", viewedRefId)
    }

    @Test
    fun testPageVisualPreview_doubleClickItemWithImage_triggersOnViewItemDetail() {
        var viewedRefId: String? = null
        val stampItem =
            ReferenceItemModel(
                id = "ref_with_img",
                title = "Stamp With Image",
                primaryImage = "db://image/img_1",
            )
        val itemElem =
            PageElementModel(
                id = "elem_with_img",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_with_img",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_with_img" to stampItem),
                onViewItemDetail = { viewedRefId = it },
                onLoadImageBlob = { ByteArray(10) },
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_with_img").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_item_elem_with_img").performTouchInput { doubleClick() }
        assertEquals("ref_with_img", viewedRefId)
    }

    @Test
    fun testPageVisualPreview_imageItem_doesNotTriggerOnViewItemDetail() {
        var viewedRefId: String? = null
        val imgElem =
            PageElementModel(
                id = "elem_img",
                pageId = "page_1",
                sequence = 1L,
                elementType = "IMAGE",
                referenceItemId = "ref_image_target",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(imgElem),
                itemDetails = emptyMap(),
                onViewItemDetail = { viewedRefId = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_image_elem_img").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_image_elem_img").performTouchInput { doubleClick() }
        assertNull(viewedRefId)
    }

    @Test
    fun testPageVisualPreview_dragAndDrop_reordersItems() {
        var reorderedFrom: Int? = null
        var reorderedTo: Int? = null

        val elem1 =
            PageElementModel(
                id = "elem_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )
        val elem2 =
            PageElementModel(
                id = "elem_2",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_2",
                width = 25.0,
                height = 30.0,
            )

        val item1 = ReferenceItemModel(id = "ref_1", title = "Stamp 1")
        val item2 = ReferenceItemModel(id = "ref_2", title = "Stamp 2")

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(elem1, elem2),
                itemDetails = mapOf("ref_1" to item1, "ref_2" to item2),
                onReorder = { from, to ->
                    reorderedFrom = from
                    reorderedTo = to
                },
            )
        }

        val node1 = composeTestRule.onNodeWithTag("preview_item_elem_1")
        val node2 = composeTestRule.onNodeWithTag("preview_item_elem_2")
        node1.assertIsDisplayed()
        node2.assertIsDisplayed()

        val bounds1 = node1.fetchSemanticsNode().boundsInRoot
        val bounds2 = node2.fetchSemanticsNode().boundsInRoot
        val delta = bounds2.center - bounds1.center

        node1.performTouchInput {
            down(center)
            moveTo(center + delta)
            up()
        }

        assertEquals(0, reorderedFrom)
        assertEquals(1, reorderedTo)
    }

    @Test
    fun testPageVisualPreview_doubleClick_withReorderEnabled_triggersOnViewItemDetail() {
        var viewedRefId: String? = null
        var reordered = false

        val elem1 =
            PageElementModel(
                id = "elem_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )
        val item1 = ReferenceItemModel(id = "ref_1", title = "Stamp 1")

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(elem1),
                itemDetails = mapOf("ref_1" to item1),
                onViewItemDetail = { viewedRefId = it },
                onReorder = { _, _ -> reordered = true },
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_item_elem_1").performTouchInput { doubleClick() }

        assertEquals("ref_1", viewedRefId)
        assertEquals(false, reordered)
    }

    @Test
    fun testFindInsertionSlot_resolvesSlotsCorrectly() {
        val slots =
            listOf(
                VisualPreviewSlot(desiredInsertIndexInElements = 0, indicatorXMm = 5.0, indicatorYMm = 20.0, indicatorHeightMm = 30.0),
                VisualPreviewSlot(desiredInsertIndexInElements = 1, indicatorXMm = 40.0, indicatorYMm = 20.0, indicatorHeightMm = 30.0),
                VisualPreviewSlot(desiredInsertIndexInElements = 2, indicatorXMm = 75.0, indicatorYMm = 20.0, indicatorHeightMm = 30.0),
            )
        val rowInfo =
            VisualPreviewRowInfo(
                yMm = 20.0,
                heightMm = 30.0,
                elementCentersX = listOf(22.5, 57.5),
                slots = slots,
            )

        // Pointer to the left of the first item center
        val slotLeft = findInsertionSlot(10.0, 30.0, listOf(rowInfo))
        assertEquals(0, slotLeft?.desiredInsertIndexInElements)

        // Pointer in the gap between first and second items
        val slotMiddle = findInsertionSlot(40.0, 30.0, listOf(rowInfo))
        assertEquals(1, slotMiddle?.desiredInsertIndexInElements)

        // Pointer to the right of the second item center
        val slotRight = findInsertionSlot(70.0, 30.0, listOf(rowInfo))
        assertEquals(2, slotRight?.desiredInsertIndexInElements)
    }

    @Test
    fun testPageVisualPreview_dragIntoGap_showsInsertionIndicatorAndReorders() {
        var reorderedFrom: Int? = null
        var reorderedTo: Int? = null

        val elem1 =
            PageElementModel(
                id = "elem_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )
        val elem2 =
            PageElementModel(
                id = "elem_2",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_2",
                width = 25.0,
                height = 30.0,
            )

        val item1 = ReferenceItemModel(id = "ref_1", title = "Stamp 1")
        val item2 = ReferenceItemModel(id = "ref_2", title = "Stamp 2")

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(elem1, elem2),
                itemDetails = mapOf("ref_1" to item1, "ref_2" to item2),
                onReorder = { from, to ->
                    reorderedFrom = from
                    reorderedTo = to
                },
            )
        }

        val node1 = composeTestRule.onNodeWithTag("preview_item_elem_1")
        val node2 = composeTestRule.onNodeWithTag("preview_item_elem_2")
        val bounds1 = node1.fetchSemanticsNode().boundsInRoot
        val bounds2 = node2.fetchSemanticsNode().boundsInRoot
        val delta = bounds2.center - bounds1.center

        node1.performTouchInput {
            down(center)
            moveTo(center + delta)
        }

        // Verify insertion indicator appears during drag
        composeTestRule.onNodeWithTag("preview_insertion_indicator").assertIsDisplayed()

        node1.performTouchInput {
            up()
        }

        assertEquals(0, reorderedFrom)
        assertEquals(1, reorderedTo)
    }

    @Test
    fun testFindRowInsertionSlot_resolvesSlotsCorrectly() {
        val slots =
            listOf(
                VisualPreviewRowSlot(desiredInsertIndexInElements = 0, indicatorYMm = 1.0),
                VisualPreviewRowSlot(desiredInsertIndexInElements = 2, indicatorYMm = 35.0),
                VisualPreviewRowSlot(desiredInsertIndexInElements = 4, indicatorYMm = 70.0),
            )
        val rowCentersY = listOf(20.0, 55.0)

        // Pointer above first row center (y < 20.0) -> Slot 0
        val slotAbove = findRowInsertionSlot(10.0, slots, rowCentersY)
        assertEquals(0, slotAbove?.desiredInsertIndexInElements)

        // Pointer between first row center and second row center (20.0 <= y < 55.0) -> Slot 1
        val slotBetween = findRowInsertionSlot(40.0, slots, rowCentersY)
        assertEquals(2, slotBetween?.desiredInsertIndexInElements)

        // Pointer below second row center (y >= 55.0) -> Slot 2
        val slotBelow = findRowInsertionSlot(80.0, slots, rowCentersY)
        assertEquals(4, slotBelow?.desiredInsertIndexInElements)
    }

    @Test
    fun testPageVisualPreview_dragImage_showsInsertionIndicatorAndReorders() {
        var reorderedFrom: Int? = null
        var reorderedTo: Int? = null

        val elemItem =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )
        val elemImage =
            PageElementModel(
                id = "elem_img_1",
                pageId = "page_1",
                sequence = 2L,
                elementType = "IMAGE",
                imagePath = "db://image/crest_img",
                width = 25.0,
                height = 30.0,
            )

        val item1 = ReferenceItemModel(id = "ref_1", title = "Stamp 1")

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(elemItem, elemImage),
                itemDetails = mapOf("ref_1" to item1),
                onLoadImageBlob = { null },
                onReorder = { from, to ->
                    reorderedFrom = from
                    reorderedTo = to
                },
            )
        }

        val itemNode = composeTestRule.onNodeWithTag("preview_item_elem_item_1")
        val imageNode = composeTestRule.onNodeWithTag("preview_image_elem_img_1")
        val boundsItem = itemNode.fetchSemanticsNode().boundsInRoot
        val boundsImage = imageNode.fetchSemanticsNode().boundsInRoot
        val delta = boundsItem.center - boundsImage.center

        imageNode.performTouchInput {
            down(center)
            moveTo(center + delta)
        }

        composeTestRule.onNodeWithTag("preview_insertion_indicator").assertIsDisplayed()

        imageNode.performTouchInput {
            up()
        }

        assertEquals(1, reorderedFrom)
        assertEquals(0, reorderedTo)
    }

    @Test
    fun testPageVisualPreview_dragParagraphRow_showsRowInsertionIndicatorAndReorders() {
        var reorderedFrom: Int? = null
        var reorderedTo: Int? = null

        val elemPara =
            PageElementModel(
                id = "elem_para_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "PARAGRAPH",
                textContent = "This is a detailed paragraph about the page collection.",
                fontSize = 10.0,
            )
        val elemItem =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )

        val item1 = ReferenceItemModel(id = "ref_1", title = "Stamp 1")

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(elemPara, elemItem),
                itemDetails = mapOf("ref_1" to item1),
                onReorder = { from, to ->
                    reorderedFrom = from
                    reorderedTo = to
                },
            )
        }

        val paraNode = composeTestRule.onNodeWithTag("preview_paragraph_elem_para_1")
        val itemNode = composeTestRule.onNodeWithTag("preview_item_elem_item_1")
        val boundsPara = paraNode.fetchSemanticsNode().boundsInRoot
        val boundsItem = itemNode.fetchSemanticsNode().boundsInRoot
        val delta = boundsItem.center - boundsPara.center

        paraNode.performTouchInput {
            down(center)
            moveTo(center + delta)
        }

        composeTestRule.onNodeWithTag("preview_row_insertion_indicator").assertIsDisplayed()

        paraNode.performTouchInput {
            up()
        }

        assertEquals(0, reorderedFrom)
        assertEquals(1, reorderedTo)
    }

    @Test
    fun testFindNewRowSlot_resolvesTopMiddleAndBottomSlotsCorrectly() {
        val rowLayouts =
            listOf(
                VisualPreviewRowLayoutInfo(yMm = 20.0, heightMm = 30.0, firstElementIndexInElements = 0, lastElementIndexInElements = 1),
                VisualPreviewRowLayoutInfo(yMm = 60.0, heightMm = 30.0, firstElementIndexInElements = 2, lastElementIndexInElements = 3),
            )

        // Above first row center (y < 35.0) -> targetRowIndex = 0
        val slotAbove = findNewRowSlot(15.0, rowLayouts, usableHeight = 200.0)
        assertEquals(0, slotAbove?.targetRowIndex)

        // Between first and second row centers (35.0 <= y < 75.0) -> targetRowIndex = 1
        val slotBetween = findNewRowSlot(55.0, rowLayouts, usableHeight = 200.0)
        assertEquals(1, slotBetween?.targetRowIndex)

        // Below second row center (y >= 75.0) -> targetRowIndex = 2
        val slotBelow = findNewRowSlot(90.0, rowLayouts, usableHeight = 200.0)
        assertEquals(2, slotBelow?.targetRowIndex)
    }

    @Test
    fun testPageVisualPreview_dragItemIntoVerticalGap_showsNewRowIndicatorAndCallsOnMoveToNewRow() {
        var movedElementId: String? = null
        var movedTargetRow: Int? = null

        val elem1 =
            PageElementModel(
                id = "elem_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )
        val elem2 =
            PageElementModel(
                id = "elem_2",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_2",
                width = 25.0,
                height = 30.0,
            )

        val item1 = ReferenceItemModel(id = "ref_1", title = "Stamp 1")
        val item2 = ReferenceItemModel(id = "ref_2", title = "Stamp 2")

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(elem1, elem2),
                itemDetails = mapOf("ref_1" to item1, "ref_2" to item2),
                onMoveToNewRow = { elemId, targetRow ->
                    movedElementId = elemId
                    movedTargetRow = targetRow
                },
            )
        }

        val node2 = composeTestRule.onNodeWithTag("preview_item_elem_2")
        val bounds2 = node2.fetchSemanticsNode().boundsInRoot

        // Drag downwards below the row
        node2.performTouchInput {
            down(center)
            moveTo(center + androidx.compose.ui.geometry.Offset(0f, bounds2.height * 2f))
        }

        // Horizontal new row indicator should appear
        composeTestRule.onNodeWithTag("preview_new_row_indicator").assertIsDisplayed()

        node2.performTouchInput {
            up()
        }

        assertEquals("elem_2", movedElementId)
        assertEquals(1, movedTargetRow)
    }

    @Test
    fun testPageVisualPreview_doubleClickText_triggersOnEdit() {
        var editedElement: PageElementModel? = null
        val textElem =
            PageElementModel(
                id = "elem_text_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "TEXT",
                textContent = "Sample Title Text",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_text_elem_text_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_text_elem_text_1").performTouchInput { doubleClick() }
        assertEquals("elem_text_1", editedElement?.id)
        assertEquals("Sample Title Text", editedElement?.textContent)
    }

    @Test
    fun testPageVisualPreview_doubleClickParagraph_triggersOnEdit() {
        var editedElement: PageElementModel? = null
        val paraElem =
            PageElementModel(
                id = "elem_para_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "PARAGRAPH",
                textContent = "Sample paragraph content describing items.",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(paraElem),
                itemDetails = emptyMap(),
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_paragraph_elem_para_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_paragraph_elem_para_1").performTouchInput { doubleClick() }
        assertEquals("elem_para_1", editedElement?.id)
        assertEquals("Sample paragraph content describing items.", editedElement?.textContent)
    }

    @Test
    fun testPageVisualPreview_doubleClickImage_triggersOnEdit() {
        var editedElement: PageElementModel? = null
        val imgElem =
            PageElementModel(
                id = "elem_img_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "IMAGE",
                imagePath = "db://image/stamp_1",
                imageCaption = "Stamp Caption",
                width = 30.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(imgElem),
                itemDetails = emptyMap(),
                onLoadImageBlob = { null },
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_image_elem_img_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_image_elem_img_1").performTouchInput { doubleClick() }
        assertEquals("elem_img_1", editedElement?.id)
        assertEquals("Stamp Caption", editedElement?.imageCaption)
    }

    @Test
    fun testPageVisualPreview_doubleClickImageCaption_triggersOnEdit() {
        var editedElement: PageElementModel? = null
        val imgElem =
            PageElementModel(
                id = "elem_img_caption",
                pageId = "page_1",
                sequence = 1L,
                elementType = "IMAGE",
                imagePath = "db://image/stamp_2",
                imageCaption = "Clickable Caption",
                width = 30.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(imgElem),
                itemDetails = emptyMap(),
                onLoadImageBlob = { null },
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithText("Clickable Caption").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clickable Caption").performTouchInput { doubleClick() }
        assertEquals("elem_img_caption", editedElement?.id)
    }

    @Test
    fun testPageVisualPreview_layoutIndicators_hiddenWhenDisabled() {
        val spacerElem =
            PageElementModel(
                id = "elem_spacer_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "SPACER",
                width = 15.0,
            )
        val vspacerElem =
            PageElementModel(
                id = "elem_vspacer_1",
                pageId = "page_1",
                sequence = 2L,
                elementType = "VSPACER",
                height = 20.0,
            )
        val lbElem =
            PageElementModel(
                id = "elem_lb_1",
                pageId = "page_1",
                sequence = 3L,
                elementType = "LINE_BREAK",
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 4L,
                elementType = "ITEM",
                width = 25.0,
                height = 25.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(spacerElem, vspacerElem, lbElem, itemElem),
                itemDetails = emptyMap(),
                showLayoutIndicators = false,
            )
        }

        composeTestRule.onNodeWithTag("preview_spacer_elem_spacer_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("preview_vspacer_elem_vspacer_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("preview_linebreak_elem_lb_1").assertDoesNotExist()
    }

    @Test
    fun testPageVisualPreview_spacerIndicator_displayedAndClickableWhenEnabled() {
        var editedElement: PageElementModel? = null
        val spacerElem =
            PageElementModel(
                id = "elem_spacer_test",
                pageId = "page_1",
                sequence = 1L,
                elementType = "SPACER",
                width = 15.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(spacerElem),
                itemDetails = emptyMap(),
                showLayoutIndicators = true,
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_spacer_elem_spacer_test").assertIsDisplayed().performClick()
        assertNull(editedElement)
        composeTestRule.onNodeWithTag("preview_spacer_elem_spacer_test").performTouchInput { doubleClick() }
        assertEquals("elem_spacer_test", editedElement?.id)
        assertEquals(15.0, editedElement?.width)
    }

    @Test
    fun testPageVisualPreview_vspacerIndicator_displayedAndClickableWhenEnabled() {
        var editedElement: PageElementModel? = null
        val vspacerElem =
            PageElementModel(
                id = "elem_vspacer_test",
                pageId = "page_1",
                sequence = 1L,
                elementType = "VSPACER",
                height = 25.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(vspacerElem),
                itemDetails = emptyMap(),
                showLayoutIndicators = true,
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_vspacer_elem_vspacer_test").assertIsDisplayed().performClick()
        assertNull(editedElement)
        composeTestRule.onNodeWithTag("preview_vspacer_elem_vspacer_test").performTouchInput { doubleClick() }
        assertEquals("elem_vspacer_test", editedElement?.id)
        assertEquals(25.0, editedElement?.height)
    }

    @Test
    fun testPageVisualPreview_lineBreakIndicator_displayedAndClickableWhenEnabled() {
        var editedElement: PageElementModel? = null
        val lbElem =
            PageElementModel(
                id = "elem_lb_test",
                pageId = "page_1",
                sequence = 1L,
                elementType = "LINE_BREAK",
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_test",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                width = 30.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(lbElem, itemElem),
                itemDetails = emptyMap(),
                showLayoutIndicators = true,
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_linebreak_elem_lb_test").assertIsDisplayed().performClick()
        assertNull(editedElement)
        composeTestRule.onNodeWithTag("preview_linebreak_elem_lb_test").performTouchInput { doubleClick() }
        assertEquals("elem_lb_test", editedElement?.id)
    }

    @Test
    fun testPageVisualPreview_dragVSpacerIndicator_showsRowInsertionIndicatorAndReorders() {
        var reorderedFrom: Int? = null
        var reorderedTo: Int? = null

        val vspacerElem =
            PageElementModel(
                id = "elem_vspacer_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "VSPACER",
                height = 20.0,
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(vspacerElem, itemElem),
                itemDetails = mapOf("ref_1" to ReferenceItemModel(id = "ref_1", title = "Stamp 1")),
                showLayoutIndicators = true,
                onReorder = { from, to ->
                    reorderedFrom = from
                    reorderedTo = to
                },
            )
        }

        val vspacerNode = composeTestRule.onNodeWithTag("preview_vspacer_elem_vspacer_1")
        val itemNode = composeTestRule.onNodeWithTag("preview_item_elem_item_1")
        val boundsVSpacer = vspacerNode.fetchSemanticsNode().boundsInRoot
        val boundsItem = itemNode.fetchSemanticsNode().boundsInRoot
        val delta = boundsItem.center - boundsVSpacer.center

        vspacerNode.performTouchInput {
            down(center)
            moveTo(center + delta)
        }

        composeTestRule.onNodeWithTag("preview_row_insertion_indicator").assertIsDisplayed()

        vspacerNode.performTouchInput {
            up()
        }

        assertEquals(0, reorderedFrom)
        assertEquals(1, reorderedTo)
    }

    @Test
    fun testPageVisualPreview_dragLineBreakIndicator_showsRowInsertionIndicatorAndReorders() {
        var reorderedFrom: Int? = null
        var reorderedTo: Int? = null

        val lbElem =
            PageElementModel(
                id = "elem_lb_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "LINE_BREAK",
            )
        val itemElem =
            PageElementModel(
                id = "elem_item_1",
                pageId = "page_1",
                sequence = 2L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                width = 25.0,
                height = 30.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(lbElem, itemElem),
                itemDetails = mapOf("ref_1" to ReferenceItemModel(id = "ref_1", title = "Stamp 1")),
                showLayoutIndicators = true,
                onReorder = { from, to ->
                    reorderedFrom = from
                    reorderedTo = to
                },
            )
        }

        val lbNode = composeTestRule.onNodeWithTag("preview_linebreak_elem_lb_1")
        val itemNode = composeTestRule.onNodeWithTag("preview_item_elem_item_1")
        val boundsLb = lbNode.fetchSemanticsNode().boundsInRoot
        val boundsItem = itemNode.fetchSemanticsNode().boundsInRoot
        val delta = boundsItem.center - boundsLb.center

        lbNode.performTouchInput {
            down(center)
            moveTo(center + delta)
        }

        composeTestRule.onNodeWithTag("preview_row_insertion_indicator").assertIsDisplayed()

        lbNode.performTouchInput {
            up()
        }

        assertEquals(0, reorderedFrom)
        assertEquals(1, reorderedTo)
    }

    @Test
    fun testPageVisualPreview_singleClickElement_triggersOnSelectElement() {
        var selectedId: String? = null
        val itemElem =
            PageElementModel(
                id = "elem_click_sel",
                pageId = "page_1",
                sequence = 1L,
                elementType = org.edranor.omnix.feature.reports.domain.PageElementType.ITEM,
                referenceItemId = "ref_1",
                width = 30.0,
                height = 40.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_1" to ReferenceItemModel(id = "ref_1", title = "Stamp 1")),
                selectedElementId = null,
                onSelectElement = { selectedId = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_click_sel").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("elem_click_sel", selectedId)
    }

    @Test
    fun testPageVisualPreview_whenZoomIsSet_rendersAndSupportsPanning() {
        val itemElem =
            PageElementModel(
                id = "elem_zoom_pan",
                pageId = "page_1",
                sequence = 1L,
                elementType = org.edranor.omnix.feature.reports.domain.PageElementType.ITEM,
                referenceItemId = "ref_1",
                width = 30.0,
                height = 40.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_1" to ReferenceItemModel(id = "ref_1", title = "Stamp 1")),
                zoomScale = 1.5f,
            )
        }

        composeTestRule.onNodeWithTag("page_visual_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("page_visual_preview").performTouchInput {
            swipeLeft()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun testPageVisualPreview_singleClickCatalogItemImage_triggersOnSelectElement() {
        var selectedId: String? = null
        val itemElem =
            PageElementModel(
                id = "elem_img_click_sel",
                pageId = "page_1",
                sequence = 1L,
                elementType = org.edranor.omnix.feature.reports.domain.PageElementType.ITEM,
                referenceItemId = "ref_img_1",
                width = 30.0,
                height = 40.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails =
                    mapOf(
                        "ref_img_1" to
                            ReferenceItemModel(
                                id = "ref_img_1",
                                title = "Stamp With Image",
                                primaryImage = "db://image/stamp_img",
                            ),
                    ),
                onLoadImageBlob = { null },
                onSelectElement = { selectedId = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_img_click_sel").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("elem_img_click_sel", selectedId)
    }

    @Test
    fun testPageVisualPreview_singleClickOnSelectedElement_triggersOnEdit() {
        var editedElement: PageElementModel? = null
        val textElem =
            PageElementModel(
                id = "elem_txt_sel_edit",
                pageId = "page_1",
                sequence = 1L,
                elementType = org.edranor.omnix.feature.reports.domain.PageElementType.TEXT,
                textContent = "Selected Text",
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(textElem),
                itemDetails = emptyMap(),
                selectedElementId = "elem_txt_sel_edit",
                onEdit = { editedElement = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_text_elem_txt_sel_edit").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("elem_txt_sel_edit", editedElement?.id)
    }

    @Test
    fun testPageVisualPreview_singleClickOnSelectedCatalogItemImage_triggersOnViewItemDetail() {
        var viewedItemId: String? = null
        val itemElem =
            PageElementModel(
                id = "elem_item_sel_edit",
                pageId = "page_1",
                sequence = 1L,
                elementType = org.edranor.omnix.feature.reports.domain.PageElementType.ITEM,
                referenceItemId = "ref_img_1",
                width = 30.0,
                height = 40.0,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails =
                    mapOf(
                        "ref_img_1" to
                            ReferenceItemModel(
                                id = "ref_img_1",
                                title = "Stamp With Image",
                                primaryImage = "db://image/stamp_img",
                            ),
                    ),
                onLoadImageBlob = { null },
                selectedElementId = "elem_item_sel_edit",
                onViewItemDetail = { viewedItemId = it },
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_item_sel_edit").performTouchInput { click() }
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
        assertEquals("ref_img_1", viewedItemId)
    }

    @Test
    fun testResolvePageLayout_pageTitle_hierarchyAndOverrides() {
        val pageSet = samplePageSet.copy(title = "Default Set Title")

        // 1. Inherit page set title
        val pageDefault = samplePage.copy(title = null)
        val layout1 = resolvePageLayout(pageSet, pageDefault, null)
        assertNotNull(layout1.pageTitle)
        assertEquals("Default Set Title", layout1.pageTitle.text)

        // 2. Page override takes precedence
        val pageOverride = samplePage.copy(title = "Page Custom Title")
        val layout2 = resolvePageLayout(pageSet, pageOverride, null)
        assertNotNull(layout2.pageTitle)
        assertEquals("Page Custom Title", layout2.pageTitle.text)

        // 3. Blank page override suppresses title
        val pageSuppressed = samplePage.copy(title = "")
        val layout3 = resolvePageLayout(pageSet, pageSuppressed, null)
        assertNull(layout3.pageTitle)

        // 4. Template ALBUM_PAGES_TITLE when set title is null
        val pageSetNoTitle = samplePageSet.copy(title = null)
        val template = "ALBUM_PAGES_TITLE (TB 18.0 \"Template Title\" 4.0)"
        val layout4 = resolvePageLayout(pageSetNoTitle, pageDefault, template)
        assertNotNull(layout4.pageTitle)
        assertEquals("Template Title", layout4.pageTitle.text)
        assertEquals(4.0, layout4.pageTitle.padMm)
        assertEquals(6.0, layout4.pageTitle.topPadMm)

        // 5. Template DSL with explicit top_offset
        val dslTemplate = "default_title \"DSL Title\", top_offset=8.5, offset=4.0"
        val layout5 = resolvePageLayout(pageSetNoTitle, pageDefault, dslTemplate)
        assertNotNull(layout5.pageTitle)
        assertEquals("DSL Title", layout5.pageTitle.text)
        assertEquals(4.0, layout5.pageTitle.padMm)
        assertEquals(8.5, layout5.pageTitle.topPadMm)
    }

    @Test
    fun testPageVisualPreview_rendersPageTitleInsideBorder() {
        val pageSet = samplePageSet.copy(title = "Inside Border Set Title")
        val page = samplePage.copy(title = null)

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = pageSet,
                page = page,
                elements = emptyList(),
                itemDetails = emptyMap(),
                onLoadImageBlob = { null },
            )
        }

        composeTestRule.onNodeWithText("Inside Border Set Title").assertIsDisplayed()
    }

    @Test
    fun testResolvePageLayout_pageTitle_fontAndFontSizeHierarchyAndOverrides() {
        val pageSet =
            samplePageSet.copy(
                title = "Set Title",
                titleFont = "TR",
                titleFontSize = 22.0,
            )

        // 1. Inherit page set title font and size
        val pageDefault = samplePage.copy(title = null, titleFontFamily = null, titleFontSize = null)
        val layout1 = resolvePageLayout(pageSet, pageDefault, null)
        assertNotNull(layout1.pageTitle)
        assertEquals("Set Title", layout1.pageTitle.text)
        assertEquals("TR", layout1.pageTitle.fontFamily)
        assertEquals(22.0, layout1.pageTitle.fontSizePt)

        // 2. Page overrides font and size
        val pageOverride =
            samplePage.copy(
                title = "Page Title",
                titleFontFamily = "HN",
                titleFontSize = 16.0,
            )
        val layout2 = resolvePageLayout(pageSet, pageOverride, null)
        assertNotNull(layout2.pageTitle)
        assertEquals("Page Title", layout2.pageTitle.text)
        assertEquals("HN", layout2.pageTitle.fontFamily)
        assertEquals(16.0, layout2.pageTitle.fontSizePt)

        // 3. Page overrides size only, inherits font from page set
        val pageOverrideSizeOnly =
            samplePage.copy(
                title = "Page Title",
                titleFontFamily = null,
                titleFontSize = 14.0,
            )
        val layout3 = resolvePageLayout(pageSet, pageOverrideSizeOnly, null)
        assertNotNull(layout3.pageTitle)
        assertEquals("Page Title", layout3.pageTitle.text)
        assertEquals("TR", layout3.pageTitle.fontFamily)
        assertEquals(14.0, layout3.pageTitle.fontSizePt)
    }

    @Test
    fun testPageVisualPreview_serifParagraphLineWrappingMatchesPdfMetrics() {
        val kgviParagraph =
            "Following the accession of King George VI, the Post Office released its first definitive series on 10 May 1937, just " +
                "ahead of the Coronation. Designed collaboratively, the stamps pair a bas-relief portrait by Edmund Dulac with " +
                "typography and national floral emblems by Eric Gill."

        val paragraphElem =
            PageElementModel(
                id = "elem_para_serif",
                pageId = "page_1",
                sequence = 1L,
                elementType = "PARAGRAPH",
                textContent = kgviParagraph,
                textAlignment = "JUSTIFY",
                fontFamily = "TN",
                padding = 0.0,
                vspace = 0.0,
                rightPadding = 0.0,
                fontSize = 10.0,
            )

        val template =
            """
            ALBUM_PAGES_SIZE (210.0 297.0)
            ALBUM_PAGES_MARGINS (20.0 12.0 12.0 12.0)
            ALBUM_PAGES_SPACING (5.0 5.0)
            ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)
            """.trimIndent()

        var capturedLayout: TextLayoutResult? = null

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet =
                    samplePageSet.copy(
                        pageWidth = 210.0,
                        pageHeight = 297.0,
                        leftMargin = 20.0,
                        rightMargin = 12.0,
                        horizontalSpacing = 5.0,
                    ),
                page = samplePage.copy(fontFamily = "TN", fontSize = 10.0),
                elements = listOf(paragraphElem),
                itemDetails = emptyMap(),
                templateContent = template,
                onParagraphTextLayout = { capturedLayout = it },
            )
        }

        val astFont =
            org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec(
                family = "TN",
                sizePt = 10.0,
            )
        val expectedLines1 =
            org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator.wrapTextToLines(
                text = kgviParagraph,
                maxWidthMm = 164.8,
                font = astFont,
            )
        assertEquals(3, expectedLines1.size, "PDF layout calculator should wrap paragraph 1 into 3 lines")

        val layout1 = capturedLayout ?: error("capturedLayout was null")
        assertEquals(3, layout1.lineCount, "First Serif 10pt paragraph should wrap into 3 lines matching PDF Times Roman")
        val renderedText1 = layout1.layoutInput.text.text
        val p1Line0 = renderedText1.substring(layout1.getLineStart(0), layout1.getLineEnd(0)).trim()
        val p1Line1 = renderedText1.substring(layout1.getLineStart(1), layout1.getLineEnd(1)).trim()
        val p1Line2 = renderedText1.substring(layout1.getLineStart(2), layout1.getLineEnd(2)).trim()
        assertTrue(p1Line0.endsWith("just"), "Paragraph 1 line 0 should end with 'just', was: '$p1Line0'")
        assertTrue(p1Line1.endsWith("with"), "Paragraph 1 line 1 should end with 'with', was: '$p1Line1'")
        assertEquals("typography and national floral emblems by Eric Gill.", p1Line2)
        assertEquals(expectedLines1[0], p1Line0)
        assertEquals(expectedLines1[1], p1Line1)
        assertEquals(expectedLines1[2], p1Line2)

        val kgviParagraph2 =
            "Printed in photogravure by Harrison & Sons on paper watermarked with the Multiple Crown and 'GvIR' Cypher " +
                "(comb perf 14¾ × 14). Collectors designate this 1937 group as the original \"Dark Colours\" prior to wartime ink " +
                "pigment changes."
        val expectedLines2 =
            org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator.wrapTextToLines(
                text = kgviParagraph2,
                maxWidthMm = 164.8,
                font = astFont,
            )
        assertEquals(3, expectedLines2.size, "PDF layout calculator should wrap paragraph 2 into 3 lines")

        val paragraphElem2 = paragraphElem.copy(id = "elem_para_serif_2", textContent = kgviParagraph2)
        var capturedLayout2: TextLayoutResult? = null

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet =
                    samplePageSet.copy(
                        pageWidth = 210.0,
                        pageHeight = 297.0,
                        leftMargin = 20.0,
                        rightMargin = 12.0,
                        horizontalSpacing = 5.0,
                    ),
                page = samplePage.copy(fontFamily = "TN", fontSize = 10.0),
                elements = listOf(paragraphElem2),
                itemDetails = emptyMap(),
                templateContent = template,
                onParagraphTextLayout = { capturedLayout2 = it },
            )
        }

        val layout2 = capturedLayout2 ?: error("capturedLayout2 was null")
        assertEquals(3, layout2.lineCount, "Second Serif 10pt paragraph should wrap into 3 lines matching PDF Times Roman")
        val renderedText2 = layout2.layoutInput.text.text
        val p2Line0 = renderedText2.substring(layout2.getLineStart(0), layout2.getLineEnd(0)).trim()
        val p2Line1 = renderedText2.substring(layout2.getLineStart(1), layout2.getLineEnd(1)).trim()
        val p2Line2 = renderedText2.substring(layout2.getLineStart(2), layout2.getLineEnd(2)).trim()
        assertTrue(p2Line0.endsWith("Cypher"), "Paragraph 2 line 0 should end with 'Cypher', was: '$p2Line0'")
        assertTrue(p2Line1.endsWith("ink"), "Paragraph 2 line 1 should end with 'ink', was: '$p2Line1'")
        assertEquals("pigment changes.", p2Line2)
        assertEquals(expectedLines2[0], p2Line0)
        assertEquals(expectedLines2[1], p2Line1)
        assertEquals(expectedLines2[2], p2Line2)
    }

    @Test
    fun testPageVisualPreview_emptyLineBreakBeforeParagraph_doesNotAddPhantomGap() {
        val itemElem =
            PageElementModel(
                id = "elem_item_row",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                width = 25.0,
                height = 30.0,
            )
        val lbElem =
            PageElementModel(
                id = "elem_stray_lb",
                pageId = "page_1",
                sequence = 2L,
                elementType = "LINE_BREAK",
            )
        val paraElem =
            PageElementModel(
                id = "elem_para_after",
                pageId = "page_1",
                sequence = 3L,
                elementType = "PARAGRAPH",
                textContent = "Printed in photogravure by Harrison & Sons.",
                fontSize = 10.0,
            )

        var yWithoutLb = 0f
        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem, paraElem),
                itemDetails = emptyMap(),
            )
        }
        val itemTopWithoutLb = composeTestRule.onNodeWithTag("preview_item_elem_item_row").fetchSemanticsNode().boundsInRoot.top
        val paraTopWithoutLb = composeTestRule.onNodeWithTag("preview_paragraph_elem_para_after").fetchSemanticsNode().boundsInRoot.top
        yWithoutLb = paraTopWithoutLb - itemTopWithoutLb

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem, lbElem, paraElem),
                itemDetails = emptyMap(),
            )
        }
        val itemTopWithLb = composeTestRule.onNodeWithTag("preview_item_elem_item_row").fetchSemanticsNode().boundsInRoot.top
        val paraTopWithLb = composeTestRule.onNodeWithTag("preview_paragraph_elem_para_after").fetchSemanticsNode().boundsInRoot.top
        val yWithLb = paraTopWithLb - itemTopWithLb

        assertEquals(yWithoutLb, yWithLb, 0.5f, "Empty LINE_BREAK before PARAGRAPH must not add a phantom vertical gap")
    }

    @Test
    fun testStampRendersFaceValueAndTitleInsteadOfSequenceNumber() {
        val itemElem =
            PageElementModel(
                id = "elem_stamp_1",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_1",
                referenceFaceValue = "1½d",
                referenceYear = 1937,
                referenceTitle = "King George VI Definitive",
            )
        val refItem =
            ReferenceItemModel(
                id = "ref_1",
                title = "King George VI Definitive",
                faceValue = "1½d",
                issueYear = 1937,
                details =
                    mapOf(
                        "Colors" to "Red-Brown",
                        "Size" to "21 x 24 mm",
                    ),
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_1" to refItem),
                showSpecimenPhotos = false,
            )
        }

        composeTestRule.onNodeWithTag("preview_item_elem_stamp_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("1½d", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Red-Brown", substring = true).assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_catalogCodeAndYearDisplayedByDefault() {
        val itemElem =
            PageElementModel(
                id = "elem_stamp_def",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_def",
                referenceFaceValue = "1d",
                referenceYear = 1937,
            )
        val refItem =
            ReferenceItemModel(
                id = "ref_def",
                title = "Definitive",
                faceValue = "1d",
                catalogCode = "SG-100",
                issueYear = 1937,
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_def" to refItem),
                showSpecimenPhotos = false,
            )
        }

        composeTestRule.onNodeWithText("SG-100").assertIsDisplayed()
        composeTestRule.onNodeWithText("1937").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_catalogCodeAndYearOmittedWhenDisabledAtPageSetLevel() {
        val itemElem =
            PageElementModel(
                id = "elem_stamp_disabled",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_dis",
                referenceFaceValue = "1d",
                referenceYear = 1937,
            )
        val refItem =
            ReferenceItemModel(
                id = "ref_dis",
                title = "Definitive",
                faceValue = "1d",
                catalogCode = "SG-200",
                issueYear = 1937,
            )

        val pageNoFooters = samplePage.copy(showCatalogCode = false, showIssueYear = false)

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = pageNoFooters,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_dis" to refItem),
                showSpecimenPhotos = false,
            )
        }

        composeTestRule.onNodeWithText("SG-200").assertDoesNotExist()
        composeTestRule.onNodeWithText("1937").assertDoesNotExist()
    }

    @Test
    fun testPageVisualPreview_pageLevelCatalogCodeDisabledAndYearEnabled() {
        val itemElem =
            PageElementModel(
                id = "elem_stamp_override",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_ovr",
                referenceFaceValue = "1d",
                referenceYear = 1937,
            )
        val refItem =
            ReferenceItemModel(
                id = "ref_ovr",
                title = "Definitive",
                faceValue = "1d",
                catalogCode = "SG-300",
                issueYear = 1937,
            )

        val pageWithSettings = samplePage.copy(showCatalogCode = false, showIssueYear = true)

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = pageWithSettings,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_ovr" to refItem),
                showSpecimenPhotos = false,
            )
        }

        composeTestRule.onNodeWithText("SG-300").assertDoesNotExist()
        composeTestRule.onNodeWithText("1937").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_whenShowStampPhotosFalse_hidesImageAndRendersMountBoxText() {
        var requestedImageId: String? = null
        val itemElem =
            PageElementModel(
                id = "elem_stamp_hide_photo",
                pageId = "page_1",
                sequence = 1L,
                elementType = "ITEM",
                referenceItemId = "ref_hide_photo",
                referenceFaceValue = "2½d",
                referenceYear = 1937,
                referenceTitle = "King George VI",
            )
        val refItem =
            ReferenceItemModel(
                id = "ref_hide_photo",
                title = "King George VI",
                faceValue = "2½d",
                primaryImage = "db://image/sample_stamp_img",
                details = mapOf("Colors" to "Ultramarine"),
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = samplePageSet,
                page = samplePage,
                elements = listOf(itemElem),
                itemDetails = mapOf("ref_hide_photo" to refItem),
                showStampPhotos = false,
                onLoadImageBlob = { id ->
                    requestedImageId = id
                    null
                },
            )
        }

        composeTestRule.waitForIdle()
        // Image was NOT requested because showStampPhotos is false
        kotlin.test.assertNull(requestedImageId)
        // Mount box text is rendered instead
        composeTestRule.onNodeWithText("2½d", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Ultramarine", substring = true).assertIsDisplayed()
    }

    @Test
    fun testComputePageOverflowInfo_whenElementsFit_reportsNoOverflow() {
        val layout = resolvePageLayout(samplePageSet, samplePage, templateContent = null)
        val elements =
            listOf(
                PageElementModel(
                    id = "e1",
                    pageId = "page_1",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "ref1",
                ),
            )
        val overflowInfo = computePageOverflowInfo(samplePageSet, samplePage, layout, elements, emptyMap())
        assertEquals(false, overflowInfo.hasOverflow)
        assertEquals(0, overflowInfo.overflowingItemCount)
        assertTrue(overflowInfo.overflowingElementIds.isEmpty())
        assertEquals(0.0, overflowInfo.overflowMm)
    }

    @Test
    fun testComputePageOverflowInfo_whenElementsOverflow_detectsOverflowAndIds() {
        val shortPageSet = samplePageSet.copy(pageHeight = 70.0, topMargin = 10.0, bottomMargin = 10.0)
        val layout = resolvePageLayout(shortPageSet, samplePage, templateContent = null)
        val elements =
            listOf(
                PageElementModel(id = "e1", pageId = "page_1", sequence = 1L, elementType = PageElementType.ITEM, referenceItemId = "ref1"),
                PageElementModel(id = "b1", pageId = "page_1", sequence = 2L, elementType = PageElementType.LINE_BREAK),
                PageElementModel(id = "e2", pageId = "page_1", sequence = 3L, elementType = PageElementType.ITEM, referenceItemId = "ref2"),
            )
        val overflowInfo = computePageOverflowInfo(shortPageSet, samplePage, layout, elements, emptyMap())
        assertEquals(true, overflowInfo.hasOverflow)
        assertEquals(1, overflowInfo.overflowingItemCount)
        assertTrue(overflowInfo.overflowingElementIds.contains("e2"))
        assertTrue(overflowInfo.overflowMm > 0.0)
    }

    @Test
    fun testPageVisualPreview_displaysOverflowBannerAndBoundaryLineWhenOverflowing() {
        val shortPageSet = samplePageSet.copy(pageHeight = 70.0, topMargin = 10.0, bottomMargin = 10.0)
        val elements =
            listOf(
                PageElementModel(id = "e1", pageId = "page_1", sequence = 1L, elementType = PageElementType.ITEM, referenceItemId = "ref1"),
                PageElementModel(id = "b1", pageId = "page_1", sequence = 2L, elementType = PageElementType.LINE_BREAK),
                PageElementModel(id = "e2", pageId = "page_1", sequence = 3L, elementType = PageElementType.ITEM, referenceItemId = "ref2"),
            )

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = shortPageSet,
                page = samplePage,
                elements = elements,
                itemDetails = emptyMap(),
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_overflow_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_overflow_boundary_line").assertIsDisplayed()
    }

    @Test
    fun testPageVisualPreview_clickingMoveToNextPage_triggersCallback() {
        val shortPageSet = samplePageSet.copy(pageHeight = 70.0, topMargin = 10.0, bottomMargin = 10.0)
        val elements =
            listOf(
                PageElementModel(id = "e1", pageId = "page_1", sequence = 1L, elementType = PageElementType.ITEM, referenceItemId = "ref1"),
                PageElementModel(id = "b1", pageId = "page_1", sequence = 2L, elementType = PageElementType.LINE_BREAK),
                PageElementModel(id = "e2", pageId = "page_1", sequence = 3L, elementType = PageElementType.ITEM, referenceItemId = "ref2"),
            )
        var moved = false

        composeTestRule.setContent {
            PageVisualPreview(
                pageSet = shortPageSet,
                page = samplePage,
                elements = elements,
                itemDetails = emptyMap(),
                onMoveOverflowToNextPage = { moved = true },
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_move_overflow_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_move_overflow_button").performClick()
        assertTrue(moved)
    }

    @Test
    fun testResolveElementTextAlignment_honorsCenterForParagraph() {
        assertEquals(
            androidx.compose.ui.Alignment.TopCenter to androidx.compose.ui.text.style.TextAlign.Center,
            org.edranor.omnix.feature.reports.ui.components.resolveElementTextAlignment(
                org.edranor.omnix.feature.reports.domain.PageElementAlignment.CENTER,
                isParagraph = true,
            ),
        )
        assertEquals(
            androidx.compose.ui.Alignment.TopStart to androidx.compose.ui.text.style.TextAlign.Justify,
            org.edranor.omnix.feature.reports.ui.components.resolveElementTextAlignment(null, isParagraph = true),
        )
        assertEquals(
            androidx.compose.ui.Alignment.TopEnd to androidx.compose.ui.text.style.TextAlign.End,
            org.edranor.omnix.feature.reports.ui.components.resolveElementTextAlignment(
                org.edranor.omnix.feature.reports.domain.PageElementAlignment.RIGHT,
                isParagraph = true,
            ),
        )
        assertEquals(
            androidx.compose.ui.Alignment.TopStart to androidx.compose.ui.text.style.TextAlign.Start,
            org.edranor.omnix.feature.reports.ui.components.resolveElementTextAlignment(
                org.edranor.omnix.feature.reports.domain.PageElementAlignment.LEFT,
                isParagraph = true,
            ),
        )
    }

    @Test
    fun testResolveRunningBandTextAlign_supportsShortAndFullCodes() {
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Start,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("L"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Start,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("Left"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Start,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("left"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.End,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("R"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.End,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("Right"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Center,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("C"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Center,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("Center"),
        )
        assertEquals(
            androidx.compose.ui.text.style.TextAlign.Center,
            org.edranor.omnix.feature.reports.ui.components.resolveRunningBandTextAlign("Centre"),
        )
    }
}

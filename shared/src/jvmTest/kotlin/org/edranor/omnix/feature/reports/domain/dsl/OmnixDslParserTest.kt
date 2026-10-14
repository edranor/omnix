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

package org.edranor.omnix.feature.reports.domain.dsl

import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OmnixDslParserTest {
    private val builder = OmnixAstBuilder()

    @Test
    fun `parses album defaults and per-page overrides`() {
        val script =
            """
            album title="Great Britain"
            default_page_size 210.0, 297.0
            default_margins 25.0, 15.0, 15.0, 15.0
            default_page_border 0.5, 0.1, 0.0, 1.0
            default_spacing 6.0, 6.0
            default_header "GB Collection", font=font("Times", 14.0, "bold"), align="center", offset=4.0
            default_footer "Page {page_number}", font=font("Times", 9.0, "italic"), align="right", offset=2.0
            define_font "CUSTOM1", "Liberation Serif"

            page
                text "1840 Penny Black", font=font("Helvetica", 16.0, "bold"), align="center"

            page width=215.9, height=279.4, horizontal_spacing=8.0, vertical_spacing=10.0
                margins 20.0, 20.0, 20.0, 20.0
                page_border enabled=false
                header enabled=false
                footer "Custom Footer", font=font("Courier", 8.0), align="center", offset=1.5
            """.trimIndent()

        val ast = builder.parseScript(script)
        assertEquals("Great Britain", ast.title)
        assertEquals(210.0, ast.defaultPageConfig.widthMm)
        assertEquals(297.0, ast.defaultPageConfig.heightMm)
        assertEquals(1, ast.customFonts.size)
        assertEquals("CUSTOM1", ast.customFonts[0].alias)
        assertEquals("Liberation Serif", ast.customFonts[0].fontName)

        assertEquals(2, ast.pages.size)

        val page1 = ast.pages[0]
        assertEquals(210.0, page1.config.widthMm)
        assertEquals(297.0, page1.config.heightMm)
        assertEquals(25.0, page1.config.leftMarginMm)
        assertEquals(15.0, page1.config.rightMarginMm)
        assertNotNull(page1.config.pageBorder)
        assertTrue(page1.config.pageBorder.enabled)
        assertEquals(6.0, page1.config.horizontalSpacingMm)
        assertEquals(6.0, page1.config.verticalSpacingMm)
        assertNotNull(page1.config.aboveBorderHeader)
        assertEquals("GB Collection", page1.config.aboveBorderHeader.centerText)
        assertNotNull(page1.config.footer)

        val page2 = ast.pages[1]
        assertEquals(215.9, page2.config.widthMm)
        assertEquals(279.4, page2.config.heightMm)
        assertEquals(20.0, page2.config.leftMarginMm)
        assertTrue(page2.config.pageBorder == null || !page2.config.pageBorder.enabled)
        assertEquals(8.0, page2.config.horizontalSpacingMm)
        assertEquals(10.0, page2.config.verticalSpacingMm)
        assertTrue(page2.config.aboveBorderHeader == null || !page2.config.aboveBorderHeader.enabled)
        assertEquals("Custom Footer", page2.config.footer?.centerText)
    }

    @Test
    fun `evaluates control flow set if elif else switch case and for loops with spread`() {
        val script =
            """
            set country = "Canada"
            for p in page_set.pages
                page ...p
                if country == "USA"
                    text "United States", font=font("Helvetica", 10.0), align="center"
                elif country == "Canada"
                    text "Dominion of {country}", font=font("Helvetica", 12.0, "bold"), align="center", border=true
                else
                    text "Other", font=font("Helvetica", 10.0), align="center"
                end

                for el in p.elements
                    switch el.type
                        case "text"
                            text ...el
                        case "paragraph"
                            paragraph ...el
                        else
                            vspace 5.0
                    end
                end
            end
            """.trimIndent()

        val pageSet = PageSetModel(id = "ps1", name = "Test Set")
        val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1L, name = "Page 1")
        val elements =
            listOf(
                PageElementModel(
                    id = "e1",
                    pageId = "p1",
                    sequence = 1L,
                    elementType = PageElementType.TEXT,
                    textContent = "Hello Text",
                    textAlignment = PageElementAlignment.LEFT,
                    fontFamily = "TB",
                    fontSize = 11.0,
                    showBorder = true,
                ),
                PageElementModel(
                    id = "e2",
                    pageId = "p1",
                    sequence = 2L,
                    elementType = PageElementType.PARAGRAPH,
                    textContent = "Paragraph body",
                    textAlignment = PageElementAlignment.JUSTIFY,
                    fontFamily = "TN",
                    fontSize = 9.5,
                    padding = 4.0,
                    rightPadding = 6.0,
                    vspace = 2.5,
                    showBorder = true,
                ),
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to elements),
                referenceItems = emptyMap(),
                templateContent = script,
                customFonts = emptyList(),
            )

        assertEquals(1, ast.pages.size)
        val nodes = ast.pages[0].nodes
        assertEquals(3, nodes.size)

        val t0 = nodes[0] as AstPageNode.TextBlock
        assertEquals("Dominion of Canada", t0.text)
        assertTrue(t0.boxBorderThicknessMm > 0.0)

        val t1 = nodes[1] as AstPageNode.TextBlock
        assertEquals("Hello Text", t1.text)
        assertEquals(TextBlockAlign.LEFT, t1.align)
        assertEquals("Times", t1.font.family)
        assertEquals(FontStyleSpec.BOLD, t1.font.style)
        assertEquals(11.0, t1.font.sizePt)
        assertTrue(t1.boxBorderThicknessMm > 0.0)

        val p2 = nodes[2] as AstPageNode.TextBlock
        assertTrue(p2.isParagraph)
        assertEquals("Paragraph body", p2.text)
        assertEquals(TextBlockAlign.JUSTIFY, p2.align)
        assertEquals(4.0, p2.leftIndentMm)
        assertEquals(6.0, p2.rightIndentMm)
        assertEquals(2.5, p2.vspaceMm)
        assertTrue(p2.boxBorderThicknessMm > 0.0)
    }

    @Test
    fun `string interpolation collapses blank lines from empty expressions`() {
        val script =
            """
            set line1 = "1d"
            set line2 = ""
            set line3 = "Red"
            page
                row align="fixed", font=font("Helvetica", 8.0)
                item 25.0, 30.0, inside="{line1}\n\n{line2}\n\n{line3}"
            """.trimIndent()

        val ast = builder.parseScript(script)
        val row = ast.pages[0].nodes[0] as AstPageNode.ItemRow
        val item = row.items[0] as AstRowItem.ItemBox
        assertEquals("1d\n\nRed", item.insideText)
    }

    @Test
    fun `strict spread operator rejects mismatched directive and element type`() {
        val script =
            """
            for p in page_set.pages
                page ...p
                for el in p.elements
                    paragraph ...el
                end
            end
            """.trimIndent()

        val pageSet = PageSetModel(id = "ps1", name = "Test Set")
        val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1L, name = "Page 1")
        val elements =
            listOf(
                PageElementModel(
                    id = "e1",
                    pageId = "p1",
                    sequence = 1L,
                    elementType = PageElementType.TEXT,
                    textContent = "Not a paragraph",
                ),
            )

        assertFailsWith<OmnixDslException> {
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to elements),
                referenceItems = emptyMap(),
                templateContent = script,
                customFonts = emptyList(),
            )
        }
    }

    @Test
    fun `evaluates default template with items images spacers vspacers and linebreaks`() {
        val pageSet =
            PageSetModel(
                id = "ps1",
                name = "Commonwealth",
                pageWidth = 215.9,
                pageHeight = 279.4,
                mountBorderSize = 2.0,
                header = "British Commonwealth",
                headerFont = "TB",
                headerFontSize = 18.0,
            )
        val page =
            PageModel(
                id = "p1",
                pageSetId = "ps1",
                sequence = 1L,
                name = "1953 Coronation",
                fontFamily = "HN",
                fontSize = 8.0,
            )
        val itemModel =
            ReferenceItemModel(
                id = "item1",
                title = "Coronation 2.5d",
                countryName = "Great Britain",
                issueYear = 1953L,
                catalogCode = "SG 532",
                faceValue = "2 1/2d",
                details = mapOf("Colors" to "Carmine-red", "Size" to "41 x 24 mm"),
            )
        val elements =
            listOf(
                PageElementModel(
                    id = "el0",
                    pageId = "p1",
                    sequence = 1L,
                    elementType = PageElementType.LINE_BREAK,
                    textAlignment = PageElementAlignment.EQUAL_SPACING,
                ),
                PageElementModel(
                    id = "el1",
                    pageId = "p1",
                    sequence = 2L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "item1",
                ),
                PageElementModel(
                    id = "el2",
                    pageId = "p1",
                    sequence = 3L,
                    elementType = PageElementType.SPACER,
                    width = 12.0,
                ),
                PageElementModel(
                    id = "el3",
                    pageId = "p1",
                    sequence = 4L,
                    elementType = PageElementType.IMAGE,
                    imagePath = "coat_of_arms.jpg",
                    width = 30.0,
                    height = 30.0,
                    imageCaption = "Royal Coat of Arms",
                    showBorder = true,
                ),
                PageElementModel(
                    id = "el4",
                    pageId = "p1",
                    sequence = 5L,
                    elementType = PageElementType.VSPACER,
                    height = 8.0,
                ),
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to elements),
                referenceItems = mapOf("item1" to itemModel),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                customFonts = listOf(AlbumEasyCustomFont(alias = "CUSTOM", fontName = "Arial")),
            )

        assertEquals(1, ast.pages.size)
        val astPage = ast.pages[0]
        assertEquals("British Commonwealth", astPage.config.aboveBorderHeader?.centerText)

        val rows = astPage.nodes.filterIsInstance<AstPageNode.ItemRow>()
        assertEquals(1, rows.size)
        assertEquals(RowAlignmentMode.EQUAL, rows[0].align)
        assertEquals(3, rows[0].items.size)

        val stamp = rows[0].items[0] as AstRowItem.ItemBox
        assertEquals(41.0, stamp.itemWidthMm)
        assertEquals(24.0, stamp.itemHeightMm)
        assertEquals(45.0, stamp.widthMm)
        assertEquals(28.0, stamp.heightMm)
        assertTrue(stamp.insideText.contains("2 1/2d"))
        assertTrue(stamp.insideText.contains("Carmine-red"))
        assertEquals("SG 532", stamp.footerLeftText)
        assertEquals("1953", stamp.footerRightText)

        val spacer = rows[0].items[1] as AstRowItem.SpacerBox
        assertEquals(12.0, spacer.widthMm)

        val img = rows[0].items[2] as AstRowItem.ItemBox
        assertEquals("coat_of_arms.jpg", img.path)
        assertEquals("Royal Coat of Arms", img.footerCenterText)
        assertTrue(img.showFrame)

        val vspacers = astPage.nodes.filterIsInstance<AstPageNode.VerticalSpace>()
        assertTrue(vspacers.any { it.heightMm == 8.0 })
    }

    @Test
    fun `resolves 3-tier typography hierarchy for header font page font and item font`() {
        val pageSet =
            PageSetModel(
                id = "ps_typo",
                name = "Typography Set",
                header = "Album Header",
                headerFont = "TB",
                headerFontSize = 22.0,
                pageFont = "TN",
                pageFontSize = 11.0,
                itemFont = "CN",
                itemFontSize = 7.5,
            )
        val pageDefault =
            PageModel(
                id = "p_def",
                pageSetId = "ps_typo",
                sequence = 1L,
                name = "Default Page",
            )
        val pageOverridden =
            PageModel(
                id = "p_ovr",
                pageSetId = "ps_typo",
                sequence = 2L,
                name = "Overridden Page",
                fontFamily = "HB",
                fontSize = 13.0,
                itemFontFamily = "TI",
                itemFontSize = 9.0,
            )
        val elementsDef =
            listOf(
                PageElementModel(
                    id = "el_text_def",
                    pageId = "p_def",
                    sequence = 1L,
                    elementType = PageElementType.TEXT,
                    textContent = "Text on Default Page",
                ),
                PageElementModel(
                    id = "el_item_def",
                    pageId = "p_def",
                    sequence = 2L,
                    elementType = PageElementType.ITEM,
                    width = 25.0,
                    height = 30.0,
                ),
            )
        val elementsOvr =
            listOf(
                PageElementModel(
                    id = "el_text_ovr",
                    pageId = "p_ovr",
                    sequence = 1L,
                    elementType = PageElementType.TEXT,
                    textContent = "Text on Overridden Page",
                ),
                PageElementModel(
                    id = "el_item_ovr",
                    pageId = "p_ovr",
                    sequence = 2L,
                    elementType = PageElementType.ITEM,
                    width = 25.0,
                    height = 30.0,
                ),
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(pageDefault to elementsDef, pageOverridden to elementsOvr),
                referenceItems = emptyMap(),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                customFonts = emptyList(),
            )

        assertEquals(2, ast.pages.size)

        val astPageDef = ast.pages[0]
        assertEquals("Times", astPageDef.config.aboveBorderHeader?.font?.family)
        assertEquals(FontStyleSpec.BOLD, astPageDef.config.aboveBorderHeader?.font?.style)
        assertEquals(22.0, astPageDef.config.aboveBorderHeader?.font?.sizePt)
        val textDef = astPageDef.nodes.filterIsInstance<AstPageNode.TextBlock>().first()
        assertEquals("Times", textDef.font.family)
        assertEquals(FontStyleSpec.NORMAL, textDef.font.style)
        assertEquals(11.0, textDef.font.sizePt)
        val rowDef = astPageDef.nodes.filterIsInstance<AstPageNode.ItemRow>().first()
        assertEquals("Courier", rowDef.font.family)
        assertEquals(7.5, rowDef.font.sizePt)

        val astPageOvr = ast.pages[1]
        val textOvr = astPageOvr.nodes.filterIsInstance<AstPageNode.TextBlock>().first()
        assertEquals("Helvetica", textOvr.font.family)
        assertEquals(FontStyleSpec.BOLD, textOvr.font.style)
        assertEquals(13.0, textOvr.font.sizePt)
        val rowOvr = astPageOvr.nodes.filterIsInstance<AstPageNode.ItemRow>().first()
        assertEquals("Times", rowOvr.font.family)
        assertEquals(FontStyleSpec.ITALIC, rowOvr.font.style)
        assertEquals(9.0, rowOvr.font.sizePt)
    }

    @Test
    fun `calculates page layout with preview-matching border insets and paragraph wrapping`() {
        val pageSet =
            PageSetModel(
                id = "ps_layout",
                name = "Layout Parity Set",
                pageWidth = 215.9,
                pageHeight = 279.4,
                leftMargin = 25.0,
                rightMargin = 12.0,
                topMargin = 15.0,
                bottomMargin = 15.0,
                horizontalSpacing = 5.0,
                verticalSpacing = 5.0,
            )
        val page =
            PageModel(
                id = "p_layout",
                pageSetId = "ps_layout",
                sequence = 1L,
                name = "Page 1",
            )
        val elements =
            listOf(
                PageElementModel(
                    id = "el_para",
                    pageId = "p_layout",
                    sequence = 1L,
                    elementType = PageElementType.PARAGRAPH,
                    textContent = "First line of paragraph\njoined with second line.\n\nSecond paragraph after double newline.",
                    textAlignment = PageElementAlignment.JUSTIFY,
                ),
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to elements),
                referenceItems = emptyMap(),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                customFonts = emptyList(),
            )
        val layouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
        assertEquals(1, layouts.size)
        val paraBox = layouts[0].elements.filterIsInstance<PositionedTextBox>().first()
        // Left margin (25.0) + border inset (0.5 + 1.0 + 0.1 = 1.6) + horizontal spacing (5.0) = 31.6mm
        assertEquals(31.6, paraBox.textXMm, 0.01)
        // Usable width (215.9 - 25.0 - 12.0 = 178.9) - 2 * (1.6 + 5.0) = 165.7mm
        assertEquals(165.7, paraBox.textWidthMm, 0.01)
        // Single newline joined with space; double newline creates blank separator line
        assertTrue(paraBox.lines.first().contains("First line of paragraph joined with second line."))
        assertTrue(paraBox.lines.contains(""))
        assertTrue(paraBox.lines.last().contains("Second paragraph after double newline."))
    }

    @Test
    fun testBuildFromPageSet_pageSetTitleAndPageTitleOverrides() {
        val pageSet =
            PageSetModel(
                id = "ps_titles",
                name = "My Page Set",
                header = "Outside Header",
                title = "Inside Set Title",
                titleFont = "TB",
                titleFontSize = 22.0,
                templateFilename = null,
            )
        val page1 = PageModel(id = "p1", pageSetId = "ps_titles", sequence = 1, name = "Page 1", title = null)
        val page2 =
            PageModel(
                id = "p2",
                pageSetId = "ps_titles",
                sequence = 2,
                name = "Page 2",
                title = "Page 2 Custom Title",
                titleFontFamily = "HN",
                titleFontSize = 16.0,
            )
        val page3 = PageModel(id = "p3", pageSetId = "ps_titles", sequence = 3, name = "Page 3", title = "")

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page1 to emptyList(), page2 to emptyList(), page3 to emptyList()),
                referenceItems = emptyMap(),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                customFonts = emptyList(),
            )

        // Above border header comes from header
        assertEquals("Outside Header", ast.defaultPageConfig.aboveBorderHeader?.centerText)
        // Inside border header comes from title with titleFont and titleFontSize
        assertEquals("Inside Set Title", ast.defaultPageConfig.insideBorderHeader?.centerText)
        assertEquals("Times", ast.defaultPageConfig.insideBorderHeader?.font?.family)
        assertEquals(22.0, ast.defaultPageConfig.insideBorderHeader?.font?.sizePt)

        // Page 1 inherits default inside border header and font
        assertEquals("Inside Set Title", ast.pages[0].config.insideBorderHeader?.centerText)
        assertEquals("Times", ast.pages[0].config.insideBorderHeader?.font?.family)
        assertEquals(22.0, ast.pages[0].config.insideBorderHeader?.font?.sizePt)

        // Page 2 overrides inside border header, font family, and font size
        assertEquals("Page 2 Custom Title", ast.pages[1].config.insideBorderHeader?.centerText)
        assertEquals("Helvetica", ast.pages[1].config.insideBorderHeader?.font?.family)
        assertEquals(16.0, ast.pages[1].config.insideBorderHeader?.font?.sizePt)

        // Page 3 suppresses inside border header
        kotlin.test.assertNull(ast.pages[2].config.insideBorderHeader)
    }

    @Test
    fun testDslDirectives_defaultTitleAndPageTitle() {
        val dsl =
            """
            default_title "Global Inside Title", offset=6.0
            page
            page title="Page Title Arg", title_font=font("Courier", 15.0)
            page
                title "Page Title Stmt"
            page
                title ""
            """.trimIndent()

        val ast = builder.parseScript(dsl)
        assertEquals("Global Inside Title", ast.defaultPageConfig.insideBorderHeader?.centerText)
        assertEquals(6.0, ast.defaultPageConfig.insideBorderHeader?.offsetMm)

        assertEquals("Global Inside Title", ast.pages[0].config.insideBorderHeader?.centerText)
        assertEquals("Page Title Arg", ast.pages[1].config.insideBorderHeader?.centerText)
        assertEquals("Courier", ast.pages[1].config.insideBorderHeader?.font?.family)
        assertEquals(15.0, ast.pages[1].config.insideBorderHeader?.font?.sizePt)
        assertEquals("Page Title Stmt", ast.pages[2].config.insideBorderHeader?.centerText)
        kotlin.test.assertNull(ast.pages[3].config.insideBorderHeader)
    }
}

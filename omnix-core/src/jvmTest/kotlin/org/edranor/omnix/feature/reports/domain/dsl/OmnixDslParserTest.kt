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
    fun `normalizeMountColor correctly recognizes black white and transparent`() {
        assertEquals("black", OmnixAstBuilder.normalizeMountColor("Black"))
        assertEquals("white", OmnixAstBuilder.normalizeMountColor("White"))
        assertEquals("white", OmnixAstBuilder.normalizeMountColor("white"))
        assertEquals("transparent", OmnixAstBuilder.normalizeMountColor("Clear"))
        assertEquals("transparent", OmnixAstBuilder.normalizeMountColor("transparent"))
        assertEquals("transparent", OmnixAstBuilder.normalizeMountColor("none"))
        assertEquals("black", OmnixAstBuilder.normalizeMountColor(null))
    }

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
        val page1Border = assertNotNull(page1.config.pageBorder)
        assertTrue(page1Border.enabled)
        assertEquals(6.0, page1.config.horizontalSpacingMm)
        assertEquals(6.0, page1.config.verticalSpacingMm)
        val page1AboveHeader = assertNotNull(page1.config.aboveBorderHeader)
        assertEquals("GB Collection", page1AboveHeader.centerText)
        assertNotNull(page1.config.footer)

        val page2 = ast.pages[1]
        assertEquals(215.9, page2.config.widthMm)
        assertEquals(279.4, page2.config.heightMm)
        assertEquals(20.0, page2.config.leftMarginMm)
        val page2Border = page2.config.pageBorder
        assertTrue(page2Border == null || !page2Border.enabled)
        assertEquals(8.0, page2.config.horizontalSpacingMm)
        assertEquals(10.0, page2.config.verticalSpacingMm)
        val page2AboveHeader = page2.config.aboveBorderHeader
        assertTrue(page2AboveHeader == null || !page2AboveHeader.enabled)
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

    @Test
    fun testEmptyAndNotEmptyFunctions() {
        val script =
            """
            set null_var = null
            set empty_str = ""
            set blank_str = "   "
            set text_var = "Great Britain"
            
            page
                if empty(null_var)
                    text "null is empty"
                end
                if empty(empty_str)
                    text "empty string is empty"
                end
                if empty(blank_str)
                    text "blank string is empty"
                end
                if not_empty(text_var)
                    text "text is not empty"
                end
                if not_empty(null_var)
                    text "should not appear"
                end
                if not_empty(blank_str)
                    text "should not appear either"
                end
            """.trimIndent()

        val ast = builder.parseScript(script)
        assertEquals(1, ast.pages.size)
        val texts = ast.pages[0].nodes.filterIsInstance<AstPageNode.TextBlock>().map { it.text }
        assertEquals(
            listOf(
                "null is empty",
                "empty string is empty",
                "blank string is empty",
                "text is not empty",
            ),
            texts,
        )
    }

    @Test
    fun testFourTierHierarchy_directivesAndOverrides() {
        val script =
            """
            default_header "v1 2026-10-14", font=font("Helvetica", 10.0), align="left", offset=2.0
            default_title "Great Britain", font=font("Times", 20.0, "bold"), offset=5.0
            default_subtitle "King George VI 1936-52", font=font("Times", 14.0), offset=4.0
            default_section_title "Definitives 1939", font=font("Times", 12.0), offset=3.0

            page
            page header="v2 2026-10-15", title="United Kingdom", subtitle="Queen Elizabeth II", section_title="Commemoratives 1953"
            page
                header ""
                title ""
                subtitle ""
                section_title ""
            """.trimIndent()

        val ast = builder.parseScript(script)
        assertEquals(3, ast.pages.size)

        // Page 1 inherits all 4 tiers from default
        val p1 = ast.pages[0]
        assertEquals("v1 2026-10-14", p1.config.aboveBorderHeader?.leftText)
        assertEquals("Helvetica", p1.config.aboveBorderHeader?.font?.family)
        assertEquals(10.0, p1.config.aboveBorderHeader?.font?.sizePt)

        assertEquals("Great Britain", p1.config.insideBorderTitle?.centerText)
        assertEquals("Times", p1.config.insideBorderTitle?.font?.family)
        assertEquals(20.0, p1.config.insideBorderTitle?.font?.sizePt)

        assertEquals("King George VI 1936-52", p1.config.insideBorderSubtitle?.centerText)
        assertEquals("Times", p1.config.insideBorderSubtitle?.font?.family)
        assertEquals(14.0, p1.config.insideBorderSubtitle?.font?.sizePt)

        assertEquals("Definitives 1939", p1.config.insideBorderSectionTitle?.centerText)
        assertEquals("Times", p1.config.insideBorderSectionTitle?.font?.family)
        assertEquals(12.0, p1.config.insideBorderSectionTitle?.font?.sizePt)

        // Page 2 overrides all 4 tiers via page arguments
        val p2 = ast.pages[1]
        assertEquals("v2 2026-10-15", p2.config.aboveBorderHeader?.leftText)
        assertEquals("United Kingdom", p2.config.insideBorderTitle?.centerText)
        assertEquals("Queen Elizabeth II", p2.config.insideBorderSubtitle?.centerText)
        assertEquals("Commemoratives 1953", p2.config.insideBorderSectionTitle?.centerText)

        // Page 3 suppresses all 4 tiers via empty strings
        val p3 = ast.pages[2]
        kotlin.test.assertNull(p3.config.aboveBorderHeader)
        kotlin.test.assertNull(p3.config.insideBorderTitle)
        kotlin.test.assertNull(p3.config.insideBorderSubtitle)
        kotlin.test.assertNull(p3.config.insideBorderSectionTitle)
    }

    @Test
    fun testBuildFromPageSet_fourTierHierarchy() {
        val pageSet =
            PageSetModel(
                id = "ps_full",
                name = "Full Hierarchy Set",
                header = "v1 2026-10-14",
                headerFont = "Times",
                headerFontSize = 10.0,
                title = "Great Britain",
                titleFont = "Times",
                titleFontSize = 20.0,
                subtitle = "King George VI",
                subtitleFont = "Times",
                subtitleFontSize = 14.0,
                sectionTitleFont = "Times",
                sectionTitleFontSize = 12.0,
            )

        val page1 =
            PageModel(
                id = "p1",
                pageSetId = "ps_full",
                sequence = 1,
                name = "Page 1",
                sectionTitle = "1937 Coronation",
            )
        val page2 =
            PageModel(
                id = "p2",
                pageSetId = "ps_full",
                sequence = 2,
                name = "Page 2",
                header = "v2 Custom Header",
                title = "Custom Title",
                subtitle = "Custom Subtitle",
                sectionTitle = "Custom Section Title",
            )
        val page3 =
            PageModel(
                id = "p3",
                pageSetId = "ps_full",
                sequence = 3,
                name = "Page 3",
                header = "",
                title = "",
                subtitle = "",
                sectionTitle = "",
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page1 to emptyList(), page2 to emptyList(), page3 to emptyList()),
                referenceItems = emptyMap(),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                customFonts = emptyList(),
            )

        // Page 1: inherits header, title, subtitle from album, has page-level sectionTitle
        assertEquals("v1 2026-10-14", ast.pages[0].config.aboveBorderHeader?.centerText)
        assertEquals("Great Britain", ast.pages[0].config.insideBorderTitle?.centerText)
        assertEquals("King George VI", ast.pages[0].config.insideBorderSubtitle?.centerText)
        assertEquals("1937 Coronation", ast.pages[0].config.insideBorderSectionTitle?.centerText)

        // Page 2: overrides all
        assertEquals("v2 Custom Header", ast.pages[1].config.aboveBorderHeader?.centerText)
        assertEquals("Custom Title", ast.pages[1].config.insideBorderTitle?.centerText)
        assertEquals("Custom Subtitle", ast.pages[1].config.insideBorderSubtitle?.centerText)
        assertEquals("Custom Section Title", ast.pages[1].config.insideBorderSectionTitle?.centerText)

        // Page 3: suppresses all with blank strings
        kotlin.test.assertNull(ast.pages[2].config.aboveBorderHeader)
        kotlin.test.assertNull(ast.pages[2].config.insideBorderTitle)
        kotlin.test.assertNull(ast.pages[2].config.insideBorderSubtitle)
        kotlin.test.assertNull(ast.pages[2].config.insideBorderSectionTitle)
    }

    @Test
    fun testTitleTopOffset_dslParsingAndDefaulting() {
        val dsl =
            """
            default_title "Global Title", offset=5.0
            page
            page title="Page Title 2", top_offset=8.5
            page
                title "Page Title 3", top_pad=4.0
            page
                title "Page Title 4", top_offset=0.0
            """.trimIndent()

        val ast = builder.parseScript(dsl)
        // Default top offset is 6.0 mm
        assertEquals(6.0, ast.defaultPageConfig.insideBorderHeader?.topOffsetMm)
        assertEquals(6.0, ast.pages[0].config.insideBorderHeader?.topOffsetMm)

        // Page 2 specifies top_offset=8.5
        assertEquals(8.5, ast.pages[1].config.insideBorderHeader?.topOffsetMm)

        // Page 3 specifies top_pad=4.0
        assertEquals(4.0, ast.pages[2].config.insideBorderHeader?.topOffsetMm)

        // Page 4 specifies top_offset=0.0
        assertEquals(0.0, ast.pages[3].config.insideBorderHeader?.topOffsetMm)
    }

    @Test
    fun testTitleTopOffset_layoutCalculation() {
        val dsl =
            """
            default_page_size 215.9, 279.4
            default_margins 15.0, 15.0, 15.0, 15.0
            default_page_border 0.5, 0.1, 0.0, 1.0
            default_title "Padded Title", top_offset=7.0
            page
            """.trimIndent()

        val ast = builder.parseScript(dsl)
        val layouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
        assertEquals(1, layouts.size)

        // Top margin = 15.0. Border frame Y = 15.0.
        // Inside border start = borderFrameY + max(borderPadding.topMm (0.0), 2.0) = 17.0
        // With top_offset = 7.0, title yMm should be 17.0 + 7.0 = 24.0 mm
        val titleBox = layouts[0].bandTexts.first { box -> box.lines.any { it.contains("Padded Title") } }
        assertEquals(24.0, titleBox.yMm, 0.01)
    }

    @Test
    fun `parses paragraph with inline side-by-side image on left`() {
        val dsl =
            """
            default_page_size 210.0, 297.0
            default_margins 20.0, 20.0, 20.0, 20.0
            page
                paragraph "Historical commentary describing watermark varieties.",
                    image_path="stamps/watermark.png",
                    image_width=40.0,
                    image_height=30.0,
                    image_position="left",
                    image_caption="Crown CA Watermark"
            """.trimIndent()

        val ast = builder.parseScript(dsl)
        assertEquals(1, ast.pages.size)
        val nodes = ast.pages[0].nodes
        assertEquals(1, nodes.size)

        val section = nodes[0] as AstPageNode.MultiColumnSection
        assertEquals(2, section.columns.size)
        assertEquals(40.0, section.columnWidthsMm[0])

        // Column 0 is Image
        val col0Nodes = section.columns[0]
        assertEquals(1, col0Nodes.size)
        val imgRow = col0Nodes[0] as AstPageNode.ItemRow
        val imgBox = imgRow.items[0] as AstRowItem.ItemBox
        assertEquals("stamps/watermark.png", imgBox.path)
        assertEquals("Crown CA Watermark", imgBox.footerCenterText)

        // Column 1 is Paragraph Text
        val col1Nodes = section.columns[1]
        assertEquals(1, col1Nodes.size)
        val textBlock = col1Nodes[0] as AstPageNode.TextBlock
        assertEquals("Historical commentary describing watermark varieties.", textBlock.text)
        assertTrue(textBlock.isParagraph)
    }

    @Test
    fun `parses paragraph with inline side-by-side image on right`() {
        val dsl =
            """
            default_page_size 210.0, 297.0
            default_margins 20.0, 20.0, 20.0, 20.0
            page
                paragraph "Narrative on left with illustration on right.",
                    image_path="stamps/illustration.png",
                    image_width=50.0,
                    image_height=40.0,
                    image_position="right"
            """.trimIndent()

        val ast = builder.parseScript(dsl)
        val section = ast.pages[0].nodes[0] as AstPageNode.MultiColumnSection
        assertEquals(2, section.columns.size)

        // Column 0 is Text
        val textBlock = section.columns[0][0] as AstPageNode.TextBlock
        assertEquals("Narrative on left with illustration on right.", textBlock.text)

        // Column 1 is Image
        val imgRow = section.columns[1][0] as AstPageNode.ItemRow
        val imgBox = imgRow.items[0] as AstRowItem.ItemBox
        assertEquals("stamps/illustration.png", imgBox.path)
        assertEquals(50.0, section.columnWidthsMm[1])
    }

    @Test
    fun `builds MultiColumnSection from PageElementModel paragraph with image`() {
        val pageSet = PageSetModel(id = "ps1", name = "Test Album", pageWidth = 210.0, pageHeight = 297.0)
        val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1L, name = "Page 1")
        val paragraphElement =
            PageElementModel(
                id = "elem_para",
                pageId = "p1",
                sequence = 1L,
                elementType = PageElementType.PARAGRAPH,
                textContent = "Paragraph with attached image",
                imagePath = "db://image/123",
                width = 45.0,
                // Right
                hPosition = 1.0,
                imageCaption = "Plate flaw",
                showBorder = true,
            )

        val template = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to listOf(paragraphElement)),
                referenceItems = emptyMap(),
                templateContent = template,
                resolvedImagePaths = mapOf("db://image/123" to "resolved_img.png"),
            )

        val section = ast.pages[0].nodes.filterIsInstance<AstPageNode.MultiColumnSection>().firstOrNull()
        assertNotNull(section, "Should create a MultiColumnSection for paragraph with inline image")
        assertEquals(2, section.columns.size)

        // Image is on right (hPosition = 1.0)
        val textBlock = section.columns[0][0] as AstPageNode.TextBlock
        assertEquals("Paragraph with attached image", textBlock.text)

        val imgRow = section.columns[1][0] as AstPageNode.ItemRow
        val imgBox = imgRow.items[0] as AstRowItem.ItemBox
        assertEquals("resolved_img.png", imgBox.path)
        assertEquals("Plate flaw", imgBox.footerCenterText)
    }

    @Test
    fun `parses footnote and page_footer directives and vertical spacing properties`() {
        val script =
            """
            album title="Test Album"
            default_footnote "Album footnote", font=font("Helvetica", 8.0), align="center", offset=3.5
            default_page_footer "Page footer", font=font("Times", 9.0), align="right", offset=2.5

            page title_top_offset=7.0, title_spacing=3.2, subtitle_spacing=3.8, section_title_spacing=4.0, section_intro_spacing=6.5, section_summary_spacing=7.0, footnote_bottom_offset=4.5
                footnote "Page footnote override", align="left"
                page_footer "Custom running footer", align="center"
            """.trimIndent()

        val ast = builder.parseScript(script)
        val defaultFootnote = assertNotNull(ast.defaultPageConfig.footnote)
        assertEquals("Album footnote", defaultFootnote.centerText)
        assertEquals(3.5, defaultFootnote.offsetMm)

        val defaultPageFooter = assertNotNull(ast.defaultPageConfig.pageFooter)
        assertEquals("Page footer", defaultPageFooter.rightText)
        assertEquals(2.5, defaultPageFooter.offsetMm)

        assertEquals(1, ast.pages.size)
        val p = ast.pages[0]
        assertEquals(7.0, p.config.titleTopOffset)
        assertEquals(3.2, p.config.titleSpacing)
        assertEquals(3.8, p.config.subtitleSpacing)
        assertEquals(4.0, p.config.sectionTitleSpacing)
        assertEquals(6.5, p.config.sectionIntroSpacing)
        assertEquals(7.0, p.config.sectionSummarySpacing)
        assertEquals(4.5, p.config.footnoteBottomOffset)

        val pageFootnote = assertNotNull(p.config.footnote)
        assertEquals("Page footnote override", pageFootnote.leftText)

        val pageFooter = assertNotNull(p.config.pageFooter)
        assertEquals("Custom running footer", pageFooter.centerText)
    }

    @Test
    fun `buildFromPageSet emits sectionIntro and sectionSummary paragraphs in default template`() {
        val pageSet =
            PageSetModel(
                id = "ps_flow",
                name = "KGVI Album",
                title = "Great Britain",
                subtitle = "King George VI",
                footnote = "Album Footnote",
                pageFooter = "Running Album Footer",
                titleTopOffset = 8.0,
                footnoteBottomOffset = 4.0,
            )
        val page =
            PageModel(
                id = "p_flow",
                pageSetId = "ps_flow",
                sequence = 1L,
                name = "1937 Definitives",
                sectionTitle = "1937 Issue",
                sectionIntro = "Following the accession of King George VI...",
                sectionSummary = "Printed in photogravure by Harrison and Sons...",
                footnote = "Continued: 1938 High Values",
            )

        val template = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to emptyList()),
                referenceItems = emptyMap(),
                templateContent = template,
            )

        assertEquals(1, ast.pages.size)
        val astPage = ast.pages[0]

        // Inside-border title & subtitle should be populated from pageSet/page
        assertEquals("Great Britain", astPage.config.insideBorderHeader?.centerText)
        assertEquals("King George VI", astPage.config.insideBorderSubtitle?.centerText)
        assertEquals("1937 Issue", astPage.config.insideBorderSectionTitle?.centerText)

        // Footnote & page footer
        assertEquals("Continued: 1938 High Values", astPage.config.footnote?.centerText)
        assertEquals("Running Album Footer", astPage.config.pageFooter?.centerText)

        // Section intro & summary should be emitted as TextBlocks (paragraphs)
        val textBlocks = astPage.nodes.filterIsInstance<AstPageNode.TextBlock>()
        val introBlock = textBlocks.find { it.text.contains("Following the accession") }
        val summaryBlock = textBlocks.find { it.text.contains("Printed in photogravure") }

        assertNotNull(introBlock, "Section intro paragraph should be present in AST nodes")
        assertTrue(introBlock.isParagraph)

        assertNotNull(summaryBlock, "Section summary paragraph should be present in AST nodes")
        assertTrue(summaryBlock.isParagraph)
    }

    @Test
    fun `buildFromPageSet propagates per-page spacing overrides to inherited running bands`() {
        val pageSet =
            PageSetModel(
                id = "ps_spacing",
                name = "KGVI Album",
                title = "Great Britain",
                subtitle = "King George VI",
                footnote = "Album Footnote",
                titleTopOffset = 6.0,
                titleSpacing = 3.0,
                subtitleSpacing = 3.0,
                sectionTitleSpacing = 3.0,
                footnoteBottomOffset = 4.0,
            )
        val page =
            PageModel(
                id = "p_spacing",
                pageSetId = "ps_spacing",
                sequence = 1L,
                name = "1937 Definitives",
                sectionTitle = "1937 Issue",
                titleTopOffset = 9.0,
                titleSpacing = 7.5,
                subtitleSpacing = 12.0,
                sectionTitleSpacing = 6.5,
                footnoteBottomOffset = 5.5,
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to emptyList()),
                referenceItems = emptyMap(),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
            )

        val cfg = ast.pages[0].config
        assertEquals(9.0, cfg.insideBorderHeader?.topOffsetMm)
        assertEquals(7.5, cfg.insideBorderHeader?.offsetMm)
        assertEquals(12.0, cfg.insideBorderSubtitle?.offsetMm)
        assertEquals(6.5, cfg.insideBorderSectionTitle?.offsetMm)
        assertEquals(5.5, cfg.footnote?.offsetMm)
    }

    @Test
    fun `buildFromPageSet falls back to pageSet sectionIntroSpacing and sectionSummarySpacing`() {
        val pageSet =
            PageSetModel(
                id = "ps_spacing_fallback",
                name = "KGVI Album",
                title = "Great Britain",
                sectionIntroSpacing = 8.5,
                sectionSummarySpacing = 9.5,
            )
        val page =
            PageModel(
                id = "p_spacing_fallback",
                pageSetId = "ps_spacing_fallback",
                sequence = 1L,
                name = "1937 Definitives",
                sectionIntro = "Intro text here",
                sectionSummary = "Summary text here",
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to emptyList()),
                referenceItems = emptyMap(),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
            )

        val astPage = ast.pages[0]
        val textBlocks = astPage.nodes.filterIsInstance<AstPageNode.TextBlock>()
        val introBlock = textBlocks.find { it.text.contains("Intro text here") }
        val summaryBlock = textBlocks.find { it.text.contains("Summary text here") }

        assertNotNull(introBlock)
        assertEquals(8.5, introBlock.vspaceMm)

        assertNotNull(summaryBlock)
        // summaryBlock vspace is from paragraph node, but preceding vertical space or block has 9.5
        val vspaceNodes = astPage.nodes.filterIsInstance<AstPageNode.VerticalSpace>()
        assertTrue(vspaceNodes.any { it.heightMm == 9.5 })
    }

    @Test
    fun `buildFromPageSet omits issue year when showIssueYear is false on page`() {
        val pageSet =
            PageSetModel(
                id = "ps_year",
                name = "KGVI Album",
            )
        val page =
            PageModel(
                id = "p_year",
                pageSetId = "ps_year",
                sequence = 1L,
                name = "1937 Definitives",
                showIssueYear = false,
                showCatalogCode = true,
            )
        val elem =
            PageElementModel(
                id = "elem1",
                pageId = "p_year",
                sequence = 1L,
                elementType = PageElementType.ITEM,
                referenceItemId = "ref1",
                width = 25.0,
                height = 30.0,
            )
        val refItem =
            ReferenceItemModel(
                id = "ref1",
                title = "1d Scarlet",
                catalogCode = "SG 464",
                issueYear = 1937,
            )

        val ast =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(page to listOf(elem)),
                referenceItems = mapOf("ref1" to refItem),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
            )

        val astPage = ast.pages[0]
        val rows = astPage.nodes.filterIsInstance<AstPageNode.ItemRow>()
        assertTrue(rows.isNotEmpty())
        val item = rows.first().items.first() as AstRowItem.ItemBox
        // With only catalog code shown (single footer item), it should be centered
        assertEquals("", item.footerLeftText)
        assertEquals("SG 464", item.footerCenterText)
        assertEquals("", item.footerRightText)

        // When both are enabled, it should use left and right
        val bothPage = page.copy(showIssueYear = true, showCatalogCode = true)
        val astBoth =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(bothPage to listOf(elem)),
                referenceItems = mapOf("ref1" to refItem),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
            )
        val itemBoth = astBoth.pages[0].nodes.filterIsInstance<AstPageNode.ItemRow>().first().items.first() as AstRowItem.ItemBox
        assertEquals("SG 464", itemBoth.footerLeftText)
        assertEquals("", itemBoth.footerCenterText)
        assertEquals("1937", itemBoth.footerRightText)

        // When only issue year is enabled (single footer item), it should be centered
        val yearOnlyPage = page.copy(showIssueYear = true, showCatalogCode = false)
        val astYearOnly =
            builder.buildFromPageSet(
                pageSet = pageSet,
                pages = listOf(yearOnlyPage to listOf(elem)),
                referenceItems = mapOf("ref1" to refItem),
                templateContent = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
            )
        val itemYearOnly = astYearOnly.pages[0].nodes.filterIsInstance<AstPageNode.ItemRow>().first().items.first() as AstRowItem.ItemBox
        assertEquals("", itemYearOnly.footerLeftText)
        assertEquals("1937", itemYearOnly.footerCenterText)
        assertEquals("", itemYearOnly.footerRightText)
    }
}

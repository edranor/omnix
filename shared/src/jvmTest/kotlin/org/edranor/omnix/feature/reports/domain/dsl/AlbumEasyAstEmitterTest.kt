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

import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import kotlin.test.Test
import kotlin.test.assertTrue

class AlbumEasyAstEmitterTest {
    private val emitter = AlbumEasyAstEmitter()
    private val builder = OmnixAstBuilder()

    @Test
    fun `emits valid AlbumEasy 4x commands from AST`() {
        val defaultConfig =
            AstPageConfig(
                widthMm = 215.9,
                heightMm = 279.4,
                leftMarginMm = 25.0,
                rightMarginMm = 12.0,
                topMarginMm = 15.0,
                bottomMarginMm = 15.0,
                horizontalSpacingMm = 5.0,
                verticalSpacingMm = 5.0,
                pageBorder = AstBorderSpec(0.5, 0.1, 0.0, 1.0),
                aboveBorderHeader =
                    AstRunningBandSpec(
                        centerText = "Header Text",
                        font = AstFontSpec("Times", 14.0, FontStyleSpec.BOLD),
                        offsetMm = 2.0,
                    ),
                footer =
                    AstRunningBandSpec(
                        rightText = "Page 1",
                        font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                        offsetMm = 0.0,
                    ),
            )

        val ast =
            OmnixAlbumAst(
                title = "Test Album",
                customFonts = listOf(AlbumEasyCustomFont("SERIF1", "Times New Roman")),
                defaultPageConfig = defaultConfig,
                pages =
                    listOf(
                        AstPage(
                            pageIndex = 1,
                            config = defaultConfig,
                            nodes =
                                listOf(
                                    AstPageNode.TextBlock(
                                        text = "Centered Text",
                                        isParagraph = false,
                                        font = AstFontSpec("Helvetica", 10.0, FontStyleSpec.NORMAL),
                                        align = TextBlockAlign.CENTER,
                                        boxBorderThicknessMm = 0.25,
                                    ),
                                    AstPageNode.TextBlock(
                                        text = "Paragraph content",
                                        isParagraph = true,
                                        font = AstFontSpec("Helvetica", 9.0, FontStyleSpec.NORMAL),
                                        align = TextBlockAlign.JUSTIFY,
                                        leftIndentMm = 5.0,
                                        rightIndentMm = 5.0,
                                        vspaceMm = 3.0,
                                    ),
                                    AstPageNode.HorizontalRule(thicknessMm = 0.3, vspaceMm = 2.0),
                                    AstPageNode.VerticalSpace(heightMm = 6.0),
                                    AstPageNode.ItemRow(
                                        align = RowAlignmentMode.EQUAL,
                                        font = AstFontSpec("Helvetica", 7.0, FontStyleSpec.NORMAL),
                                        borderThicknessMm = 0.25,
                                        horizontalSpacingMm = 5.0,
                                        verticalSpacingMm = 5.0,
                                        items =
                                            listOf(
                                                AstRowItem.ItemBox(
                                                    itemWidthMm = 30.0,
                                                    itemHeightMm = 40.0,
                                                    insideText = "1d\nBlack",
                                                    footerCenterText = "SG 1",
                                                ),
                                                AstRowItem.SpacerBox(widthMm = 10.0),
                                                AstRowItem.ItemBox(
                                                    itemWidthMm = 25.0,
                                                    itemHeightMm = 25.0,
                                                    path = "penny.jpg",
                                                    footerCenterText = "Specimen",
                                                    showFrame = true,
                                                ),
                                            ),
                                    ),
                                ),
                        ),
                    ),
            )

        val output = emitter.emit(ast)

        assertTrue(output.contains("ALBUM_TITLE (\"Test Album\")"))
        assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
        assertTrue(output.contains("ALBUM_PAGES_MARGINS (25.0 12.0 15.0 15.0)"))
        assertTrue(output.contains("ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)"))
        assertTrue(output.contains("ALBUM_PAGES_SPACING (5.0 5.0)"))
        assertTrue(output.contains("ALBUM_DEFINE_FONT (SERIF1 \"Times New Roman\")"))
        assertTrue(output.contains("ALBUM_PAGES_HEADER (TB 14.0 C \"Header Text\")"))
        assertTrue(output.contains("ALBUM_PAGES_HEADER_PAD (2.0)"))
        assertTrue(output.contains("ALBUM_PAGES_FOOTER (HN 8.0 R \"Page 1\")"))
        assertTrue(output.contains("PAGE_START"))
        assertTrue(output.contains("PAGE_TEXT_CENTRE (HN 10.0 \"Centered Text\")"))
        assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_START (HN 9.0 JUSTIFIED 5.0 3.0 5.0)"))
        assertTrue(output.contains("Paragraph content"))
        assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_END"))
        assertTrue(output.contains("PAGE_RULE_H (0.3 2.0 0.0 0.0)"))
        assertTrue(output.contains("PAGE_VSPACE (6.0)"))
        assertTrue(output.contains("ROW_START_ES (HN 7.0 0.25)"))
        assertTrue(output.contains("STAMP_ADD (30.0 40.0 \"1d\\nBlack\" \"\" \"SG 1\" \"\")"))
        assertTrue(output.contains("STAMP_ADD_BLANK (10.0"))
        assertTrue(output.contains("STAMP_ADD_IMG (25.0 25.0 \"penny.jpg\" \"\" \"Specimen\" \"\")"))
    }

    @Test
    fun `round-trips Omnix DSL script to AlbumEasy output`() {
        val dsl =
            """
            default_page_size 210.0, 297.0
            default_margins 20.0, 15.0, 15.0, 15.0
            page
                row align="fixed", font=font("Helvetica", 8.0)
                item 28.0, 32.0, inside="5c", footer_center="Cat 10"
            """.trimIndent()

        val ast = builder.parseScript(dsl)
        val txt = emitter.emit(ast)
        assertTrue(txt.contains("ALBUM_PAGES_SIZE (210.0 297.0)"))
        assertTrue(txt.contains("ROW_START_FS (HN 8.0 0.25 5.0)"))
        assertTrue(txt.contains("STAMP_ADD (28.0 32.0 \"5c\" \"\" \"Cat 10\" \"\")"))
    }

    @Test
    fun `emits ALBUM_PAGES_TITLE when insideBorderHeader is present in default config`() {
        val config =
            AstPageConfig(
                insideBorderHeader =
                    AstRunningBandSpec(
                        centerText = "Inside Title Text",
                        font = AstFontSpec("Times", 16.0, FontStyleSpec.BOLD),
                        offsetMm = 4.0,
                    ),
            )
        val ast =
            OmnixAlbumAst(
                title = "Album",
                defaultPageConfig = config,
                pages = listOf(AstPage(pageIndex = 1, config = config, nodes = emptyList())),
            )
        val txt = emitter.emit(ast)
        assertTrue(txt.contains("ALBUM_PAGES_TITLE (TB 16.0 \"Inside Title Text\" 4.0)"))
    }

    @Test
    fun `emits ALBUM_PAGES_TITLE override and empty reset on subsequent pages`() {
        val defaultConfig =
            AstPageConfig(
                insideBorderHeader =
                    AstRunningBandSpec(
                        centerText = "Default Inside Title",
                        font = AstFontSpec("Helvetica", 14.0, FontStyleSpec.NORMAL),
                        offsetMm = 5.0,
                    ),
            )
        val page1Config =
            defaultConfig.copy(
                insideBorderHeader =
                    AstRunningBandSpec(
                        centerText = "Page 1 Inside Title Override",
                        font = AstFontSpec("Helvetica", 14.0, FontStyleSpec.NORMAL),
                        offsetMm = 5.0,
                    ),
            )
        val page2Config = defaultConfig.copy(insideBorderHeader = null)

        val ast =
            OmnixAlbumAst(
                title = "Album",
                defaultPageConfig = defaultConfig,
                pages =
                    listOf(
                        AstPage(pageIndex = 1, config = page1Config, nodes = emptyList()),
                        AstPage(pageIndex = 2, config = page2Config, nodes = emptyList()),
                    ),
            )
        val txt = emitter.emit(ast)
        assertTrue(txt.contains("ALBUM_PAGES_TITLE (HN 14.0 \"Default Inside Title\" 5.0)"))
        assertTrue(txt.contains("ALBUM_PAGES_TITLE (HN 14.0 \"Page 1 Inside Title Override\" 5.0)"))
        assertTrue(txt.contains("ALBUM_PAGES_TITLE (\"\")"))
    }

    @Test
    fun `emits PAGE_TEXT_CENTRE for insideBorderSubtitle and insideBorderSectionTitle`() {
        val config =
            AstPageConfig(
                insideBorderSubtitle =
                    AstRunningBandSpec(
                        centerText = "King George VI",
                        font = AstFontSpec("Times", 14.0, FontStyleSpec.NORMAL),
                        offsetMm = 4.0,
                    ),
                insideBorderSectionTitle =
                    AstRunningBandSpec(
                        centerText = "Definitives 1939",
                        font = AstFontSpec("Times", 12.0, FontStyleSpec.NORMAL),
                        offsetMm = 3.0,
                    ),
            )
        val ast =
            OmnixAlbumAst(
                title = "Album",
                defaultPageConfig = config,
                pages = listOf(AstPage(pageIndex = 1, config = config, nodes = emptyList())),
            )
        val txt = emitter.emit(ast)
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (TN 14.0 \"King George VI\" 4.0)"))
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (TN 12.0 \"Definitives 1939\" 3.0)"))
    }

    @Test
    fun `emits sequential fallback and warning for MultiColumnSection`() {
        val config = AstPageConfig()
        val imgBox = AstRowItem.ItemBox(path = "stamps/img.png", itemWidthMm = 40.0, itemHeightMm = 30.0)
        val imgRow =
            AstPageNode.ItemRow(
                font = AstFontSpec("Helvetica", 10.0),
                borderThicknessMm = 0.0,
                horizontalSpacingMm = 5.0,
                verticalSpacingMm = 5.0,
                items = listOf(imgBox),
            )
        val textBox =
            AstPageNode.TextBlock(
                text = "Paragraph text content.",
                isParagraph = true,
                font = AstFontSpec("Helvetica", 10.0),
                align = TextBlockAlign.JUSTIFY,
            )

        val section =
            AstPageNode.MultiColumnSection(
                columnWidthsMm = listOf(40.0, 100.0),
                gapMm = 5.0,
                columns = listOf(listOf(imgRow), listOf(textBox)),
            )

        val ast =
            OmnixAlbumAst(
                title = "Album",
                defaultPageConfig = config,
                pages = listOf(AstPage(pageIndex = 1, config = config, nodes = listOf(section))),
            )

        val result = emitter.emitWithWarnings(ast)
        assertTrue(result.warnings.any { it.contains("Multi-column layout is not supported by AlbumEasy") })
        assertTrue(result.content.contains("STAMP_ADD_IMG (40.0 30.0 \"stamps/img.png\" \"\" \"\" \"\")"))
        assertTrue(result.content.contains("PAGE_TEXT_PARAGRAPH_START"))
        assertTrue(result.content.contains("Paragraph text content."))
    }

    @Test
    fun `emits ALBUM_DEFINE_FONT automatically when Caladea is used in paragraph`() {
        val config = AstPageConfig()
        val paragraphNode =
            AstPageNode.TextBlock(
                text = "Following the accession of King George VI...",
                isParagraph = true,
                font = AstFontSpec("Caladea", 10.0, FontStyleSpec.NORMAL),
                align = TextBlockAlign.JUSTIFY,
                leftIndentMm = 0.0,
                rightIndentMm = 0.0,
                vspaceMm = 8.0,
            )

        val ast =
            OmnixAlbumAst(
                title = "GB KGVI",
                defaultPageConfig = config,
                pages = listOf(AstPage(pageIndex = 1, config = config, nodes = listOf(paragraphNode))),
            )

        val txt = emitter.emit(ast)
        assertTrue(txt.contains("ALBUM_DEFINE_FONT (Caladea \"Caladea\")"), "Must define Caladea custom font")
        assertTrue(
            txt.contains("PAGE_TEXT_PARAGRAPH_START (Caladea 10.0 JUSTIFIED 0.0 8.0 0.0)"),
            "Must use Caladea font identifier in paragraph",
        )
        assertTrue(txt.contains("Following the accession of King George VI..."))
    }

    @Test
    fun `emits style-specific ALBUM_DEFINE_FONT variants for bold and italic non-standard fonts`() {
        val config = AstPageConfig()
        val titleNode =
            AstPageNode.TextBlock(
                text = "Bold Heading",
                isParagraph = false,
                font = AstFontSpec("Carlito", 14.0, FontStyleSpec.BOLD),
                align = TextBlockAlign.CENTER,
            )
        val italicNode =
            AstPageNode.TextBlock(
                text = "Italic Commentary",
                isParagraph = false,
                font = AstFontSpec("Pagella", 11.0, FontStyleSpec.ITALIC),
                align = TextBlockAlign.CENTER,
            )
        val bonumBoldItalicNode =
            AstPageNode.TextBlock(
                text = "Bold Italic Note",
                isParagraph = false,
                font = AstFontSpec("Bonum", 10.0, FontStyleSpec.BOLD_ITALIC),
                align = TextBlockAlign.CENTER,
            )
        val garamondNode =
            AstPageNode.TextBlock(
                text = "Garamond Subheading",
                isParagraph = false,
                font = AstFontSpec("Garamond", 12.0, FontStyleSpec.NORMAL),
                align = TextBlockAlign.CENTER,
            )

        val ast =
            OmnixAlbumAst(
                title = "Font Style Test",
                defaultPageConfig = config,
                pages =
                    listOf(
                        AstPage(
                            pageIndex = 1,
                            config = config,
                            nodes =
                                listOf(
                                    titleNode,
                                    italicNode,
                                    bonumBoldItalicNode,
                                    garamondNode,
                                ),
                        ),
                    ),
            )

        val txt = emitter.emit(ast)
        assertTrue(txt.contains("ALBUM_DEFINE_FONT (Carlito_B \"Carlito Bold\")"))
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (Carlito_B 14.0 \"Bold Heading\")"))

        assertTrue(txt.contains("ALBUM_DEFINE_FONT (Pagella_I \"TeX Gyre Pagella Italic\")"))
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (Pagella_I 11.0 \"Italic Commentary\")"))

        assertTrue(txt.contains("ALBUM_DEFINE_FONT (Bonum_BI \"TeX Gyre Bonum Bold Italic\")"))
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (Bonum_BI 10.0 \"Bold Italic Note\")"))

        assertTrue(txt.contains("ALBUM_DEFINE_FONT (Garamond \"EB Garamond\")"))
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (Garamond 12.0 \"Garamond Subheading\")"))
    }

    @Test
    fun `does not emit ALBUM_DEFINE_FONT for standard AlbumEasy fonts`() {
        val config =
            AstPageConfig(
                defaultFont = AstFontSpec("Times", 10.0, FontStyleSpec.NORMAL),
            )
        val textNode =
            AstPageNode.TextBlock(
                text = "Standard Helvetica Text",
                isParagraph = false,
                font = AstFontSpec("Helvetica", 12.0, FontStyleSpec.BOLD),
                align = TextBlockAlign.CENTER,
            )

        val ast =
            OmnixAlbumAst(
                title = "Standard Fonts",
                defaultPageConfig = config,
                pages = listOf(AstPage(pageIndex = 1, config = config, nodes = listOf(textNode))),
            )

        val txt = emitter.emit(ast)
        assertTrue(!txt.contains("ALBUM_DEFINE_FONT"), "Must not emit ALBUM_DEFINE_FONT for standard AlbumEasy fonts")
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (HB 12.0 \"Standard Helvetica Text\")"))
    }

    @Test
    fun `emits ALBUM_PAGES_FOOTER for below-border page footer and inside-border footnote`() {
        val config =
            AstPageConfig(
                footnote =
                    AstRunningBandSpec(
                        centerText = "Continued on page 2",
                        font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                    ),
                pageFooter =
                    AstRunningBandSpec(
                        rightText = "GB Album 2026",
                        font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                        offsetMm = 2.0,
                    ),
            )

        val ast =
            OmnixAlbumAst(
                title = "Footnote Test",
                defaultPageConfig = config,
                pages = listOf(AstPage(pageIndex = 1, config = config, nodes = emptyList())),
            )

        val txt = emitter.emit(ast)
        assertTrue(txt.contains("ALBUM_PAGES_FOOTER (HN 8.0 R \"GB Album 2026\")"), "Must emit ALBUM_PAGES_FOOTER for page footer")
        assertTrue(txt.contains("ALBUM_PAGES_FOOTER_PAD (2.0)"), "Must emit ALBUM_PAGES_FOOTER_PAD for page footer offset")
        assertTrue(txt.contains("PAGE_TEXT_CENTRE (HN 8.0 \"Continued on page 2\""), "Must emit inside-border footnote text")
    }
}

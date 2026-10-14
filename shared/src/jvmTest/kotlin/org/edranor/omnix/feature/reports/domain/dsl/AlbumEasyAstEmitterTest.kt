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
}

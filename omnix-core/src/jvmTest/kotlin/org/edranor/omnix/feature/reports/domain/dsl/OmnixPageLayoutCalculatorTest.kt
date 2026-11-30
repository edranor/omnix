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

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OmnixPageLayoutCalculatorTest {
    @Test
    fun `positions inside-border titles and headings with vertical spacing metrics`() {
        val config =
            AstPageConfig(
                widthMm = 210.0,
                heightMm = 297.0,
                leftMarginMm = 20.0,
                rightMarginMm = 12.0,
                topMarginMm = 12.5,
                bottomMarginMm = 12.5,
                pageBorder = AstBorderSpec(0.5, 0.1, 0.0, 1.0),
                insideBorderHeader =
                    AstRunningBandSpec(
                        centerText = "Great Britain",
                        font = AstFontSpec("Times", 20.0, FontStyleSpec.BOLD),
                    ),
                insideBorderSubtitle =
                    AstRunningBandSpec(
                        centerText = "King George VI",
                        font = AstFontSpec("Times", 14.0, FontStyleSpec.NORMAL),
                    ),
                insideBorderSectionTitle =
                    AstRunningBandSpec(
                        centerText = "1937 Definitives",
                        font = AstFontSpec("Times", 12.0, FontStyleSpec.NORMAL),
                    ),
                titleTopOffset = 8.0,
                titleSpacing = 4.0,
                subtitleSpacing = 3.5,
                sectionTitleSpacing = 5.0,
            )

        val page = AstPage(pageIndex = 1, config = config, nodes = emptyList())
        val ast = OmnixAlbumAst(title = "Test Album", defaultPageConfig = config, pages = listOf(page))

        val layout = OmnixPageLayoutCalculator.calculateDocumentLayout(ast).first()
        val bandTexts = layout.bandTexts

        val title = bandTexts.find { it.lines.contains("Great Britain") }
        val subtitle = bandTexts.find { it.lines.contains("King George VI") }
        val sectionTitle = bandTexts.find { it.lines.contains("1937 Definitives") }

        assertNotNull(title, "Title band text should be present")
        assertNotNull(subtitle, "Subtitle band text should be present")
        assertNotNull(sectionTitle, "Section title band text should be present")

        // Title starts contentTop + titleTopOffset
        assertTrue(title.yMm > layout.topMarginMm)
        // Subtitle is below title + titleSpacing
        assertTrue(subtitle.yMm >= title.yMm + title.heightMm + 4.0 - 0.1)
        // Section title is below subtitle + subtitleSpacing
        assertTrue(sectionTitle.yMm >= subtitle.yMm + subtitle.heightMm + 3.5 - 0.1)
    }

    @Test
    fun `positions footnote inside bottom border and pageFooter below bottom border`() {
        val config =
            AstPageConfig(
                widthMm = 210.0,
                heightMm = 297.0,
                leftMarginMm = 20.0,
                rightMarginMm = 12.0,
                topMarginMm = 12.5,
                bottomMarginMm = 12.5,
                pageBorder = AstBorderSpec(0.5, 0.1, 0.0, 1.0),
                footnote =
                    AstRunningBandSpec(
                        centerText = "Continued: 1938 High Values",
                        font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                    ),
                pageFooter =
                    AstRunningBandSpec(
                        rightText = "Page 1 of 5",
                        font = AstFontSpec("Times", 9.0, FontStyleSpec.NORMAL),
                        offsetMm = 2.0,
                    ),
                footnoteBottomOffset = 4.0,
            )

        val page = AstPage(pageIndex = 1, config = config, nodes = emptyList())
        val ast = OmnixAlbumAst(title = "Test Album", defaultPageConfig = config, pages = listOf(page))

        val layout = OmnixPageLayoutCalculator.calculateDocumentLayout(ast).first()
        val bandTexts = layout.bandTexts

        val footnote = bandTexts.find { it.lines.contains("Continued: 1938 High Values") }
        val footer = bandTexts.find { it.lines.contains("Page 1 of 5") }

        assertNotNull(footnote, "Footnote should be positioned inside bandTexts")
        assertNotNull(footer, "PageFooter should be positioned inside bandTexts")

        // Footnote should be inside the border (y < height - bottomMargin)
        val borderBottom = layout.heightMm - layout.bottomMarginMm
        assertTrue(footnote.yMm + footnote.heightMm <= borderBottom)

        // Footer should be below the border (y >= borderBottom)
        assertTrue(footer.yMm >= borderBottom)
    }

    @Test
    fun `clamps pageFooter so it never extends beyond the physical page height even with large offset or tiny margin`() {
        val config =
            AstPageConfig(
                widthMm = 210.0,
                heightMm = 297.0,
                leftMarginMm = 10.0,
                rightMarginMm = 10.0,
                topMarginMm = 10.0,
                bottomMarginMm = 5.0,
                pageBorder = AstBorderSpec(0.5, 0.1, 0.0, 1.0),
                pageFooter =
                    AstRunningBandSpec(
                        rightText = "Generated 2026-10-19 | Page 1 of 1",
                        font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                        // Large offset that would normally push it off the 297mm page
                        offsetMm = 15.0,
                    ),
            )

        val page = AstPage(pageIndex = 1, config = config, nodes = emptyList())
        val ast = OmnixAlbumAst(title = "Test Album", defaultPageConfig = config, pages = listOf(page))

        val layout = OmnixPageLayoutCalculator.calculateDocumentLayout(ast).first()
        val footer = layout.bandTexts.find { it.lines.any { line -> line.contains("Generated 2026-10-19") } }

        assertNotNull(footer, "PageFooter should be present")
        assertTrue(
            footer.yMm + footer.heightMm <= config.heightMm,
            "Footer bottom (${footer.yMm + footer.heightMm}) must not exceed page height (${config.heightMm})",
        )
    }

    @Test
    fun `respects text block custom vspaceMm and does not add redundant defaultVerticalSpacingMm before item rows`() {
        val config =
            AstPageConfig(
                widthMm = 210.0,
                heightMm = 297.0,
                topMarginMm = 20.0,
                bottomMarginMm = 20.0,
                leftMarginMm = 20.0,
                rightMarginMm = 20.0,
                verticalSpacingMm = 8.0,
                pageBorder = null,
            )

        val textNodeWithVspace =
            AstPageNode.TextBlock(
                text = "Section Intro Text",
                isParagraph = true,
                font = AstFontSpec("Helvetica", 10.0),
                align = TextBlockAlign.CENTER,
                vspaceMm = 15.0,
            )

        val itemBox =
            AstRowItem.ItemBox(
                itemWidthMm = 30.0,
                itemHeightMm = 40.0,
            )
        val rowNode =
            AstPageNode.ItemRow(
                font = AstFontSpec("Helvetica", 8.0),
                borderThicknessMm = 0.2,
                horizontalSpacingMm = 5.0,
                verticalSpacingMm = 8.0,
                items = listOf(itemBox),
            )

        val pageWithVspace = AstPage(pageIndex = 1, config = config, nodes = listOf(textNodeWithVspace, rowNode))
        val layoutWithVspace =
            OmnixPageLayoutCalculator.calculateDocumentLayout(
                OmnixAlbumAst(title = "T1", defaultPageConfig = config, pages = listOf(pageWithVspace)),
            ).first()

        val textElement = layoutWithVspace.elements.filterIsInstance<PositionedTextBox>().first()
        val itemBoxElement = layoutWithVspace.elements.filterIsInstance<PositionedItemBox>().first()

        // The item box top (outerYMm) should be text bottom + 15.0 (the vspaceMm), WITHOUT adding verticalSpacingMm (8.0)
        val expectedYWithoutExtraDefaultSpacing = textElement.yMm + textElement.heightMm + 15.0
        assertTrue(
            kotlin.math.abs(itemBoxElement.outerYMm - expectedYWithoutExtraDefaultSpacing) < 0.01,
            "Item box outerYMm (${itemBoxElement.outerYMm}) should equal text bottom + vspaceMm ($expectedYWithoutExtraDefaultSpacing)",
        )

        // Contrast with a text block that has vspaceMm = 0.0: defaultVerticalSpacingMm (8.0) is added
        val textNodeWithoutVspace =
            AstPageNode.TextBlock(
                text = "Section Intro Text",
                isParagraph = true,
                font = AstFontSpec("Helvetica", 10.0),
                align = TextBlockAlign.CENTER,
                vspaceMm = 0.0,
            )
        val pageWithoutVspace = AstPage(pageIndex = 1, config = config, nodes = listOf(textNodeWithoutVspace, rowNode))
        val layoutWithoutVspace =
            OmnixPageLayoutCalculator.calculateDocumentLayout(
                OmnixAlbumAst(title = "T2", defaultPageConfig = config, pages = listOf(pageWithoutVspace)),
            ).first()

        val textElement2 = layoutWithoutVspace.elements.filterIsInstance<PositionedTextBox>().first()
        val itemBoxElement2 = layoutWithoutVspace.elements.filterIsInstance<PositionedItemBox>().first()
        val expectedYWithDefaultSpacing = textElement2.yMm + textElement2.heightMm + 8.0
        assertTrue(
            kotlin.math.abs(itemBoxElement2.outerYMm - expectedYWithDefaultSpacing) < 0.01,
            "Item box outerYMm (${itemBoxElement2.outerYMm}) should equal text bottom + defaultVerticalSpacingMm ($expectedYWithDefaultSpacing)",
        )
    }

    @Test
    fun `expands total_pages and page_number placeholders in running band`() {
        val config =
            AstPageConfig(
                widthMm = 210.0,
                heightMm = 297.0,
                footer =
                    AstRunningBandSpec(
                        rightText = "Page {page_number} of {total_pages}",
                        font = AstFontSpec("Helvetica", 8.0),
                    ),
            )
        val p1 = AstPage(pageIndex = 1, config = config, nodes = emptyList())
        val p2 = AstPage(pageIndex = 2, config = config, nodes = emptyList())
        val ast = OmnixAlbumAst(title = "MultiPage", defaultPageConfig = config, pages = listOf(p1, p2))

        val layouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
        kotlin.test.assertEquals(2, layouts.size)

        val bandText1 = layouts[0].bandTexts.first { it.align == TextBlockAlign.RIGHT }
        val bandText2 = layouts[1].bandTexts.first { it.align == TextBlockAlign.RIGHT }

        kotlin.test.assertEquals("Page 1 of 2", bandText1.lines.first())
        kotlin.test.assertEquals("Page 2 of 2", bandText2.lines.first())
    }

    @Test
    fun `expands uppercase TOTAL_PAGES and PAGE_NUMBER placeholders in running band`() {
        val config =
            AstPageConfig(
                widthMm = 210.0,
                heightMm = 297.0,
                footer =
                    AstRunningBandSpec(
                        rightText = "Page {PAGE_NUMBER} of {TOTAL_PAGES}",
                        font = AstFontSpec("Helvetica", 8.0),
                    ),
            )
        val p1 = AstPage(pageIndex = 1, config = config, nodes = emptyList())
        val p2 = AstPage(pageIndex = 2, config = config, nodes = emptyList())
        val ast = OmnixAlbumAst(title = "MultiPageUpper", defaultPageConfig = config, pages = listOf(p1, p2))

        val layouts = OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
        kotlin.test.assertEquals(2, layouts.size)

        val bandText1 = layouts[0].bandTexts.first { it.align == TextBlockAlign.RIGHT }
        val bandText2 = layouts[1].bandTexts.first { it.align == TextBlockAlign.RIGHT }

        kotlin.test.assertEquals("Page 1 of 2", bandText1.lines.first())
        kotlin.test.assertEquals("Page 2 of 2", bandText2.lines.first())
    }
}

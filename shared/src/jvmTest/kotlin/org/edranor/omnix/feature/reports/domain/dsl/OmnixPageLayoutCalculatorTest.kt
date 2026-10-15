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
}

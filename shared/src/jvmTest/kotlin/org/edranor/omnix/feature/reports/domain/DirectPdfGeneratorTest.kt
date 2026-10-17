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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.test.runTest
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.edranor.omnix.feature.reports.domain.dsl.AstBorderSpec
import org.edranor.omnix.feature.reports.domain.dsl.AstFontSpec
import org.edranor.omnix.feature.reports.domain.dsl.AstPage
import org.edranor.omnix.feature.reports.domain.dsl.AstPageConfig
import org.edranor.omnix.feature.reports.domain.dsl.AstPageNode
import org.edranor.omnix.feature.reports.domain.dsl.AstRowItem
import org.edranor.omnix.feature.reports.domain.dsl.AstRunningBandSpec
import org.edranor.omnix.feature.reports.domain.dsl.FontStyleSpec
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst
import org.edranor.omnix.feature.reports.domain.dsl.RowAlignmentMode
import org.edranor.omnix.feature.reports.domain.dsl.TextBlockAlign
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DirectPdfGeneratorTest {
    private val generator = DirectPdfGenerator()

    @Test
    fun `generates valid multi-page PDF with borders titles paragraphs rules and stamp boxes`() =
        runTest {
            val tempDir = Files.createTempDirectory("omnix_pdf_test")
            val pdfFile = tempDir.resolve("output.pdf").toFile()

            val page1Config =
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
                            centerText = "GREAT BRITAIN",
                            font = AstFontSpec("Times", 14.0, FontStyleSpec.BOLD),
                            offsetMm = 2.0,
                        ),
                    footer =
                        AstRunningBandSpec(
                            centerText = "Page 1",
                            font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                            offsetMm = 0.0,
                        ),
                )

            val page2Config =
                AstPageConfig(
                    widthMm = 210.0,
                    heightMm = 297.0,
                    leftMarginMm = 20.0,
                    rightMarginMm = 15.0,
                    topMarginMm = 15.0,
                    bottomMarginMm = 15.0,
                    horizontalSpacingMm = 5.0,
                    verticalSpacingMm = 5.0,
                    pageBorder = null,
                    aboveBorderHeader = null,
                    footer =
                        AstRunningBandSpec(
                            rightText = "Page 2",
                            font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                            offsetMm = 0.0,
                        ),
                )

            val ast =
                OmnixAlbumAst(
                    title = "Native PDF Test",
                    defaultPageConfig = page1Config,
                    pages =
                        listOf(
                            AstPage(
                                pageIndex = 1,
                                config = page1Config,
                                nodes =
                                    listOf(
                                        AstPageNode.TextBlock(
                                            text = "1840 Queen Victoria",
                                            isParagraph = false,
                                            font = AstFontSpec("Times", 16.0, FontStyleSpec.BOLD),
                                            align = TextBlockAlign.CENTER,
                                            vspaceMm = 4.0,
                                        ),
                                        AstPageNode.TextBlock(
                                            text = "Bordered Section Heading",
                                            isParagraph = false,
                                            font = AstFontSpec("Helvetica", 10.0, FontStyleSpec.BOLD),
                                            align = TextBlockAlign.CENTER,
                                            boxBorderThicknessMm = 0.3,
                                        ),
                                        AstPageNode.TextBlock(
                                            text = "The Penny Black was the world's first adhesive postage stamp used in a public postal system.",
                                            isParagraph = true,
                                            font = AstFontSpec("Helvetica", 9.0, FontStyleSpec.NORMAL),
                                            align = TextBlockAlign.JUSTIFY,
                                            leftIndentMm = 4.0,
                                            rightIndentMm = 4.0,
                                            vspaceMm = 3.0,
                                            boxBorderThicknessMm = 0.3,
                                        ),
                                        AstPageNode.HorizontalRule(thicknessMm = 0.25, vspaceMm = 2.0),
                                        AstPageNode.ItemRow(
                                            align = RowAlignmentMode.EQUAL,
                                            font = AstFontSpec("Helvetica", 7.0, FontStyleSpec.NORMAL),
                                            borderThicknessMm = 0.25,
                                            horizontalSpacingMm = 5.0,
                                            verticalSpacingMm = 5.0,
                                            items =
                                                listOf(
                                                    AstRowItem.ItemBox(
                                                        itemWidthMm = 24.0,
                                                        itemHeightMm = 28.0,
                                                        insideText = "1d\nBlack",
                                                        footerCenterText = "SG 1",
                                                    ),
                                                    AstRowItem.ItemBox(
                                                        itemWidthMm = 24.0,
                                                        itemHeightMm = 28.0,
                                                        insideText = "2d\nBlue",
                                                        footerCenterText = "SG 4",
                                                    ),
                                                ),
                                        ),
                                    ),
                            ),
                            AstPage(
                                pageIndex = 2,
                                config = page2Config,
                                nodes =
                                    listOf(
                                        AstPageNode.TextBlock(
                                            text = "Second Page Title",
                                            isParagraph = false,
                                            font = AstFontSpec("Helvetica", 14.0, FontStyleSpec.NORMAL),
                                            align = TextBlockAlign.CENTER,
                                            vspaceMm = 3.0,
                                        ),
                                    ),
                            ),
                        ),
                )

            val result = generator.generatePdf(ast, pdfFile.absolutePath, tempDir.toFile().absolutePath)
            assertTrue(result.success, "Expected PDF generation to succeed: ${result.errorMessage}")
            assertTrue(pdfFile.exists() && pdfFile.length() > 0)

            val headerBytes = pdfFile.readBytes().take(5).toByteArray().decodeToString()
            assertEquals("%PDF-", headerBytes)

            Loader.loadPDF(pdfFile).use { doc ->
                assertEquals(2, doc.numberOfPages)
                val extractedText = PDFTextStripper().getText(doc)
                assertTrue(extractedText.contains("GREAT BRITAIN"))
                assertTrue(extractedText.contains("1840 Queen Victoria"))
                assertTrue(extractedText.contains("Bordered Section Heading"))
                assertTrue(extractedText.contains("Penny Black"))
                assertTrue(extractedText.contains("SG 1"))
                assertTrue(extractedText.contains("Second Page Title"))
            }

            tempDir.toFile().deleteRecursively()
        }

    @Test
    fun `renders justified paragraph lines spanning full width from left to right edge`() =
        runTest {
            val tempDir = Files.createTempDirectory("omnix_pdf_justify_test")
            val pdfFile = tempDir.resolve("justified.pdf").toFile()

            val pageConfig =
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
                )

            val longParagraph =
                "The Penny Black was the world's first adhesive postage stamp used in a public postal system. " +
                    "It was first issued in the United Kingdom on 1 May 1840, for official use from 6 May of that year. " +
                    "It features a profile of Queen Victoria engraved by Frederick Heath after a sketch by William Wyon."

            val ast =
                OmnixAlbumAst(
                    title = "Justification Test",
                    defaultPageConfig = pageConfig,
                    pages =
                        listOf(
                            AstPage(
                                pageIndex = 1,
                                config = pageConfig,
                                nodes =
                                    listOf(
                                        AstPageNode.TextBlock(
                                            text = longParagraph,
                                            isParagraph = true,
                                            font = AstFontSpec("Helvetica", 10.0, FontStyleSpec.NORMAL),
                                            align = TextBlockAlign.JUSTIFY,
                                        ),
                                    ),
                            ),
                        ),
                )

            val result = generator.generatePdf(ast, pdfFile.absolutePath, tempDir.toFile().absolutePath)
            assertTrue(result.success, "Expected PDF generation to succeed: ${result.errorMessage}")

            data class LineRange(
                val y: Float,
                val minX: Float,
                val maxX: Float,
                val text: String,
            )

            val lineRanges = mutableListOf<LineRange>()
            Loader.loadPDF(pdfFile).use { doc ->
                val stripper =
                    object : PDFTextStripper() {
                        override fun writeString(
                            text: String,
                            textPositions: MutableList<org.apache.pdfbox.text.TextPosition>,
                        ) {
                            if (textPositions.isNotEmpty()) {
                                val y = textPositions.first().yDirAdj
                                val minX = textPositions.minOf { it.xDirAdj }
                                val maxX = textPositions.maxOf { it.xDirAdj + it.widthDirAdj }
                                val existingIdx = lineRanges.indexOfFirst { kotlin.math.abs(it.y - y) < 1.5f }
                                if (existingIdx >= 0) {
                                    val prev = lineRanges[existingIdx]
                                    lineRanges[existingIdx] =
                                        prev.copy(
                                            minX = minOf(prev.minX, minX),
                                            maxX = maxOf(prev.maxX, maxX),
                                            text = "${prev.text} $text",
                                        )
                                } else {
                                    lineRanges.add(LineRange(y, minX, maxX, text))
                                }
                            }
                            super.writeString(text, textPositions)
                        }
                    }
                stripper.getText(doc)
            }

            assertTrue(lineRanges.size >= 3, "Expected at least 3 wrapped lines in paragraph, got ${lineRanges.size}")
            // Content left = 25.0 + 1.6 + 5.0 = 31.6mm; Content right = 215.9 - 12.0 - 1.6 - 5.0 = 197.3mm
            val expectedLeftPt = DirectPdfGenerator.mmToPt(31.6)
            val expectedRightPt = DirectPdfGenerator.mmToPt(197.3)

            // Non-final lines must be both left-aligned and right-aligned (full justification)
            for (i in 0 until lineRanges.lastIndex) {
                val line = lineRanges[i]
                assertTrue(
                    kotlin.math.abs(line.minX - expectedLeftPt) < 1.5f,
                    "Line $i minX (${line.minX}) should match expectedLeftPt ($expectedLeftPt)",
                )
                assertTrue(
                    kotlin.math.abs(line.maxX - expectedRightPt) < 2.5f,
                    "Line $i maxX (${line.maxX}) should match expectedRightPt ($expectedRightPt) for full justification",
                )
            }
            // Final line must start at expectedLeftPt and end well before expectedRightPt
            val lastLine = lineRanges.last()
            assertTrue(
                kotlin.math.abs(lastLine.minX - expectedLeftPt) < 1.5f,
                "Last line minX (${lastLine.minX}) should match expectedLeftPt ($expectedLeftPt)",
            )
            assertTrue(
                lastLine.maxX < expectedRightPt - 10f,
                "Last line maxX (${lastLine.maxX}) should not be stretched to expectedRightPt ($expectedRightPt)",
            )

            tempDir.toFile().deleteRecursively()
        }

    @Test
    fun `generates valid PDF using built-in Caladea Carlito Pagella Bonum and Garamond fonts`() =
        runTest {
            val tempDir = Files.createTempDirectory("omnix_builtin_fonts_test")
            val pdfFile = tempDir.resolve("fonts_output.pdf").toFile()

            val pageConfig =
                AstPageConfig(
                    widthMm = 210.0,
                    heightMm = 297.0,
                    leftMarginMm = 20.0,
                    rightMarginMm = 20.0,
                    topMarginMm = 20.0,
                    bottomMarginMm = 20.0,
                    aboveBorderHeader =
                        AstRunningBandSpec(
                            centerText = "Built-in Fonts Test",
                            font = AstFontSpec("Pagella", 14.0, FontStyleSpec.BOLD),
                        ),
                )

            val ast =
                OmnixAlbumAst(
                    title = "Built-in Fonts Test",
                    defaultPageConfig = pageConfig,
                    pages =
                        listOf(
                            AstPage(
                                pageIndex = 1,
                                config = pageConfig,
                                nodes =
                                    listOf(
                                        AstPageNode.TextBlock(
                                            text = "Caladea serif text sample",
                                            isParagraph = false,
                                            font = AstFontSpec("Caladea", 11.0, FontStyleSpec.NORMAL),
                                            align = TextBlockAlign.CENTER,
                                        ),
                                        AstPageNode.TextBlock(
                                            text = "Carlito sans-serif text sample",
                                            isParagraph = false,
                                            font = AstFontSpec("Carlito", 11.0, FontStyleSpec.BOLD),
                                            align = TextBlockAlign.CENTER,
                                        ),
                                        AstPageNode.TextBlock(
                                            text = "Pagella Palatino-compatible text sample",
                                            isParagraph = false,
                                            font = AstFontSpec("Pagella", 11.0, FontStyleSpec.ITALIC),
                                            align = TextBlockAlign.CENTER,
                                        ),
                                        AstPageNode.TextBlock(
                                            text = "Bonum Bookman-compatible text sample",
                                            isParagraph = false,
                                            font = AstFontSpec("Bonum", 11.0, FontStyleSpec.BOLD_ITALIC),
                                            align = TextBlockAlign.CENTER,
                                        ),
                                        AstPageNode.TextBlock(
                                            text = "Garamond elegant serif text sample",
                                            isParagraph = false,
                                            font = AstFontSpec("Garamond", 11.0, FontStyleSpec.NORMAL),
                                            align = TextBlockAlign.CENTER,
                                        ),
                                    ),
                            ),
                        ),
                )

            val result = generator.generatePdf(ast, pdfFile.absolutePath, tempDir.toString())
            assertTrue(result.success, "PDF generation should succeed, error: ${result.errorMessage}")
            assertTrue(pdfFile.exists(), "Output PDF must exist")
            assertTrue(pdfFile.length() > 0, "Output PDF must not be empty")

            Loader.loadPDF(pdfFile).use { doc ->
                val text = PDFTextStripper().getText(doc)
                assertTrue(text.contains("Built-in Fonts Test"), "PDF must contain header text")
                assertTrue(text.contains("Caladea serif text sample"), "PDF must contain Caladea text")
                assertTrue(text.contains("Carlito sans-serif text sample"), "PDF must contain Carlito text")
                assertTrue(text.contains("Pagella Palatino-compatible text sample"), "PDF must contain Pagella text")
                assertTrue(text.contains("Bonum Bookman-compatible text sample"), "PDF must contain Bonum text")
                assertTrue(text.contains("Garamond elegant serif text sample"), "PDF must contain Garamond text")
            }

            tempDir.toFile().deleteRecursively()
        }

    @Test
    fun `generates valid PDF with MultiColumnSection containing inline image and paragraph`() =
        runTest {
            val tempDir = Files.createTempDirectory("omnix_multicol_test")
            val pdfFile = tempDir.resolve("multicol.pdf").toFile()
            val imgFile = tempDir.resolve("sample.png").toFile()

            val image = java.awt.image.BufferedImage(10, 10, java.awt.image.BufferedImage.TYPE_INT_RGB)
            javax.imageio.ImageIO.write(image, "PNG", imgFile)

            val pageConfig =
                AstPageConfig(
                    widthMm = 210.0,
                    heightMm = 297.0,
                    leftMarginMm = 20.0,
                    rightMarginMm = 20.0,
                    topMarginMm = 20.0,
                    bottomMarginMm = 20.0,
                    horizontalSpacingMm = 5.0,
                    verticalSpacingMm = 5.0,
                )

            val ast =
                OmnixAlbumAst(
                    title = "MultiColumn Test",
                    defaultPageConfig = pageConfig,
                    pages =
                        listOf(
                            AstPage(
                                pageIndex = 1,
                                config = pageConfig,
                                nodes =
                                    listOf(
                                        AstPageNode.MultiColumnSection(
                                            columnWidthsMm = listOf(50.0, 115.0),
                                            gapMm = 5.0,
                                            columns =
                                                listOf(
                                                    listOf(
                                                        AstPageNode.ItemRow(
                                                            align = RowAlignmentMode.FIXED,
                                                            font = AstFontSpec("Helvetica", 8.0, FontStyleSpec.NORMAL),
                                                            borderThicknessMm = 0.2,
                                                            horizontalSpacingMm = 5.0,
                                                            verticalSpacingMm = 5.0,
                                                            items =
                                                                listOf(
                                                                    AstRowItem.ItemBox(
                                                                        itemWidthMm = 40.0,
                                                                        itemHeightMm = 30.0,
                                                                        path = imgFile.absolutePath,
                                                                        footerCenterText = "Inline Figure",
                                                                    ),
                                                                ),
                                                        ),
                                                    ),
                                                    listOf(
                                                        AstPageNode.TextBlock(
                                                            text = "This is a detailed paragraph displayed alongside the figure on its left.",
                                                            isParagraph = true,
                                                            font = AstFontSpec("Helvetica", 10.0, FontStyleSpec.NORMAL),
                                                            align = TextBlockAlign.LEFT,
                                                        ),
                                                    ),
                                                ),
                                        ),
                                    ),
                            ),
                        ),
                )

            val result = generator.generatePdf(ast, pdfFile.absolutePath, tempDir.toFile().absolutePath)
            assertTrue(result.success, "PDF generation should succeed: ${result.errorMessage}")
            assertTrue(pdfFile.exists() && pdfFile.length() > 0)

            Loader.loadPDF(pdfFile).use { doc ->
                val text = PDFTextStripper().getText(doc)
                assertTrue(text.contains("Inline Figure"))
                assertTrue(text.contains("alongside the figure"))
            }

            tempDir.toFile().deleteRecursively()
        }
}

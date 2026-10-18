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

package org.edranor.omnix.feature.reports.domain.dsl.emitters

import kotlinx.coroutines.test.runTest
import org.edranor.omnix.feature.reports.domain.dsl.ColumnAlign
import org.edranor.omnix.feature.reports.domain.dsl.GalleryCardSpec
import org.edranor.omnix.feature.reports.domain.dsl.GalleryNode
import org.edranor.omnix.feature.reports.domain.dsl.KpiCard
import org.edranor.omnix.feature.reports.domain.dsl.KpiGridNode
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst
import org.edranor.omnix.feature.reports.domain.dsl.ReportMode
import org.edranor.omnix.feature.reports.domain.dsl.TableColumnSpec
import org.edranor.omnix.feature.reports.domain.dsl.TableNode
import org.edranor.omnix.feature.reports.domain.dsl.TableRowSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmittersTest {
    private val sampleTableAst =
        OmnixReportAst(
            title = "Quarterly Valuation",
            subtitle = "Executive Summary",
            theme = "executive_navy",
            nodes =
                listOf(
                    KpiGridNode(
                        cards =
                            listOf(
                                KpiCard(label = "Total Items", value = "150"),
                                KpiCard(label = "Insured Value", value = "$3,450.00"),
                            ),
                    ),
                    TableNode(
                        columns =
                            listOf(
                                TableColumnSpec("Catalog Code", ColumnAlign.LEFT, 0.2),
                                TableColumnSpec("Title", ColumnAlign.LEFT, 0.5),
                                TableColumnSpec("Valuation", ColumnAlign.RIGHT, 0.3, isHighlighted = true),
                            ),
                        rows =
                            listOf(
                                TableRowSpec(listOf("GB-001", "Penny Black, 1d", "$250.00")),
                                TableRowSpec(listOf("US-C3a", "Inverted \"Jenny\"", "$500,000.00")),
                            ),
                        totalRow = TableRowSpec(listOf("Grand Total", "", "$500,250.00")),
                    ),
                ),
        )

    private val sampleGalleryAst =
        OmnixReportAst(
            title = "Web Showcase",
            mode = ReportMode.GALLERY,
            nodes =
                listOf(
                    GalleryNode(
                        cards =
                            listOf(
                                GalleryCardSpec(
                                    id = "item_1",
                                    title = "Penny Black",
                                    subtitle = "Great Britain (1840)",
                                    imagePath = "/images/penny.jpg",
                                    badge = "Mint",
                                    tags = listOf("GB-001", "Owned"),
                                ),
                            ),
                        enableSearch = true,
                    ),
                ),
        )

    @Test
    fun testHtmlReportEmitter_DocumentMode() =
        runTest {
            val emitter = HtmlReportEmitter()
            val html = emitter.emit(sampleTableAst)

            assertTrue(html.contains("<!DOCTYPE html>"))
            assertTrue(html.contains("<title>Quarterly Valuation</title>"))
            assertTrue(html.contains("Executive Summary"))
            assertTrue(html.contains("--accent-color"))
            assertTrue(html.contains("Total Items"))
            assertTrue(html.contains("150"))
            assertTrue(html.contains("table class=\"omnix-table"))
            assertTrue(html.contains("Catalog Code"))
            assertTrue(html.contains("Penny Black, 1d"))
            assertTrue(html.contains("col-highlight"))
            assertTrue(html.contains("Grand Total"))
        }

    @Test
    fun testHtmlReportEmitter_ExpandsFooterPlaceholders() =
        runTest {
            val ast =
                sampleTableAst.copy(
                    header =
                        org.edranor.omnix.feature.reports.domain.dsl.BandConfig(
                            "Catalog Header | {date:yyyy}",
                        ),
                    footer =
                        org.edranor.omnix.feature.reports.domain.dsl.BandConfig(
                            "Page {page_number} of {total_pages} | Upper: {PAGE_NUMBER}/{TOTAL_PAGES}",
                        ),
                )
            val emitter = HtmlReportEmitter()
            val html = emitter.emit(ast)

            assertTrue(html.contains("Page 1 of 1 | Upper: 1/1"))
            assertFalse(html.contains("{page_number}"))
            assertFalse(html.contains("{PAGE_NUMBER}"))
            assertFalse(html.contains("{total_pages}"))
            assertFalse(html.contains("{TOTAL_PAGES}"))
            assertFalse(html.contains("{date:yyyy}"))
        }

    @Test
    fun testHtmlReportEmitter_GalleryMode() =
        runTest {
            val emitter = HtmlReportEmitter()
            val html = emitter.emit(sampleGalleryAst)

            assertTrue(html.contains("gallery-grid"))
            assertTrue(html.contains("id=\"gallerySearch\""))
            assertTrue(html.contains("Penny Black"))
            assertTrue(html.contains("Great Britain (1840)"))
            assertTrue(html.contains("/images/penny.jpg"))
            assertTrue(html.contains("id=\"imageModal\""))
            assertTrue(html.contains("filterGallery()"))
            assertTrue(html.contains("openModal"))
        }

    @Test
    fun testCsvReportEmitter() =
        runTest {
            val emitter = CsvReportEmitter()
            val csv = emitter.emit(sampleTableAst)

            assertTrue(csv.contains("# Report: Quarterly Valuation"))
            assertTrue(csv.contains("# Total Items: 150"))
            assertTrue(csv.contains("Catalog Code,Title,Valuation"))
            // Check RFC 4180 escaping: Inverted "Jenny" -> "Inverted ""Jenny"""
            assertTrue(csv.contains("\"Inverted \"\"Jenny\"\"\""))
            // Check comma escaping: Penny Black, 1d -> "Penny Black, 1d"
            assertTrue(csv.contains("\"Penny Black, 1d\""))
            assertTrue(csv.contains("Grand Total,,$500,250.00") || csv.contains("\"$500,250.00\""))
        }

    @Test
    fun testMarkdownReportEmitter() =
        runTest {
            val emitter = MarkdownReportEmitter()
            val md = emitter.emit(sampleTableAst)

            assertTrue(md.contains("# Quarterly Valuation"))
            assertTrue(md.contains("*Executive Summary*"))
            assertTrue(md.contains("> **Total Items:** 150 | **Insured Value:** $3,450.00"))
            assertTrue(md.contains("| Catalog Code | Title | Valuation |"))
            assertTrue(md.contains("| :--- | :--- | ---: |"))
            assertTrue(md.contains("| GB-001 | Penny Black, 1d | $250.00 |"))
            assertTrue(md.contains("| **Grand Total** | **** | **$500,250.00** |"))
        }

    @Test
    fun testOmnixReportToAlbumAstMapper() {
        val mapper = org.edranor.omnix.feature.reports.domain.dsl.OmnixReportToAlbumAstMapper()
        val albumAst = mapper.mapToAlbumAst(sampleTableAst)

        assertEquals("Quarterly Valuation", albumAst.title)
        assertTrue(albumAst.pages.isNotEmpty())
        val firstPage = albumAst.pages[0]
        assertTrue(firstPage.nodes.isNotEmpty())
    }

    @Test
    fun testDirectPdfReportEmitter() =
        runTest {
            val tempPdf = java.io.File.createTempFile("report_test_", ".pdf")
            tempPdf.deleteOnExit()

            val emitter = DirectPdfReportEmitter()
            val result = emitter.emitPdf(sampleTableAst, tempPdf.absolutePath)

            assertTrue(result.success, "PDF generation failed: ${result.message}")
            assertTrue(tempPdf.exists())
            assertTrue(tempPdf.length() > 0)
        }
}

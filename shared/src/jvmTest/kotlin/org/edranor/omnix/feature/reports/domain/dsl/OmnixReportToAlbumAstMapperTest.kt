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
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OmnixReportToAlbumAstMapperTest {
    private val mapper = OmnixReportToAlbumAstMapper()

    @Test
    fun `stripHtmlAndDecodeEntities removes tags and decodes common entities`() {
        assertEquals("✓ Owned", mapper.stripHtmlAndDecodeEntities("<span class=\"badge badge-owned\">&check; Owned</span>"))
        assertEquals("★ Wanted", mapper.stripHtmlAndDecodeEntities("<span class=\"badge badge-wanted\">&starf; Wanted</span>"))
        assertEquals("○ Missing", mapper.stripHtmlAndDecodeEntities("<span class=\"badge badge-missing\">&#9675; Missing</span>"))
        assertEquals("Tom & Jerry — Vol 1", mapper.stripHtmlAndDecodeEntities("Tom &amp; Jerry &mdash; Vol 1"))
        assertEquals("Price: <$5.00>", mapper.stripHtmlAndDecodeEntities("Price: &lt;$5.00&gt;"))
    }

    @Test
    fun `maps TableNode into MultiColumnSection rows with aligned columns`() {
        val tableNode =
            TableNode(
                columns =
                    listOf(
                        TableColumnSpec(header = "Code", align = ColumnAlign.LEFT, widthPercentage = 0.20),
                        TableColumnSpec(header = "Year", align = ColumnAlign.CENTER, widthPercentage = 0.10),
                        TableColumnSpec(header = "Description", align = ColumnAlign.LEFT, widthPercentage = 0.40),
                        TableColumnSpec(header = "Status", align = ColumnAlign.CENTER, widthPercentage = 0.15),
                        TableColumnSpec(header = "Price", align = ColumnAlign.RIGHT, widthPercentage = 0.15),
                    ),
                rows =
                    listOf(
                        TableRowSpec(
                            cells =
                                listOf(
                                    "SG 1",
                                    "1840",
                                    "1d Penny Black",
                                    "<span class=\"badge badge-owned\">&check; Owned</span>",
                                    "£250.00",
                                ),
                        ),
                        TableRowSpec(
                            cells =
                                listOf(
                                    "SG 2",
                                    "1840",
                                    "2d Blue",
                                    "<span class=\"badge badge-missing\">&#9675; Missing</span>",
                                    "£450.00",
                                ),
                        ),
                    ),
                totalRow = TableRowSpec(cells = listOf("Total", "", "", "", "£700.00")),
                zebra = true,
            )

        val reportAst =
            OmnixReportAst(
                title = "Test Catalog",
                nodes = listOf(tableNode),
            )

        val albumAst = mapper.mapToAlbumAst(reportAst)
        val page = albumAst.pages.first()

        val multiCols = page.nodes.filterIsInstance<AstPageNode.MultiColumnSection>()
        // Header row + 2 data rows + 1 total row = 4 MultiColumnSections
        assertEquals(4, multiCols.size)

        // Check header row column widths and count
        val headerRow = multiCols[0]
        assertEquals(5, headerRow.columns.size)
        assertEquals(5, headerRow.columnWidthsMm.size)

        // Check data row 1: HTML stripped from cells
        val dataRow1 = multiCols[1]
        val statusCell = (dataRow1.columns[3].first() as AstPageNode.TextBlock)
        assertEquals("✓ Owned", statusCell.text)
        assertEquals(TextBlockAlign.CENTER, statusCell.align)

        val priceCell = (dataRow1.columns[4].first() as AstPageNode.TextBlock)
        assertEquals("£250.00", priceCell.text)
        assertEquals(TextBlockAlign.RIGHT, priceCell.align)

        // Check total row
        val totalRow = multiCols[3]
        val totalLabelCell = (totalRow.columns[0].first() as AstPageNode.TextBlock)
        assertEquals("Total", totalLabelCell.text)
        assertEquals(FontStyleSpec.BOLD, totalLabelCell.font.style)
    }

    @Test
    fun `maps progress-box paragraph to structured KPI metric cards`() {
        val progressHtml = "<div class=\"progress-box\"><div class=\"progress-header\"><span class=\"progress-title\">Collection Completion</span> <span class=\"progress-stat\">75.0% Complete</span></div><div class=\"bar-bg\"><div class=\"bar-fill\" style=\"width: 75.0%;\"></div></div><div class=\"progress-pills\"><span class=\"pill\">Owned: <strong>150</strong></span> <span class=\"pill\">Wanted: <strong>20</strong></span> <span class=\"pill\">Missing: <strong>30</strong></span> <span class=\"pill\">Total References: <strong>200</strong></span></div></div>"

        val reportAst =
            OmnixReportAst(
                title = "Progress Report",
                nodes = listOf(ParagraphNode(text = progressHtml)),
            )

        val albumAst = mapper.mapToAlbumAst(reportAst)
        val page = albumAst.pages.first()

        val kpiSection = page.nodes.filterIsInstance<AstPageNode.MultiColumnSection>().firstOrNull()
        assertNotNull(kpiSection, "Should map progress-box into a MultiColumnSection KPI row")
        assertEquals(5, kpiSection.columns.size)

        val firstCardText = (kpiSection.columns[0].first() as AstPageNode.TextBlock).text
        assertTrue(firstCardText.contains("75.0% Complete"))
        assertTrue(firstCardText.contains("Collection Completion"))

        // Ensure no raw HTML tags leaked into any TextBlock
        val allTextBlocks =
            page.nodes.flatMap { node ->
                when (node) {
                    is AstPageNode.TextBlock -> listOf(node)
                    is AstPageNode.MultiColumnSection -> node.columns.flatten().filterIsInstance<AstPageNode.TextBlock>()
                    else -> emptyList()
                }
            }
        for (tb in allTextBlocks) {
            assertFalse(tb.text.contains("<div"), "Raw HTML tag found in: ${tb.text}")
            assertFalse(tb.text.contains("<span"), "Raw HTML tag found in: ${tb.text}")
            assertFalse(tb.text.contains("<strong>"), "Raw HTML tag found in: ${tb.text}")
        }
    }

    @Test
    fun `preserves running band text and honors band alignment`() {
        val reportAst =
            OmnixReportAst(
                title = "Aligned Bands",
                header = BandConfig(text = "Top Header", align = ColumnAlign.CENTER),
                footer = BandConfig(text = "Generated: 2026-10-18 | Page {page_number} of {total_pages}", align = ColumnAlign.RIGHT),
                nodes = emptyList(),
            )

        val albumAst = mapper.mapToAlbumAst(reportAst)
        val page = albumAst.pages.first()

        val header = page.config.aboveBorderHeader
        assertNotNull(header)
        assertEquals("Top Header", header.centerText)
        assertEquals("", header.leftText)
        assertEquals("", header.rightText)

        val footer = page.config.footer
        assertNotNull(footer)
        assertEquals("", footer.centerText)
        assertEquals("", footer.leftText)
        assertEquals("Generated: 2026-10-18 | Page {page_number} of {total_pages}", footer.rightText)
    }
}

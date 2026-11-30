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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OmnixReportAstBuilderTest {
    private val builder = OmnixReportAstBuilder()

    @Test
    fun testParseDocumentHeaderAndConfig() {
        val script =
            """
            report title="Portfolio Valuation", subtitle="Q3 Audit", mode="document", theme="modern_dark"
            orientation "landscape"
            page_size "A4"
            margins 20.0, 15.0, 10.0, 10.0
            header "CONFIDENTIAL", font="Times", size=10.0, align="center"
            footer "Page {page_number}", font="Helvetica", size=8.0, align="right"
            """.trimIndent()

        val ast = builder.parseScript(script)
        assertEquals("Portfolio Valuation", ast.title)
        assertEquals("Q3 Audit", ast.subtitle)
        assertEquals(ReportMode.DOCUMENT, ast.mode)
        assertEquals("modern_dark", ast.theme)
        assertEquals(PageOrientation.LANDSCAPE, ast.config.orientation)
        assertEquals("A4", ast.config.pageSize)
        assertEquals(20.0, ast.config.marginsMm.top)
        assertEquals(15.0, ast.config.marginsMm.bottom)
        assertEquals(10.0, ast.config.marginsMm.left)
        assertEquals(10.0, ast.config.marginsMm.right)
        val header = assertNotNull(ast.header)
        assertEquals("CONFIDENTIAL", header.text)
        assertEquals("Times", header.font)
        assertEquals(ColumnAlign.CENTER, header.align)
        val footer = assertNotNull(ast.footer)
        assertEquals("Page {page_number}", footer.text)
        assertEquals(ColumnAlign.RIGHT, footer.align)
    }

    @Test
    fun testParseKpiGridWithConditionalsAndInterpolation() {
        val script =
            """
            kpi_grid columns=3, style="card"
                kpi "Total Items", value=summary.total_items
                kpi "Total Cost", value="{currency.symbol}{summary.total_cost}"
                if summary.wanted_count > 0
                    kpi "Wanted Items", value=summary.wanted_count, helper="High priority"
                end
            end
            """.trimIndent()

        val scope =
            mapOf(
                "summary" to
                    mapOf(
                        "total_items" to 150,
                        "total_cost" to 3450.50,
                        "wanted_count" to 5,
                    ),
                "currency" to
                    mapOf(
                        "symbol" to "£",
                    ),
            )

        val ast = builder.parseScript(script, scope)
        assertEquals(1, ast.nodes.size)
        val kpiGrid = ast.nodes[0] as KpiGridNode
        assertEquals(3, kpiGrid.columns)
        assertEquals("card", kpiGrid.style)
        assertEquals(3, kpiGrid.cards.size)

        assertEquals("Total Items", kpiGrid.cards[0].label)
        assertEquals("150", kpiGrid.cards[0].value)

        assertEquals("Total Cost", kpiGrid.cards[1].label)
        assertEquals("£3450.5", kpiGrid.cards[1].value)

        assertEquals("Wanted Items", kpiGrid.cards[2].label)
        assertEquals("5", kpiGrid.cards[2].value)
        assertEquals("High priority", kpiGrid.cards[2].helperText)
    }

    @Test
    fun testParseTableWithLoopAndFormatting() {
        val script =
            """
            table density="compact", zebra=true
                column "Code", align="left", width=20%
                column "Title", align="left", width=50%
                column "Price", align="right", width=30%, highlight=true

                for item in items
                    row [item.catalog_code, item.title, if_empty(item.price, "—")]
                end

                total_row ["Grand Total", "", "{currency.symbol}{summary.total}"]
            end
            """.trimIndent()

        val items =
            listOf(
                mapOf("catalogCode" to "GB-001", "title" to "Penny Black", "price" to 250.0),
                mapOf("catalog_code" to "GB-002", "title" to "Two Pence Blue", "price" to null),
            )

        val scope =
            mapOf(
                "items" to items,
                "currency" to mapOf("symbol" to "$"),
                "summary" to mapOf("total" to 250.0),
            )

        val ast = builder.parseScript(script, scope)
        assertEquals(1, ast.nodes.size)
        val table = ast.nodes[0] as TableNode

        assertEquals("compact", table.density)
        assertTrue(table.zebra)
        assertEquals(3, table.columns.size)
        assertEquals("Code", table.columns[0].header)
        assertEquals(ColumnAlign.LEFT, table.columns[0].align)
        assertEquals(0.2, table.columns[0].widthPercentage)

        assertEquals("Price", table.columns[2].header)
        assertEquals(ColumnAlign.RIGHT, table.columns[2].align)
        assertTrue(table.columns[2].isHighlighted)

        assertEquals(2, table.rows.size)
        assertEquals(listOf("GB-001", "Penny Black", "250.0"), table.rows[0].cells)
        assertEquals(listOf("GB-002", "Two Pence Blue", "—"), table.rows[1].cells)

        val totalRow = assertNotNull(table.totalRow)
        assertEquals(listOf("Grand Total", "", "$250.0"), totalRow.cells)
    }

    @Test
    fun testParseGalleryAndCards() {
        val script =
            """
            gallery search=true, filter=true, columns=4
                for item in items
                    card id=item.id, title=item.title, subtitle="{item.country} ({item.year})", image=item.image, badge=item.condition, tags=[item.code, item.status]
                end
            end
            """.trimIndent()

        val items =
            listOf(
                mapOf(
                    "id" to "1",
                    "title" to "Inverted Jenny",
                    "country" to "USA",
                    "year" to 1918,
                    "image" to "/images/jenny.jpg",
                    "condition" to "Mint",
                    "code" to "C3a",
                    "status" to "Owned",
                ),
            )

        val ast = builder.parseScript(script, mapOf("items" to items))
        assertEquals(1, ast.nodes.size)
        val gallery = ast.nodes[0] as GalleryNode
        assertTrue(gallery.enableSearch)
        assertTrue(gallery.enableFilter)
        assertEquals(4, gallery.columns)
        assertEquals(1, gallery.cards.size)

        val card = gallery.cards[0]
        assertEquals("1", card.id)
        assertEquals("Inverted Jenny", card.title)
        assertEquals("USA (1918)", card.subtitle)
        assertEquals("/images/jenny.jpg", card.imagePath)
        assertEquals("Mint", card.badge)
        assertEquals(listOf("C3a", "Owned"), card.tags)
    }

    @Test
    fun testParseHeadingParagraphDividerAndSpacer() {
        val script =
            """
            heading "Executive Summary", level=2
            paragraph "This report outlines all acquisitions made during the previous quarter.", align="left"
            divider style="dashed"
            spacer 12.5
            """.trimIndent()

        val ast = builder.parseScript(script)
        assertEquals(4, ast.nodes.size)

        val h = ast.nodes[0] as HeadingNode
        assertEquals(2, h.level)
        assertEquals("Executive Summary", h.text)

        val p = ast.nodes[1] as ParagraphNode
        assertEquals("This report outlines all acquisitions made during the previous quarter.", p.text)
        assertEquals(ColumnAlign.LEFT, p.align)

        val d = ast.nodes[2] as DividerNode
        assertEquals("dashed", d.style)

        val s = ast.nodes[3] as SpacerNode
        assertEquals(12.5, s.heightMm)
    }

    @Test
    fun testReportThemePresetsAndCssVariables() {
        val navy = ReportTheme.EXECUTIVE_NAVY
        assertEquals("executive_navy", navy.id)
        assertEquals("#0969da", navy.accentColor)

        val css = navy.toCssVariables()
        assertTrue(css.contains("--accent-color: #0969da"))
        assertTrue(css.contains("--surface-color: #ffffff"))

        val dark = ReportTheme.MODERN_DARK
        assertTrue(dark.isDark)

        val serialized = ReportTheme.toJson(navy)
        val deserialized = ReportTheme.fromJson(serialized)
        assertEquals(navy, deserialized)

        assertEquals(ReportTheme.EXECUTIVE_NAVY, ReportTheme.fromId("executive_navy"))
        assertEquals(ReportTheme.MODERN_DARK, ReportTheme.fromId("modern_dark"))
        assertEquals(ReportTheme.CLASSIC_PARCHMENT, ReportTheme.fromId("classic_parchment"))
        assertEquals(ReportTheme.COMPACT_LEDGER, ReportTheme.fromId("compact_ledger"))
    }

    @Test
    fun testDefaultThemeFallbackAndForceOverride() {
        val scriptNoTheme =
            """
            report title="Inventory List"
            """.trimIndent()

        // 1. Fallback to defaultTheme when not specified
        val ast1 = builder.parseScript(scriptNoTheme, defaultTheme = "classic_parchment")
        assertEquals("classic_parchment", ast1.theme)

        // 2. Template theme preserved when forceThemeOverride is false
        val scriptWithTheme =
            """
            report title="Inventory List", theme="compact_ledger"
            """.trimIndent()
        val ast2 = builder.parseScript(scriptWithTheme, defaultTheme = "modern_dark", forceThemeOverride = false)
        assertEquals("compact_ledger", ast2.theme)

        // 3. Template theme overridden when forceThemeOverride is true
        val ast3 = builder.parseScript(scriptWithTheme, defaultTheme = "modern_dark", forceThemeOverride = true)
        assertEquals("modern_dark", ast3.theme)
    }

    @Test
    fun testParseStockBookStripNodeWithCells() {
        val script =
            """
            report title="Stock Book Labels"
            stock_book_strip location="Stock Book 1 - Page 2", row_number=1, width=195.0, height=18.0
                cell line1="1/2p turquoise-blue", line2="X841, 1971", line3="2B • MNH", width=39.0
                cell line1="2/6 King George VI", line2="GB 476, 1939", line3="MNH • £12.50", width=39.0
            end
            """.trimIndent()

        val ast = builder.parseScript(script)
        val strip = ast.nodes.filterIsInstance<StockBookStripNode>().firstOrNull()
        assertNotNull(strip)
        assertEquals("Stock Book 1 - Page 2", strip.locationName)
        assertEquals(1, strip.rowNumber)
        assertEquals(195.0, strip.rowWidthMm)
        assertEquals(18.0, strip.stripHeightMm)
        assertEquals(2, strip.cells.size)

        val cell1 = strip.cells[0]
        assertEquals("1/2p turquoise-blue", cell1.line1)
        assertEquals("X841, 1971", cell1.line2)
        assertEquals("2B • MNH", cell1.line3)
        assertEquals(39.0, cell1.widthMm)

        val cell2 = strip.cells[1]
        assertEquals("2/6 King George VI", cell2.line1)
        assertEquals("GB 476, 1939", cell2.line2)
        assertEquals("MNH • £12.50", cell2.line3)
        assertEquals(39.0, cell2.widthMm)
    }
}

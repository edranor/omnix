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

import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.feature.reports.domain.dsl.ColumnAlign
import org.edranor.omnix.feature.reports.domain.dsl.DividerNode
import org.edranor.omnix.feature.reports.domain.dsl.GalleryNode
import org.edranor.omnix.feature.reports.domain.dsl.HeadingNode
import org.edranor.omnix.feature.reports.domain.dsl.KpiGridNode
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst
import org.edranor.omnix.feature.reports.domain.dsl.ParagraphNode
import org.edranor.omnix.feature.reports.domain.dsl.ReportMode
import org.edranor.omnix.feature.reports.domain.dsl.ReportPresentationManager
import org.edranor.omnix.feature.reports.domain.dsl.SpacerNode
import org.edranor.omnix.feature.reports.domain.dsl.StockBookStripNode
import org.edranor.omnix.feature.reports.domain.dsl.TableNode

/**
 * Transforms an [OmnixReportAst] into a responsive, self-contained HTML document
 * using the two-tier presentation shells and design tokens.
 */
class HtmlReportEmitter(
    private val presentationManager: ReportPresentationManager = ReportPresentationManager(),
) : StringReportEmitter {
    override suspend fun emit(ast: OmnixReportAst): String {
        val theme = presentationManager.resolveTheme(ast.theme)
        val baseCss = presentationManager.resolveShell("report_base.css") ?: getDefaultBaseCss()
        val themeCss = theme.toCssVariables()

        return when (ast.mode) {
            ReportMode.GALLERY -> emitGalleryHtml(ast, baseCss, themeCss)
            else -> emitDocumentHtml(ast, baseCss, themeCss)
        }
    }

    private suspend fun emitDocumentHtml(
        ast: OmnixReportAst,
        baseCss: String,
        themeCss: String,
    ): String {
        val shell = presentationManager.resolveShell("standard_report.html") ?: getDefaultDocumentShell()
        val contentSb = StringBuilder()

        for (node in ast.nodes) {
            when (node) {
                is KpiGridNode -> emitKpiGridHtml(node, contentSb)
                is TableNode -> emitTableHtml(node, contentSb)
                is HeadingNode -> contentSb.appendLine("""<h${node.level} class="heading">${escapeHtml(node.text)}</h${node.level}>""")
                is ParagraphNode -> {
                    val alignClass =
                        when (node.align) {
                            ColumnAlign.CENTER -> "text-center"
                            ColumnAlign.RIGHT -> "text-right"
                            else -> "text-left"
                        }
                    val isHtml = node.text.contains("<div") || node.text.contains("<span") || node.text.contains("<p") || node.text.contains("<strong")
                    if (isHtml) {
                        contentSb.appendLine(node.text)
                    } else {
                        contentSb.appendLine("""<p class="prose $alignClass">${escapeHtml(node.text)}</p>""")
                    }
                }
                is DividerNode -> contentSb.appendLine("""<hr class="divider" />""")
                is SpacerNode -> contentSb.appendLine("""<div class="spacer" style="height: ${node.heightMm}mm;"></div>""")
                is StockBookStripNode -> emitStockBookStripHtml(node, contentSb)
                else -> {}
            }
        }

        val subtitleHtml =
            if (!ast.subtitle.isNullOrBlank()) {
                """<p class="subtitle">${escapeHtml(ast.subtitle)}</p>"""
            } else {
                ""
            }

        val runningHeaderHtml =
            if (ast.header != null) {
                """<div class="running-band text-${ast.header.align.name.lowercase()}">${formatRunningBandHtml(ast.header.text)}</div>"""
            } else {
                ""
            }

        val footerHtml =
            if (ast.footer != null) {
                """<footer><div class="running-band text-${ast.footer.align.name.lowercase()}">${formatRunningBandHtml(
                    ast.footer.text,
                )}</div></footer>"""
            } else {
                ""
            }

        return shell
            .replace("{{TITLE}}", escapeHtml(ast.title))
            .replace("{{SUBTITLE}}", subtitleHtml)
            .replace("{{RUNNING_HEADER}}", runningHeaderHtml)
            .replace("{{BASE_CSS}}", baseCss)
            .replace("{{THEME_CSS}}", themeCss)
            .replace("{{CONTENT}}", contentSb.toString())
            .replace("{{FOOTER_SECTION}}", footerHtml)
    }

    private suspend fun emitGalleryHtml(
        ast: OmnixReportAst,
        baseCss: String,
        themeCss: String,
    ): String {
        val shell = presentationManager.resolveShell("gallery_showcase.html") ?: getDefaultGalleryShell()
        val searchJs = presentationManager.resolveShell("gallery_search.js") ?: ""
        val lightboxJs = presentationManager.resolveShell("lightbox.js") ?: ""

        val galleryNode = ast.nodes.filterIsInstance<GalleryNode>().firstOrNull()
        val kpiNode = ast.nodes.filterIsInstance<KpiGridNode>().firstOrNull()

        val kpiHtml = StringBuilder()
        if (kpiNode != null) {
            emitKpiGridHtml(kpiNode, kpiHtml)
        }

        val controlsHtml =
            if (galleryNode != null && galleryNode.enableSearch) {
                """
                <div class="controls-bar">
                    <input type="search" id="gallerySearch" class="search-box" placeholder="Search collection..." oninput="filterGallery()" />
                    <span class="stat-counter" id="searchCount">${galleryNode.cards.size} items</span>
                </div>
                """.trimIndent()
            } else {
                ""
            }

        val cardsHtml = StringBuilder()
        if (galleryNode != null) {
            for (card in galleryNode.cards) {
                val searchText =
                    buildString {
                        append(card.title)
                        if (!card.subtitle.isNullOrBlank()) append(" ").append(card.subtitle)
                        card.tags.forEach { append(" ").append(it) }
                    }

                val extraDataAttrs =
                    card.attributes.entries.joinToString("") { (k, v) ->
                        val attrName = "data-" + k.lowercase().replace('_', '-')
                        """ $attrName="${escapeHtml(v)}""""
                    }

                cardsHtml.appendLine(
                    """
                    <div class="gallery-card" data-search="${escapeHtml(
                        searchText,
                    )}" data-image="${escapeHtml(card.imagePath ?: "")}"$extraDataAttrs onclick="openModal(this)">
                        ${if (!card.imagePath.isNullOrBlank()) {
                        """<div class="card-img-wrap card-image-wrap"><img src="${escapeHtml(
                            card.imagePath,
                        )}" alt="${escapeHtml(card.title)}" class="card-image" loading="lazy" /></div>"""
                    } else {
                        ""
                    }}
                        <div class="card-body">
                            <div class="card-title">${escapeHtml(card.title)}</div>
                            ${if (!card.subtitle.isNullOrBlank()) {
                        """<div class="card-subtitle">${escapeHtml(
                            card.subtitle,
                        )}</div>"""
                    } else {
                        ""
                    }}
                            <div class="card-tags">
                                ${if (!card.badge.isNullOrBlank()) {
                        """<span class="tag-badge" style="color: var(--accent-color); font-weight: 600;">${escapeHtml(
                            card.badge,
                        )}</span>"""
                    } else {
                        ""
                    }}
                                ${card.tags.joinToString("\n") { """<span class="tag-badge">${escapeHtml(it)}</span>""" }}
                            </div>
                        </div>
                    </div>
                    """.trimIndent(),
                )
            }
        }

        val subtitleHtml =
            if (!ast.subtitle.isNullOrBlank()) {
                """<p class="subtitle">${escapeHtml(ast.subtitle)}</p>"""
            } else {
                ""
            }

        val footerHtml =
            if (ast.footer != null) {
                """<footer><div class="running-band text-${ast.footer.align.name.lowercase()}">${formatRunningBandHtml(
                    ast.footer.text,
                )}</div></footer>"""
            } else {
                ""
            }

        return shell
            .replace("{{TITLE}}", escapeHtml(ast.title))
            .replace("{{SUBTITLE}}", subtitleHtml)
            .replace("{{BASE_CSS}}", baseCss)
            .replace("{{THEME_CSS}}", themeCss)
            .replace("{{KPI_CONTENT}}", kpiHtml.toString())
            .replace("{{CONTROLS}}", controlsHtml)
            .replace("{{GALLERY_ITEMS}}", cardsHtml.toString())
            .replace("{{FOOTER_SECTION}}", footerHtml)
            .replace("{{SEARCH_JS}}", searchJs)
            .replace("{{LIGHTBOX_JS}}", lightboxJs)
    }

    private fun emitKpiGridHtml(
        node: KpiGridNode,
        sb: StringBuilder,
    ) {
        val colStyle = if (node.columns != null) "grid-template-columns: repeat(${node.columns}, 1fr);" else ""
        sb.appendLine("""<div class="kpi-grid" style="$colStyle">""")
        for (card in node.cards) {
            val isNeg = card.value.startsWith("-") || card.value.startsWith("-$") || card.value.contains("$-")
            val negClass = if (isNeg) " negative" else ""
            sb.appendLine(
                """
                <div class="kpi-card">
                    <div class="kpi-val$negClass">${escapeHtml(card.value)}</div>
                    <div class="kpi-lbl">${escapeHtml(card.label)}</div>
                    ${if (!card.helperText.isNullOrBlank()) """<div class="kpi-helper">${escapeHtml(card.helperText)}</div>""" else ""}
                </div>
                """.trimIndent(),
            )
        }
        sb.appendLine("</div>")
    }

    private fun emitTableHtml(
        node: TableNode,
        sb: StringBuilder,
    ) {
        val densityClass = "density-${node.density}"
        val zebraClass = if (node.zebra) "zebra" else ""

        sb.appendLine("""<div class="omnix-table-wrapper">""")
        sb.appendLine("""<table class="omnix-table $densityClass $zebraClass">""")

        // thead
        sb.appendLine("<thead><tr>")
        for (col in node.columns) {
            val alignClass =
                when (col.align) {
                    ColumnAlign.CENTER -> "text-center"
                    ColumnAlign.RIGHT -> "text-right"
                    else -> "text-left"
                }
            val widthStyle = if (col.widthPercentage != null) "style=\"width: ${(col.widthPercentage * 100).toInt()}%;\"" else ""
            sb.appendLine("""<th class="$alignClass" $widthStyle>${escapeHtml(col.header)}</th>""")
        }
        sb.appendLine("</tr></thead>")

        // tbody
        sb.appendLine("<tbody>")
        for (row in node.rows) {
            sb.appendLine("<tr>")
            for ((index, cell) in row.cells.withIndex()) {
                val col = node.columns.getOrNull(index)
                val alignClass =
                    when (col?.align) {
                        ColumnAlign.CENTER -> "text-center"
                        ColumnAlign.RIGHT -> "text-right"
                        else -> ""
                    }
                val highlightClass = if (col?.isHighlighted == true) "col-highlight" else ""
                val isNeg = cell.startsWith("-") || cell.startsWith("-$") || cell.contains("$-")
                val negClass = if (isNeg) "negative" else ""
                val customClass = col?.className ?: ""
                val cellClasses = listOf(alignClass, highlightClass, negClass, customClass).filter { it.isNotBlank() }.joinToString(" ")
                val cellContent = if (isHtmlMarkup(cell)) cell else escapeHtml(cell)
                val classAttr = if (cellClasses.isNotBlank()) """ class="$cellClasses"""" else ""
                sb.appendLine("""<td$classAttr>$cellContent</td>""")
            }
            sb.appendLine("</tr>")
        }
        sb.appendLine("</tbody>")

        // tfoot
        if (node.totalRow != null) {
            sb.appendLine("<tfoot><tr>")
            for ((index, cell) in node.totalRow.cells.withIndex()) {
                val col = node.columns.getOrNull(index)
                val alignClass =
                    when (col?.align) {
                        ColumnAlign.CENTER -> "text-center"
                        ColumnAlign.RIGHT -> "text-right"
                        else -> ""
                    }
                val customClass = col?.className ?: ""
                val cellClasses = listOf(alignClass, customClass).filter { it.isNotBlank() }.joinToString(" ")
                val cellContent = if (isHtmlMarkup(cell)) cell else escapeHtml(cell)
                val classAttr = if (cellClasses.isNotBlank()) """ class="$cellClasses"""" else ""
                sb.appendLine("""<td$classAttr>$cellContent</td>""")
            }
            sb.appendLine("</tr></tfoot>")
        }

        sb.appendLine("</table>")
        sb.appendLine("</div>")
    }

    private fun formatRunningBandHtml(rawText: String): String {
        val isoDate = getCurrentIsoDate()
        val parts = isoDate.split('-')
        val yearStr = parts.getOrElse(0) { "2026" }
        val monthStr = parts.getOrElse(1) { "01" }
        val dayStr = parts.getOrElse(2) { "01" }

        val expanded =
            rawText
                .replace(Regex("(?i)\\{page_number\\}"), "1")
                .replace(Regex("(?i)\\{(total_pages|page_count)\\}"), "1")
                .replace(Regex("(?i)\\{date(?::([^}]+))?\\}")) { match ->
                    val fmtPattern = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "yyyy-MM-dd"
                    fmtPattern
                        .replace("yyyy", yearStr)
                        .replace("MM", monthStr)
                        .replace("dd", dayStr)
                        .ifBlank { isoDate }
                }
        return escapeHtml(expanded)
    }

    private fun escapeHtml(text: String): String =
        text.replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun emitStockBookStripHtml(
        node: StockBookStripNode,
        sb: StringBuilder,
    ) {
        val wrapperClass = if (node.isCard) "stockbook-card-wrapper" else "stockbook-strip-wrapper"
        sb.appendLine("""<div class="$wrapperClass">""")

        val locText = if (!node.locationName.isNullOrBlank()) node.locationName else "Stock Book"
        if (!node.isCard) {
            sb.appendLine("""  <div class="stockbook-cut-guide">""")
            sb.appendLine(
                """    <span>✂ <strong>${escapeHtml(
                    locText,
                )}</strong> &mdash; Strip #${node.rowNumber} (${node.cells.size} stamps)</span>""",
            )
            sb.appendLine("""    <span>${node.rowWidthMm}mm &times; ${node.stripHeightMm}mm</span>""")
            sb.appendLine("""  </div>""")
        }

        val stripClass = if (node.isCard) "stockbook-card" else "stockbook-strip"
        sb.appendLine("""  <div class="$stripClass" style="width: ${node.rowWidthMm}mm; min-height: ${node.stripHeightMm}mm;">""")
        for (cell in node.cells) {
            val cellWidthStyle = if (cell.widthMm > 0) "width: ${cell.widthMm}mm;" else "flex: 1;"
            sb.appendLine("""    <div class="stockbook-cell" style="$cellWidthStyle min-height: ${node.stripHeightMm}mm;">""")
            sb.appendLine("""      <div class="stockbook-cell-inner">""")
            sb.appendLine("""        <div class="stockbook-line1">${escapeHtml(cell.line1)}</div>""")
            sb.appendLine("""        <div class="stockbook-line2">${escapeHtml(cell.line2)}</div>""")
            sb.appendLine("""        <div class="stockbook-line3">${escapeHtml(cell.line3)}</div>""")
            sb.appendLine("""      </div>""")
            if (!cell.qrSvg.isNullOrBlank()) {
                sb.appendLine("""      <div class="stockbook-cell-qr">${cell.qrSvg}</div>""")
            }
            sb.appendLine("""    </div>""")
        }
        sb.appendLine("""  </div>""")
        sb.appendLine("""</div>""")
    }

    private fun getDefaultBaseCss(): String =
        """
        body { font-family: sans-serif; padding: 24px; }
        .container { max-width: 1200px; margin: 0 auto; }
        table { width: 100%; border-collapse: collapse; }
        th, td { padding: 8px 12px; border-bottom: 1px solid #ddd; }
        .text-right { text-align: right; }
        .text-center { text-align: center; }
        """.trimIndent()

    private fun getDefaultDocumentShell(): String =
        """
        <!DOCTYPE html>
        <html><head><meta charset="UTF-8"><title>{{TITLE}}</title><style>{{BASE_CSS}}{{THEME_CSS}}</style></head>
        <body><div class="container"><header><h1>{{TITLE}}</h1>{{SUBTITLE}}</header><main>{{CONTENT}}</main>{{FOOTER_SECTION}}</div></body>
        </html>
        """.trimIndent()

    private fun getDefaultGalleryShell(): String =
        """
        <!DOCTYPE html>
        <html><head><meta charset="UTF-8"><title>{{TITLE}}</title><style>{{BASE_CSS}}{{THEME_CSS}}</style></head>
        <body><div class="container"><header><h1>{{TITLE}}</h1>{{SUBTITLE}}{{KPI_CONTENT}}</header>{{CONTROLS}}<main class="gallery-grid">{{GALLERY_ITEMS}}</main>{{FOOTER_SECTION}}</div>
        <script>{{SEARCH_JS}}{{LIGHTBOX_JS}}</script></body>
        </html>
        """.trimIndent()

    private fun isHtmlMarkup(cell: String): Boolean = HTML_TAG_SNIPPETS.any { cell.contains(it) }

    companion object {
        private val HTML_TAG_SNIPPETS = listOf("<a ", "</a>", "<span ", "<img ")
    }
}

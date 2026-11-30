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

import org.edranor.omnix.feature.reports.domain.dsl.BundleItemNode
import org.edranor.omnix.feature.reports.domain.dsl.ColumnAlign
import org.edranor.omnix.feature.reports.domain.dsl.DividerNode
import org.edranor.omnix.feature.reports.domain.dsl.GalleryNode
import org.edranor.omnix.feature.reports.domain.dsl.HeadingNode
import org.edranor.omnix.feature.reports.domain.dsl.KpiGridNode
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst
import org.edranor.omnix.feature.reports.domain.dsl.ParagraphNode
import org.edranor.omnix.feature.reports.domain.dsl.SpacerNode
import org.edranor.omnix.feature.reports.domain.dsl.StockBookStripNode
import org.edranor.omnix.feature.reports.domain.dsl.TableNode

/**
 * Transforms an [OmnixReportAst] into GitHub Flavored Markdown or Astro SSG articles.
 */
class MarkdownReportEmitter : StringReportEmitter {
    override suspend fun emit(ast: OmnixReportAst): String {
        // Special case: Directory bundle item with frontmatter
        val bundleItem = ast.nodes.filterIsInstance<BundleItemNode>().firstOrNull()
        if (bundleItem != null) {
            return emitBundleItem(bundleItem)
        }

        val sb = StringBuilder()
        sb.appendLine("# ${ast.title}")
        if (!ast.subtitle.isNullOrBlank()) {
            sb.appendLine("*${ast.subtitle}*")
        }
        sb.appendLine()

        for (node in ast.nodes) {
            when (node) {
                is KpiGridNode -> emitKpiGridMarkdown(node, sb)
                is TableNode -> emitTableMarkdown(node, sb)
                is GalleryNode -> emitGalleryMarkdown(node, sb)
                is HeadingNode -> {
                    val prefix = "#".repeat(node.level.coerceIn(1, 6))
                    sb.appendLine("$prefix ${convertHtmlToMarkdown(node.text)}")
                    sb.appendLine()
                }
                is ParagraphNode -> {
                    if (node.text.contains("progress-box")) {
                        val title = Regex("""<span class="progress-title">(.*?)</span>""").find(node.text)?.groupValues?.get(1)?.trim() ?: "Collection Completion"
                        val stat = Regex("""<span class="progress-stat">(.*?)</span>""").find(node.text)?.groupValues?.get(1)?.trim() ?: ""
                        val pills =
                            Regex("""<span class="pill">(.*?)</span>""").findAll(node.text).map { match ->
                                val withMdBold = match.groupValues[1].replace("<strong>", "**").replace("</strong>", "**")
                                stripHtmlAndDecodeEntities(withMdBold)
                            }.toList()
                        sb.appendLine("> **$title: $stat**")
                        if (pills.isNotEmpty()) {
                            sb.appendLine(">")
                            sb.appendLine("> " + pills.joinToString("  •  "))
                        }
                        sb.appendLine()
                    } else {
                        val cleanText = convertHtmlToMarkdown(node.text)
                        if (cleanText.isNotBlank()) {
                            sb.appendLine(cleanText)
                            sb.appendLine()
                        }
                    }
                }
                is DividerNode -> {
                    sb.appendLine("---")
                    sb.appendLine()
                }
                is SpacerNode -> sb.appendLine()
                is StockBookStripNode -> {
                    val loc = node.locationName ?: "Stock Book"
                    sb.appendLine("### $loc - Strip #${node.rowNumber} (${node.cells.size} stamps)")
                    sb.appendLine()
                    if (node.cells.isNotEmpty()) {
                        val headers = node.cells.mapIndexed { idx, _ -> "Pocket ${idx + 1}" }
                        sb.appendLine("| " + headers.joinToString(" | ") + " |")
                        sb.appendLine("| " + headers.joinToString(" | ") { "---" } + " |")
                        sb.appendLine("| " + node.cells.joinToString(" | ") { it.line1 } + " |")
                        sb.appendLine("| " + node.cells.joinToString(" | ") { it.line2 } + " |")
                        sb.appendLine("| " + node.cells.joinToString(" | ") { it.line3 } + " |")
                        sb.appendLine()
                    }
                }
                else -> {}
            }
        }

        return sb.toString()
    }

    private fun emitBundleItem(node: BundleItemNode): String {
        val sb = StringBuilder()
        sb.appendLine("---")
        for ((key, value) in node.frontmatter) {
            if (value != null) {
                if (value is String) {
                    sb.appendLine("$key: \"${value.replace("\"", "\\\"")}\"")
                } else {
                    sb.appendLine("$key: $value")
                }
            }
        }
        sb.appendLine("---")
        sb.appendLine()
        sb.append(node.markdownContent)
        return sb.toString()
    }

    private fun emitKpiGridMarkdown(
        node: KpiGridNode,
        sb: StringBuilder,
    ) {
        val summaryLine =
            node.cards.joinToString(" | ") { card ->
                "**${card.label}:** ${card.value}"
            }
        sb.appendLine("> $summaryLine")
        sb.appendLine()
    }

    private fun emitTableMarkdown(
        node: TableNode,
        sb: StringBuilder,
    ) {
        if (node.columns.isEmpty()) return

        val numCols = node.columns.size
        // Pre-clean cells to determine proper column widths
        val cleanedHeaders = node.columns.map { escapeMarkdownCell(it.header) }
        val cleanedRows =
            node.rows.map { row ->
                List(numCols) { colIdx ->
                    val cell = row.cells.getOrElse(colIdx) { "" }
                    escapeMarkdownCell(cell)
                }
            }
        val cleanedTotals =
            node.totalRow?.let { totalRow ->
                List(numCols) { colIdx ->
                    val cell = totalRow.cells.getOrElse(colIdx) { "" }
                    val clean = escapeMarkdownCell(cell)
                    if (clean.isNotBlank()) "**$clean**" else ""
                }
            }

        // 1. Calculate content widths
        val contentWidths =
            IntArray(numCols) { colIdx ->
                var maxLen = cleanedHeaders[colIdx].length
                for (row in cleanedRows) {
                    maxLen = maxOf(maxLen, row[colIdx].length)
                }
                if (cleanedTotals != null) {
                    maxLen = maxOf(maxLen, cleanedTotals[colIdx].length)
                }
                maxOf(maxLen, 3)
            }

        // 2. Calculate role-based minimum width for readability
        fun minWidthForHeader(header: String): Int {
            val h = header.lowercase()
            return when {
                h.contains("title") || h.contains("description") || h.contains("target item") || h.contains("notes") -> 50
                h.contains("location") -> 22
                h.contains("catalog") || h.contains("code") -> 20
                h.contains("country") -> 20
                h.contains("condition") -> 20
                h.contains("status") -> 18
                h.contains("face") || h.contains("value") || h.contains("price") || h.contains("cost") || h.contains("gain") -> 16
                h.contains("year") || h.contains("acquired") || h.contains("disposed") || h.contains("qty") -> 12
                else -> 14
            }
        }

        // 3. Proportional percentage widths if defined (target table width 200 chars)
        val anyHasPercentage = node.columns.any { it.widthPercentage != null }
        val targetTableWidth =
            if (anyHasPercentage) {
                maxOf(200.0, contentWidths.sum().toDouble())
            } else {
                contentWidths.sum().toDouble()
            }

        val colWidths =
            IntArray(numCols) { colIdx ->
                val col = node.columns[colIdx]
                val contentW = contentWidths[colIdx]
                val minRoleW = minWidthForHeader(col.header)
                val pctW = col.widthPercentage?.let { (targetTableWidth * it + 0.5).toInt() } ?: 0
                maxOf(contentW, minRoleW, pctW)
            }

        fun padCell(
            content: String,
            width: Int,
            align: ColumnAlign,
        ): String =
            when (align) {
                ColumnAlign.RIGHT -> content.padStart(width)
                ColumnAlign.CENTER -> {
                    val totalPad = (width - content.length).coerceAtLeast(0)
                    val leftPad = totalPad / 2
                    val rightPad = totalPad - leftPad
                    " ".repeat(leftPad) + content + " ".repeat(rightPad)
                }
                else -> content.padEnd(width)
            }

        // 1. Headers
        sb.appendLine(
            "| " +
                cleanedHeaders.mapIndexed { idx, h ->
                    padCell(h, colWidths[idx], node.columns[idx].align)
                }.joinToString(" | ") + " |",
        )

        // 2. Alignment separators
        sb.appendLine(
            "| " +
                node.columns.mapIndexed { idx, col ->
                    val w = colWidths[idx]
                    when (col.align) {
                        ColumnAlign.CENTER -> ":" + "-".repeat((w - 2).coerceAtLeast(1)) + ":"
                        ColumnAlign.RIGHT -> "-".repeat((w - 1).coerceAtLeast(2)) + ":"
                        else -> ":" + "-".repeat((w - 1).coerceAtLeast(2))
                    }
                }.joinToString(" | ") + " |",
        )

        // 3. Rows
        for (row in cleanedRows) {
            sb.appendLine(
                "| " +
                    row.mapIndexed { idx, cell ->
                        padCell(cell, colWidths[idx], node.columns[idx].align)
                    }.joinToString(" | ") + " |",
            )
        }

        // 4. Totals row
        if (cleanedTotals != null) {
            sb.appendLine(
                "| " +
                    cleanedTotals.mapIndexed { idx, cell ->
                        padCell(cell, colWidths[idx], node.columns[idx].align)
                    }.joinToString(" | ") + " |",
            )
        }
        sb.appendLine()
    }

    private fun emitGalleryMarkdown(
        node: GalleryNode,
        sb: StringBuilder,
    ) {
        for (card in node.cards) {
            sb.appendLine("### ${stripHtmlAndDecodeEntities(card.title)}")
            if (!card.subtitle.isNullOrBlank()) {
                sb.appendLine("*${stripHtmlAndDecodeEntities(card.subtitle)}*")
            }
            if (!card.imagePath.isNullOrBlank()) {
                sb.appendLine("![${stripHtmlAndDecodeEntities(card.title)}](${card.imagePath})")
            }
            if (card.tags.isNotEmpty()) {
                sb.appendLine("Tags: " + card.tags.joinToString(", ") { "`$it`" })
            }
            sb.appendLine()
        }
    }

    private fun escapeMarkdownCell(text: String): String {
        val clean = stripHtmlAndDecodeEntities(text)
        return clean.replace("|", "\\|").replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
    }

    internal fun convertHtmlToMarkdown(input: String): String {
        if (input.isEmpty()) return ""
        val text =
            input
                .replace(Regex("""<(strong|b)>(.*?)</\1>""", RegexOption.IGNORE_CASE)) { "**${it.groupValues[2]}**" }
                .replace(Regex("""<(em|i)>(.*?)</\1>""", RegexOption.IGNORE_CASE)) { "*${it.groupValues[2]}*" }
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""<p>(.*?)</p>""", RegexOption.IGNORE_CASE)) { "${it.groupValues[1]}\n\n" }

        return stripHtmlAndDecodeEntities(text)
    }

    internal fun stripHtmlAndDecodeEntities(input: String): String {
        if (input.isEmpty()) return ""
        // Strip HTML tags (e.g. <span class="badge ...">)
        var text = Regex("<[^>]*>").replace(input, "")

        text =
            text
                .replace("&nbsp;", " ")
                .replace("&check;", "✓")
                .replace("&starf;", "★")
                .replace("&#9675;", "○")
                .replace("&bull;", "•")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&amp;", "&")

        text =
            Regex("&#(\\d+);").replace(text) { match ->
                val code = match.groupValues[1].toIntOrNull()
                if (code != null && code in 32..65535) {
                    code.toChar().toString()
                } else {
                    match.value
                }
            }

        return text.trim()
    }
}

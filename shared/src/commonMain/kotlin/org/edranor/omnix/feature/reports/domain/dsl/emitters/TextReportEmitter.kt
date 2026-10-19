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
 * Transforms an [OmnixReportAst] into plain formatted text.
 */
class TextReportEmitter : StringReportEmitter {
    override suspend fun emit(ast: OmnixReportAst): String {
        val sb = StringBuilder()
        sb.appendLine(ast.title)
        sb.appendLine("=".repeat(ast.title.length.coerceAtLeast(40)))
        if (!ast.subtitle.isNullOrBlank()) {
            sb.appendLine(ast.subtitle)
            sb.appendLine()
        }

        for (node in ast.nodes) {
            when (node) {
                is KpiGridNode -> {
                    for (card in node.cards) {
                        sb.appendLine("  * ${card.label}: ${card.value}")
                    }
                    sb.appendLine()
                }
                is TableNode -> {
                    val headers = node.columns.map { stripHtmlAndDecodeEntities(it.header) }
                    sb.appendLine(headers.joinToString(" | "))
                    sb.appendLine("-".repeat(headers.joinToString(" | ").length.coerceAtLeast(20)))
                    for (row in node.rows) {
                        sb.appendLine(row.cells.map { stripHtmlAndDecodeEntities(it) }.joinToString(" | "))
                    }
                    if (node.totalRow != null) {
                        sb.appendLine("-".repeat(headers.joinToString(" | ").length.coerceAtLeast(20)))
                        sb.appendLine(node.totalRow.cells.map { stripHtmlAndDecodeEntities(it) }.joinToString(" | "))
                    }
                    sb.appendLine()
                }
                is GalleryNode -> {
                    for (card in node.cards) {
                        sb.appendLine(
                            "- [${stripHtmlAndDecodeEntities(
                                card.id,
                            )}] ${stripHtmlAndDecodeEntities(card.title)} (${stripHtmlAndDecodeEntities(card.subtitle ?: "")})",
                        )
                    }
                    sb.appendLine()
                }
                is HeadingNode -> {
                    sb.appendLine()
                    sb.appendLine(stripHtmlAndDecodeEntities(node.text))
                    sb.appendLine("-".repeat(node.text.length.coerceAtLeast(20)))
                }
                is ParagraphNode -> {
                    if (node.text.contains("progress-box")) {
                        val title = Regex("""<span class="progress-title">(.*?)</span>""").find(node.text)?.groupValues?.get(1)?.trim() ?: "Collection Completion"
                        val stat = Regex("""<span class="progress-stat">(.*?)</span>""").find(node.text)?.groupValues?.get(1)?.trim() ?: ""
                        val pills =
                            Regex("""<span class="pill">(.*?)</span>""").findAll(node.text).map { match ->
                                stripHtmlAndDecodeEntities(match.groupValues[1])
                            }.toList()
                        sb.appendLine("$title: $stat")
                        if (pills.isNotEmpty()) {
                            sb.appendLine(pills.joinToString("  •  "))
                        }
                        sb.appendLine()
                    } else {
                        val cleanText = stripHtmlAndDecodeEntities(node.text)
                        if (cleanText.isNotBlank()) {
                            sb.appendLine(cleanText)
                            sb.appendLine()
                        }
                    }
                }
                is DividerNode -> {
                    sb.appendLine("-".repeat(60))
                }
                is SpacerNode -> {
                    sb.appendLine()
                }
                is StockBookStripNode -> {
                    sb.appendLine("Strip #${node.rowNumber} [${node.locationName ?: "Stock Book"}] (${node.cells.size} stamps):")
                    for ((idx, cell) in node.cells.withIndex()) {
                        sb.appendLine("  [${idx + 1}] ${cell.line1} | ${cell.line2} | ${cell.line3}")
                    }
                    sb.appendLine()
                }
                else -> {}
            }
        }
        return sb.toString()
    }

    internal fun stripHtmlAndDecodeEntities(input: String): String {
        if (input.isEmpty()) return ""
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

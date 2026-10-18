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
                    sb.appendLine("$prefix ${node.text}")
                    sb.appendLine()
                }
                is ParagraphNode -> {
                    sb.appendLine(node.text)
                    sb.appendLine()
                }
                is DividerNode -> {
                    sb.appendLine("---")
                    sb.appendLine()
                }
                is SpacerNode -> sb.appendLine()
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

        // 1. Headers
        sb.appendLine("| " + node.columns.joinToString(" | ") { it.header } + " |")

        // 2. Alignment separators
        sb.appendLine(
            "| " +
                node.columns.joinToString(" | ") { col ->
                    when (col.align) {
                        ColumnAlign.CENTER -> ":---:"
                        ColumnAlign.RIGHT -> "---:"
                        else -> ":---"
                    }
                } + " |",
        )

        // 3. Rows
        for (row in node.rows) {
            sb.appendLine("| " + row.cells.joinToString(" | ") { escapeMarkdownCell(it) } + " |")
        }

        // 4. Totals row
        if (node.totalRow != null) {
            sb.appendLine("| " + node.totalRow.cells.joinToString(" | ") { "**${escapeMarkdownCell(it)}**" } + " |")
        }
        sb.appendLine()
    }

    private fun emitGalleryMarkdown(
        node: GalleryNode,
        sb: StringBuilder,
    ) {
        for (card in node.cards) {
            sb.appendLine("### ${card.title}")
            if (!card.subtitle.isNullOrBlank()) {
                sb.appendLine("*${card.subtitle}*")
            }
            if (!card.imagePath.isNullOrBlank()) {
                sb.appendLine("![${card.title}](${card.imagePath})")
            }
            if (card.tags.isNotEmpty()) {
                sb.appendLine("Tags: " + card.tags.joinToString(", ") { "`$it`" })
            }
            sb.appendLine()
        }
    }

    private fun escapeMarkdownCell(text: String): String = text.replace("|", "\\|").replace("\n", " ")
}

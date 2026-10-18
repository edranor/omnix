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
                    val headers = node.columns.map { it.header }
                    sb.appendLine(headers.joinToString(" | "))
                    sb.appendLine("-".repeat(headers.joinToString(" | ").length.coerceAtLeast(20)))
                    for (row in node.rows) {
                        sb.appendLine(row.cells.joinToString(" | "))
                    }
                    if (node.totalRow != null) {
                        sb.appendLine("-".repeat(headers.joinToString(" | ").length.coerceAtLeast(20)))
                        sb.appendLine(node.totalRow.cells.joinToString(" | "))
                    }
                    sb.appendLine()
                }
                is GalleryNode -> {
                    for (card in node.cards) {
                        sb.appendLine("- [${card.id}] ${card.title} (${card.subtitle ?: ""})")
                    }
                    sb.appendLine()
                }
                is HeadingNode -> {
                    sb.appendLine()
                    sb.appendLine(node.text)
                    sb.appendLine("-".repeat(node.text.length.coerceAtLeast(20)))
                }
                is ParagraphNode -> {
                    sb.appendLine(node.text)
                    sb.appendLine()
                }
                is DividerNode -> {
                    sb.appendLine("-".repeat(60))
                }
                is SpacerNode -> {
                    sb.appendLine()
                }
                else -> {}
            }
        }
        return sb.toString()
    }
}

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

import org.edranor.omnix.feature.reports.domain.dsl.GalleryNode
import org.edranor.omnix.feature.reports.domain.dsl.KpiGridNode
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst
import org.edranor.omnix.feature.reports.domain.dsl.StockBookStripNode
import org.edranor.omnix.feature.reports.domain.dsl.TableNode

/**
 * Transforms an [OmnixReportAst] into RFC 4180 standard Comma-Separated Values (CSV).
 */
class CsvReportEmitter(
    private val includeKpiMetadataHeader: Boolean = true,
) : StringReportEmitter {
    override suspend fun emit(ast: OmnixReportAst): String {
        val sb = StringBuilder()

        // 1. Emit optional summary metadata lines at top
        if (includeKpiMetadataHeader) {
            val kpiGrid = ast.nodes.filterIsInstance<KpiGridNode>().firstOrNull()
            if (kpiGrid != null && kpiGrid.cards.isNotEmpty()) {
                sb.appendLine("# Report: ${escapeCsv(ast.title)}")
                for (card in kpiGrid.cards) {
                    sb.appendLine("# ${escapeCsv(card.label)}: ${escapeCsv(card.value)}")
                }
                sb.appendLine()
            }
        }

        // 2. Emit primary table if present
        val table = ast.nodes.filterIsInstance<TableNode>().firstOrNull()
        if (table != null) {
            // Header row
            sb.appendLine(table.columns.joinToString(",") { escapeCsv(it.header) })

            // Data rows
            for (row in table.rows) {
                sb.appendLine(row.cells.joinToString(",") { escapeCsv(it) })
            }

            // Total row
            if (table.totalRow != null) {
                sb.appendLine(table.totalRow.cells.joinToString(",") { escapeCsv(it) })
            }
            return sb.toString()
        }

        // 3. Fallback: If gallery mode, emit gallery cards as CSV rows
        val gallery = ast.nodes.filterIsInstance<GalleryNode>().firstOrNull()
        if (gallery != null) {
            sb.appendLine("ID,Title,Subtitle,Badge,Tags,Image")
            for (card in gallery.cards) {
                val row =
                    listOf(
                        card.id,
                        card.title,
                        card.subtitle ?: "",
                        card.badge ?: "",
                        card.tags.joinToString("; "),
                        card.imagePath ?: "",
                    )
                sb.appendLine(row.joinToString(",") { escapeCsv(it) })
            }
            return sb.toString()
        }

        // 4. Fallback: If stock book strips, emit cells as CSV rows
        val strips = ast.nodes.filterIsInstance<StockBookStripNode>()
        if (strips.isNotEmpty()) {
            sb.appendLine("Location,RowNumber,CellNumber,Line1,Line2,Line3")
            for (strip in strips) {
                for ((idx, cell) in strip.cells.withIndex()) {
                    val row =
                        listOf(
                            strip.locationName ?: "",
                            strip.rowNumber.toString(),
                            (idx + 1).toString(),
                            cell.line1,
                            cell.line2,
                            cell.line3,
                        )
                    sb.appendLine(row.joinToString(",") { escapeCsv(it) })
                }
            }
            return sb.toString()
        }

        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}

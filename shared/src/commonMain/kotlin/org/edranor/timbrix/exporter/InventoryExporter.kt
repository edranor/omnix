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

package org.edranor.timbrix.exporter

import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.timbrix.ui.components.table.TableColumn

class InventoryExporter {
    private fun getColumnValue(
        item: InventoryItemDetailsModel,
        column: TableColumn,
    ): String {
        return when (column) {
            is TableColumn.Country -> item.referenceItem?.displayCountry ?: ""
            is TableColumn.CatalogCode -> {
                val refItem = item.referenceItem
                if (refItem?.defaultCatalogName != null) {
                    "${refItem.catalogCode ?: "n/a"} (${refItem.defaultCatalogName})"
                } else {
                    refItem?.catalogCode ?: "n/a"
                }
            }
            is TableColumn.Issued -> item.referenceItem?.issueDate ?: ""
            is TableColumn.IssueYear -> item.referenceItem?.issueYear?.toString() ?: ""
            is TableColumn.Title -> item.referenceItem?.title ?: ""
            is TableColumn.FaceValue -> item.referenceItem?.displayFaceValue ?: ""
            is TableColumn.Denomination -> item.referenceItem?.displayDenominationName ?: ""
            is TableColumn.SourceRef -> {
                val refItem = item.referenceItem
                if (refItem?.sourceCode != null) {
                    "${refItem.sourceRef ?: ""} (${refItem.sourceCode})"
                } else {
                    refItem?.sourceRef ?: ""
                }
            }
            is TableColumn.Category ->
                item.referenceItem?.categoryId?.removePrefix("cat_")?.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase() else it.toString()
                } ?: ""
            is TableColumn.DataSource -> item.referenceItem?.sourceFullName ?: item.referenceItem?.sourceId ?: ""
            is TableColumn.Publisher -> item.referenceItem?.defaultCatalogFullName ?: item.referenceItem?.defaultCatalogName ?: ""
            is TableColumn.MajorVariant -> item.referenceItem?.majorVariantRootSourceRef ?: ""
            is TableColumn.MinorVariant -> item.referenceItem?.minorVariantRootSourceRef ?: ""
            is TableColumn.Overprint -> item.referenceItem?.overprintRootSourceRef ?: ""
            is TableColumn.Variant -> ""
            is TableColumn.DynamicDetail -> {
                item.referenceItem?.details?.get(column.jsonKey)?.jsonPrimitive?.content
                    ?: column.aliases.firstNotNullOfOrNull {
                        item.referenceItem?.details?.get(it)?.jsonPrimitive?.content
                    }
                    ?: ""
            }
            is TableColumn.InventoryStatus -> item.inventoryStatus ?: ""
            is TableColumn.PurchasePrice -> item.purchasePrice?.toString() ?: ""
            is TableColumn.AcquisitionDate -> item.acquisitionDate ?: ""
            is TableColumn.Location -> item.locationSummaries ?: ""
            is TableColumn.Quantity -> item.inventoryQuantity?.toString() ?: ""
            is TableColumn.Image -> ""
        }
    }

    fun exportToCsv(
        items: List<InventoryItemDetailsModel>,
        columns: List<TableColumn>,
    ): String {
        val header = columns.map { it.title }
        val sb = StringBuilder()

        fun escape(value: String): String {
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\""
            }
            return value
        }

        sb.appendLine(header.joinToString(",") { escape(it) })

        for (item in items) {
            val row = columns.map { getColumnValue(item, it) }
            sb.appendLine(row.joinToString(",") { escape(it) })
        }

        return sb.toString()
    }

    fun exportToHtml(
        items: List<InventoryItemDetailsModel>,
        columns: List<TableColumn>,
    ): String {
        val header = columns.map { it.title }
        val sb = StringBuilder()

        sb.appendLine("<!DOCTYPE html>")
        sb.appendLine("<html>")
        sb.appendLine("<head>")
        sb.appendLine("<title>Inventory Report</title>")
        sb.appendLine("<style>")
        sb.appendLine("table { border-collapse: collapse; width: 100%; font-family: sans-serif; }")
        sb.appendLine("th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }")
        sb.appendLine("th { background-color: #f2f2f2; }")
        sb.appendLine("</style>")
        sb.appendLine("</head>")
        sb.appendLine("<body>")
        sb.appendLine("<h2>Inventory Report</h2>")
        sb.appendLine("<table>")

        sb.appendLine("  <tr>")
        header.forEach { h -> sb.appendLine("    <th>$h</th>") }
        sb.appendLine("  </tr>")

        for (item in items) {
            sb.appendLine("  <tr>")
            for (col in columns) {
                val value = getColumnValue(item, col)
                sb.appendLine("    <td>${value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")}</td>")
            }
            sb.appendLine("  </tr>")
        }

        sb.appendLine("</table>")
        sb.appendLine("</body>")
        sb.appendLine("</html>")

        return sb.toString()
    }

    fun exportToMarkdown(
        items: List<InventoryItemDetailsModel>,
        columns: List<TableColumn>,
    ): String {
        val header = columns.map { it.title }
        val sb = StringBuilder()

        sb.appendLine("# Inventory Report")
        sb.appendLine()

        sb.appendLine("| " + header.joinToString(" | ") + " |")
        sb.appendLine("| " + header.joinToString(" | ") { "---" } + " |")

        fun escape(value: String): String {
            return value.replace("|", "\\|").replace("\n", " ")
        }

        for (item in items) {
            val row = columns.map { escape(getColumnValue(item, it)) }
            sb.appendLine("| " + row.joinToString(" | ") + " |")
        }

        return sb.toString()
    }
}

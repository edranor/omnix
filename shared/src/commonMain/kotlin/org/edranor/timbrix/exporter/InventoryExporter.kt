package org.edranor.timbrix.exporter

import kotlinx.serialization.json.jsonPrimitive
import org.edranor.timbrix.feature.inventory.domain.InventoryItemDetailsModel

class InventoryExporter {
    fun exportToCsv(items: List<InventoryItemDetailsModel>): String {
        val allDynamicKeys =
            items.mapNotNull { it.referenceItem }
                .flatMap { it.details.keys }
                .distinct()
                .sorted()

        val header =
            mutableListOf(
                "Inventory ID",
                "Reference ID",
                "Title",
                "Category",
                "Country",
                "Denomination",
                "Status",
                "Quantity",
                "Location",
                "Purchase Price",
                "Acquisition Date",
            )
        header.addAll(allDynamicKeys)

        val sb = StringBuilder()

        fun escape(value: String): String {
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\""
            }
            return value
        }

        sb.appendLine(header.joinToString(",") { escape(it) })

        for (item in items) {
            val row = mutableListOf<String>()
            row.add(item.inventoryItem.id)
            row.add(item.referenceItem?.id ?: "")
            row.add(item.referenceItem?.title ?: "")
            row.add(item.referenceItem?.categoryId ?: "") // Could resolve category name if needed
            row.add(item.referenceItem?.countryName ?: "")
            row.add(item.referenceItem?.denominationName ?: "")

            row.add(item.inventoryItem.status.name)
            row.add(item.inventoryQuantity?.toString() ?: "0")
            row.add(item.locationSummaries ?: "")
            row.add(item.inventoryItem.purchasePrice?.toString() ?: "")
            row.add(item.inventoryItem.acquisitionDate ?: "")

            for (key in allDynamicKeys) {
                row.add(item.referenceItem?.details?.get(key)?.jsonPrimitive?.content ?: "")
            }

            sb.appendLine(row.joinToString(",") { escape(it) })
        }

        return sb.toString()
    }

    fun exportToHtml(items: List<InventoryItemDetailsModel>): String {
        val allDynamicKeys =
            items.mapNotNull { it.referenceItem }
                .flatMap { it.details.keys }
                .distinct()
                .sorted()

        val header =
            mutableListOf(
                "Title",
                "Country",
                "Status",
                "Quantity",
                "Location",
                "Purchase Price",
                "Acquisition Date",
            )
        header.addAll(allDynamicKeys)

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

        // Header
        sb.appendLine("  <tr>")
        header.forEach { h -> sb.appendLine("    <th>$h</th>") }
        sb.appendLine("  </tr>")

        // Body
        for (item in items) {
            sb.appendLine("  <tr>")

            fun td(value: String?) =
                sb.appendLine(
                    "    <td>${value?.replace("&", "&amp;")?.replace("<", "&lt;")?.replace(">", "&gt;") ?: ""}</td>",
                )

            td(item.referenceItem?.title)
            td(item.referenceItem?.countryName)
            td(item.inventoryItem.status.name)
            td(item.inventoryQuantity?.toString() ?: "0")
            td(item.locationSummaries)
            td(item.inventoryItem.purchasePrice?.toString())
            td(item.inventoryItem.acquisitionDate)

            for (key in allDynamicKeys) {
                td(item.referenceItem?.details?.get(key)?.jsonPrimitive?.content)
            }

            sb.appendLine("  </tr>")
        }

        sb.appendLine("</table>")
        sb.appendLine("</body>")
        sb.appendLine("</html>")

        return sb.toString()
    }

    fun exportToMarkdown(items: List<InventoryItemDetailsModel>): String {
        val allDynamicKeys =
            items.mapNotNull { it.referenceItem }
                .flatMap { it.details.keys }
                .distinct()
                .sorted()

        val header =
            mutableListOf(
                "Title",
                "Country",
                "Status",
                "Quantity",
                "Location",
                "Purchase Price",
                "Acquisition Date",
            )
        header.addAll(allDynamicKeys)

        val sb = StringBuilder()
        sb.appendLine("# Inventory Report")
        sb.appendLine()

        // Header row
        sb.appendLine("| " + header.joinToString(" | ") + " |")
        // Separator row
        sb.appendLine("| " + header.joinToString(" | ") { "---" } + " |")

        fun escape(value: String?): String {
            if (value == null) return ""
            return value.replace("|", "\\|").replace("\n", " ")
        }

        // Body
        for (item in items) {
            val row = mutableListOf<String>()
            row.add(escape(item.referenceItem?.title))
            row.add(escape(item.referenceItem?.countryName))
            row.add(escape(item.inventoryItem.status.name))
            row.add(escape(item.inventoryQuantity?.toString() ?: "0"))
            row.add(escape(item.locationSummaries))
            row.add(escape(item.inventoryItem.purchasePrice?.toString()))
            row.add(escape(item.inventoryItem.acquisitionDate))

            for (key in allDynamicKeys) {
                row.add(escape(item.referenceItem?.details?.get(key)?.jsonPrimitive?.content))
            }

            sb.appendLine("| " + row.joinToString(" | ") + " |")
        }

        return sb.toString()
    }
}

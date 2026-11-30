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

package org.edranor.omnix.exporter

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Test
import kotlin.test.assertTrue

class InventoryExporterTest {
    private val exporter = InventoryExporter()

    private val sampleItem =
        InventoryItemDetailsModel(
            inventoryItem =
                InventoryItemModel(
                    id = "inv_1",
                    referenceItemId = "ref_1",
                    conditionId = 1L,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 12.50,
                    acquisitionDate = "2024-01-15",
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            InventoryItemLocationQuantityModel(
                                locationId = "loc_1",
                                locationName = "Album A",
                                quantity = 3,
                            ),
                        ),
                ),
            referenceItem =
                ReferenceItemModel(
                    id = "ref_1",
                    categoryId = null, categoryCode = null, categoryName = null,
                    countryId = null, countryName = "France", countryCode = "FR",
                    countryShortName = null, title = "Ceres \"10c\", Paris",
                    issueYear = 1849L, issueDate = "1849-01-01",
                    faceValue = "10c", faceValueNum = 0.10,
                    denominationName = "Centime",
                    details = mapOf("Watermark" to "None & Clean"),
                ),
        )

    private val columns: List<TableColumn> =
        listOf(
            TableColumn.CoreDetail(name = "Title", label = "Title", coreMapping = "title"),
            TableColumn.CoreDetail(name = "Country", label = "Country", coreMapping = "country"),
            TableColumn.CoreDetail(name = "Status", label = "Status", coreMapping = "inventory_status"),
            TableColumn.CoreDetail(name = "Price", label = "Price", coreMapping = "purchase_price"),
            TableColumn.CoreDetail(name = "Location", label = "Location", coreMapping = "location"),
            TableColumn.DynamicDetail(
                jsonKey = "Watermark",
                label = "Watermark",
                aliases = listOf("wm"),
            ),
        )

    @Test
    fun testExportToCsv_formattingAndEscaping() {
        val csv = exporter.exportToCsv(listOf(sampleItem), columns)
        val lines = csv.trim().lines()

        assertTrue(lines.size >= 2)
        assertTrue(lines[0].contains("Title,Country,Status,Price,Location,Watermark"))
        // Title contains quotes and comma, so it must be escaped with double quotes
        assertTrue(lines[1].contains("\"Ceres \"\"10c\"\", Paris\""))
        assertTrue(lines[1].contains("France"))
        assertTrue(lines[1].contains("OWNED"))
        assertTrue(lines[1].contains("12.5"))
        assertTrue(lines[1].contains("Album A"))
        assertTrue(lines[1].contains("None & Clean"))
    }

    @Test
    fun testExportToHtml_formattingAndEscaping() {
        val html = exporter.exportToHtml(listOf(sampleItem), columns)

        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("<table>"))
        assertTrue(html.contains("<th>Title</th>"))
        assertTrue(html.contains("<th>Watermark</th>"))
        // Check html entity escaping for &
        assertTrue(html.contains("None &amp; Clean"))
        assertTrue(html.contains("Ceres \"10c\", Paris"))
        assertTrue(html.contains("Album A"))
    }

    @Test
    fun testExportToMarkdown_formattingAndEscaping() {
        val itemWithPipe =
            sampleItem.copy(
                referenceItem = sampleItem.referenceItem?.copy(title = "Stamp | Special Edition\nSecond Line"),
            )

        val md = exporter.exportToMarkdown(listOf(itemWithPipe), columns)
        val lines = md.trim().lines()

        assertTrue(lines[0] == "# Inventory Report")
        assertTrue(lines[2].startsWith("| Title | Country |"))
        assertTrue(lines[3].startsWith("| --- | --- |"))
        // Check pipe is escaped to \| and newline replaced by space
        val dataRow = lines[4]
        assertTrue(dataRow.contains("Stamp \\| Special Edition Second Line"))
        assertTrue(dataRow.contains("France"))
    }

    @Test
    fun testDynamicDetailAliasFallback() {
        val dynamicColumnWithAlias =
            TableColumn.DynamicDetail(
                jsonKey = "missing_primary_key",
                label = "Test Key",
                aliases = listOf("Watermark"),
            )

        val csv = exporter.exportToCsv(listOf(sampleItem), listOf(dynamicColumnWithAlias))
        assertTrue(csv.contains("None & Clean"))
    }
}

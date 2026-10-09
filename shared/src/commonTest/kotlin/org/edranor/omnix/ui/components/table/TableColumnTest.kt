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

package org.edranor.omnix.ui.components.table

import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TableColumnTest {
    @Test
    fun testAvailableInventoryColumnsMatchesDefaultInventoryFields() {
        val columns = TableColumn.availableInventoryColumns
        val fields = InventoryFieldDefinition.DEFAULT_INVENTORY_FIELDS

        assertEquals(fields.size, columns.size, "Column count should match inventory field count")
        assertEquals(16, columns.size)

        for (i in fields.indices) {
            val field = fields[i]
            val col = columns[i]

            assertTrue(col is TableColumn.CoreDetail, "Expected CoreDetail column at index $i")
            assertEquals(field.name, col.name)
            assertEquals(field.label ?: field.name, col.title)
            assertEquals(field.core_mapping, col.coreMapping)
            assertEquals(field.name, col.id)
            assertEquals(field.name, col.internalName)
        }
    }

    @Test
    fun testFallbackInventoryColumnsMatchesAvailableColumns() {
        val available = TableColumn.availableInventoryColumns
        val fallback = TableColumn.FALLBACK_INVENTORY_COLUMNS

        assertEquals(available.size, fallback.size)
        for (i in available.indices) {
            val av = available[i] as TableColumn.CoreDetail
            val fb = fallback[i] as TableColumn.CoreDetail
            assertEquals(av.name, fb.name)
            assertEquals(av.label, fb.label)
            assertEquals(av.coreMapping, fb.coreMapping)
        }
    }

    @Test
    fun testDefaultInventoryColumnsResolution() {
        val defaultInvCols = TableColumn.defaultInventoryColumns
        assertTrue(defaultInvCols.isNotEmpty())

        val colNames = defaultInvCols.map { it.internalName }
        assertTrue(colNames.contains("Condition"))
        assertTrue(colNames.contains("Location"))
        assertTrue(colNames.contains("Quantity"))
        assertTrue(colNames.contains("Inventory Status"))

        // Status column should have display title "Status"
        val statusCol = defaultInvCols.find { it.internalName == "Inventory Status" }
        assertNotNull(statusCol)
        assertEquals("Status", statusCol.displayTitle)
    }

    @Test
    fun testCreateInventoryColumnsCustomList() {
        val customFields =
            listOf(
                InventoryFieldDefinition(
                    name = "CustomGrade",
                    label = "Grade",
                    type = FieldDataType.TEXT,
                    core_mapping = "custom_grade",
                ),
                InventoryFieldDefinition(
                    name = "CertNumber",
                    label = null,
                    type = FieldDataType.TEXT,
                    core_mapping = "cert_number",
                ),
                InventoryFieldDefinition(
                    name = "BlankLabelField",
                    label = "   ",
                    type = FieldDataType.TEXT,
                    core_mapping = "blank_label",
                ),
            )

        val columns = TableColumn.createInventoryColumns(customFields)
        assertEquals(3, columns.size)

        val first = columns[0] as TableColumn.CoreDetail
        assertEquals("CustomGrade", first.name)
        assertEquals("Grade", first.label)
        assertEquals("custom_grade", first.coreMapping)

        val second = columns[1] as TableColumn.CoreDetail
        assertEquals("CertNumber", second.name)
        assertEquals("CertNumber", second.label) // fallback to name when label is null
        assertEquals("cert_number", second.coreMapping)

        val third = columns[2] as TableColumn.CoreDetail
        assertEquals("BlankLabelField", third.name)
        assertEquals("BlankLabelField", third.label) // fallback to name when label is blank
        assertEquals("blank_label", third.coreMapping)
    }

    @Test
    fun testCreateInventoryColumnsEmptyList() {
        val columns = TableColumn.createInventoryColumns(emptyList())
        assertTrue(columns.isEmpty())
    }

    @Test
    fun testColumnInternalNameAndDisplayTitle() {
        val fixedCol = TableColumn("fix_Location", "Item Location", 1.0f)
        assertEquals("Location", fixedCol.internalName)
        assertEquals("Item Location", fixedCol.displayTitle)

        val dynCol = TableColumn("dyn_CustomProp", "Custom", 1.0f, abbreviation = "Cust")
        assertEquals("CustomProp", dynCol.internalName)
        assertEquals("Cust", dynCol.displayTitle)
    }

    @Test
    fun testCoreDetailEquality() {
        val col1 = TableColumn.CoreDetail("Location", "Location", coreMapping = "location")
        val col2 = TableColumn.CoreDetail("Location", "Location", coreMapping = "location")
        val col3 = TableColumn.CoreDetail("Quantity", "Quantity", coreMapping = "quantity")

        assertEquals(col1, col2)
        assertEquals(col1.hashCode(), col2.hashCode())
        assertTrue(col1 != col3)
    }

    @Test
    fun testDefaultStaticColumnsAbbreviationsAndAlignment() {
        val staticCols = TableColumn.defaultStaticColumns

        val imageCol = staticCols.find { it.internalName in listOf("Images", "image") }
        assertNotNull(imageCol)
        assertEquals("Images", imageCol.title)
        assertEquals("Image", imageCol.displayTitle)
        assertEquals(ColumnAlignment.Center, imageCol.alignment)

        val catCol = staticCols.find { it.internalName in listOf("Catalog Ref", "catalog_code") }
        assertNotNull(catCol)
        assertEquals("Catalog Ref", catCol.title)
        assertEquals("Cat. No", catCol.displayTitle)

        val dateCol = staticCols.find { it.internalName in listOf("Issue Date", "issued") }
        assertNotNull(dateCol)
        assertEquals("Date", dateCol.displayTitle)
    }

    @Test
    fun testDefaultInventoryColumnsAbbreviationsAndAlignment() {
        val invCols = TableColumn.defaultInventoryColumns

        val imageCol = invCols.find { it.internalName in listOf("Images", "image") }
        assertNotNull(imageCol)
        assertEquals("Image", imageCol.displayTitle)
        assertEquals(ColumnAlignment.Center, imageCol.alignment)

        val catCol = invCols.find { it.internalName in listOf("Catalog Ref", "catalog_code") }
        assertNotNull(catCol)
        assertEquals("Cat. No", catCol.displayTitle)

        val qtyCol = invCols.find { it.internalName in listOf("Quantity", "quantity") }
        assertNotNull(qtyCol)
        assertEquals("Qty", qtyCol.displayTitle)
    }
}

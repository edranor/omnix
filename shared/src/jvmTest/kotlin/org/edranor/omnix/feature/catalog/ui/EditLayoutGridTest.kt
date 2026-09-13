package org.edranor.omnix.feature.catalog.ui

import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.ui.components.table.EditLayoutSettings
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.SpacerNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditLayoutGridTest {
    @Test
    fun testPackEditGridRows_packsSpansIntoCorrectRows() {
        // Test that items of spans [4, 4, 12, 4, 8] pack into rows:
        // Row 1: [4, 4], Row 2: [12], Row 3: [4, 8]
        val items = listOf("item1", "item2", "item3", "item4", "item5")
        val spanMap =
            mapOf(
                "item1" to 4,
                "item2" to 4,
                "item3" to 12,
                "item4" to 4,
                "item5" to 8,
            )

        val rows = packEditGridRows(items) { spanMap[it] ?: 6 }

        assertEquals(3, rows.size)

        // Row 1: [4, 4]
        assertEquals(2, rows[0].items.size)
        assertEquals("item1", rows[0].items[0].item)
        assertEquals(4, rows[0].items[0].span)
        assertEquals("item2", rows[0].items[1].item)
        assertEquals(4, rows[0].items[1].span)
        assertEquals(8, rows[0].totalSpan)
        assertEquals(4, rows[0].remainingSpan)

        // Row 2: [12]
        assertEquals(1, rows[1].items.size)
        assertEquals("item3", rows[1].items[0].item)
        assertEquals(12, rows[1].items[0].span)
        assertEquals(12, rows[1].totalSpan)
        assertEquals(0, rows[1].remainingSpan)

        // Row 3: [4, 8]
        assertEquals(2, rows[2].items.size)
        assertEquals("item4", rows[2].items[0].item)
        assertEquals(4, rows[2].items[0].span)
        assertEquals("item5", rows[2].items[1].item)
        assertEquals(8, rows[2].items[1].span)
        assertEquals(12, rows[2].totalSpan)
        assertEquals(0, rows[2].remainingSpan)
    }

    @Test
    fun testPackEditGridRows_fullWidthItemNeverSharesRow() {
        // Test that a full-width item (span 12) never shares a row with preceding or subsequent items.
        val items = listOf("before", "full_width", "after")
        val spanMap =
            mapOf(
                "before" to 6,
                "full_width" to 12,
                "after" to 6,
            )

        val rows = packEditGridRows(items) { spanMap[it] ?: 6 }

        assertEquals(3, rows.size)
        assertEquals(1, rows[0].items.size)
        assertEquals("before", rows[0].items[0].item)
        assertEquals(6, rows[0].remainingSpan)

        assertEquals(1, rows[1].items.size)
        assertEquals("full_width", rows[1].items[0].item)
        assertEquals(0, rows[1].remainingSpan)

        assertEquals(1, rows[2].items.size)
        assertEquals("after", rows[2].items[0].item)
        assertEquals(6, rows[2].remainingSpan)
    }

    @Test
    fun testPackEditGridRows_singleFractionalItemGetsRemainingSpacer() {
        // Test that single fractional items (e.g. span 4 alone) get an appropriate remaining spacer (span 8).
        val items = listOf("single_item")
        val rows = packEditGridRows(items) { 4 }

        assertEquals(1, rows.size)
        assertEquals(1, rows[0].items.size)
        assertEquals(4, rows[0].items[0].span)
        assertEquals(4, rows[0].totalSpan)
        assertEquals(8, rows[0].remainingSpan)
    }

    @Test
    fun testWidthStringToSpan() {
        assertEquals(3, widthStringToSpan("tiny"))
        assertEquals(3, widthStringToSpan("x-small"))
        assertEquals(4, widthStringToSpan("small"))
        assertEquals(6, widthStringToSpan("medium"))
        assertEquals(8, widthStringToSpan("large"))
        assertEquals(9, widthStringToSpan("x-large"))
        assertEquals(12, widthStringToSpan("full"))
        // Case insensitivity and default fallback
        assertEquals(12, widthStringToSpan("FULL"))
        assertEquals(4, widthStringToSpan("Small"))
        assertEquals(6, widthStringToSpan("unknown_value"))
        assertEquals(6, widthStringToSpan(null))
    }

    @Test
    fun testGetEditItemSpan_resolvesFieldNodeWidth() {
        val fieldDef = FieldDefinition(name = "Country", core_mapping = "country", type = FieldDataType.TEXT)
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "country", width = "full"),
                    ),
            )

        val span = getEditItemSpan(fieldDef, layout)
        assertEquals(12, span)
    }

    @Test
    fun testGetEditItemSpan_resolvesSpacerNodeWidth() {
        val spacer = SpacerNode(id = "sp1", width = "small")
        val span = getEditItemSpan(spacer, null)
        assertEquals(4, span)
    }

    @Test
    fun testGetEditItemSpan_resolvesOrphanKeyWidth() {
        val layout =
            EditLayoutSettings(
                layoutElements =
                    listOf(
                        FieldNode(id = "custom_dyn_field", width = "large"),
                    ),
            )
        val span = getEditItemSpan("custom_dyn_field", layout)
        assertEquals(8, span)
    }

    @Test
    fun testGetEditItemSpan_fallsBackToMediumWhenNotConfigured() {
        val fieldDef = FieldDefinition(name = "Title", core_mapping = "title", type = FieldDataType.TEXT)
        val span = getEditItemSpan(fieldDef, null)
        assertEquals(6, span)
    }

    @Test
    fun testFieldDefinitionMatches_identifierResolution() {
        val issueDateDef =
            FieldDefinition(
                name = "Issue Date",
                label = "Issue Date",
                type = FieldDataType.TEXT,
                core_mapping = "issued",
            )
        assertTrue(issueDateDef.matches("issued"))
        assertTrue(issueDateDef.matches("Issue Date"))
        assertTrue(issueDateDef.matches("issue_date"))

        val issueYearDef =
            FieldDefinition(
                name = "Issue Year",
                label = "Year",
                type = FieldDataType.NUMBER,
                core_mapping = "issue_year",
            )
        assertTrue(issueYearDef.matches("issue_year"))
        assertTrue(issueYearDef.matches("Issue Year"))
        assertTrue(issueYearDef.matches("issue year"))

        val faceValueDef =
            FieldDefinition(
                name = "Face Value",
                label = "Face Value",
                type = FieldDataType.TEXT,
                core_mapping = "face_value",
            )
        assertTrue(faceValueDef.matches("face_value"))
        assertTrue(faceValueDef.matches("Face Value"))
        assertTrue(faceValueDef.matches("face value"))
    }

    @Test
    fun testDropdownConfiguration_producesValidFieldDefinition() {
        val original =
            FieldDefinition(
                name = "condition",
                label = "Condition",
                type = FieldDataType.TEXT,
            )

        val updated =
            original.copy(
                type = FieldDataType.LIST,
                allowed_values = listOf("Mint", "Used", "Damaged"),
            )

        assertEquals(FieldDataType.LIST, updated.type)
        assertEquals(listOf("Mint", "Used", "Damaged"), updated.allowed_values)
    }
}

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

package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class InventoryFieldDefinitionTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testRawJsonLoadsAndContainsExpectedFields() {
        val rawJson = InventoryFieldDefinition.loadItemAttributesJson()
        assertTrue(rawJson.isNotBlank(), "Raw item attributes JSON should not be blank")

        val parsedAttributes =
            org.edranor.omnix.feature.catalog.domain.ItemAttributeDefinition.parseItemAttributes(rawJson)
        val inventoryFields = parsedAttributes.filter { it.inInventoryLayout }
        assertEquals(17, inventoryFields.size, "Expected exactly 17 default inventory fields in item attributes JSON")
        assertEquals(rawJson, InventoryFieldDefinition.loadInventoryFieldsJson())
    }

    @Test
    fun testDefaultInventoryFieldsMatchesFallbackDefinitions() {
        val defaultFields = InventoryFieldDefinition.DEFAULT_INVENTORY_FIELDS
        val fallbackFields = InventoryFieldDefinition.FALLBACK_INVENTORY_FIELDS

        assertEquals(17, defaultFields.size)
        assertEquals(17, fallbackFields.size)

        for (i in defaultFields.indices) {
            val def = defaultFields[i]
            val fallback = fallbackFields[i]
            assertEquals(fallback.name, def.name, "Mismatch at index $i for name")
            assertEquals(fallback.label, def.label, "Mismatch at index $i for label")
            assertEquals(fallback.type, def.type, "Mismatch at index $i for type")
            assertEquals(fallback.core_mapping, def.core_mapping, "Mismatch at index $i for core_mapping")
            assertEquals(fallback.required, def.required, "Mismatch at index $i for required")
            assertEquals(fallback.allowed_values, def.allowed_values, "Mismatch at index $i for allowed_values")
        }
    }

    @Test
    fun testFieldDataTypesAreCorrect() {
        val fields = InventoryFieldDefinition.DEFAULT_INVENTORY_FIELDS.associateBy { it.name }

        // Number fields
        assertEquals(FieldDataType.NUMBER, fields["Quantity"]?.type)
        assertEquals(FieldDataType.NUMBER, fields["Purchase Price"]?.type)
        assertEquals(FieldDataType.NUMBER, fields["Current Value"]?.type)
        assertEquals(FieldDataType.NUMBER, fields["Sold Price"]?.type)
        assertEquals(FieldDataType.NUMBER, fields["Gain / Loss"]?.type)
        assertEquals(FieldDataType.NUMBER, fields["Unrealized Gain / Loss"]?.type)

        // Text fields
        assertEquals(FieldDataType.TEXT, fields["Location"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Inventory Status"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Acquired From"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Sold Date"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Disposition Notes"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Acquisition Date"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Condition"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Condition Code"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Condition Name"]?.type)
        assertEquals(FieldDataType.TEXT, fields["Notes"]?.type)
        assertEquals(FieldDataType.TEXT, fields["SKU"]?.type)
    }

    @Test
    fun testCoreMappingsAreCorrect() {
        val fields = InventoryFieldDefinition.DEFAULT_INVENTORY_FIELDS.associateBy { it.name }

        assertEquals("location", fields["Location"]?.core_mapping)
        assertEquals("quantity", fields["Quantity"]?.core_mapping)
        assertEquals("inventory_status", fields["Inventory Status"]?.core_mapping)
        assertEquals("purchase_price", fields["Purchase Price"]?.core_mapping)
        assertEquals("current_value", fields["Current Value"]?.core_mapping)
        assertEquals("acquired_from", fields["Acquired From"]?.core_mapping)
        assertEquals("sold_price", fields["Sold Price"]?.core_mapping)
        assertEquals("sold_date", fields["Sold Date"]?.core_mapping)
        assertEquals("disposition_notes", fields["Disposition Notes"]?.core_mapping)
        assertEquals("realized_gain_loss", fields["Gain / Loss"]?.core_mapping)
        assertEquals("unrealized_gain_loss", fields["Unrealized Gain / Loss"]?.core_mapping)
        assertEquals("acquisition_date", fields["Acquisition Date"]?.core_mapping)
        assertEquals("condition", fields["Condition"]?.core_mapping)
        assertEquals("condition_code", fields["Condition Code"]?.core_mapping)
        assertEquals("condition_name", fields["Condition Name"]?.core_mapping)
        assertEquals("notes", fields["Notes"]?.core_mapping)
        assertEquals("sku", fields["SKU"]?.core_mapping)
    }

    @Test
    fun testInventoryStatusDisplayLabel() {
        val statusField = InventoryFieldDefinition.DEFAULT_INVENTORY_FIELDS.find { it.name == "Inventory Status" }
        assertNotNull(statusField)
        assertEquals("Status", statusField.label)
    }

    @Test
    fun testParseInventoryFieldsMalformedFallback() {
        val result = InventoryFieldDefinition.parseInventoryFields("not valid json")
        assertEquals(17, result.size)
        assertEquals(InventoryFieldDefinition.FALLBACK_INVENTORY_FIELDS, result)
    }

    @Test
    fun testParseInventoryFieldsNullOrBlankFallback() {
        val nullResult = InventoryFieldDefinition.parseInventoryFields(null)
        assertEquals(InventoryFieldDefinition.FALLBACK_INVENTORY_FIELDS, nullResult)

        val emptyResult = InventoryFieldDefinition.parseInventoryFields("")
        assertEquals(InventoryFieldDefinition.FALLBACK_INVENTORY_FIELDS, emptyResult)

        val blankResult = InventoryFieldDefinition.parseInventoryFields("   \n\t  ")
        assertEquals(InventoryFieldDefinition.FALLBACK_INVENTORY_FIELDS, blankResult)
    }

    @Test
    fun testParseInventoryFieldsEmptyArrayFallback() {
        val result = InventoryFieldDefinition.parseInventoryFields("[]")
        assertEquals(InventoryFieldDefinition.FALLBACK_INVENTORY_FIELDS, result)
    }

    @Test
    fun testParseInventoryFieldsValid() {
        val customJson =
            """
            [
              {
                "name": "CustomA",
                "label": "Custom Label A",
                "type": "text",
                "core_mapping": "custom_a"
              }
            ]
            """.trimIndent()
        val result = InventoryFieldDefinition.parseInventoryFields(customJson)
        assertEquals(1, result.size)
        assertEquals("CustomA", result[0].name)
        assertEquals("Custom Label A", result[0].label)
        assertEquals(FieldDataType.TEXT, result[0].type)
        assertEquals("custom_a", result[0].core_mapping)
    }

    @Test
    fun testConversionToAndFromFieldDefinition() {
        val invField =
            InventoryFieldDefinition(
                name = "TestField",
                label = "Test Label",
                type = FieldDataType.NUMBER,
                allowed_values = listOf("A", "B"),
                required = true,
                core_mapping = "test_map",
            )

        val catField = invField.toFieldDefinition()
        assertEquals("TestField", catField.name)
        assertEquals("Test Label", catField.label)
        assertEquals(FieldDataType.NUMBER, catField.type)
        assertEquals(listOf("A", "B"), catField.allowed_values)
        assertTrue(catField.required)
        assertEquals("test_map", catField.core_mapping)

        val convertedBack = catField.toInventoryFieldDefinition()
        assertEquals(invField, convertedBack)
    }

    @Test
    fun testEmptyInputDeserialization() {
        val emptyList = json.decodeFromString<List<InventoryFieldDefinition>>("[]")
        assertTrue(emptyList.isEmpty())
    }
}

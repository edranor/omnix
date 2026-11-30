package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

class DerivedFieldsHelperTest {
    @Test
    fun testApplyDerivedFields_NoDerivedFields() {
        val details =
            buildJsonObject {
                put("Color", "Red")
            }
        val schema =
            listOf(
                FieldDefinition(name = "Color", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT, label = "Color"),
            )

        val result = DerivedFieldsHelper.applyDerivedFields(details, schema)
        assertEquals("Red", (result["Color"] as JsonPrimitive).content)
        assertEquals(1, result.size)
    }

    @Test
    fun testApplyDerivedFields_WithDerivedField_NoFallback() {
        val details =
            buildJsonObject {
                put("Width", "10")
                put("Height", "20")
            }
        val schema =
            listOf(
                FieldDefinition(
                    name = "Size",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED,
                    label = "Size",
                    template = "\${Width} x \${Height}",
                ),
            )

        val result = DerivedFieldsHelper.applyDerivedFields(details, schema)
        assertEquals("10 x 20", (result["Size"] as JsonPrimitive).content)
        assertEquals("10", (result["Width"] as JsonPrimitive).content)
    }

    @Test
    fun testApplyDerivedFields_WithFallback_UsesFallbackWhenMissing() {
        val details =
            buildJsonObject {
                put("Width", "10")
                put("Height", "20")
            }
        val schema =
            listOf(
                FieldDefinition(
                    name = "Size",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED,
                    label = "Size",
                    template = "\${Width} x \${Height} \${Units|mm}",
                ),
            )

        val result = DerivedFieldsHelper.applyDerivedFields(details, schema)
        assertEquals("10 x 20 mm", (result["Size"] as JsonPrimitive).content)
    }

    @Test
    fun testApplyDerivedFields_WithFallback_UsesRealValueWhenPresent() {
        val details =
            buildJsonObject {
                put("Width", "10")
                put("Height", "20")
                put("Units", "cm")
            }
        val schema =
            listOf(
                FieldDefinition(
                    name = "Size",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED,
                    label = "Size",
                    template = "\${Width} x \${Height} \${Units|mm}",
                ),
            )

        val result = DerivedFieldsHelper.applyDerivedFields(details, schema)
        assertEquals("10 x 20 cm", (result["Size"] as JsonPrimitive).content)
    }

    @Test
    fun testApplyDerivedFields_NullOrBlankTemplate() {
        val details =
            buildJsonObject {
                put("Color", "Red")
            }
        val schema =
            listOf(
                FieldDefinition(
                    name = "Derived1",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED,
                    label = "D1",
                    template = null,
                ),
                FieldDefinition(
                    name = "Derived2",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED,
                    label = "D2",
                    template = "   ",
                ),
            )

        val result = DerivedFieldsHelper.applyDerivedFields(details, schema)
        assertEquals(1, result.size) // Only color, derived ones ignored
    }

    @Test
    fun testApplyDerivedFields_WithCountryAlias() {
        val details = buildJsonObject {}
        val schema =
            listOf(
                FieldDefinition(
                    name = "GroupHeader",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.DERIVED,
                    label = "GroupHeader",
                    template = "\${Country}",
                ),
            )
        val itemContext =
            buildJsonObject {
                put("countryName", "France")
            }
        val result = DerivedFieldsHelper.applyDerivedFields(details, schema, itemContext = itemContext)
        assertEquals("France", (result["GroupHeader"] as JsonPrimitive).content)
    }
}

package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalculatedFieldTransformerTest {
    @Test
    fun testHardcodedColnectRule() {
        val details =
            buildJsonObject {
                put("Width", "20")
                put("Height", "30")
            }
        val result = CalculatedFieldTransformer.applyRules("src_colnect", "Stamps", details)

        assertTrue(result.containsKey("Size"))
        assertEquals("20x30mm", result["Size"]?.jsonPrimitive?.content)
    }

    @Test
    fun testDynamicRuleApplication() {
        val details =
            buildJsonObject {
                put("Width", "20")
                put("Height", "30")
            }
        val rule =
            TransformationRule(
                id = "1",
                targetField = "Area",
                expression = "\${Width}*\${Height}",
                requiredFields = listOf("Width", "Height"),
                sourceId = null,
                categoryName = null,
            )

        val result = CalculatedFieldTransformer.applyRules("test_src", "Stamps", details, listOf(rule))

        assertTrue(result.containsKey("Area"))
        assertEquals("20*30", result["Area"]?.jsonPrimitive?.content)
    }

    @Test
    fun testDynamicRuleConditionMismatches() {
        val details =
            buildJsonObject {
                put("Width", "20")
            }
        val rule =
            TransformationRule(
                id = "1",
                targetField = "Area",
                expression = "\${Width}*\${Height}",
                requiredFields = listOf("Width", "Height"),
                sourceId = "test_src",
                categoryName = "Stamps",
            )

        // Missing "Height" field
        var result = CalculatedFieldTransformer.applyRules("test_src", "Stamps", details, listOf(rule))
        assertFalse(result.containsKey("Area"))

        // Source ID mismatch
        val fullDetails =
            buildJsonObject {
                put("Width", "20")
                put("Height", "30")
            }
        result = CalculatedFieldTransformer.applyRules("wrong_src", "Stamps", fullDetails, listOf(rule))
        assertFalse(result.containsKey("Area"))

        // Category mismatch
        result = CalculatedFieldTransformer.applyRules("test_src", "Coins", fullDetails, listOf(rule))
        assertFalse(result.containsKey("Area"))
    }
}

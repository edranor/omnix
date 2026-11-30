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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.json.buildJsonObject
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
        assertEquals("20x30mm", result["Size"]?.let { if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString() })
    }

    @Test
    fun testHardcodedColnectIssueNumberRule() {
        val details =
            buildJsonObject {
                put("Iss Num", "%%%8")
                put("IssuingNumber", "%%17")
                put("issue_number", "%%%10")
                put("OtherField", "%%%Value")
            }
        val result = CalculatedFieldTransformer.applyRules("src_colnect", "Comics", details)

        val issNum = result["Iss Num"]?.let { if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString() }
        val issuingNum =
            result["IssuingNumber"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString()
            }
        val issueNumberSnake =
            result["issue_number"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString()
            }
        val otherField =
            result["OtherField"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString()
            }
        assertEquals("8", issNum)
        assertEquals("17", issuingNum)
        assertEquals("10", issueNumberSnake)
        assertEquals("%%%Value", otherField)

        // Verify null sourceId also strips leading % from issue number
        val nullSourceResult = CalculatedFieldTransformer.applyRules(null, "Comics", details)
        val nullSourceIssNum =
            nullSourceResult["Iss Num"]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString()
            }
        assertEquals("8", nullSourceIssNum)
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
        assertEquals("20*30", result["Area"]?.let { if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString() })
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

    @Test
    fun testColnectThemesNormalizationToTags() {
        val details =
            buildJsonObject {
                put("Themes", "Aviation | Aircraft")
            }
        val result =
            CalculatedFieldTransformer.applyRules(
                sourceId = "src_colnect",
                categoryName = "Stamps",
                details = details,
                rules = TransformationRulesManager.DEFAULT_RULES,
            )

        assertTrue(result.containsKey("Tags"))
        assertEquals("Aviation | Aircraft", (result["Tags"] as? kotlinx.serialization.json.JsonPrimitive)?.content)
        assertFalse(result.containsKey("Themes"))
    }

    @Test
    fun testDynamicRuleWithRemoveSourceFields() {
        val details =
            buildJsonObject {
                put("Themes", "Space | Astronomy")
                put("OtherField", "KeepMe")
            }
        val rule =
            TransformationRule(
                id = "1",
                targetField = "Tags",
                expression = "\${Themes}",
                requiredFields = listOf("Themes"),
                sourceId = null,
                categoryName = null,
                removeSourceFields = true,
            )
        val result = CalculatedFieldTransformer.applyRules("custom_source", "Stamps", details, listOf(rule))

        assertTrue(result.containsKey("Tags"))
        assertEquals("Space | Astronomy", (result["Tags"] as? kotlinx.serialization.json.JsonPrimitive)?.content)
        assertFalse(result.containsKey("Themes"))
        assertTrue(result.containsKey("OtherField"))
    }
}

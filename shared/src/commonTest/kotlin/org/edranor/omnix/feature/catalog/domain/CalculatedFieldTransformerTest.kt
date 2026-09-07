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
}

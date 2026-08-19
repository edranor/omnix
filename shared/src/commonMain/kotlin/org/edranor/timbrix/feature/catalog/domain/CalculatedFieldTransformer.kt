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

package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Applies dynamic transformations to calculate derived fields based on raw item details.
 */
object CalculatedFieldTransformer {
    /**
     * Applies data source and category specific formatting rules to raw JSON details.
     * Use this during import, or as a batch job to retroactively format data.
     *
     * @param sourceId The ID of the data source for the item.
     * @param categoryName The category name of the item.
     * @param details The raw JSON details to transform.
     * @param rules The list of transformation rules to evaluate.
     * @return A new JSON object containing the transformed details.
     */
    fun applyRules(
        sourceId: String?,
        categoryName: String?,
        details: JsonObject,
        rules: List<TransformationRule> = emptyList(),
    ): JsonObject {
        val updated =
            buildJsonObject {
                // Retain all original fields
                details.forEach { (key, value) ->
                    put(key, value)
                }

                // Hardcoded fallback rules for Colnect (to ensure smooth transition)
                if (sourceId == "src_colnect" || sourceId == "colnect") {
                    val width = details["Width"]?.toString()?.replace("\"", "")
                    val height = details["Height"]?.toString()?.replace("\"", "")
                    if (!details.containsKey("Size") && !width.isNullOrBlank() && !height.isNullOrBlank()) {
                        put("Size", "${width}x${height}mm")
                    }
                }

                // Apply dynamic rules
                for (rule in rules) {
                    // Check if rule applies
                    if (!rule.sourceId.isNullOrBlank()) {
                        val sId = sourceId?.replace("src_", "")
                        val rId = rule.sourceId.replace("src_", "")
                        if (sId != rId) continue
                    }
                    if (!rule.categoryName.isNullOrBlank() && rule.categoryName.lowercase() != categoryName?.lowercase()) continue

                    // Check required fields
                    val missingRequired =
                        rule.requiredFields.any { field ->
                            val v = details[field]?.toString()?.replace("\"", "")
                            v.isNullOrBlank()
                        }
                    if (missingRequired) continue

                    // Evaluate expression (e.g. ${Width}x${Height}mm or ${Units|mm})
                    var result = rule.expression
                    val regex = Regex("\\$\\{([^}]+)\\}")
                    result =
                        regex.replace(result) { matchResult ->
                            val tokenStr = matchResult.groupValues[1]
                            val parts = tokenStr.split("|", limit = 2)
                            val fieldName = parts[0]
                            val fallback = if (parts.size > 1) parts[1] else ""

                            val value = details[fieldName]?.toString()?.replace("\"", "") ?: ""
                            if (value.isBlank()) fallback else value
                        }

                    if (result.isNotBlank()) {
                        put(rule.targetField, result)
                    }
                }
            }

        return updated
    }
}

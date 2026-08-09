package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object CalculatedFieldTransformer {
    /**
     * Applies data source and category specific formatting rules to raw JSON details.
     * Use this during import, or as a batch job to retroactively format data.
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

                    // Evaluate expression (e.g. ${Width}x${Height}mm)
                    var result = rule.expression
                    val regex = Regex("\\$\\{([^}]+)\\}")
                    result =
                        regex.replace(result) { matchResult ->
                            val fieldName = matchResult.groupValues[1]
                            details[fieldName]?.toString()?.replace("\"", "") ?: ""
                        }

                    if (result.isNotBlank()) {
                        put(rule.targetField, result)
                    }
                }
            }

        return updated
    }
}

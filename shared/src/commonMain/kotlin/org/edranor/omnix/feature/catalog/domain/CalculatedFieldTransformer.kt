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

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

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
        val currentMap = details.toMutableMap()
        applyColnectDefaults(currentMap, sourceId)

        for (rule in rules) {
            applyDynamicRule(rule, currentMap, sourceId, categoryName)
        }

        return JsonObject(currentMap)
    }

    private fun applyColnectDefaults(
        currentMap: MutableMap<String, JsonElement>,
        sourceId: String?,
    ) {
        val isColnect = sourceId == null || sourceId == "src_colnect" || sourceId == "colnect" || sourceId.contains("colnect", ignoreCase = true)
        if (!isColnect) return

        val width = currentMap["Width"]?.let { (it as? JsonPrimitive)?.content ?: it.toString().replace("\"", "") }
        val height = currentMap["Height"]?.let { (it as? JsonPrimitive)?.content ?: it.toString().replace("\"", "") }
        if (!currentMap.containsKey("Size") && !width.isNullOrBlank() && !height.isNullOrBlank()) {
            currentMap["Size"] = JsonPrimitive("${width}x${height}mm")
        }

        cleanColnectIssueNumbers(currentMap)
    }

    private fun cleanColnectIssueNumbers(currentMap: MutableMap<String, JsonElement>) {
        val issueKeys =
            setOf(
                "iss num",
                "issuingnumber",
                "issuing number",
                "issue number",
                "issue no",
                "issue",
                "issue_number",
                "iss_num",
            )
        currentMap.toMap().forEach { (key, jsonEl) ->
            if (key.lowercase() in issueKeys) {
                val str = (jsonEl as? JsonPrimitive)?.content ?: jsonEl.toString().replace("\"", "").trim()
                if (str.startsWith("%")) {
                    currentMap[key] = JsonPrimitive(str.replace(Regex("^%+"), "").trim())
                }
            }
        }
    }

    private fun applyDynamicRule(
        rule: TransformationRule,
        currentMap: MutableMap<String, JsonElement>,
        sourceId: String?,
        categoryName: String?,
    ) {
        if (!isRuleApplicable(rule, sourceId, categoryName, currentMap)) return

        val sourceFieldsInExpression = mutableListOf<String>()
        val regex = Regex("\\$\\{([^}]+)\\}")
        val result =
            regex.replace(rule.expression) { matchResult ->
                val tokenStr = matchResult.groupValues[1]
                val parts = tokenStr.split("|", limit = 2)
                val fieldName = parts[0]
                sourceFieldsInExpression.add(fieldName)
                val fallback = if (parts.size > 1) parts[1] else ""

                val value = currentMap[fieldName]?.toString()?.replace("\"", "") ?: ""
                if (value.isBlank()) fallback else value
            }

        if (result.isBlank()) return
        currentMap[rule.targetField] = JsonPrimitive(result)

        if (rule.removeSourceFields) {
            removeSourceFields(rule, sourceFieldsInExpression, currentMap)
        }
    }

    private fun removeSourceFields(
        rule: TransformationRule,
        sourceFieldsInExpression: List<String>,
        currentMap: MutableMap<String, JsonElement>,
    ) {
        val fieldsToRemove = (sourceFieldsInExpression + rule.requiredFields).distinct()
        for (field in fieldsToRemove) {
            if (!field.equals(rule.targetField, ignoreCase = true)) {
                currentMap.remove(field)
            }
        }
    }

    private fun isRuleApplicable(
        rule: TransformationRule,
        sourceId: String?,
        categoryName: String?,
        currentMap: Map<String, JsonElement>,
    ): Boolean {
        if (!rule.sourceId.isNullOrBlank()) {
            val sId = sourceId?.replace("src_", "")
            val rId = rule.sourceId.replace("src_", "")
            if (sId != rId) return false
        }
        if (!rule.categoryName.isNullOrBlank() && rule.categoryName.lowercase() != categoryName?.lowercase()) {
            return false
        }
        return !rule.requiredFields.any { field ->
            val v = currentMap[field]?.toString()?.replace("\"", "")
            v.isNullOrBlank()
        }
    }
}

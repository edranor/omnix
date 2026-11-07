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

package org.edranor.omnix.feature.catalog.ui

import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.feature.catalog.data.QueryColumnRegistry
import org.edranor.omnix.feature.catalog.data.QueryFieldScope
import org.edranor.omnix.feature.inventory.domain.InventoryStatus

/**
 * Helper utility for parsing query strings into structured [SearchCondition] items
 * and formatting conditions back into canonical query strings for the Search Builder dialog.
 */
object SearchBuilderHelper {
    val OPERATORS =
        listOf(
            "=", "!=", "<", ">", "<=", ">=",
            "LIKE", "NOT LIKE", "GLOB", "NOT GLOB",
            "STARTSWITH", "ENDSWITH", "INCLUDES",
            "IN", "NOT IN", "IS NULL", "IS NOT NULL",
        )

    val LOGICAL_OPS = listOf("AND", "OR")

    val INVENTORY_STATUS_OPTIONS: List<String> = InventoryStatus.entries.map { it.name }

    /**
     * Builds the map of entity names to their available attributes and underlying query fields.
     *
     * @param dynamicDetailFields Optional list of dynamic category custom attributes.
     * @param showInventoryFields True to include inventory-specific entity attributes.
     * @return Map of entity display names to attribute-to-field maps.
     */
    fun getFieldGroups(
        dynamicDetailFields: List<String> = emptyList(),
        showInventoryFields: Boolean = false,
    ): Map<String, Map<String, String>> {
        val groups = linkedMapOf<String, MutableMap<String, String>>()
        for (field in QueryColumnRegistry.allFields) {
            if (!field.userFacing) continue
            if (field.scope == QueryFieldScope.INVENTORY && !showInventoryFields) continue
            val entityMap = groups.getOrPut(field.entityGroup) { linkedMapOf() }
            entityMap[field.displayLabel] = field.canonicalField
        }

        if (dynamicDetailFields.isNotEmpty()) {
            val detailsMap = groups.getOrPut("Details") { linkedMapOf() }
            dynamicDetailFields.distinct().forEach { detailKey ->
                val displayKey = if (detailKey.equals("Themes", ignoreCase = true)) "Tags" else detailKey
                val queryKey = if (detailKey.equals("Themes", ignoreCase = true)) "Tags" else detailKey
                val existing =
                    QueryColumnRegistry.findField("Details", detailKey)
                        ?: QueryColumnRegistry.resolveField(detailKey)
                if (existing != null) {
                    detailsMap[existing.displayLabel] = existing.canonicalField
                } else if (!detailsMap.containsKey(displayKey)) {
                    detailsMap[displayKey] = queryKey
                }
            }
        }

        // Add user-facing "Free Text" and relational "Theme" search under "Item"
        groups.getOrPut("Item") { linkedMapOf() }["Free Text"] = "free_text"
        groups.getOrPut("Item") { linkedMapOf() }["Theme"] = "theme"

        val sortedGroups = linkedMapOf<String, Map<String, String>>()
        for (groupEntry in groups.entries.sortedWith(compareBy { it.key.lowercase() })) {
            val sortedAttributes =
                groupEntry.value.entries
                    .sortedWith(compareBy { it.key.lowercase() })
                    .associate { it.key to it.value }
            sortedGroups[groupEntry.key] = sortedAttributes
        }

        return sortedGroups
    }

    /**
     * Builds the map of entity names to their sortable attributes and underlying query fields,
     * sorted alphabetically. Excludes non-sortable fields like raw images and free text.
     *
     * @param dynamicDetailFields Optional list of dynamic category custom attributes.
     * @param showInventoryFields True to include inventory-specific entity attributes.
     * @return Map of entity display names to attribute-to-field maps.
     */
    fun getSortFieldGroups(
        dynamicDetailFields: List<String> = emptyList(),
        showInventoryFields: Boolean = false,
    ): Map<String, Map<String, String>> {
        val nonSortable = setOf("image", "alt_image_path", "all_images_string", "free_text")
        return getFieldGroups(dynamicDetailFields, showInventoryFields)
            .mapValues { (_, attrs) ->
                attrs.filterValues { it !in nonSortable }
            }.filterValues { it.isNotEmpty() }
    }

    /**
     * Returns the supported operators for a given entity and attribute in the Search Builder.
     */
    fun getOperatorsForField(
        entity: String,
        attribute: String,
    ): List<String> {
        if (attribute.equals("Free Text", ignoreCase = true) || attribute.equals("free_text", ignoreCase = true)) {
            return listOf("INCLUDES")
        }
        val field = QueryColumnRegistry.findField(entity, attribute)
        return field?.supportedOperators ?: OPERATORS
    }

    /**
     * Parses a query string into a list of [SearchCondition] rows for display in the Search Builder dialog.
     *
     * @param query The active query string.
     * @param fieldGroups Available field groups used to match fields to entities and attributes.
     * @return List of parsed [SearchCondition] objects.
     */
    fun parseQueryToConditions(
        query: String,
        fieldGroups: Map<String, Map<String, String>>,
    ): List<SearchCondition> {
        if (query.isBlank()) return listOf(SearchCondition())
        return try {
            val ast = QueryParser(query).parse() ?: return listOf(SearchCondition())
            val result = flattenToConditions(ast, fieldGroups)
            if (result.isNotEmpty()) result else listOf(SearchCondition())
        } catch (_: Exception) {
            listOf(SearchCondition())
        }
    }

    /**
     * Recursively flattens an AST [QueryExpr] into a linear list of [SearchCondition] items.
     *
     * @param expr The query expression tree.
     * @param fieldGroups Available field groups used to map fields to entities and attributes.
     * @param logOp Logical operator connecting this branch to the next.
     * @return List of flattened [SearchCondition] items.
     */
    fun flattenToConditions(
        expr: QueryExpr,
        fieldGroups: Map<String, Map<String, String>>,
        logOp: String = "",
    ): List<SearchCondition> {
        return when (expr) {
            is QueryExpr.And ->
                flattenToConditions(expr.left, fieldGroups, "AND") +
                    flattenToConditions(expr.right, fieldGroups, logOp)
            is QueryExpr.Or ->
                flattenToConditions(expr.left, fieldGroups, "OR") +
                    flattenToConditions(expr.right, fieldGroups, logOp)
            is QueryExpr.Condition -> {
                val (entity, attribute) = findEntityAndAttribute(fieldGroups, expr.field)
                val displayValue = formatDisplayValue(expr.value)
                listOf(
                    SearchCondition(
                        entity = entity,
                        attribute = attribute,
                        operator = expr.operator,
                        value = displayValue,
                        logicalOp = logOp.ifEmpty { "AND" },
                    ),
                )
            }
            is QueryExpr.TextSearch -> {
                listOf(
                    SearchCondition(
                        entity = "Item",
                        attribute = "Free Text",
                        operator = "INCLUDES",
                        value = expr.query,
                        logicalOp = logOp.ifEmpty { "AND" },
                    ),
                )
            }
        }
    }

    private fun findEntityAndAttribute(
        fieldGroups: Map<String, Map<String, String>>,
        rawField: String,
    ): Pair<String, String> {
        val normalized = rawField.replace("`", "").trim()
        if (normalized.equals("free_text", ignoreCase = true) || normalized.equals("free text", ignoreCase = true)) {
            return Pair("Item", "Free Text")
        }
        val resolvedField = QueryColumnRegistry.resolveField(normalized)
        if (resolvedField != null && fieldGroups[resolvedField.entityGroup]?.containsKey(resolvedField.displayLabel) == true) {
            return Pair(resolvedField.entityGroup, resolvedField.displayLabel)
        }
        for ((entity, attrs) in fieldGroups) {
            for ((attr, field) in attrs) {
                if (field.equals(normalized, ignoreCase = true) || attr.equals(normalized, ignoreCase = true)) {
                    return Pair(entity, attr)
                }
            }
        }
        return Pair("Item", "Title")
    }

    private fun formatDisplayValue(value: Any?): String {
        if (value is List<*>) {
            return value.filterNotNull().joinToString(", ") { stripQuotes(it.toString()) }
        }
        if (value is Double && value % 1.0 == 0.0) return value.toLong().toString()
        if (value is Float && value % 1.0f == 0.0f) return value.toLong().toString()
        return value?.toString() ?: ""
    }

    private fun stripQuotes(s: String): String {
        val trimmed = s.trim()
        val isSingleQuoted = trimmed.startsWith("'") && trimmed.endsWith("'")
        val isDoubleQuoted = trimmed.startsWith("\"") && trimmed.endsWith("\"")
        return if (isSingleQuoted || isDoubleQuoted) {
            trimmed.substring(1, trimmed.length - 1)
        } else {
            trimmed
        }
    }

    /**
     * Appends a list of [newConditions] (e.g. parsed from a saved filter) to the [currentConditions].
     *
     * If the current conditions list only contains a single blank condition, it is replaced by [newConditions].
     * Trailing blank conditions are cleared, and the last non-empty condition's logical operator connects
     * to the first appended condition (defaulting to [defaultLogOp], typically "AND").
     *
     * @param currentConditions Existing list of search conditions.
     * @param newConditions New conditions to append.
     * @param defaultLogOp Logical operator connecting existing conditions to the new ones (default "AND").
     * @return A new combined list of [SearchCondition] items.
     */
    fun appendConditions(
        currentConditions: List<SearchCondition>,
        newConditions: List<SearchCondition>,
        defaultLogOp: String = "AND",
    ): List<SearchCondition> {
        val validNew =
            newConditions.filter {
                it.value.isNotBlank() || it.operator == "IS NULL" || it.operator == "IS NOT NULL"
            }
        if (validNew.isEmpty()) return currentConditions

        val validCurrent =
            currentConditions.filter {
                it.value.isNotBlank() || it.operator == "IS NULL" || it.operator == "IS NOT NULL"
            }

        if (validCurrent.isEmpty()) {
            return validNew
        }

        val updatedLast =
            validCurrent.last().copy(
                logicalOp = if (validCurrent.last().logicalOp.isBlank()) defaultLogOp else validCurrent.last().logicalOp,
            )

        return validCurrent.dropLast(1) + updatedLast + validNew
    }

    /**
     * Constructs a canonical query string from a list of [SearchCondition] items.
     *
     * @param conditions The list of user-configured search conditions.
     * @param fieldGroups Available field groups used to look up raw query fields.
     * @return Formatted query string.
     */
    fun buildQueryString(
        conditions: List<SearchCondition>,
        fieldGroups: Map<String, Map<String, String>>,
    ): String {
        val validConditions =
            conditions.filter {
                it.value.isNotBlank() || it.operator == "IS NULL" || it.operator == "IS NOT NULL"
            }
        if (validConditions.isEmpty()) return ""

        return validConditions.mapIndexed { index, cond ->
            val field = fieldGroups[cond.entity]?.get(cond.attribute) ?: cond.attribute
            val isLast = index == validConditions.lastIndex
            val opPart = if (isLast) "" else cond.logicalOp

            if (cond.attribute.equals("Free Text", ignoreCase = true) || field == "free_text") {
                val cleanVal = cond.value.trim().replace("\"", "")
                val valueStr = "\"$cleanVal\""
                "$valueStr $opPart".trim()
            } else if (cond.operator == "IS NULL" || cond.operator == "IS NOT NULL") {
                val actualField = if (field.contains(" ")) "`$field`" else field
                "$actualField ${cond.operator} $opPart".trim()
            } else {
                val actualField = if (field.contains(" ")) "`$field`" else field
                val isStringOp =
                    cond.operator in
                        listOf(
                            "LIKE", "NOT LIKE", "GLOB", "NOT GLOB",
                            "STARTSWITH", "ENDSWITH", "INCLUDES",
                        )
                val isLikeOrHasSpace = cond.value.contains(Regex("[\\s'\"]")) || isStringOp
                val isListOp = cond.operator in listOf("IN", "NOT IN")
                val valueStr =
                    when {
                        isListOp -> formatListValue(cond.value)
                        isLikeOrHasSpace -> "\"${cond.value.replace("\"", "")}\""
                        else -> cond.value
                    }
                "$actualField ${cond.operator} $valueStr $opPart".trim()
            }
        }.joinToString(" ").trim()
    }

    private fun formatListValue(value: String): String {
        val trimmed = value.trim()
        val inner =
            if (trimmed.startsWith("(") && trimmed.endsWith(")")) {
                trimmed.substring(1, trimmed.length - 1).trim()
            } else {
                trimmed
            }
        val formattedList =
            inner.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(", ") { item -> "'${stripQuotes(item)}'" }
        return "($formattedList)"
    }
}

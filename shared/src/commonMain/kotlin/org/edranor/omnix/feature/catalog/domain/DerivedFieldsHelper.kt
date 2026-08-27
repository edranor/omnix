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

import kotlinx.serialization.json.*

/**
 * Helper object for evaluating and applying derived field templates.
 */
object DerivedFieldsHelper {
    /**
     * Applies template logic for all derived fields in [schema] to the provided [details] json.
     * Returns a new JsonObject with the updated derived fields.
     *
     * @param details The original item details as a JsonObject.
     * @param schema The list of field definitions for the category.
     * @return A new JsonObject containing the updated derived fields.
     */
    fun applyDerivedFields(
        details: JsonObject,
        schema: List<FieldDefinition>,
        nativeFields: Map<String, String> = emptyMap(),
    ): JsonObject {
        val mutableDetails = details.toMutableMap()

        schema.filter { it.type == "derived" && !it.template.isNullOrBlank() }.forEach { derivedField ->
            val template = derivedField.template ?: return@forEach
            var result = template

            // Replace {FieldName} or {FieldName|FallbackValue} with the actual value from details
            val regex = Regex("\\{([^}]+)\\}")
            val matches = regex.findAll(template)

            for (match in matches) {
                val tokenStr = match.groupValues[1]
                val parts = tokenStr.split("|", limit = 2)
                val fieldName = parts[0]
                val fallbackValue = if (parts.size > 1) parts[1] else ""

                val normalizedFieldName = fieldName.replace("_", " ")
                val normalizedKey = FixedFields.ALL.firstOrNull { it.equals(normalizedFieldName, ignoreCase = true) }

                var fieldValue = ""
                if (normalizedKey != null && nativeFields.containsKey(normalizedKey)) {
                    fieldValue = nativeFields[normalizedKey] ?: ""
                } else {
                    val matchingKey = details.keys.firstOrNull { it.equals(fieldName, ignoreCase = true) }
                    fieldValue = matchingKey?.let { key ->
                        details[key]?.let {
                            if (it is JsonPrimitive && it.isString) it.content else it.toString()
                        }
                    } ?: ""
                }

                if (fieldValue.isBlank()) {
                    fieldValue = fallbackValue
                }

                result = result.replace(match.value, fieldValue)
            }

            mutableDetails[derivedField.name] = JsonPrimitive(result)
        }

        return JsonObject(mutableDetails)
    }
}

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
     * @param itemContext The full item context serialized as a JsonObject for dot-notation resolution.
     * @return A new JsonObject containing the updated derived fields.
     */
    fun applyDerivedFields(
        details: JsonObject,
        schema: List<FieldDefinition>,
        nativeFields: Map<String, String> = emptyMap(),
        itemContext: JsonObject = buildJsonObject {},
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
                var fieldName = parts[0].trim()
                val fallbackValue = if (parts.size > 1) parts[1] else ""

                if (fieldName.startsWith("item.", ignoreCase = true)) {
                    fieldName = fieldName.substring(5)
                }

                val mappedFieldName =
                    when (fieldName.lowercase().replace("_", " ")) {
                        "title" -> "title"
                        "catalog ref", "catalog code" -> "catalogCode"
                        "publisher", "publisher name" -> "defaultCatalogFullName"
                        "publisher code" -> "catalogCode"
                        "country" -> "countryName"
                        "issue date" -> "issueDate"
                        "face value" -> "faceValue"
                        "denomination" -> "denominationName"
                        "source ref" -> "sourceRef"
                        "data source" -> "sourceFullName"
                        "data source code" -> "sourceCode"
                        else -> fieldName.replace(" ", "_") // simple fallback for camelCase json paths
                    }

                // 1. Try to resolve from the strongly typed context model using dot-notation
                var fieldValue = JsonPathResolver.resolve(itemContext, mappedFieldName)

                // 2. Try falling back to the original field name in the context model
                if (fieldValue.isNullOrBlank()) {
                    fieldValue = JsonPathResolver.resolve(itemContext, fieldName)
                }

                // 2b. Native Fields check
                if (fieldValue.isNullOrBlank()) {
                    val normalizedKey = FixedFields.ALL.firstOrNull { it.equals(mappedFieldName, ignoreCase = true) }
                    if (normalizedKey != null && nativeFields.containsKey(normalizedKey)) {
                        fieldValue = nativeFields[normalizedKey]
                    }
                }

                // 3. Try to resolve from the details JSON block
                if (fieldValue.isNullOrBlank()) {
                    fieldValue = JsonPathResolver.resolve(details, mappedFieldName)
                }

                if (fieldValue.isNullOrBlank()) {
                    fieldValue = JsonPathResolver.resolve(details, fieldName)
                }

                // 4. Exact match on details keys
                if (fieldValue.isNullOrBlank()) {
                    val matchingKey = details.keys.firstOrNull { it.equals(fieldName, ignoreCase = true) }
                    fieldValue =
                        matchingKey?.let { key ->
                            val v = details[key]
                            if (v is JsonPrimitive && v.isString) v.content else v?.toString()
                        }
                }

                if (fieldValue.isNullOrBlank()) {
                    fieldValue = fallbackValue
                }

                result = result.replace(match.value, fieldValue ?: "")
            }

            mutableDetails[derivedField.name] = JsonPrimitive(result)
        }

        return JsonObject(mutableDetails)
    }
}

package org.edranor.timbrix.feature.catalog.domain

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
    ): JsonObject {
        val mutableDetails = details.toMutableMap()

        schema.filter { it.type == "derived" && !it.template.isNullOrBlank() }.forEach { derivedField ->
            val template = derivedField.template!!
            var result = template

            // Replace {FieldName} or {FieldName|FallbackValue} with the actual value from details
            val regex = Regex("\\{([^}]+)\\}")
            val matches = regex.findAll(template)

            for (match in matches) {
                val tokenStr = match.groupValues[1]
                val parts = tokenStr.split("|", limit = 2)
                val fieldName = parts[0]
                val fallbackValue = if (parts.size > 1) parts[1] else ""

                var fieldValue =
                    details[fieldName]?.let {
                        if (it is JsonPrimitive && it.isString) it.content else it.toString()
                    } ?: ""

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

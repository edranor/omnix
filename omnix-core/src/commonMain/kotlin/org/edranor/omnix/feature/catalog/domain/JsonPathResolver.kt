package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object JsonPathResolver {
    fun resolve(
        element: JsonElement,
        path: String,
    ): String? {
        if (element !is JsonObject) return null
        val parts = path.split('.')
        var current: JsonElement = element
        for (part in parts) {
            if (current !is JsonObject) return null
            val key = current.keys.firstOrNull { it.equals(part, ignoreCase = true) } ?: return null
            current = current[key] ?: return null
        }
        return if (current is JsonPrimitive) {
            if (current.isString) current.content else current.toString()
        } else {
            current.toString()
        }
    }
}

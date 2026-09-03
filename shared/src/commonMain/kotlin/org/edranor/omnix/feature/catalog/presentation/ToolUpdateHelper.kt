@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.presentation

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

object ToolUpdateHelper {
    fun applyUpdates(
        item: ReferenceItemModel,
        updates: Map<String, String>,
    ): ReferenceItemModel {
        val existingMap =
            item.details
                .filterKeys { it != "_user_added_keys" }
                .mapValues {
                    if (it.value is JsonPrimitive) {
                        it.value.toString().replace("\"", "")
                    } else {
                        it.value.toString().replace("\"", "")
                    }
                }.toMutableMap()

        var newTitle = item.title
        var newIssueDate = item.issueDate
        var newFaceValue = item.faceValue
        var newDenominationText = item.denominationName

        updates.forEach { (k, v) ->
            when (k) {
                "title" -> newTitle = v
                "issue_date" -> newIssueDate = v
                "face_value" -> newFaceValue = v
                "denomination_name" -> newDenominationText = v
                "new_image_base64", "new_image_is_alt_image" -> { /* Ignore, handled separately */ }
                else -> existingMap[k] = v
            }
        }

        val existingUserAddedKeys =
            item.details["_user_added_keys"]?.let {
                if (it is JsonArray) {
                    it.map { el ->
                        if (el is JsonPrimitive) {
                            el.toString().replace("\"", "")
                        } else {
                            el.toString().replace("\"", "")
                        }
                    }.toSet()
                } else {
                    emptySet()
                }
            } ?: emptySet()

        val newlyAddedKeys =
            updates.keys.filter {
                !item.details.containsKey(it) && it !in listOf("title", "issue_date", "face_value", "denomination_name", "new_image_base64", "new_image_is_alt_image")
            }
        val finalUserAddedKeys = existingUserAddedKeys + newlyAddedKeys

        val updatedDetails =
            buildJsonObject {
                existingMap.forEach { (k, v) ->
                    if (v.isNotBlank()) put(k, JsonPrimitive(v))
                }
                if (finalUserAddedKeys.isNotEmpty()) {
                    put("_user_added_keys", JsonArray(finalUserAddedKeys.map { JsonPrimitive(it) }))
                }
            }

        return item.copy(
            title = newTitle,
            issueDate = newIssueDate,
            faceValue = newFaceValue,
            denominationName = newDenominationText,
            details = updatedDetails,
        )
    }
}

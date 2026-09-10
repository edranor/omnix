@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

object ToolUpdateHelper {
    fun applyUpdates(
        item: ReferenceItemModel,
        updates: Map<String, String>,
    ): ReferenceItemModel {
        val existingMap =
            item.details
                .filterKeys { it != "_user_added_keys" }
                .toMutableMap()

        var newTitle = item.title
        var newIssueDate = item.issueDate
        var newFaceValue = item.faceValue
        var newFaceValueNum = item.faceValueNum
        var newDenominationText = item.denominationName

        updates.forEach { (k, v) ->
            when (k) {
                "title" -> newTitle = v
                "issue_date" -> newIssueDate = v
                "face_value" -> newFaceValue = v
                "face_value_num" -> newFaceValueNum = v.toDoubleOrNull()
                "denomination_name" -> newDenominationText = v
                "new_image_base64", "new_image_is_alt_image" -> { /* Ignore, handled separately */ }
                else -> existingMap[k] = v
            }
        }

        val existingUserAddedKeys =
            item.details["_user_added_keys"]?.let {
                it.split(",").filter { key -> key.isNotBlank() }.toSet()
            } ?: emptySet()

        val newlyAddedKeys =
            updates.keys.filter {
                !item.details.containsKey(it) && it !in listOf("title", "issue_date", "face_value", "face_value_num", "denomination_name", "new_image_base64", "new_image_is_alt_image")
            }
        val finalUserAddedKeys = existingUserAddedKeys + newlyAddedKeys

        val updatedDetails =
            existingMap.toMutableMap().apply {
                if (finalUserAddedKeys.isNotEmpty()) {
                    put("_user_added_keys", finalUserAddedKeys.joinToString(","))
                }
            }

        return item.copy(
            title = newTitle,
            issueDate = newIssueDate,
            faceValue = newFaceValue,
            faceValueNum = newFaceValueNum,
            denominationName = newDenominationText,
            details = updatedDetails,
        )
    }
}

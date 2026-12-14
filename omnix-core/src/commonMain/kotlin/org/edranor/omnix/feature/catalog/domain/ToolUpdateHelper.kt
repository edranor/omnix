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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

/**
 * Helper for merging property and detail updates produced by tools into a [ReferenceItemModel].
 */
object ToolUpdateHelper {
    private val internalKeys =
        setOf(
            "title",
            "subject",
            "issue_date",
            "issue_year",
            "face_value",
            "face_value_num",
            "face_value_inscription",
            "additional_text",
            "denomination_name",
            "denomination_symbol",
            "country",
            "country_name",
            "new_image_base64",
            "new_image_is_alt_image",
            "_user_added_keys",
        )

    /**
     * Applies key-value updates to core properties and dynamic detail attributes of an item.
     *
     * @param item The source reference item model.
     * @param updates Map of updated property names to string values.
     * @return Updated copy of [ReferenceItemModel].
     */
    fun applyUpdates(
        item: ReferenceItemModel,
        updates: Map<String, String>,
    ): ReferenceItemModel {
        val existingMap =
            item.details
                .filterKeys { it != "_user_added_keys" }
                .toMutableMap()

        var newTitle = item.title
        var newSubject = item.subject
        var newCountryName = item.countryName
        var newIssueDate = item.issueDate
        var newIssueYear = item.issueYear
        var newIssueDateNum = item.issueDateNum
        var newFaceValue = item.faceValue
        var newFaceValueNum = item.faceValueNum
        var newFaceValueInscription = item.faceValueInscription
        var newAdditionalText = item.additionalText
        var newDenominationText = item.denominationName

        updates.forEach { (k, v) ->
            when (k) {
                "title" -> newTitle = v.takeIf { it.isNotBlank() && it != "null" }
                "subject" -> newSubject = v.takeIf { it.isNotBlank() && it != "null" }
                "country", "country_name" -> newCountryName = v
                "issue_date" -> {
                    newIssueDate = v
                    val y = v.take(4).toLongOrNull()
                    if (y != null && y in 1000..9999) {
                        newIssueYear = y
                        newIssueDateNum = y * 10000 + 101
                    }
                }
                "issue_year" -> {
                    val y = v.toLongOrNull()
                    if (y != null && y in 1000..9999) {
                        newIssueYear = y
                        if (newIssueDate == null) newIssueDate = y.toString()
                        newIssueDateNum = y * 10000 + 101
                    }
                }
                "face_value" -> newFaceValue = v
                "face_value_num" -> newFaceValueNum = v.toDoubleOrNull()
                "face_value_inscription" -> newFaceValueInscription = v
                "additional_text" -> newAdditionalText = v.takeIf { it.isNotBlank() && it != "null" }
                "denomination_name" -> newDenominationText = v
                "new_image_base64", "new_image_is_alt_image", "_user_added_keys", "denomination_symbol" -> { /* Ignore, handled separately */ }
                else -> {
                    if (v.isBlank() || v == "null") {
                        existingMap.remove(k)
                    } else {
                        existingMap[k] = v
                    }
                }
            }
        }

        val updatedDetails = mergeUserAddedKeys(item.details, existingMap, updates)

        return item.copy(
            title = newTitle,
            subject = newSubject,
            countryName = newCountryName,
            issueYear = newIssueYear,
            issueDate = newIssueDate,
            issueDateNum = newIssueDateNum,
            faceValue = newFaceValue,
            faceValueNum = newFaceValueNum,
            faceValueInscription = newFaceValueInscription,
            additionalText = newAdditionalText,
            denominationName = newDenominationText,
            details = updatedDetails,
        )
    }

    private fun mergeUserAddedKeys(
        originalDetails: Map<String, String>,
        existingMap: Map<String, String>,
        updates: Map<String, String>,
    ): Map<String, String> {
        val existingUserAddedKeys =
            originalDetails["_user_added_keys"]?.let {
                it.split(",").map { key -> key.trim() }.filter { key -> key.isNotBlank() }.toSet()
            }.orEmpty()

        val newlyAddedKeys =
            updates.entries
                .filter { (k, v) ->
                    v.isNotBlank() && v != "null" && !originalDetails.containsKey(k) && k !in internalKeys
                }.map { it.key }
        val removedKeys =
            updates.entries
                .filter { (k, v) ->
                    (v.isBlank() || v == "null") && k !in internalKeys
                }.map { it.key }
                .toSet()
        val finalUserAddedKeys = (existingUserAddedKeys + newlyAddedKeys) - removedKeys

        return existingMap.toMutableMap().apply {
            if (finalUserAddedKeys.isNotEmpty()) {
                put("_user_added_keys", finalUserAddedKeys.joinToString(","))
            }
        }
    }
}

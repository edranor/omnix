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

package org.edranor.omnix.importer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.database.Reference_item_view
import org.edranor.omnix.feature.catalog.domain.VariantNormalizer
import org.edranor.omnix.feature.catalog.domain.VariantRootUpdate

/**
 * Normalizer that resolves minor variant group relationships based on Colnect item metadata.
 * Uses ColnectGroupId and ColnectVariantGroupId fields from details JSON to group variants
 * and select root items.
 */
class ColnectVariantNormalizer(
    private val json: Json = AppJson,
) : VariantNormalizer {
    override fun computeMinorVariantUpdates(allItems: List<Reference_item_view>): List<VariantRootUpdate> {
        val groupedByColnectId = groupByColnectId(allItems)
        val updates = mutableListOf<VariantRootUpdate>()

        for ((rootRef, itemsInGroup) in groupedByColnectId) {
            val groupSourceId = itemsInGroup.firstOrNull { it.data_source_id != null }?.data_source_id
            val currentRootItem =
                allItems.find {
                    it.data_source_item_id == rootRef && (groupSourceId == null || it.data_source_id == groupSourceId)
                }
            val fullGroup =
                if (currentRootItem != null && currentRootItem !in itemsInGroup) {
                    itemsInGroup + currentRootItem
                } else {
                    itemsInGroup
                }

            val bestRoot = findBestRoot(fullGroup, currentRootItem)
            if (bestRoot != null) {
                updates.addAll(createGroupUpdates(bestRoot, fullGroup))
            }
        }

        return updates
    }

    private fun groupByColnectId(allItems: List<Reference_item_view>): Map<String, List<Reference_item_view>> {
        val grouped = mutableMapOf<String, MutableList<Reference_item_view>>()
        for (item in allItems) {
            val details = item.details ?: continue
            val groupId = parseGroupId(details) ?: continue
            grouped.getOrPut(groupId) { mutableListOf() }.add(item)
        }
        return grouped
    }

    private fun parseGroupId(detailsJson: String): String? {
        return try {
            val detailsObj = json.parseToJsonElement(detailsJson).jsonObject
            extractColnectGroupId(detailsObj)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun findBestRoot(
        fullGroup: List<Reference_item_view>,
        currentRootItem: Reference_item_view?,
    ): Reference_item_view? {
        if (currentRootItem != null) return currentRootItem

        val validCandidates = fullGroup.filter { !it.data_source_item_id.isNullOrBlank() }
        return validCandidates.find { isNonVariantRootCandidate(it) }
            ?: validCandidates.minWithOrNull(
                compareBy(
                    { it.issue_date_num ?: Long.MAX_VALUE },
                    { it.title?.length ?: Int.MAX_VALUE },
                ),
            )
    }

    private fun isNonVariantRootCandidate(item: Reference_item_view): Boolean {
        val detailsObj =
            try {
                json.parseToJsonElement(item.details ?: "{}").jsonObject
            } catch (_: Exception) {
                return false
            }
        return !hasVariantIndicator(detailsObj, KEY_VARIANT_YEAR) &&
            !hasVariantIndicator(detailsObj, KEY_VARIANT_MINT_MARK) &&
            !hasVariantIndicator(detailsObj, KEY_VARIANT_NOTE) &&
            !hasVariantIndicator(detailsObj, KEY_PARENT_ITEM)
    }

    private fun createGroupUpdates(
        bestRoot: Reference_item_view,
        fullGroup: List<Reference_item_view>,
    ): List<VariantRootUpdate> {
        val newRootRef = bestRoot.data_source_item_id
        val newRootId = bestRoot.data_source_id
        val groupUpdates = mutableListOf<VariantRootUpdate>()

        for (item in fullGroup) {
            if (item.minor_variant_root_data_source_item_id != newRootRef ||
                item.minor_variant_root_data_source_id != newRootId
            ) {
                groupUpdates.add(
                    VariantRootUpdate(
                        referenceItemId = item.id,
                        variantType = "MINOR",
                        rootDataSourceId = newRootId,
                        rootDataSourceItemId = newRootRef,
                    ),
                )
            }
        }
        return groupUpdates
    }

    private fun extractColnectGroupId(detailsObj: JsonObject): String? {
        val prim =
            (detailsObj[COLNECT_GROUP_ID] as? JsonPrimitive)
                ?: (detailsObj[COLNECT_VARIANT_GROUP_ID] as? JsonPrimitive)
        if (prim == null || prim is JsonNull) return null
        val content = prim.content.trim()
        if (content.isEmpty() || content.equals("null", ignoreCase = true)) return null
        return content
    }

    private fun hasVariantIndicator(
        detailsObj: JsonObject,
        key: String,
    ): Boolean {
        val elem = detailsObj[key] ?: return false
        if (elem is JsonNull) return false
        if (elem is JsonPrimitive) return elem.content.isNotBlank()
        return true
    }

    companion object {
        const val COLNECT_GROUP_ID = "ColnectGroupId"
        const val COLNECT_VARIANT_GROUP_ID = "ColnectVariantGroupId"
        private const val KEY_VARIANT_YEAR = "Variant Year"
        private const val KEY_VARIANT_MINT_MARK = "Variant Mint Mark"
        private const val KEY_VARIANT_NOTE = "Variant Note"
        private const val KEY_PARENT_ITEM = "Parent Item"
    }
}

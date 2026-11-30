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

package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

private val customAttributesJson = AppJson

/**
 * A combined model containing both the inventory item data and its associated reference item.
 */
data class InventoryItemDetailsModel(
    val inventoryItem: InventoryItemModel,
    override val referenceItem: ReferenceItemModel?,
) : org.edranor.omnix.feature.catalog.domain.TableRowData {
    override val isInventoryItem: Boolean get() = true
    override val isOwnedImage: Boolean get() = inventoryItem.inventoryImage != null
    override val id: String get() = inventoryItem.id
    override val inventoryStatus: String? get() = inventoryItem.status.name
    override val sku: String? get() = inventoryItem.sku
    override val purchasePrice: Double? get() = inventoryItem.financialDetails?.purchasePrice
    override val currentValue: Double? get() = inventoryItem.financialDetails?.currentValue
    override val acquiredFrom: String? get() = inventoryItem.acquiredFrom
    override val soldPrice: Double? get() = inventoryItem.financialDetails?.soldPrice
    override val soldDate: String? get() = inventoryItem.soldDate
    override val dispositionNotes: String? get() = inventoryItem.dispositionNotes
    override val realizedGainLoss: Double? get() = inventoryItem.financialDetails?.realizedGainLoss
    override val unrealizedGainLoss: Double? get() = inventoryItem.financialDetails?.unrealizedGainLoss
    override val acquisitionDate: String? get() = inventoryItem.acquisitionDate
    override val inventoryQuantity: Int? get() = inventoryItem.locationQuantities.sumOf { it.quantity }.takeIf { it > 0 }
    override val locationSummaries: String? get() =
        inventoryItem.locationQuantities.joinToString(", ") {
            it.locationName ?: it.locationId
        }.takeIf { it.isNotBlank() }

    override val inventoryCustomAttributes: Map<String, String> by lazy {
        parseCustomAttributes(inventoryItem.customAttributes)
    }

    override val conditionName: String? get() =
        inventoryItem.conditionName
            ?: inventoryCustomAttributes.entries.firstOrNull { (k, _) ->
                val norm = k.trim().lowercase().replace(" ", "_").replace("-", "_").replace(".", "_")
                norm == "condition" || norm == "grade" || norm == "condition_grade" ||
                    norm == "condition_name" || norm == "condition_description" ||
                    norm == "condition_grade_description" || norm == "condition_grade_name"
            }?.value

    override val conditionCode: String? get() =
        inventoryItem.conditionCode
            ?: inventoryCustomAttributes.entries.firstOrNull { (k, _) ->
                val norm = k.trim().lowercase().replace(" ", "_").replace("-", "_").replace(".", "_")
                norm == "condition_code" || norm == "grade_code" || norm == "condition_grade_code"
            }?.value

    override val inventoryNotes: String? get() =
        inventoryCustomAttributes.entries.firstOrNull { (k, _) ->
            val norm = k.trim().lowercase().replace(" ", "_").replace("-", "_")
            norm == "notes" || norm == "note" || norm == "remarks" || norm == "remark" || norm == "comment" || norm == "comments"
        }?.value

    companion object {
        /**
         * Parses a JSON string representing custom attributes into a map of key-value pairs.
         *
         * @param jsonStr The raw JSON string to parse.
         * @return A map of attribute names to their string values.
         */
        fun parseCustomAttributes(jsonStr: String?): Map<String, String> {
            if (jsonStr.isNullOrBlank() || jsonStr == "{}" || jsonStr == "[]") return emptyMap()
            return try {
                val element = customAttributesJson.parseToJsonElement(jsonStr)
                if (element is JsonObject) {
                    element.mapValues { (_, value) ->
                        try {
                            value.jsonPrimitive.content
                        } catch (e: Exception) {
                            value.toString()
                        }
                    }
                } else {
                    emptyMap()
                }
            } catch (e: Exception) {
                emptyMap()
            }
        }
    }
}

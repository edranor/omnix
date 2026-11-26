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

/**
 * Interface representing a row of data that can be displayed in the generic Table/Card views.
 */
interface TableRowData {
    val id: String
    val referenceItem: ReferenceItemModel?

    // Optional Inventory Fields
    val isInventoryItem: Boolean get() = inventoryStatus != null
    val isOwnedImage: Boolean get() = false
    val inventoryStatus: String? get() = null
    val sku: String? get() = null
    val purchasePrice: Double? get() = null
    val currentValue: Double? get() = null
    val acquiredFrom: String? get() = null
    val soldPrice: Double? get() = null
    val soldDate: String? get() = null
    val dispositionNotes: String? get() = null
    val realizedGainLoss: Double? get() = null
    val unrealizedGainLoss: Double? get() = null
    val acquisitionDate: String? get() = null
    val inventoryQuantity: Int? get() = null
    val locationSummaries: String? get() = null
    val conditionName: String? get() = null
    val conditionCode: String? get() = null
    val inventoryNotes: String? get() = null
    val inventoryCustomAttributes: Map<String, String> get() = emptyMap()

    val isBanknote: Boolean get() = referenceItem?.isBanknote == true
}

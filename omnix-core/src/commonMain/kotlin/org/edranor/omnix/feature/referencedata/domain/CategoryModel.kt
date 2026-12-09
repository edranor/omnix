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

package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a category.
 *
 * @property id The unique identifier of the category.
 * @property name The name of the category.
 * @property schemaDefinition The JSON schema definition for the category's fields.
 * @property defaultCatalogId The ID of the default catalog for this category, if any.
 * @property defaultEditionYear Optional default edition year for the category's default catalog.
 */
@Serializable
data class CategoryModel(
    val id: String,
    val code: String? = null,
    val name: String,
    val displayName: String? = null,
    val schemaDefinition: String = "[]",
    val inventorySchemaDefinition: String = "[]",
    val defaultCatalogId: String? = null,
    val defaultEditionYear: Int? = null,
)

/**
 * Domain model representing a category summary with aggregated item and inventory counts.
 */
@Serializable
data class CategorySummaryModel(
    val id: String,
    val code: String? = null,
    val name: String,
    val displayName: String? = null,
    val uiSchema: String? = null,
    val validationSchema: String? = null,
    val schemaDefinition: String = "[]",
    val inventorySchemaDefinition: String = "[]",
    val defaultCatalogId: String? = null,
    val defaultEditionYear: Int? = null,
    val createdAt: String? = null,
    val totalReferenceItems: Long = 0,
    val totalInventoryItems: Long = 0,
    val ownedCount: Long = 0,
    val wantedCount: Long = 0,
    val totalPurchaseCost: Double = 0.0,
    val totalCurrentValue: Double = 0.0,
) {
    fun toCategoryModel(): CategoryModel =
        CategoryModel(
            id = id,
            code = code,
            name = name,
            displayName = displayName,
            schemaDefinition = schemaDefinition,
            inventorySchemaDefinition = inventorySchemaDefinition,
            defaultCatalogId = defaultCatalogId,
            defaultEditionYear = defaultEditionYear,
        )
}

/**
 * Converts a domain CategoryModel to a CategorySummaryModel with initial counts.
 */
fun CategoryModel.toSummaryModel(
    totalReferenceItems: Long = 0,
    totalInventoryItems: Long = 0,
    ownedCount: Long = 0,
    wantedCount: Long = 0,
): CategorySummaryModel =
    CategorySummaryModel(
        id = id,
        code = code,
        name = name,
        displayName = displayName,
        schemaDefinition = schemaDefinition,
        inventorySchemaDefinition = inventorySchemaDefinition,
        defaultCatalogId = defaultCatalogId,
        defaultEditionYear = defaultEditionYear,
        totalReferenceItems = totalReferenceItems,
        totalInventoryItems = totalInventoryItems,
        ownedCount = ownedCount,
        wantedCount = wantedCount,
    )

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
import org.edranor.omnix.database.Category_schema
import org.edranor.omnix.database.Category_summary_view

/**
 * Domain model representing a category.
 *
 * @property id The unique identifier of the category.
 * @property name The name of the category.
 * @property schemaDefinition The JSON schema definition for the category's fields.
 * @property defaultCatalogId The ID of the default catalog for this category, if any.
 */
@Serializable
data class CategoryModel(
    val id: String,
    val code: String? = null,
    val name: String,
    val schemaDefinition: String = "[]",
    val inventorySchemaDefinition: String = "[]",
    val defaultCatalogId: String?,
)

/**
 * Domain model representing a category summary with aggregated item and inventory counts.
 */
@Serializable
data class CategorySummaryModel(
    val id: String,
    val code: String? = null,
    val name: String,
    val uiSchema: String? = null,
    val validationSchema: String? = null,
    val schemaDefinition: String = "[]",
    val inventorySchemaDefinition: String = "[]",
    val defaultCatalogId: String? = null,
    val createdAt: String? = null,
    val totalReferenceItems: Long = 0,
    val totalInventoryItems: Long = 0,
    val ownedCount: Long = 0,
    val wantedCount: Long = 0,
) {
    fun toCategoryModel(): CategoryModel =
        CategoryModel(
            id = id,
            code = code,
            name = name,
            schemaDefinition = schemaDefinition,
            inventorySchemaDefinition = inventorySchemaDefinition,
            defaultCatalogId = defaultCatalogId,
        )
}

/**
 * Converts a database Category_schema entity to a domain CategoryModel.
 *
 * @return The domain representation of the category.
 */
fun Category_schema.toDomainModel(
    gradingDefaultsManager: org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager,
): CategoryModel {
    return CategoryModel(
        id = id,
        code = code,
        name = name,
        schemaDefinition = schema_definition ?: "[]",
        inventorySchemaDefinition =
            inventory_schema_definition?.takeIf { it != "[]" }
                ?: gradingDefaultsManager.getDefaultInventorySchemaJson(code),
        defaultCatalogId = default_publisher_id,
    )
}

/**
 * Converts a database Category_summary_view entity to a domain CategorySummaryModel.
 *
 * @return The domain representation of the category summary.
 */
fun Category_summary_view.toDomainModel(
    gradingDefaultsManager: org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager,
): CategorySummaryModel {
    return CategorySummaryModel(
        id = id,
        code = code,
        name = name,
        uiSchema = ui_schema,
        validationSchema = validation_schema,
        schemaDefinition = schema_definition ?: "[]",
        inventorySchemaDefinition =
            inventory_schema_definition?.takeIf { it != "[]" }
                ?: gradingDefaultsManager.getDefaultInventorySchemaJson(code),
        defaultCatalogId = default_publisher_id,
        createdAt = created_at,
        totalReferenceItems = total_reference_items,
        totalInventoryItems = total_inventory_items,
        ownedCount = owned_count,
        wantedCount = wanted_count,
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
        schemaDefinition = schemaDefinition,
        inventorySchemaDefinition = inventorySchemaDefinition,
        defaultCatalogId = defaultCatalogId,
        totalReferenceItems = totalReferenceItems,
        totalInventoryItems = totalInventoryItems,
        ownedCount = ownedCount,
        wantedCount = wantedCount,
    )

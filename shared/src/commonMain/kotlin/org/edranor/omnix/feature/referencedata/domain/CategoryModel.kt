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

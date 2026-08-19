package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable
import org.edranor.timbrix.database.Category_schema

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
    val defaultCatalogId: String?,
)

/**
 * Converts a database Category_schema entity to a domain CategoryModel.
 *
 * @return The domain representation of the category.
 */
fun Category_schema.toDomainModel(): CategoryModel {
    return CategoryModel(
        id = id,
        code = code,
        name = name,
        schemaDefinition = schema_definition ?: "[]",
        defaultCatalogId = default_publisher_id,
    )
}

package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable
import org.edranor.timbrix.database.Category_schema

@Serializable
data class CategoryModel(
    val id: String,
    val name: String,
    val uiSchema: String?,
    val validationSchema: String?,
    val defaultCatalogId: String?,
)

fun Category_schema.toDomainModel(): CategoryModel {
    return CategoryModel(
        id = id,
        name = name,
        uiSchema = ui_schema,
        validationSchema = validation_schema,
        defaultCatalogId = default_publisher_id,
    )
}

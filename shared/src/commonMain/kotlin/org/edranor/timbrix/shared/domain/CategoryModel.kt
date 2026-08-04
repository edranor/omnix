package org.edranor.timbrix.shared.domain

import org.edranor.timbrix.shared.db.Category_schema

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
        defaultCatalogId = default_catalog_id,
    )
}

package org.edranor.timbrix.feature.catalog.domain

import org.edranor.timbrix.database.Catalog

data class CatalogModel(
    val id: String,
    val code: String,
    val name: String,
)

fun Catalog.toDomainModel(): CatalogModel {
    return CatalogModel(
        id = id,
        code = code,
        name = name,
    )
}

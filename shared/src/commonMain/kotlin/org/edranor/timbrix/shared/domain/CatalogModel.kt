package org.edranor.timbrix.shared.domain

import org.edranor.timbrix.shared.db.Catalog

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

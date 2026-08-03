package org.edranor.timbrix.shared.domain

import org.edranor.timbrix.shared.db.Catalog

data class CatalogModel(
    val id: String,
    val code: String,
    val name: String,
    val isSystemDefault: Boolean,
)

fun Catalog.toDomainModel(): CatalogModel {
    return CatalogModel(
        id = id,
        code = code,
        name = name,
        isSystemDefault = is_system_default?.toLong() == 1L,
    )
}

package org.edranor.timbrix.shared.domain

import org.edranor.timbrix.shared.db.Country

data class CountryModel(
    val id: String,
    val name: String,
    val code: String?,
    val shortName: String?,
    val defaultCatalogId: String?,
)

fun Country.toDomainModel(): CountryModel {
    return CountryModel(
        id = id,
        name = name,
        code = code,
        shortName = short_name,
        defaultCatalogId = default_catalog_id,
    )
}

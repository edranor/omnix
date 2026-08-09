package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable
import org.edranor.timbrix.database.Country

@Serializable
data class CountryModel(
    val id: String,
    val name: String,
    val code: String?,
    val shortName: String?,
)

fun Country.toDomainModel(): CountryModel {
    return CountryModel(
        id = id,
        name = name,
        code = code,
        shortName = short_name,
    )
}

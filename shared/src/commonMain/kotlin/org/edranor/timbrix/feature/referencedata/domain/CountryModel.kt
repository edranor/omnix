package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable
import org.edranor.timbrix.database.Country

/**
 * Domain model representing a country.
 *
 * @property id The unique identifier of the country.
 * @property name The name of the country.
 * @property code The ISO code or other code of the country.
 * @property shortName A shorter name for the country.
 */
@Serializable
data class CountryModel(
    val id: String,
    val name: String,
    val code: String?,
    val shortName: String?,
)

/**
 * Converts a database Country entity to a domain CountryModel.
 *
 * @return The domain representation of the country.
 */
fun Country.toDomainModel(): CountryModel {
    return CountryModel(
        id = id,
        name = name,
        code = code,
        shortName = short_name,
    )
}

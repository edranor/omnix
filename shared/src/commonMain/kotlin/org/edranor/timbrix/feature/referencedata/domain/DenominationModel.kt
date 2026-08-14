package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a currency denomination for a country.
 *
 * @property id The unique identifier of the denomination.
 * @property countryId The ID of the country this denomination belongs to.
 * @property name The name of the denomination.
 * @property symbol The symbol used for this denomination.
 * @property displayName The display name of the denomination.
 * @property isSymbolPrefix Whether the symbol should be prefixed when displayed.
 * @property baseMultiplier The multiplier to convert to a base unit.
 */
@Serializable
data class DenominationModel(
    val id: String,
    val countryId: String,
    val name: String,
    val symbol: String?,
    val displayName: String?,
    val isSymbolPrefix: Boolean,
    val baseMultiplier: Double,
)

/**
 * Converts a database Country_denomination entity to a domain DenominationModel.
 *
 * @return The domain representation of the denomination.
 */
fun org.edranor.timbrix.database.Country_denomination.toDomainModel() =
    DenominationModel(
        id = id,
        countryId = country_id,
        name = name,
        symbol = symbol,
        displayName = display_name,
        isSymbolPrefix = is_symbol_prefix == 1L,
        baseMultiplier = base_multiplier,
    )

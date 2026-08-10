package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable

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

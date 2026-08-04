package org.edranor.timbrix.shared.domain

data class DenominationModel(
    val id: String,
    val countryId: String,
    val name: String,
    val symbol: String?,
    val displayName: String?,
)

fun org.edranor.timbrix.shared.db.Country_denomination.toDomainModel() =
    DenominationModel(
        id = id,
        countryId = country_id,
        name = name,
        symbol = symbol,
        displayName = display_name,
    )

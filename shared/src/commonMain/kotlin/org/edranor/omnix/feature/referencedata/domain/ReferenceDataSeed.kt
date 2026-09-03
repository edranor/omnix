package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.Serializable

@Serializable
data class CountrySeed(
    val name: String,
    val code: String? = null,
    val shortName: String? = null,
    // Category Code -> Publisher Code
    val defaultCatalogs: Map<String, String>? = null,
)

@Serializable
data class DenominationSeed(
    val countryName: String,
    // The first name is considered the canonical name in the DB
    val names: List<String>,
    val symbol: String? = null,
    val displayName: String? = null,
    val isSymbolPrefix: Boolean = false,
    val baseMultiplier: Double = 1.0,
)

@Serializable
data class CategorySeed(
    val name: String,
    val code: String? = null,
    val defaultCatalog: String? = null,
)

@Serializable
data class ReferenceDataOverrides(
    val globalDefaultCatalog: String? = null,
    val categories: List<CategorySeed> = emptyList(),
    val countries: List<CountrySeed> = emptyList(),
    val denominations: List<DenominationSeed> = emptyList(),
    val publishers: Map<String, String> = emptyMap(),
    val catalogAliases: Map<String, String> = emptyMap(),
)

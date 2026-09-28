package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Seed definition for a country in reference data override files.
 *
 * @property name Canonical name of the country.
 * @property code Optional country code.
 * @property displayName Optional display name.
 * @property defaultCatalogs Map of category codes to publisher codes.
 */
@Serializable
data class CountrySeed(
    val name: String,
    val code: String? = null,
    val displayName: String? = null,
    val defaultCatalogs: Map<String, String>? = null,
) {
    /** Resolved display name. */
    val effectiveDisplayName: String? get() = displayName
}

/**
 * Seed definition for a currency denomination associated with a country.
 *
 * @property countryName Name of the country using this denomination.
 * @property names List of name variations; the first name is the canonical DB name.
 * @property symbol Optional currency symbol.
 * @property displayName Optional formatted display name.
 * @property isSymbolPrefix Whether the symbol should be rendered as a prefix.
 * @property baseMultiplier Conversion multiplier relative to the base currency unit.
 */
@Serializable
data class DenominationSeed(
    val countryName: String,
    val names: List<String>,
    val symbol: String? = null,
    val displayName: String? = null,
    val isSymbolPrefix: Boolean = false,
    val baseMultiplier: Double = 1.0,
)

/**
 * Seed definition for a category in reference data override files.
 *
 * @property name Display name of the category.
 * @property code Optional unique category code.
 * @property defaultCatalog Optional default publisher catalog code.
 * @property locations List of seed storage locations specific to this category.
 */
@Serializable
data class CategorySeed(
    val name: String,
    val code: String? = null,
    val defaultCatalog: String? = null,
    val locations: List<LocationSeed> = emptyList(),
)

/**
 * Seed definition for a physical storage location in reference data override files.
 *
 * @property name Display name of the location.
 * @property type Type description of the location (e.g. Box, Album, Binder, Drawer).
 * @property id Optional unique identifier for the location.
 * @property parentLocationId Optional parent location identifier for hierarchy.
 * @property categoryId Optional category identifier to associate this location with.
 */
@Serializable
data class LocationSeed(
    val name: String,
    val type: String = "Box",
    val id: String? = null,
    val parentLocationId: String? = null,
    val categoryId: String? = null,
)

/**
 * Seed definition for a currency in reference data override files.
 *
 * @property code Unique 3-letter currency code (e.g. USD, EUR, GBP).
 * @property name Full name of the currency.
 * @property symbol Optional currency symbol.
 * @property rateToBase Conversion rate relative to the base currency.
 * @property isBase Whether this is designated as the base currency.
 */
@Serializable
data class CurrencySeed(
    val code: String,
    val name: String,
    val symbol: String? = null,
    val rateToBase: Double = 1.0,
    val isBase: Boolean = false,
)

/**
 * Seed definition for a certification/grading service in reference data override files.
 *
 * @property code Short acronym or identifier (e.g. PSA, PCGS, NGC).
 * @property name Full name of the certification company.
 * @property categoryId Optional category ID this service specializes in.
 * @property categoryCode Optional category code this service specializes in (e.g. coins, stamps, banknotes).
 * @property websiteUrl Main website URL of the service.
 * @property verificationUrlPattern URL lookup pattern containing {certNumber}.
 */
@Serializable
data class CertificationServiceSeed(
    val code: String,
    val name: String,
    val categoryId: String? = null,
    val categoryCode: String? = null,
    val websiteUrl: String? = null,
    val verificationUrlPattern: String? = null,
)

/**
 * Container model for user-defined reference data overrides serialized to JSON.
 *
 * @property globalDefaultCatalog Default catalog code applied when no category-level default is set.
 * @property categories List of seed categories to override or insert.
 * @property countries List of seed countries to override or insert.
 * @property denominations List of seed denominations to override or insert.
 * @property locations List of seed storage locations to override or insert.
 * @property publishers Map of publisher codes to display names.
 * @property catalogAliases Map of alias names to canonical catalog codes.
 * @property currencies List of seed currency rates to override or insert.
 * @property certificationServices List of seed certification services to override or insert.
 */
@Serializable
data class ReferenceDataOverrides(
    val globalDefaultCatalog: String? = null,
    val categories: List<CategorySeed> = emptyList(),
    val countries: List<CountrySeed> = emptyList(),
    val denominations: List<DenominationSeed> = emptyList(),
    val locations: List<LocationSeed> = emptyList(),
    val publishers: Map<String, String> = emptyMap(),
    val catalogAliases: Map<String, String> = emptyMap(),
    val currencies: List<CurrencySeed> = emptyList(),
    val certificationServices: List<CertificationServiceSeed> = emptyList(),
)

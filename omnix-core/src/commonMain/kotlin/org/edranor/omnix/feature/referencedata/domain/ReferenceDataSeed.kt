package org.edranor.omnix.feature.referencedata.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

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
    val defaultChannel: String? = null,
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
 * Seed definition for a catalog publisher in reference data override files.
 *
 * @property code Short unique code of the publisher (e.g. Col, SG, Sn).
 * @property name Full display name of the publisher.
 * @property isPricingCatalog Whether this publisher publishes pricing/valuation data.
 */
@Serializable
data class PublisherSeed(
    val code: String,
    val name: String,
    val isPricingCatalog: Boolean = true,
)

/**
 * Custom serializer for [PublisherSeed] list supporting both legacy map syntax and new array of objects.
 */
object PublisherSeedListSerializer : KSerializer<List<PublisherSeed>> {
    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor("PublisherSeedList")

    override fun serialize(
        encoder: Encoder,
        value: List<PublisherSeed>,
    ) {
        val jsonEncoder = encoder as? JsonEncoder ?: throw SerializationException("Only Json supported")
        val array =
            buildJsonArray {
                for (seed in value) {
                    add(
                        buildJsonObject {
                            put("code", seed.code)
                            put("name", seed.name)
                            put("isPricingCatalog", seed.isPricingCatalog)
                        },
                    )
                }
            }
        jsonEncoder.encodeJsonElement(array)
    }

    override fun deserialize(decoder: Decoder): List<PublisherSeed> {
        val jsonDecoder = decoder as? JsonDecoder ?: throw SerializationException("Only Json supported")
        return when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonArray -> {
                element.map { item ->
                    if (item is JsonObject) {
                        val code = item["code"]?.jsonPrimitive?.content ?: ""
                        val name = item["name"]?.jsonPrimitive?.content ?: ""
                        val isPricing = item["isPricingCatalog"]?.jsonPrimitive?.booleanOrNull ?: true
                        PublisherSeed(code, name, isPricing)
                    } else {
                        PublisherSeed(code = item.jsonPrimitive.content, name = item.jsonPrimitive.content)
                    }
                }
            }
            is JsonObject -> {
                element.map { (key, value) ->
                    when (value) {
                        is JsonPrimitive -> {
                            val isPricing = !key.equals("Col", ignoreCase = true) && !value.content.equals("Colnect", ignoreCase = true)
                            PublisherSeed(code = key, name = value.content, isPricingCatalog = isPricing)
                        }
                        is JsonObject -> {
                            val name = value["name"]?.jsonPrimitive?.content ?: key
                            val isPricing =
                                value["isPricingCatalog"]?.jsonPrimitive?.booleanOrNull
                                    ?: (!key.equals("Col", ignoreCase = true) && !name.equals("Colnect", ignoreCase = true))
                            PublisherSeed(code = key, name = name, isPricingCatalog = isPricing)
                        }
                        else -> PublisherSeed(code = key, name = key)
                    }
                }
            }
            else -> emptyList()
        }
    }
}

/**
 * Seed definition for a country group in reference data override files.
 *
 * @property id Unique identifier for the country group (e.g. "group_commonwealth").
 * @property name Human-readable group name.
 * @property displayName Optional short display name for status bar and compact displays.
 * @property code Short code.
 * @property description Descriptive explanation of the group.
 * @property countries List of country names or ISO/postal codes that belong to this group.
 */
@Serializable
data class CountryGroupSeed(
    val id: String,
    val name: String,
    val displayName: String? = null,
    val code: String? = null,
    val description: String? = null,
    val countries: List<String> = emptyList(),
)

/**
 * Container model for user-defined reference data overrides serialized to JSON.
 *
 * @property globalDefaultCatalog Default catalog code applied when no category-level default is set.
 * @property categories List of seed categories to override or insert.
 * @property countries List of seed countries to override or insert.
 * @property denominations List of seed denominations to override or insert.
 * @property locations List of seed storage locations to override or insert.
 * @property publishers List of publisher seed definitions.
 * @property catalogAliases Map of alias names to canonical catalog codes.
 * @property currencies List of seed currency rates to override or insert.
 * @property certificationServices List of seed certification services to override or insert.
 * @property countryGroups List of seed country groups to override or insert.
 */
@Serializable
data class ReferenceDataOverrides(
    val globalDefaultCatalog: String? = null,
    val categories: List<CategorySeed> = emptyList(),
    val countries: List<CountrySeed> = emptyList(),
    val denominations: List<DenominationSeed> = emptyList(),
    val locations: List<LocationSeed> = emptyList(),
    @Serializable(with = PublisherSeedListSerializer::class)
    val publishers: List<PublisherSeed> = emptyList(),
    val catalogAliases: Map<String, String> = emptyMap(),
    val currencies: List<CurrencySeed> = emptyList(),
    val certificationServices: List<CertificationServiceSeed> = emptyList(),
    val countryGroups: List<CountryGroupSeed> = emptyList(),
) {
    /** Map of publisher codes to display names for convenient lookup. */
    val publishersMap: Map<String, String> get() = publishers.associate { it.code to it.name }
}

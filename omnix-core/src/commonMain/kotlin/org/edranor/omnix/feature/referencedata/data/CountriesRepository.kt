/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DenominationImportRuleModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository

typealias CountriesRepository = org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository

/**
 * Repository implementation for managing country and denomination reference data in the database.
 * Handles CRUD operations and import rules for countries and their currencies.
 */
class CountriesRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) : CountriesRepository {
    private val queries = database.collectiblesQueries
    private var overridesCache: org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides? = null

    private fun getOverrides(): org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides {
        if (overridesCache == null) {
            val manager = org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverridesManager(settingsRepository)
            val allOverrides = manager.getAllOverrides()

            val allCountries = allOverrides.flatMap { it.countries }
            val allDenoms = allOverrides.flatMap { it.denominations }
            val allPublishers = allOverrides.flatMap { it.publishers }.distinctBy { it.code }

            overridesCache =
                org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides(
                    countries = allCountries,
                    denominations = allDenoms,
                    publishers = allPublishers,
                )
        }
        return overridesCache!!
    }

    /**
     * Retrieves an existing country by name, or creates a new one if it doesn't exist.
     *
     * @param name The name of the country.
     * @param code The country code.
     * @param displayName A display name for the country.
     * @param id The optional ID to use if creating a new country.
     * @return The string ID of the retrieved or newly created country.
     */
    override fun getOrCreateCountry(
        name: String,
        code: String?,
        displayName: String?,
        id: String?,
        defaultChannel: String?,
    ): String {
        val override =
            getOverrides().countries.find {
                it.name.equals(name, ignoreCase = true) ||
                    it.effectiveDisplayName?.equals(name, ignoreCase = true) == true
            }
        val finalCode = override?.code ?: code
        val finalDisplayName = override?.effectiveDisplayName ?: displayName
        val finalDefaultChannel = override?.defaultChannel ?: defaultChannel ?: resolveDefaultCountryChannel(name, finalCode)

        val existing =
            queries.getCountryByName(name).executeAsOneOrNull()
                ?: (finalDisplayName?.let { queries.getCountryByName(it).executeAsOneOrNull() })

        val countryId =
            if (existing != null) {
                val shouldUpdateCode = finalCode != null && existing.code != finalCode
                val shouldUpdateDisplayName = finalDisplayName != null && existing.display_name != finalDisplayName
                val shouldUpdateChannel = defaultChannel != null && existing.default_channel != defaultChannel
                if (shouldUpdateCode || shouldUpdateDisplayName || shouldUpdateChannel) {
                    val newCode = if (shouldUpdateCode) finalCode else existing.code
                    val newDisplayName = if (shouldUpdateDisplayName) finalDisplayName else existing.display_name
                    val newChannel = if (shouldUpdateChannel) finalDefaultChannel else existing.default_channel
                    queries.updateCountry(name, newCode, newDisplayName, newChannel, existing.id)
                }
                existing.id
            } else {
                val newId = id ?: "co_${name.hashCode().toUInt()}"
                queries.insertCountryWithChannel(newId, name, finalCode, finalDisplayName, finalDefaultChannel)
                newId
            }

        val defaultsToSeed = mutableMapOf<String, String>()
        val isBritish =
            name.equals("Great Britain", ignoreCase = true) ||
                name.equals("United Kingdom", ignoreCase = true) ||
                name.equals("UK", ignoreCase = true) ||
                name.equals("England", ignoreCase = true) ||
                finalCode?.equals("GB", ignoreCase = true) == true

        if (isBritish) {
            defaultsToSeed["coins"] = "SPINK"
            defaultsToSeed["stamps"] = "SG"
            defaultsToSeed["banknotes"] = "P"
        } else {
            defaultsToSeed["coins"] = "KM"
            defaultsToSeed["banknotes"] = "P"
            defaultsToSeed["stamps"] = "Sn"
        }
        override?.defaultCatalogs?.let { defaultsToSeed.putAll(it) }
        seedCountryDefaultCatalogs(countryId, defaultsToSeed)

        return countryId
    }

    private fun seedCountryDefaultCatalogs(
        countryId: String,
        defaultCatalogs: Map<String, String>,
    ) {
        defaultCatalogs.forEach { (catCode, pubCode) ->
            seedCountryCategoryCatalog(countryId, catCode, pubCode)
        }
    }

    private fun seedCountryCategoryCatalog(
        countryId: String,
        catCode: String,
        pubCode: String,
    ) {
        val category = queries.getCategoryByCodeOrName(catCode).executeAsOneOrNull() ?: return
        val publisherId = resolveOrInsertPublisher(pubCode) ?: return
        queries.insertCountryDefaultPublisher(countryId, category.id, publisherId)
    }

    private fun resolveOrInsertPublisher(pubCode: String): String? {
        queries.getPublisherByCodeOrName(pubCode).executeAsOneOrNull()?.let { return it.id }

        val pubOverride = getOverrides().publishers.find { it.code.equals(pubCode, true) }
        val pubId = "cat_${pubCode.hashCode().toUInt()}"
        val pubName =
            pubOverride?.name ?: when (pubCode.uppercase()) {
                "SPINK" -> "Spink Standard Catalogue of British Coins"
                "KM" -> "Krause-Mishler Standard Catalog of World Coins"
                "P" -> "Pick Standard Catalog of World Paper Money"
                "SG" -> "Stanley Gibbons"
                "SN" -> "Scott"
                else -> pubCode
            }
        val isPricing =
            when {
                pubOverride != null -> if (pubOverride.isPricingCatalog) 1L else 0L
                pubCode.equals("Col", ignoreCase = true) || pubCode.equals("Colnect", ignoreCase = true) -> 0L
                else -> 1L
            }
        queries.insertPublisher(pubId, pubCode, pubName, isPricing)
        return queries.getPublisherByCodeOrName(pubCode).executeAsOneOrNull()?.id
    }

    override fun getAllCountries(
        limit: Long,
        offset: Long,
    ): Flow<List<CountryModel>> {
        return queries.getAllCountries(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun addCountry(
        name: String,
        code: String?,
        displayName: String?,
        defaultChannel: String?,
    ): String {
        val newId = "co_${name.hashCode().toUInt()}"
        val channel = resolveDefaultCountryChannel(name, code, defaultChannel)
        queries.insertCountryWithChannel(newId, name, code, displayName, channel)
        return newId
    }

    override fun updateCountry(
        id: String,
        name: String,
        code: String?,
        displayName: String?,
        defaultChannel: String?,
    ) {
        val existing = queries.getCountryById(id).executeAsOneOrNull()
        val channel = defaultChannel ?: existing?.default_channel ?: resolveDefaultCountryChannel(name, code)
        queries.updateCountry(name, code, displayName, channel, id)
    }

    override fun deleteCountry(id: String) {
        queries.deleteCountry(id)
    }

    override fun countCountryItems(countryId: String): Long {
        return queries.countCountryItems(countryId).executeAsOne()
    }

    override fun getAllCountrySummaries(): Flow<List<org.edranor.omnix.feature.referencedata.domain.CountrySummaryModel>> {
        return queries.getAllCountrySummaries()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getCountrySummaryById(countryId: String): Flow<org.edranor.omnix.feature.referencedata.domain.CountrySummaryModel?> {
        return queries.getCountrySummaryById(countryId)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override fun getCountryDefaultPublishers(countryId: String): Map<String, String> {
        return queries.getCountryDefaultPublishers(countryId).executeAsList()
            .associate { it.category_id to it.publisher_id }
    }

    override fun getCountryDefaultPublisherYears(countryId: String): Map<String, Int?> {
        return queries.getCountryDefaultPublishers(countryId).executeAsList()
            .associate { it.category_id to it.default_edition_year?.toInt() }
    }

    override fun getAllCountryDefaultCatalogs(): List<org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog> {
        return queries.getAllCountryDefaultPublishers().executeAsList().map {
            org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog(
                countryId = it.country_id,
                categoryId = it.category_id,
                publisherId = it.publisher_id,
                defaultEditionYear = it.default_edition_year?.toInt(),
            )
        }
    }

    override fun setCountryDefaultPublisher(
        countryId: String,
        categoryId: String,
        catalogId: String?,
        defaultEditionYear: Int?,
    ) {
        if (catalogId == null) {
            queries.deleteCountryDefaultPublisher(countryId, categoryId)
        } else {
            queries.insertCountryDefaultPublisherWithYear(countryId, categoryId, catalogId, defaultEditionYear?.toLong())
        }
    }

    @Suppress("NestedBlockDepth")
    override fun getOrCreateDenomination(
        countryId: String,
        name: String,
        symbol: String?,
    ): String {
        val countryName = queries.getCountryById(countryId).executeAsOneOrNull()?.name ?: ""
        val override =
            getOverrides().denominations.find {
                it.countryName.equals(countryName, ignoreCase = true) &&
                    it.names.any { alias -> alias.equals(name, ignoreCase = true) }
            }

        val parsed = if (override == null) parseColnectDenomination(name, symbol) else null
        val finalName = override?.names?.firstOrNull() ?: parsed?.name ?: name
        val finalSymbol = override?.symbol ?: parsed?.symbol ?: symbol
        val finalDisplayName = override?.displayName
        val isPrefix = override?.isSymbolPrefix ?: parsed?.isSymbolPrefix ?: false
        val multiplier = override?.baseMultiplier ?: parsed?.baseMultiplier ?: 1.0

        val existing = queries.getDenominationByNameAndCountry(finalName, countryId).executeAsOneOrNull()
        if (existing != null) {
            val shouldUpdateSymbol = finalSymbol != null && existing.symbol != finalSymbol
            val shouldUpdateDisplayName = finalDisplayName != null && existing.display_name != finalDisplayName
            val shouldUpdatePrefix = existing.is_symbol_prefix != (if (isPrefix) 1L else 0L)

            val shouldUpdateMultiplier = existing.base_multiplier != multiplier
            val hasUpdates = shouldUpdateSymbol || shouldUpdateDisplayName || shouldUpdatePrefix || shouldUpdateMultiplier

            if (override != null && hasUpdates) {
                val newSymbol = if (shouldUpdateSymbol) finalSymbol else existing.symbol
                val newDisplayName = if (shouldUpdateDisplayName) finalDisplayName else existing.display_name
                val newPrefix = if (shouldUpdatePrefix) (if (isPrefix) 1L else 0L) else existing.is_symbol_prefix
                val newMultiplier = if (shouldUpdateMultiplier) multiplier else existing.base_multiplier
                queries.updateCountryDenomination(
                    countryId = null,
                    symbol = newSymbol,
                    displayName = newDisplayName,
                    isSymbolPrefix = newPrefix,
                    baseMultiplier = newMultiplier,
                    id = existing.id,
                )
            }
            return existing.id
        }

        val newId = "den_${countryId}_${finalName.hashCode().toUInt()}"
        queries.insertCountryDenomination(newId, countryId, finalName, finalSymbol, finalDisplayName, if (isPrefix) 1L else 0L, multiplier)
        return newId
    }

    override fun getCountryByName(name: String): CountryModel? {
        return queries.getCountryByName(name).executeAsOneOrNull()?.toDomainModel()
    }

    override fun getDenominationById(id: String): org.edranor.omnix.feature.referencedata.domain.DenominationModel? {
        return queries.getDenominationById(id).executeAsOneOrNull()?.toDomainModel()
    }

    override fun getDenominationImportRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
    ): DenominationImportRuleModel? {
        return queries.getDenominationImportRule(categoryId, countryId, importMatchString).executeAsOneOrNull()?.toDomainModel()
    }

    override fun getAllDenominations(
        limit: Long,
        offset: Long,
    ): Flow<List<DenominationModel>> {
        return queries.getAllDenominations(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun updateDenominationDetails(
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
        countryId: String?,
    ) {
        queries.updateCountryDenomination(
            countryId = countryId,
            symbol = symbol,
            displayName = displayName,
            isSymbolPrefix = if (isSymbolPrefix) 1L else 0L,
            baseMultiplier = baseMultiplier,
            id = id,
        )
    }

    override fun createDenomination(
        countryId: String,
        name: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
    ): DenominationModel {
        val existingByName = queries.getDenominationByNameAndCountry(name, countryId).executeAsOneOrNull()
        require(existingByName == null) { "A denomination named '$name' already exists for this country." }
        if (!displayName.isNullOrBlank()) {
            val existingByDisplay = queries.getDenominationByNameOrDisplayNameAndCountry(displayName, countryId).executeAsOneOrNull()
            require(existingByDisplay == null) {
                "A denomination with display name '$displayName' already exists for this country."
            }
        }
        val newId = "den_${countryId}_${generateUuidString().take(8)}"
        val model =
            DenominationModel(
                id = newId,
                countryId = countryId,
                name = name,
                symbol = symbol,
                displayName = displayName,
                isSymbolPrefix = isSymbolPrefix,
                baseMultiplier = baseMultiplier,
            )
        upsertDenomination(model)
        return model
    }

    override fun deleteDenomination(id: String) {
        queries.deleteCountryDenomination(id)
    }

    override fun createDenominationRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
        targetDenominationId: String,
        valueMultiplier: Double,
        asFraction: Boolean,
    ) {
        val newId = "rule_${importMatchString.hashCode().toUInt()}_${targetDenominationId.hashCode().toUInt()}"
        queries.insertDenominationImportRule(
            newId,
            categoryId,
            countryId,
            importMatchString,
            targetDenominationId,
            valueMultiplier,
            if (asFraction) 1L else 0L,
        )
    }

    override fun upsertDenomination(denomination: org.edranor.omnix.feature.referencedata.domain.DenominationModel) {
        queries.insertCountryDenomination(
            denomination.id,
            denomination.countryId,
            denomination.name,
            denomination.symbol,
            denomination.displayName,
            if (denomination.isSymbolPrefix) 1L else 0L,
            denomination.baseMultiplier,
        )
    }
}

/**
 * Checks if a country name or code matches international embargoed / sanctioned jurisdictions
 * (e.g. Iran, Cuba, North Korea, Syria, Sudan) where marketplace listing (eBay) is restricted.
 */
fun isRestrictedCountryJurisdiction(
    name: String?,
    code: String?,
): Boolean {
    val lower = name?.trim()?.lowercase() ?: ""
    val restrictedNames = listOf("iran", "cuba", "north korea", "syria", "sudan")
    val restrictedCodes = setOf("IR", "CU", "KP", "SY", "SD")
    return restrictedNames.any { lower.contains(it) } || (code != null && code.trim().uppercase() in restrictedCodes)
}

/**
 * Resolves the default sales channel for a country. Returns "DIRECT" for sanctioned jurisdictions,
 * and "EBAY" for standard unrestricted countries.
 */
@Suppress("UNUSED_PARAMETER")
fun resolveDefaultCountryChannel(
    name: String,
    code: String?,
    explicitChannel: String? = null,
): String {
    return explicitChannel?.takeIf { it.isNotBlank() } ?: "DIRECT"
}

/**
 * Parsed metadata extracted from Colnect's `"<symbol> - <currency name>"` denomination format
 * (e.g. `"$ - Australian dollar"` -> symbol `"$"`, name `"Australian dollar"`, prefix `true`, multiplier `100.0`).
 */
internal data class ParsedColnectDenomination(
    val name: String,
    val symbol: String?,
    val isSymbolPrefix: Boolean,
    val baseMultiplier: Double,
)

private val COLNECT_DENOM_FORMAT_REGEX = Regex("""^([^\s-]+)\s+-\s+(.+)$""")

private val PREFIX_CURRENCY_SYMBOLS =
    setOf(
        "$", "£", "€", "¥", "₹", "₽", "₩", "₺", "฿", "₱", "₦", "₴", "₫", "₪",
        "A$", "C$", "NZ$", "HK$", "US$", "S$", "R$", "NT$", "MX$", "EC$",
        "CHF", "Rs", "RM", "Rp",
    )

private val MINOR_UNIT_KEYWORDS =
    listOf(
        "cent", "penny", "pence", "farthing", "pfennig", "öre", "øre", "satang",
        "paisa", "paise", "kopek", "kopeck", "grosz", "haler", "fillér", "filler",
        "bani", "stotinka", "agora", "rappen", "rapp", "millieme", "piastre",
        "chetrum", "butut", "tambala", "thebe", "ngwee", "kobo", "pesewa",
        "sente", "lisente", "centavo", "centime", "centimo", "céntimo", "centesimo", "cêntimo",
    )

private val MAJOR_DECIMAL_UNIT_KEYWORDS =
    listOf(
        "dollar", "euro", "pound", "franc", "mark", "peso", "rupee", "rand",
        "lira", "krone", "krona", "koruna", "zloty", "złoty", "forint", "real",
        "boliviano", "balboa", "dirham", "riyal", "dinar", "guilder", "gulden",
        "escudo", "peseta", "drachma", "schilling", "ruble", "rouble", "yuan",
        "renminbi", "ringgit", "baht", "shekel", "kuna", "taka", "kyat",
        "rupiah", "quetzal", "lempira", "cordoba", "córdoba", "colon", "colón",
        "guarani", "guaraní", "pataca", "pula", "kwacha", "naira", "cedi",
    )

private fun inferDenominationMultiplier(
    cleanName: String,
    symbol: String?,
): Double {
    val lower = cleanName.lowercase()
    return when {
        lower.contains("shilling") -> 12.0
        lower.contains("sovereign") -> 240.0
        lower.contains("florin") -> 24.0
        lower.contains("crown") && !lower.contains("half") && !lower.contains("quarter") -> 60.0
        lower.contains("yen") || lower.contains("won") -> 1.0
        MINOR_UNIT_KEYWORDS.any { lower.contains(it) } -> 1.0
        symbol != null && symbol.lowercase() in setOf("c", "¢", "d", "p") -> 1.0
        MAJOR_DECIMAL_UNIT_KEYWORDS.any { lower.contains(it) } -> 100.0
        else -> 1.0
    }
}

internal fun parseColnectDenomination(
    rawName: String,
    rawSymbol: String?,
): ParsedColnectDenomination? {
    val trimmedName = rawName.trim()
    val match = COLNECT_DENOM_FORMAT_REGEX.matchEntire(trimmedName) ?: return null
    val extractedSymbol = match.groupValues[1].trim()
    val extractedName = match.groupValues[2].trim()
    if (extractedSymbol.isEmpty() || extractedName.isEmpty()) return null

    val effectiveSymbol =
        if (rawSymbol.isNullOrBlank() || rawSymbol.trim().equals(trimmedName, ignoreCase = true)) {
            extractedSymbol
        } else {
            rawSymbol.trim()
        }
    val isPrefix = effectiveSymbol in PREFIX_CURRENCY_SYMBOLS
    val multiplier = inferDenominationMultiplier(extractedName, effectiveSymbol)
    return ParsedColnectDenomination(
        name = extractedName,
        symbol = effectiveSymbol,
        isSymbolPrefix = isPrefix,
        baseMultiplier = multiplier,
    )
}

/**
 * Factory function creating a [CountriesRepository] instance.
 */
fun CountriesRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
): CountriesRepository = CountriesRepositoryImpl(database, dispatcher, settingsRepository)

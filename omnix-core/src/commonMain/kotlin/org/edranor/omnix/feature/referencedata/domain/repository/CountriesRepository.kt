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

package org.edranor.omnix.feature.referencedata.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.CountrySummaryModel
import org.edranor.omnix.feature.referencedata.domain.DenominationImportRuleModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel

/**
 * Domain interface for managing country and denomination reference data.
 */
interface CountriesRepository {
    /**
     * Looks up an existing country by its display name.
     *
     * @param name Name of the country.
     * @return Matching [CountryModel], or null if not found.
     */
    fun getCountryByName(name: String): CountryModel?

    /**
     * Retrieves an existing country by name or creates a new country record.
     *
     * @param name Country name.
     * @param code Optional country code.
     * @param displayName Optional display name.
     * @param id Optional explicit ID.
     * @return Country ID.
     */
    fun getOrCreateCountry(
        name: String,
        code: String? = null,
        displayName: String? = null,
        id: String? = null,
        defaultChannel: String? = null,
    ): String

    /**
     * Observes all countries with pagination.
     *
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @return Flow emitting list of [CountryModel].
     */
    fun getAllCountries(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CountryModel>>

    /**
     * Adds a new country record.
     *
     * @param name Country name.
     * @param code Optional country code.
     * @param displayName Optional display name.
     * @param defaultChannel Optional default channel (e.g. EBAY, DIRECT).
     * @return Created country ID.
     */
    fun addCountry(
        name: String,
        code: String?,
        displayName: String?,
        defaultChannel: String? = null,
    ): String

    /**
     * Updates an existing country record.
     *
     * @param id Country ID.
     * @param name Updated name.
     * @param code Updated code.
     * @param displayName Updated display name.
     * @param defaultChannel Optional default channel (e.g. EBAY, DIRECT).
     */
    fun updateCountry(
        id: String,
        name: String,
        code: String?,
        displayName: String?,
        defaultChannel: String? = null,
    )

    /**
     * Deletes a country by ID.
     *
     * @param id Country ID to delete.
     */
    fun deleteCountry(id: String)

    /**
     * Counts items linked to a country.
     *
     * @param countryId Country ID.
     * @return Item count.
     */
    fun countCountryItems(countryId: String): Long

    /**
     * Observes all country summaries with item counts.
     *
     * @return Flow emitting list of [CountrySummaryModel].
     */
    fun getAllCountrySummaries(): Flow<List<CountrySummaryModel>>

    /**
     * Observes a country summary by country ID.
     *
     * @param countryId Country ID.
     * @return Flow emitting [CountrySummaryModel] or null if not found.
     */
    fun getCountrySummaryById(countryId: String): Flow<CountrySummaryModel?>

    /**
     * Retrieves mapping of category ID to default publisher catalog ID for a country.
     *
     * @param countryId Country ID.
     * @return Map of category ID to publisher catalog ID.
     */
    fun getCountryDefaultPublishers(countryId: String): Map<String, String>

    /**
     * Retrieves mapping of category ID to optional default edition year for a country's default publishers.
     */
    fun getCountryDefaultPublisherYears(countryId: String): Map<String, Int?> = emptyMap()

    /**
     * Retrieves all per-country default publisher and edition year overrides across the database.
     */
    fun getAllCountryDefaultCatalogs(): List<CountryDefaultCatalog> = emptyList()

    /**
     * Sets the default publisher catalog (and optional edition year) for a country and category.
     *
     * @param countryId Country ID.
     * @param categoryId Category ID.
     * @param catalogId Catalog ID, or null to clear.
     * @param defaultEditionYear Optional default catalog edition year override.
     */
    fun setCountryDefaultPublisher(
        countryId: String,
        categoryId: String,
        catalogId: String?,
        defaultEditionYear: Int? = null,
    )

    /**
     * Retrieves an existing denomination or creates a new one for a country.
     *
     * @param countryId Country ID.
     * @param name Denomination name.
     * @param symbol Optional currency symbol.
     * @return Denomination ID.
     */
    fun getOrCreateDenomination(
        countryId: String,
        name: String,
        symbol: String?,
    ): String

    /**
     * Retrieves a denomination model by ID.
     *
     * @param id Denomination ID.
     * @return [DenominationModel] or null if not found.
     */
    fun getDenominationById(id: String): DenominationModel?

    /**
     * Looks up an import rule for matching denomination strings.
     *
     * @param categoryId Category ID.
     * @param countryId Country ID.
     * @param importMatchString String to match.
     * @return Matching import rule or null.
     */
    fun getDenominationImportRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
    ): DenominationImportRuleModel?

    /**
     * Observes all denominations with pagination.
     *
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @return Flow emitting list of [DenominationModel].
     */
    fun getAllDenominations(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<DenominationModel>>

    /**
     * Updates display details, optional country, and multipliers for a denomination.
     *
     * @param id Denomination ID.
     * @param symbol Currency symbol.
     * @param displayName Display format name.
     * @param isSymbolPrefix Whether symbol appears before value.
     * @param baseMultiplier Base conversion multiplier.
     * @param countryId Optional new country ID.
     */
    fun updateDenominationDetails(
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
        countryId: String? = null,
    )

    /**
     * Creates and stores a new denomination.
     *
     * @param countryId Country ID.
     * @param name Original denomination name.
     * @param symbol Currency symbol.
     * @param displayName Display format name.
     * @param isSymbolPrefix Whether symbol appears before value.
     * @param baseMultiplier Base conversion multiplier.
     * @return Created denomination model.
     */
    fun createDenomination(
        countryId: String,
        name: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
    ): DenominationModel

    /**
     * Deletes a denomination by ID.
     *
     * @param id Denomination ID.
     */
    fun deleteDenomination(id: String)

    /**
     * Creates a denomination mapping rule for imports.
     *
     * @param categoryId Category ID.
     * @param countryId Country ID.
     * @param importMatchString Input pattern to match.
     * @param targetDenominationId Target denomination ID.
     * @param valueMultiplier Multiplier applied to parsed value.
     * @param asFraction Whether result is expressed as a fraction.
     */
    fun createDenominationRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
        targetDenominationId: String,
        valueMultiplier: Double,
        asFraction: Boolean,
    )

    /**
     * Inserts or updates a denomination model.
     *
     * @param denomination Denomination model to upsert.
     */
    fun upsertDenomination(denomination: DenominationModel)
}

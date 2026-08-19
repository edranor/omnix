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

package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.referencedata.domain.CountryModel
import org.edranor.timbrix.feature.referencedata.domain.DenominationModel
import org.edranor.timbrix.feature.referencedata.domain.toDomainModel

/**
 * Repository for managing country and denomination reference data in the database.
 * Handles CRUD operations and import rules for countries and their currencies.
 */
class CountriesRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Retrieves an existing country by name, or creates a new one if it doesn't exist.
     *
     * @param name The name of the country.
     * @param code The country code.
     * @param shortName A short display name for the country.
     * @param id The optional ID to use if creating a new country.
     * @return The string ID of the retrieved or newly created country.
     */
    fun getOrCreateCountry(
        name: String,
        code: String? = null,
        shortName: String? = null,
        id: String? = null,
    ): String {
        val existing = queries.getCountryByName(name).executeAsOneOrNull()
        if (existing != null) {
            if ((existing.code == null && code != null) || (existing.short_name == null && shortName != null)) {
                val newCode = existing.code ?: code
                val newShortName = existing.short_name ?: shortName
                queries.updateCountry(name, newCode, newShortName, existing.id)
            }
            return existing.id
        }

        val newId = id ?: "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, code, shortName)
        return newId
    }

    /**
     * Retrieves a paginated flow of all countries.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [CountryModel] objects.
     */
    fun getAllCountries(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CountryModel>> {
        return queries.getAllCountries(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Adds a new country to the database.
     *
     * @param name The full name of the country.
     * @param code The country code (e.g., ISO code).
     * @param shortName A short display name for the country.
     * @return The newly generated ID for the country.
     */
    fun addCountry(
        name: String,
        code: String?,
        shortName: String?,
    ): String {
        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, code, shortName)
        return newId
    }

    /**
     * Updates an existing country in the database.
     *
     * @param id The ID of the country to update.
     * @param name The new full name of the country.
     * @param code The new country code.
     * @param shortName The new short display name.
     */
    fun updateCountry(
        id: String,
        name: String,
        code: String?,
        shortName: String?,
    ) {
        queries.updateCountry(name, code, shortName, id)
    }

    /**
     * Deletes a country from the database by its ID.
     *
     * @param id The ID of the country to delete.
     */
    fun deleteCountry(id: String) {
        queries.deleteCountry(id)
    }

    /**
     * Counts the number of items associated with a specific country.
     *
     * @param countryId The ID of the country.
     * @return The number of items linked to this country.
     */
    fun countCountryItems(countryId: String): Long {
        return queries.countCountryItems(countryId).executeAsOne()
    }

    /**
     * Retrieves the default catalogs configured for a specific country, grouped by category.
     *
     * @param countryId The ID of the country.
     * @return A map where the key is the category ID and the value is the catalog ID.
     */
    fun getCountryDefaultPublishers(countryId: String): Map<String, String> {
        return queries.getCountryDefaultPublishers(countryId).executeAsList()
            .associate { (it.category_id ?: "") to (it.publisher_id ?: "") }
    }

    /**
     * Sets or removes the default catalog for a specific category within a country.
     *
     * @param countryId The ID of the country.
     * @param categoryId The ID of the category.
     * @param catalogId The ID of the catalog to set as default, or null to remove the default.
     */
    fun setCountryDefaultPublisher(
        countryId: String,
        categoryId: String,
        catalogId: String?,
    ) {
        if (catalogId == null) {
            queries.deleteCountryDefaultPublisher(countryId, categoryId)
        } else {
            queries.insertCountryDefaultPublisher(countryId, categoryId, catalogId)
        }
    }

    /**
     * Retrieves an existing denomination by name for a given country, or creates a new one.
     *
     * @param countryId The ID of the country this denomination belongs to.
     * @param name The name of the denomination.
     * @param symbol The optional currency symbol.
     * @return The string ID of the retrieved or newly created denomination.
     */
    fun getOrCreateDenomination(
        countryId: String,
        name: String,
        symbol: String?,
    ): String {
        val existing = queries.getDenominationByNameAndCountry(name, countryId).executeAsOneOrNull()
        if (existing != null) return existing.id

        val newId = "den_${countryId}_${name.hashCode().toUInt()}"
        queries.insertCountryDenomination(newId, countryId, name, symbol, null, 0L, 1.0)
        return newId
    }

    /**
     * Retrieves a denomination by its ID.
     *
     * @param id The ID of the denomination.
     * @return The denomination model or null if not found.
     */
    fun getDenominationById(id: String): org.edranor.timbrix.feature.referencedata.domain.DenominationModel? {
        return queries.getDenominationById(id).executeAsOneOrNull()?.toDomainModel()
    }

    /**
     * Retrieves an import rule for mapping a raw denomination string to a standard denomination.
     *
     * @param categoryId The ID of the category.
     * @param countryId The ID of the country.
     * @param importMatchString The raw string encountered during import.
     * @return The matching [Denomination_import_rule] or null if no rule exists.
     */
    fun getDenominationImportRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
    ): org.edranor.timbrix.database.Denomination_import_rule? {
        return queries.getDenominationImportRule(categoryId, countryId, importMatchString).executeAsOneOrNull()
    }

    /**
     * Retrieves a paginated flow of all denominations.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [DenominationModel] objects.
     */
    fun getAllDenominations(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<DenominationModel>> {
        return queries.getAllDenominations(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Updates the display details of a specific denomination.
     *
     * @param id The ID of the denomination.
     * @param symbol The currency symbol.
     * @param displayName The full display name for the denomination.
     * @param isSymbolPrefix True if the symbol should be displayed before the value.
     * @param baseMultiplier The multiplier to convert to a base unit.
     */
    fun updateDenominationDetails(
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
    ) {
        queries.updateCountryDenomination(symbol, displayName, if (isSymbolPrefix) 1L else 0L, baseMultiplier, id)
    }

    /**
     * Creates a new import rule for a denomination.
     *
     * @param categoryId The ID of the category.
     * @param countryId The ID of the country.
     * @param importMatchString The string to match during imports.
     * @param targetDenominationId The ID of the denomination to map to.
     * @param valueMultiplier The multiplier to apply to the face value.
     * @param asFraction Whether the value should be treated as a fraction.
     */
    fun createDenominationRule(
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

    /**
     * Inserts or updates a denomination in the database.
     *
     * @param denomination The denomination model to upsert.
     */
    fun upsertDenomination(denomination: org.edranor.timbrix.feature.referencedata.domain.DenominationModel) {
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

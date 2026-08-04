package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.shared.db.TimbrixDatabase

class CountriesRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun getOrCreateCountry(name: String): String {
        val existing = queries.getCountryByName(name).executeAsOneOrNull()
        if (existing != null) {
            return existing.id
        }

        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, null, null)
        return newId
    }

    fun getAllCountries(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CountryModel>> {
        return queries.getAllCountries(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCountry(
        name: String,
        code: String?,
        shortName: String?,
    ): String {
        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, code, shortName)
        return newId
    }

    fun updateCountry(
        id: String,
        name: String,
        code: String?,
        shortName: String?,
    ) {
        queries.updateCountry(name, code, shortName, id)
    }

    fun deleteCountry(id: String) {
        queries.deleteCountry(id)
    }

    fun countCountryItems(countryId: String): Long {
        return queries.countCountryItems(countryId).executeAsOne()
    }

    fun getCountryDefaultCatalogs(countryId: String): Map<String, String> {
        return queries.getCountryDefaultCatalogs(countryId).executeAsList()
            .associate { (it.category_id ?: "") to (it.catalog_id ?: "") }
    }

    fun setCountryDefaultCatalog(
        countryId: String,
        categoryId: String,
        catalogId: String?,
    ) {
        if (catalogId == null) {
            queries.deleteCountryDefaultCatalog(countryId, categoryId)
        } else {
            queries.insertCountryDefaultCatalog(countryId, categoryId, catalogId)
        }
    }

    fun getOrCreateDenomination(
        countryId: String,
        name: String,
        symbol: String?,
    ): String {
        val existing = queries.getDenominationByNameAndCountry(name, countryId).executeAsOneOrNull()
        if (existing != null) return existing.id

        val newId = "den_${countryId}_${name.hashCode().toUInt()}"
        queries.insertCountryDenomination(newId, countryId, name, symbol, null, 0L)
        return newId
    }

    fun getDenominationImportRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
    ): org.edranor.timbrix.shared.db.Denomination_import_rule? {
        return queries.getDenominationImportRule(categoryId, countryId, importMatchString).executeAsOneOrNull()
    }

    fun getAllDenominations(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<DenominationModel>> {
        return queries.getAllDenominations(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun updateDenominationDetails(
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
    ) {
        queries.updateCountryDenominationDetails(symbol, displayName, if (isSymbolPrefix) 1L else 0L, id)
    }

    fun createDenominationRule(
        categoryId: String,
        countryId: String,
        importMatchString: String,
        targetDenominationId: String,
        valueMultiplier: Double,
    ) {
        val newId = "rule_${importMatchString.hashCode().toUInt()}_${targetDenominationId.hashCode().toUInt()}"
        queries.insertDenominationImportRule(
            newId,
            categoryId,
            countryId,
            importMatchString,
            targetDenominationId,
            valueMultiplier,
        )
    }
}

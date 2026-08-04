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
        queries.insertCountry(newId, name, null, null, null)
        return newId
    }

    fun getAllCountries(): Flow<List<CountryModel>> {
        return queries.getAllCountries()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun addCountry(
        name: String,
        code: String?,
        shortName: String?,
        defaultCatalogId: String? = null,
    ) {
        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, code, shortName, defaultCatalogId)
    }

    fun updateCountry(
        id: String,
        name: String,
        code: String?,
        shortName: String?,
        defaultCatalogId: String? = null,
    ) {
        queries.updateCountry(name, code, shortName, defaultCatalogId, id)
    }

    fun deleteCountry(id: String) {
        queries.deleteCountry(id)
    }

    fun countCountryItems(countryId: String): Long {
        return queries.countCountryItems(countryId).executeAsOne()
    }
}

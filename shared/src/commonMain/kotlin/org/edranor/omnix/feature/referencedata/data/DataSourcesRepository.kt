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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository

typealias DataSourcesRepository = org.edranor.omnix.feature.referencedata.domain.repository.DataSourcesRepository

/**
 * Repository implementation for managing data sources in the database.
 *
 * @property database The Omnix database instance.
 * @property dispatcher The dispatcher for executing database operations.
 */
class DataSourcesRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : DataSourcesRepository {
    private val queries = database.collectiblesQueries

    /**
     * Emits a list of all data sources, updating automatically when the data changes.
     */
    override fun getAllDataSources(): Flow<List<DataSourceModel>> =
        queries.getAllDataSources()
            .asFlow()
            .mapToList(dispatcher)
            .map { sources ->
                sources.map { source ->
                    DataSourceModel(
                        id = source.id,
                        name = source.name,
                        code = source.code,
                    )
                }
            }

    /**
     * Adds a new data source to the database.
     *
     * @param id The unique identifier for the data source.
     * @param name The human-readable name of the data source.
     * @param code The optional short code for the data source.
     */
    override fun addDataSource(
        id: String,
        name: String,
        code: String?,
    ) {
        val existing =
            queries.getDataSourceById(id).executeAsOneOrNull()
                ?: queries.getDataSourceByName(name).executeAsOneOrNull()
                ?: (code?.let { queries.getDataSourceByCode(it).executeAsOneOrNull() })
        if (existing == null) {
            queries.insertDataSource(id, name, code)
        }
    }

    /**
     * Updates an existing data source in the database.
     *
     * @param id The ID of the data source to update.
     * @param name The new name for the data source.
     * @param code The new optional short code for the data source.
     */
    override fun updateDataSource(
        id: String,
        name: String,
        code: String?,
    ) {
        queries.updateDataSource(name, code, id)
    }

    /**
     * Deletes a data source.
     *
     * @param id The ID of the data source to delete.
     * @throws IllegalStateException if there are catalog items associated with the data source.
     */
    override fun deleteDataSource(id: String) {
        val itemCount = queries.countDataSourceItems(id).executeAsOne()
        if (itemCount > 0) {
            error("Cannot delete data source because it is referenced by $itemCount items")
        }
        queries.deleteDataSource(id)
    }
}

fun DataSourcesRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): DataSourcesRepository = DataSourcesRepositoryImpl(database, dispatcher)

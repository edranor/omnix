package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.referencedata.domain.DataSourceModel

/**
 * Repository for managing data sources in the database.
 *
 * @property database The Timbrix database instance.
 * @property dispatcher The dispatcher for executing database operations.
 */
class DataSourcesRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Emits a list of all data sources, updating automatically when the data changes.
     */
    fun getAllDataSources(): Flow<List<DataSourceModel>> =
        queries.getAllDataSources()
            .asFlow()
            .mapToList(dispatcher)
            .map { sources ->
                sources.map { source ->
                    DataSourceModel(
                        id = source.id,
                        name = source.name,
                        code = source.code,
                        baseUrl = source.base_url,
                    )
                }
            }

    /**
     * Adds a new data source.
     *
     * @param id The ID of the new data source.
     * @param name The name of the data source.
     * @param code The optional code for the data source.
     * @param baseUrl The optional base URL for the data source.
     */
    fun addDataSource(
        id: String,
        name: String,
        code: String?,
        baseUrl: String?,
    ) {
        queries.insertDataSource(id, name, code, baseUrl)
    }

    /**
     * Updates an existing data source.
     *
     * @param id The ID of the data source to update.
     * @param name The new name of the data source.
     * @param code The new optional code for the data source.
     * @param baseUrl The new optional base URL for the data source.
     */
    fun updateDataSource(
        id: String,
        name: String,
        code: String?,
        baseUrl: String?,
    ) {
        queries.updateDataSource(name, code, baseUrl, id)
    }

    /**
     * Deletes a data source.
     *
     * @param id The ID of the data source to delete.
     * @throws IllegalStateException if there are catalog items associated with the data source.
     */
    fun deleteDataSource(id: String) {
        val itemCount = queries.countDataSourceItems(id).executeAsOne()
        if (itemCount > 0) {
            error("Cannot delete data source because it is referenced by $itemCount items")
        }
        queries.deleteDataSource(id)
    }
}

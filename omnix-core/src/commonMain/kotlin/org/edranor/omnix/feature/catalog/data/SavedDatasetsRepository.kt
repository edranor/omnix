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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetViewModel
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository

typealias SavedDatasetsRepository = org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository

/**
 * Implementation of [SavedDatasetsRepository] persisting datasets in SQLite.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 */
class SavedDatasetsRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SavedDatasetsRepository {
    private val queries = database.collectiblesQueries

    override fun getSavedDatasets(
        categoryId: String,
        targets: List<String>?,
    ): Flow<List<SavedDatasetModel>> {
        val query =
            if (targets == null) {
                queries.getSavedFiltersByCategory(categoryId)
            } else {
                queries.getSavedFiltersByCategoryAndTarget(categoryId, targets)
            }
        return query
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getAllSavedDatasetViews(): Flow<List<SavedDatasetViewModel>> {
        return queries.getAllSavedFilterViews()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getSavedDatasetViews(
        categoryId: String,
        targets: List<String>?,
    ): Flow<List<SavedDatasetViewModel>> {
        val query =
            if (targets == null) {
                queries.getSavedFilterViewsByCategory(categoryId)
            } else {
                queries.getSavedFilterViewsByCategoryAndTarget(categoryId, targets)
            }
        return query
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun saveDataset(
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
    ) {
        withContext(dispatcher) {
            val id = generateUuidString()
            val target = determineDatasetTarget(queryString, sortQuery)
            queries.insertSavedFilter(
                id = id,
                category_id = categoryId,
                name = name,
                query_string = queryString,
                sort_query = sortQuery,
                target = target,
            )
        }
    }

    override suspend fun deleteDataset(id: String) {
        withContext(dispatcher) {
            queries.deleteSavedFilter(id)
        }
    }

    override suspend fun updateDataset(
        id: String,
        newQueryString: String,
        newSortQuery: String?,
    ) {
        withContext(dispatcher) {
            val target = determineDatasetTarget(newQueryString, newSortQuery)
            queries.updateSavedFilter(
                query_string = newQueryString,
                sort_query = newSortQuery,
                target = target,
                id = id,
            )
        }
    }

    override suspend fun renameDataset(
        id: String,
        newName: String,
    ) {
        withContext(dispatcher) {
            queries.renameSavedFilter(name = newName, id = id)
        }
    }

    override suspend fun upsertDataset(
        id: String,
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
        target: String,
        createdAt: String?,
    ) {
        withContext(dispatcher) {
            val existing =
                queries.getSavedFilterByNameCategoryAndTarget(categoryId, target, name).executeAsOneOrNull()
            val targetId = existing?.id ?: id
            queries.upsertSavedFilter(
                id = targetId,
                category_id = categoryId,
                name = name,
                query_string = queryString,
                sort_query = sortQuery,
                target = target,
                created_at = createdAt,
            )
        }
    }

    override suspend fun getAllDatasets(): List<SavedDatasetModel> =
        withContext(dispatcher) {
            queries.getAllSavedFilters().executeAsList().map { it.toDomainModel() }
        }

    override suspend fun getDatasetsByCategory(categoryId: String): List<SavedDatasetModel> =
        withContext(dispatcher) {
            queries.getSavedFiltersByCategory(categoryId).executeAsList().map { it.toDomainModel() }
        }
}

/**
 * Factory function creating a [SavedDatasetsRepository] instance.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 * @return Configured [SavedDatasetsRepository].
 */
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun SavedDatasetsRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): SavedDatasetsRepository = SavedDatasetsRepositoryImpl(database, dispatcher)

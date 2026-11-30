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

package org.edranor.omnix.feature.catalog.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetViewModel

/**
 * Domain interface for managing saved query dataset filters.
 */
interface SavedDatasetsRepository {
    /**
     * Observes saved datasets for a specific category.
     *
     * @param categoryId Category identifier.
     * @param targets Optional target scopes to filter (e.g. CATALOG, INVENTORY).
     * @return Flow emitting list of [SavedDatasetModel].
     */
    fun getSavedDatasets(
        categoryId: String,
        targets: List<String>? = null,
    ): Flow<List<SavedDatasetModel>>

    /**
     * Observes all saved dataset views across all categories.
     *
     * @return Flow emitting list of [SavedDatasetViewModel].
     */
    fun getAllSavedDatasetViews(): Flow<List<SavedDatasetViewModel>>

    /**
     * Observes saved dataset views for a specific category.
     *
     * @param categoryId Category identifier.
     * @param targets Optional target scopes to filter.
     * @return Flow emitting list of [SavedDatasetViewModel].
     */
    fun getSavedDatasetViews(
        categoryId: String,
        targets: List<String>? = null,
    ): Flow<List<SavedDatasetViewModel>>

    /**
     * Creates and saves a new dataset filter.
     *
     * @param categoryId Category identifier.
     * @param name Dataset name.
     * @param queryString Search query expression.
     * @param sortQuery Optional sort expression.
     */
    suspend fun saveDataset(
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
    )

    /**
     * Deletes a saved dataset filter by ID.
     *
     * @param id The dataset identifier.
     */
    suspend fun deleteDataset(id: String)

    /**
     * Updates an existing saved dataset filter.
     *
     * @param id The dataset identifier.
     * @param newQueryString Updated search query.
     * @param newSortQuery Optional updated sort query.
     */
    suspend fun updateDataset(
        id: String,
        newQueryString: String,
        newSortQuery: String?,
    )

    /**
     * Renames a saved dataset filter.
     *
     * @param id The dataset identifier.
     * @param newName The new display name.
     */
    suspend fun renameDataset(
        id: String,
        newName: String,
    )

    /**
     * Upserts a dataset filter record, updating query and sort criteria if a dataset with the same name,
     * category, and target exists.
     */
    suspend fun upsertDataset(
        id: String,
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
        target: String,
        createdAt: String? = null,
    )

    /**
     * Retrieves all saved datasets across all categories.
     */
    suspend fun getAllDatasets(): List<SavedDatasetModel>

    /**
     * Retrieves saved datasets for a specific category.
     */
    suspend fun getDatasetsByCategory(categoryId: String): List<SavedDatasetModel>
}

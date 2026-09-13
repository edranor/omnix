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

package org.edranor.omnix.feature.catalog.domain

/**
 * Domain model representing a saved search dataset.
 *
 * @property id The unique identifier of the dataset.
 * @property categoryId The category ID the dataset is scoped to.
 * @property name The user-defined name for the dataset.
 * @property queryString The search query string.
 * @property sortQuery The sort configuration string.
 * @property target The target scope of the dataset (e.g. CATALOG or INVENTORY).
 * @property createdAt ISO-8601 timestamp of when the dataset was created.
 */
data class SavedDatasetModel(
    val id: String,
    val categoryId: String,
    val name: String,
    val queryString: String,
    val sortQuery: String?,
    val target: String = "CATALOG",
    val createdAt: String?,
)

/**
 * Enriched domain model representing a saved dataset with its associated category metadata.
 */
data class SavedDatasetViewModel(
    val id: String,
    val categoryId: String,
    val categoryName: String?,
    val categoryCode: String?,
    val name: String,
    val queryString: String,
    val sortQuery: String?,
    val target: String = "CATALOG",
    val createdAt: String?,
)

fun org.edranor.omnix.database.Saved_dataset_view.toDomainModel(): SavedDatasetViewModel {
    return SavedDatasetViewModel(
        id = id,
        categoryId = category_id,
        categoryName = category_name,
        categoryCode = category_code,
        name = name,
        queryString = query_string,
        sortQuery = sort_query,
        target = target,
        createdAt = created_at,
    )
}

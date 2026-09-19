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

import org.edranor.omnix.database.Saved_dataset_view
import org.edranor.omnix.feature.catalog.domain.SavedDatasetViewModel

/**
 * Converts a database Saved_dataset_view entity to a domain SavedDatasetViewModel.
 */
fun Saved_dataset_view.toDomainModel(): SavedDatasetViewModel {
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

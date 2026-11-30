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

/**
 * Domain interface for managing tags / themes associated with reference items.
 */
interface TagRepository {
    /**
     * Observes all distinct tags present across reference items, optionally filtered by category.
     *
     * @param categoryId Optional category ID filter.
     * @return Flow emitting sorted list of unique tag strings.
     */
    fun getAllTags(categoryId: String? = null): Flow<List<String>>
}

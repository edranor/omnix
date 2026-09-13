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

package org.edranor.omnix.feature.referencedata.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel

/**
 * Domain interface for managing data sources.
 */
interface DataSourcesRepository {
    /**
     * Observes all configured external data sources.
     *
     * @return Flow emitting list of [DataSourceModel].
     */
    fun getAllDataSources(): Flow<List<DataSourceModel>>

    /**
     * Adds a new data source record.
     *
     * @param id Unique data source ID.
     * @param name Display name.
     * @param code Optional code.
     */
    fun addDataSource(
        id: String,
        name: String,
        code: String?,
    )

    /**
     * Updates an existing data source record.
     *
     * @param id Data source ID.
     * @param name Updated display name.
     * @param code Updated code.
     */
    fun updateDataSource(
        id: String,
        name: String,
        code: String?,
    )

    /**
     * Deletes a data source record by ID.
     *
     * @param id Data source ID to delete.
     */
    fun deleteDataSource(id: String)
}

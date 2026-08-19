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

package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing an external data source.
 *
 * @property id The unique identifier of the data source (e.g. "src_colnect").
 * @property name The human-readable name of the data source.
 * @property code An optional code for the data source.
 * @property baseUrl The base URL for the data source, if applicable.
 */
@Serializable
data class DataSourceModel(
    val id: String,
    val name: String,
    val code: String?,
    val baseUrl: String?,
)

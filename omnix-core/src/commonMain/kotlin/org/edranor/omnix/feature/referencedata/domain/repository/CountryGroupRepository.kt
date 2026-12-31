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
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel

/**
 * Repository interface for managing country groups and their memberships.
 */
interface CountryGroupRepository {
    /** Returns a reactive flow of all country groups with their member country IDs. */
    fun getAllGroups(): Flow<List<CountryGroupModel>>

    /** Returns a reactive flow of a country group by its unique identifier. */
    fun getGroupById(id: String): Flow<CountryGroupModel?>

    /** Returns group IDs that the given country belongs to. */
    fun getGroupIdsForCountry(countryId: String): Flow<List<String>>

    /** Saves or updates a country group and its member country associations. */
    suspend fun saveGroup(group: CountryGroupModel): String

    /**
     * Deletes a country group by unique identifier.
     *
     * @param id Country group identifier.
     * @param deleteScopedSections When true, also deletes catalog sections scoped to this group.
     */
    suspend fun deleteGroup(
        id: String,
        deleteScopedSections: Boolean = false,
    )

    /** Sets the full list of member country IDs for a group. */
    suspend fun setGroupMembers(
        groupId: String,
        countryIds: List<String>,
    )
}

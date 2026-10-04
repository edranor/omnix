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
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.Country_group
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository

typealias CountryGroupRepository = org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository

/**
 * Implementation of [CountryGroupRepository] backed by SQLDelight database.
 *
 * @param database Database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 */
class CountryGroupRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CountryGroupRepository {
    private val queries = database.collectiblesQueries

    override fun getAllGroups(): Flow<List<CountryGroupModel>> =
        queries.getAllCountryGroups()
            .asFlow()
            .mapToList(dispatcher)
            .map { groups ->
                groups.map { group ->
                    val members = queries.getMembersForCountryGroup(group.id).executeAsList()
                    group.toDomainModel(members)
                }
            }

    override fun getGroupById(id: String): Flow<CountryGroupModel?> =
        queries.getCountryGroupById(id)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { group ->
                group?.let {
                    val members = queries.getMembersForCountryGroup(it.id).executeAsList()
                    it.toDomainModel(members)
                }
            }

    override fun getGroupIdsForCountry(countryId: String): Flow<List<String>> =
        queries.getCountryGroupsForCountry(countryId)
            .asFlow()
            .mapToList(dispatcher)

    override suspend fun saveGroup(group: CountryGroupModel): String =
        withContext(dispatcher) {
            val id = if (group.id.isBlank()) generateUuidString() else group.id
            val existing = queries.getCountryGroupById(id).executeAsOneOrNull()
            if (existing != null) {
                queries.updateCountryGroup(
                    name = group.name,
                    display_name = group.displayName?.takeIf { it.isNotBlank() },
                    code = group.code,
                    description = group.description,
                    id = id,
                )
            } else {
                queries.insertCountryGroup(
                    id = id,
                    name = group.name,
                    display_name = group.displayName?.takeIf { it.isNotBlank() },
                    code = group.code,
                    description = group.description,
                )
            }
            setGroupMembersInternal(id, group.memberCountryIds)
            id
        }

    override suspend fun deleteGroup(id: String): Unit =
        withContext(dispatcher) {
            queries.deleteCountryGroup(id)
        }

    override suspend fun setGroupMembers(
        groupId: String,
        countryIds: List<String>,
    ): Unit =
        withContext(dispatcher) {
            setGroupMembersInternal(groupId, countryIds)
        }

    private fun setGroupMembersInternal(
        groupId: String,
        countryIds: List<String>,
    ) {
        queries.deleteCountryGroupMembers(groupId)
        for (countryId in countryIds) {
            queries.insertCountryGroupMember(group_id = groupId, country_id = countryId)
        }
    }
}

private fun Country_group.toDomainModel(members: List<String>) =
    CountryGroupModel(
        id = id,
        name = name,
        displayName = display_name,
        code = code,
        description = description,
        memberCountryIds = members,
        createdAt = created_at,
    )

/**
 * Factory function creating a new [CountryGroupRepository] instance.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 * @return A new [CountryGroupRepository] instance.
 */
fun CountryGroupRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): CountryGroupRepository =
    CountryGroupRepositoryImpl(
        database = database,
        dispatcher = dispatcher,
    )

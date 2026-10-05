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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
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
        queries.getAllCountryGroupsWithMembers()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.groupBy { it.id }
                    .values
                    .map { groupRows ->
                        val first = groupRows.first()
                        val members = groupRows.mapNotNull { it.member_country_id }
                        CountryGroupModel(
                            id = first.id,
                            name = first.name,
                            displayName = first.display_name,
                            code = first.code,
                            description = first.description,
                            memberCountryIds = members,
                            createdAt = first.created_at,
                        )
                    }
            }

    override fun getGroupById(id: String): Flow<CountryGroupModel?> =
        queries.getCountryGroupWithMembersById(id)
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                if (rows.isEmpty()) {
                    null
                } else {
                    val first = rows.first()
                    val members = rows.mapNotNull { it.member_country_id }
                    CountryGroupModel(
                        id = first.id,
                        name = first.name,
                        displayName = first.display_name,
                        code = first.code,
                        description = first.description,
                        memberCountryIds = members,
                        createdAt = first.created_at,
                    )
                }
            }

    override fun getGroupIdsForCountry(countryId: String): Flow<List<String>> =
        queries.getCountryGroupsForCountry(countryId)
            .asFlow()
            .mapToList(dispatcher)

    override suspend fun saveGroup(group: CountryGroupModel): String =
        withContext(dispatcher) {
            val id = if (group.id.isBlank()) generateUuidString() else group.id
            database.transactionWithResult {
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
        }

    override suspend fun deleteGroup(id: String): Unit =
        withContext(dispatcher) {
            database.transaction {
                queries.deleteCountryGroup(id)
            }
        }

    override suspend fun setGroupMembers(
        groupId: String,
        countryIds: List<String>,
    ): Unit =
        withContext(dispatcher) {
            database.transaction {
                setGroupMembersInternal(groupId, countryIds)
            }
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

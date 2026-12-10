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
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository

typealias ConditionsRepository = org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository

/**
 * Repository implementation for managing item condition reference data in the database.
 * This class handles CRUD operations related to conditions.
 */
class ConditionsRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ConditionsRepository {
    private val queries = database.collectiblesQueries

    /**
     * Retrieves a paginated flow of all conditions.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [ConditionModel] objects.
     */
    override fun getAllConditions(
        limit: Long,
        offset: Long,
    ): Flow<List<ConditionModel>> {
        return queries.getAllConditions(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Adds a new condition to the database.
     *
     * @param code The unique short code for the condition (e.g., "MNH", "VG").
     * @param description An optional full description of the condition.
     * @param categoryId An optional category ID associated with the condition.
     * @param valueMultiplier Quality multiplier applied to catalog-based valuations.
     * @param marketState Optional explicit market state code (normalized to lowercase, or `null` for auto-infer).
     */
    override suspend fun addCondition(
        code: String,
        description: String?,
        categoryId: String?,
        valueMultiplier: Double,
        marketState: String?,
    ) {
        val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        withContext(dispatcher) {
            queries.insertConditionWithMultiplier(
                code,
                description,
                categoryId,
                valueMultiplier.coerceAtLeast(0.0),
                normalizedState,
            )
        }
    }

    override suspend fun addOrUpdateCondition(
        code: String,
        description: String?,
        categoryId: String?,
        valueMultiplier: Double,
        marketState: String?,
    ) {
        val safeMult = valueMultiplier.coerceAtLeast(0.0)
        val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        withContext(dispatcher) {
            val existing =
                queries.getAllConditions(1000, 0).executeAsList().find {
                    it.category_id == categoryId && it.code.equals(code, ignoreCase = true)
                }
            if (existing != null) {
                val updatedDesc = if (!description.isNullOrBlank()) description else existing.description
                val updatedState = normalizedState ?: existing.market_state
                if (updatedDesc != existing.description ||
                    existing.value_multiplier != safeMult ||
                    updatedState != existing.market_state
                ) {
                    queries.updateCondition(existing.code, updatedDesc, categoryId, safeMult, updatedState, existing.id)
                }
            } else {
                queries.insertConditionWithMultiplier(code, description, categoryId, safeMult, normalizedState)
            }
        }
    }

    /**
     * Updates an existing condition in the database.
     *
     * @param id The internal ID of the condition to update.
     * @param code The new code for the condition.
     * @param description The new description for the condition.
     * @param categoryId An optional category ID associated with the condition.
     * @param valueMultiplier Quality multiplier applied to catalog-based valuations.
     * @param marketState Optional explicit market state code (`null` clears explicit override to auto-infer).
     */
    override suspend fun updateCondition(
        id: Long,
        code: String,
        description: String?,
        categoryId: String?,
        valueMultiplier: Double,
        marketState: String?,
    ) {
        val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        withContext(dispatcher) {
            queries.updateCondition(
                code,
                description,
                categoryId,
                valueMultiplier.coerceAtLeast(0.0),
                normalizedState,
                id,
            )
        }
    }

    /**
     * Deletes a condition from the database by its ID.
     *
     * @param id The ID of the condition to delete.
     */
    override suspend fun deleteCondition(id: Long) {
        withContext(dispatcher) {
            queries.deleteCondition(id)
        }
    }

    /**
     * Counts the number of items associated with a specific condition.
     *
     * @param conditionId The ID of the condition.
     * @return The number of items linked to this condition.
     */
    override suspend fun countConditionItems(conditionId: Long): Long =
        withContext(dispatcher) {
            queries.countConditionItems(conditionId).executeAsOne()
        }
}

fun ConditionsRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): ConditionsRepository = ConditionsRepositoryImpl(database, dispatcher)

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
import org.edranor.omnix.feature.referencedata.domain.ConditionModel

/**
 * Domain interface for managing item condition reference data.
 */
interface ConditionsRepository {
    /**
     * Observes all condition grades with pagination.
     *
     * @param limit Maximum number of records.
     * @param offset Starting offset.
     * @return Flow emitting list of [ConditionModel].
     */
    fun getAllConditions(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ConditionModel>>

    /**
     * Adds a new condition grade.
     *
     * @param code Unique code for the condition.
     * @param description Optional description or full name.
     * @param categoryId Optional category ID scoping the condition.
     * @param valueMultiplier Quality multiplier applied to catalog-based valuations (default `1.0`).
     * @param marketState Optional explicit market state code (e.g. `used`, `mint_unhinged`).
     */
    suspend fun addCondition(
        code: String,
        description: String?,
        categoryId: String?,
        valueMultiplier: Double = ConditionModel.DEFAULT_VALUE_MULTIPLIER,
        marketState: String? = null,
    )

    /**
     * Adds a new condition grade or updates an existing one if matching code and category exist.
     */
    suspend fun addOrUpdateCondition(
        code: String,
        description: String?,
        categoryId: String?,
        valueMultiplier: Double = ConditionModel.DEFAULT_VALUE_MULTIPLIER,
        marketState: String? = null,
    )

    /**
     * Updates an existing condition grade.
     *
     * @param id Condition record ID.
     * @param code Updated code.
     * @param description Updated description.
     * @param categoryId Updated category ID scope.
     * @param valueMultiplier Quality multiplier applied to catalog-based valuations (default `1.0`).
     * @param marketState Optional explicit market state code (e.g. `used`, `mint_unhinged`).
     */
    suspend fun updateCondition(
        id: Long,
        code: String,
        description: String?,
        categoryId: String?,
        valueMultiplier: Double = ConditionModel.DEFAULT_VALUE_MULTIPLIER,
        marketState: String? = null,
    )

    /**
     * Deletes a condition grade by ID.
     *
     * @param id Condition record ID to delete.
     */
    suspend fun deleteCondition(id: Long)

    /**
     * Counts inventory items assigned this condition grade.
     *
     * @param conditionId Condition record ID.
     * @return Item count.
     */
    suspend fun countConditionItems(conditionId: Long): Long
}

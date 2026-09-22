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
import org.edranor.omnix.feature.catalog.domain.TransformationRule

/**
 * Domain interface for managing transformation rules persistence and reapplication across reference items.
 */
interface TransformationRulesRepository {
    /**
     * Retrieves the current list of transformation rules synchronously.
     *
     * @return List of configured [TransformationRule].
     */
    fun getRules(): List<TransformationRule>

    /**
     * Exposes the list of transformation rules as a reactive flow.
     *
     * @return Flow emitting list of [TransformationRule].
     */
    fun getRulesFlow(): Flow<List<TransformationRule>>

    /**
     * Saves the provided list of transformation rules.
     *
     * @param rules List of [TransformationRule] to save.
     */
    fun saveRules(rules: List<TransformationRule>)

    /**
     * Reapplies transformation rules across existing reference items in the database.
     *
     * @param rules List of [TransformationRule] to re-execute.
     */
    suspend fun reapplyFormattingRules(rules: List<TransformationRule> = emptyList())
}

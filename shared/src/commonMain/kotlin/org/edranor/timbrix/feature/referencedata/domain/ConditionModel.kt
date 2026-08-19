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

import org.edranor.timbrix.database.Condition_grade

/**
 * Domain model representing a condition grade for a collectible.
 *
 * @property id The unique identifier of the condition.
 * @property code The code representing the condition grade.
 * @property description A description of the condition grade.
 */
data class ConditionModel(
    val id: Long,
    val code: String,
    val description: String?,
    val categoryId: String?,
)

/**
 * Converts a database Condition_grade entity to a domain ConditionModel.
 *
 * @return The domain representation of the condition grade.
 */
fun Condition_grade.toDomainModel(): ConditionModel {
    return ConditionModel(
        id = id,
        code = code,
        description = description,
        categoryId = category_id,
    )
}

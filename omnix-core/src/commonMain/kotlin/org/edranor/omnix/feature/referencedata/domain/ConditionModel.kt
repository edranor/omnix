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

package org.edranor.omnix.feature.referencedata.domain

/**
 * Domain model representing a condition grade for a collectible.
 *
 * @property id The unique identifier of the condition.
 * @property code The code representing the condition grade.
 * @property description A description of the condition grade.
 * @property categoryId The category ID the condition applies to.
 * @property valueMultiplier Quality multiplier applied to catalog-based valuations (default `1.0`).
 * @property marketState Optional explicit market state code (e.g. `used`, `mint_hinged`, `mint_unhinged`).
 *   When `null`, valuation engines infer the market state from [code] and [description].
 */
data class ConditionModel(
    val id: Long,
    val code: String,
    val description: String?,
    val categoryId: String?,
    val valueMultiplier: Double = DEFAULT_VALUE_MULTIPLIER,
    val marketState: String? = null,
) {
    companion object {
        const val DEFAULT_VALUE_MULTIPLIER: Double = 1.0
    }
}

/**
 * Filters condition grades to those matching [categoryId] or universal (`categoryId == null`) grades,
 * always retaining [selectedConditionId] when provided so existing records remain editable.
 */
fun List<ConditionModel>.filterForCategory(
    categoryId: String?,
    selectedConditionId: Long? = null,
): List<ConditionModel> {
    val normalizedCategoryId = categoryId?.trim()?.takeIf { it.isNotEmpty() } ?: return this
    return filter { cond ->
        cond.categoryId == null ||
            cond.categoryId == normalizedCategoryId ||
            (selectedConditionId != null && cond.id == selectedConditionId)
    }
}

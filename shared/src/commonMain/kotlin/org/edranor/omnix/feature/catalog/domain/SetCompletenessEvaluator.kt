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

package org.edranor.omnix.feature.catalog.domain

/**
 * Evaluator for calculating collectible set completeness and effective valuation.
 *
 * Completeness-driven valuation rule:
 * - A complete set (100% owned) unlocks the full cohesive set valuation.
 * - A partial set (< 100% owned) is valued at:
 *     `Full Set Value - Missing Item Catalog Values` (if missing items have catalog prices).
 *   Otherwise, it falls back to the sum of catalog prices of the owned items.
 */
object SetCompletenessEvaluator {
    /**
     * Evaluates the completeness and effective valuation of a [CollectibleSetModel].
     *
     * @param set The collectible set to evaluate.
     * @param items The member items belonging to this set.
     * @param setValuation Optional override for full set valuation (defaults to [CollectibleSetModel.latestValuationPrice]).
     * @param currency Override currency code (defaults to [CollectibleSetModel.latestValuationCurrency] or "USD").
     * @return [SetCompletenessResult] with completeness flags and effective valuation.
     */
    fun evaluate(
        set: CollectibleSetModel,
        items: List<CollectibleSetItemModel> = emptyList(),
        setValuation: Double? = set.latestValuationPrice,
        currency: String = set.latestValuationCurrency ?: "USD",
    ): SetCompletenessResult {
        val totalCount =
            maxOf(
                items.size,
                (set.expectedItemsCount ?: (if (items.isNotEmpty()) items.size.toLong() else set.memberItemsCount)).toInt(),
            )
        val ownedItems = items.filter { it.ownedQuantity > 0 }
        val missingItems = items.filter { it.ownedQuantity <= 0 }

        val ownedCount = if (items.isNotEmpty()) ownedItems.size else set.ownedItemsCount.toInt()
        val isComplete = totalCount > 0 && ownedCount >= totalCount

        val ownedItemIds = ownedItems.map { it.referenceItemId }.toSet()
        val missingItemIds = missingItems.map { it.referenceItemId }.toSet()

        val effectiveValuation =
            when {
                isComplete -> {
                    val sum = setValuation ?: items.mapNotNull { it.catalogPrice }.takeIf { it.isNotEmpty() }?.sum()
                    sum?.let { roundTwoDecimals(it) }
                }
                setValuation != null && items.size >= totalCount && missingItems.isNotEmpty() && missingItems.all { it.catalogPrice != null } -> {
                    val missingSum = missingItems.sumOf { it.catalogPrice ?: 0.0 }
                    val reduced = setValuation - missingSum
                    if (reduced > 0.0) roundTwoDecimals(reduced) else 0.0
                }
                items.isNotEmpty() -> {
                    val ownedPrices = ownedItems.mapNotNull { it.catalogPrice }
                    if (ownedPrices.isNotEmpty()) roundTwoDecimals(ownedPrices.sum()) else null
                }
                else -> null
            }

        return SetCompletenessResult(
            set = set,
            totalItemsCount = totalCount,
            ownedItemsCount = ownedCount,
            isComplete = isComplete,
            ownedItemIds = ownedItemIds,
            missingItemIds = missingItemIds,
            setValuation = setValuation,
            effectiveValuation = effectiveValuation,
            currency = currency,
        )
    }

    private fun roundTwoDecimals(amount: Double): Double = kotlin.math.round(amount * 100.0) / 100.0
}

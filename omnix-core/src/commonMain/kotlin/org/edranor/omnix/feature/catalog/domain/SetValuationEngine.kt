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

import kotlin.math.roundToLong

/**
 * Domain engine responsible for calculating pro-rata financial valuation allocations
 * across member items of a collectible set.
 *
 * Uses an intelligent fallback hierarchy:
 * 1. Tier 1: Catalog Price Ratio (if member items have individual catalog prices)
 * 2. Tier 2: Face Value Ratio (if items have positive face values)
 * 3. Tier 3: Equal Split (fallback when individual metrics are absent)
 */
object SetValuationEngine {
    /**
     * Allocates [setValuation] across member [items] according to the selected or auto-detected [mode].
     *
     * @param setValuation Total set valuation amount.
     * @param items List of member reference items in the set.
     * @param mode Distribution mode: AUTO, CATALOG_RATIO, FACE_VALUE_RATIO, EQUAL_SPLIT, or LUMP_SUM_ONLY.
     * @return Map of reference item ID to allocated value, rounded to 2 decimal places.
     */
    fun distributeValuation(
        setValuation: Double,
        items: List<CollectibleSetItemModel>,
        mode: String = "AUTO",
    ): Map<String, Double> {
        if (items.isEmpty() || setValuation <= 0.0) return emptyMap()
        if (mode.uppercase() == "LUMP_SUM_ONLY") return emptyMap()

        val normalizedMode = mode.uppercase()
        val effectiveMode =
            if (normalizedMode == "AUTO") {
                resolveAutoMode(items)
            } else {
                normalizedMode
            }

        val rawWeights: List<Pair<String, Double>> =
            when (effectiveMode) {
                "CATALOG_RATIO" -> {
                    val sum = items.sumOf { it.catalogPrice ?: 0.0 }
                    if (sum > 0.0) {
                        items.map { it.referenceItemId to (it.catalogPrice ?: 0.0) }
                    } else {
                        items.map { it.referenceItemId to 1.0 }
                    }
                }
                "FACE_VALUE_RATIO" -> {
                    val sum = items.sumOf { it.faceValueNum ?: 0.0 }
                    if (sum > 0.0) {
                        items.map { it.referenceItemId to (it.faceValueNum ?: 0.0) }
                    } else {
                        items.map { it.referenceItemId to 1.0 }
                    }
                }
                else -> {
                    items.map { it.referenceItemId to 1.0 }
                }
            }

        return allocateWithRemainderDistribution(setValuation, rawWeights)
    }

    private fun resolveAutoMode(items: List<CollectibleSetItemModel>): String {
        val allHaveCatalogPrice = items.all { (it.catalogPrice ?: 0.0) > 0.0 }
        if (allHaveCatalogPrice) return "CATALOG_RATIO"

        val allHaveFaceValue = items.all { (it.faceValueNum ?: 0.0) > 0.0 }
        if (allHaveFaceValue) return "FACE_VALUE_RATIO"

        return "EQUAL_SPLIT"
    }

    private fun allocateWithRemainderDistribution(
        totalAmount: Double,
        weights: List<Pair<String, Double>>,
    ): Map<String, Double> {
        val totalWeight = weights.sumOf { it.second }
        if (totalWeight <= 0.0) {
            return allocateWithRemainderDistribution(totalAmount, weights.map { it.first to 1.0 })
        }

        val totalCents = (totalAmount * 100.0).roundToLong()
        var allocatedCentsSum = 0L
        val preliminary =
            weights.map { (id, weight) ->
                val ratio = weight / totalWeight
                val cents = (totalAmount * ratio * 100.0).toLong()
                allocatedCentsSum += cents
                Triple(id, cents, (totalAmount * ratio * 100.0) - cents)
            }

        var remainderCents = totalCents - allocatedCentsSum
        // Distribute remaining cents to items with highest fractional parts
        val sortedByFraction = preliminary.sortedByDescending { it.third }
        val finalCents = mutableMapOf<String, Long>()

        for (item in sortedByFraction) {
            val extra = if (remainderCents > 0) 1L else 0L
            if (remainderCents > 0) remainderCents--
            finalCents[item.first] = item.second + extra
        }

        return weights.associate { (id, _) ->
            id to ((finalCents[id] ?: 0L) / 100.0)
        }
    }

    private fun roundCents(amount: Double): Double = (amount * 100.0).roundToLong() / 100.0
}

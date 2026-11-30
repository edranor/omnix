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

package org.edranor.omnix.feature.inventory.domain

import kotlin.math.roundToLong

/**
 * Input item specification for lot cost allocation during acquisition.
 *
 * @property id Identifier of the item or reference item.
 * @property title Human-readable label or catalog title.
 * @property catalogCode Catalog number or reference code.
 * @property catalogPrice Estimated or published market price.
 * @property faceValue Face value of the item, if applicable.
 * @property manualOverride Optional manually specified purchase price.
 */
data class LotAllocationItemInput(
    val id: String,
    val title: String? = null,
    val catalogCode: String? = null,
    val catalogPrice: Double? = null,
    val faceValue: Double? = null,
    val manualOverride: Double? = null,
)

/**
 * Output of pro-rata cost allocation for an individual item in a lot.
 *
 * @property itemId Identifier of the item.
 * @property allocatedPurchasePrice Portion of the lump-sum purchase price allocated to this item.
 * @property allocatedAdditionalCost Portion of fees/shipping allocated to this item.
 * @property totalCostBasis Combined total cost basis (purchase price + additional cost).
 */
data class LotAllocationResult(
    val itemId: String,
    val allocatedPurchasePrice: Double,
    val allocatedAdditionalCost: Double,
    val totalCostBasis: Double,
)

/**
 * Input item specification for lot proceeds allocation during sale/disposition.
 *
 * @property id Identifier of the item.
 * @property title Human-readable label or catalog title.
 * @property catalogCode Catalog number or reference code.
 * @property costBasis Historical purchase price + additional fees.
 * @property currentValuation Current estimated market valuation, if available.
 * @property manualOverride Optional manually entered sale price for this item.
 */
data class LotDispositionItemInput(
    val id: String,
    val title: String? = null,
    val catalogCode: String? = null,
    val costBasis: Double = 0.0,
    val currentValuation: Double? = null,
    val manualOverride: Double? = null,
)

/**
 * Individual sale outcome for an item within a disposed lot.
 *
 * @property itemId Identifier of the item.
 * @property allocatedSoldPrice Portion of the total sale proceeds allocated to this item.
 * @property costBasis Original total cost basis of the item.
 * @property realizedGainLoss Realized profit or loss (allocatedSoldPrice - costBasis).
 */
data class LotDispositionResult(
    val itemId: String,
    val allocatedSoldPrice: Double,
    val costBasis: Double,
    val realizedGainLoss: Double,
)

/**
 * High-level summary of a lot disposition transaction.
 *
 * @property items Breakdown of individual allocated prices and realized gain/loss.
 * @property totalCostBasis Sum of original costs for all sold items.
 * @property totalRealizedProceeds Lump-sum sales proceeds received.
 * @property netRealizedGainLoss Total profit or loss across the entire lot.
 * @property percentageGainLoss Return on investment percentage, or null if totalCostBasis is zero.
 */
data class LotDispositionSummary(
    val items: List<LotDispositionResult>,
    val totalCostBasis: Double,
    val totalRealizedProceeds: Double,
    val netRealizedGainLoss: Double,
    val percentageGainLoss: Double?,
)

/**
 * Pro-rata financial allocation engine for distributing acquisition lump sums and sale proceeds
 * across member items of a set or lot with penny-exact remainder balancing.
 */
object LotValuationEngine {
    /**
     * Allocates [totalCost] and optional [costAdditional] across [items] using the specified [method].
     *
     * @param totalCost Lump-sum purchase price paid for the lot.
     * @param costAdditional Additional acquisition expenses (shipping, buyer's premium).
     * @param items Items included in the lot.
     * @param method Strategy for computing item share (CATALOG_RATIO, EQUAL_SPLIT, or MANUAL).
     * @return List of [LotAllocationResult] entries matching [items], with exact penny sum equality.
     */
    fun allocateAcquisitionCost(
        totalCost: Double,
        costAdditional: Double = 0.0,
        items: List<LotAllocationItemInput>,
        method: LotAllocationMethod = LotAllocationMethod.CATALOG_RATIO,
    ): List<LotAllocationResult> {
        if (items.isEmpty()) return emptyList()

        val cleanTotalCost = maxOf(0.0, totalCost)
        val cleanAdditional = maxOf(0.0, costAdditional)

        val priceMap =
            when (method) {
                LotAllocationMethod.MANUAL -> allocateWithManualOverrides(cleanTotalCost, items)
                LotAllocationMethod.EQUAL_SPLIT -> allocateEqualSplit(cleanTotalCost, items.map { it.id })
                LotAllocationMethod.CATALOG_RATIO -> allocateCatalogRatio(cleanTotalCost, items)
            }

        val additionalMap =
            if (cleanAdditional > 0.0) {
                // Additional cost distributed proportional to item purchase price (or equal split if price is 0)
                val weights = items.map { it.id to (priceMap[it.id] ?: 1.0) }
                distributeWithPennyBalancing(cleanAdditional, weights)
            } else {
                items.associate { it.id to 0.0 }
            }

        return items.map { item ->
            val price = priceMap[item.id] ?: 0.0
            val additional = additionalMap[item.id] ?: 0.0
            val costBasis = roundToCents(price + additional)
            LotAllocationResult(
                itemId = item.id,
                allocatedPurchasePrice = price,
                allocatedAdditionalCost = additional,
                totalCostBasis = costBasis,
            )
        }
    }

    /**
     * Allocates [totalProceeds] from the lump-sum sale of [items] using the specified [method].
     *
     * @param totalProceeds Total realized sales proceeds for the lot.
     * @param items Items included in the sale.
     * @param method Strategy for proceeds distribution (CATALOG_RATIO, EQUAL_SPLIT, or MANUAL).
     * @return [LotDispositionSummary] detailing per-item prices and aggregate gain/loss metrics.
     */
    fun allocateDispositionProceeds(
        totalProceeds: Double,
        items: List<LotDispositionItemInput>,
        method: LotAllocationMethod = LotAllocationMethod.CATALOG_RATIO,
    ): LotDispositionSummary {
        if (items.isEmpty()) {
            return LotDispositionSummary(
                items = emptyList(),
                totalCostBasis = 0.0,
                totalRealizedProceeds = 0.0,
                netRealizedGainLoss = 0.0,
                percentageGainLoss = null,
            )
        }

        val cleanProceeds = maxOf(0.0, totalProceeds)
        val proceedsMap =
            when (method) {
                LotAllocationMethod.MANUAL -> {
                    val overrides = items.filter { it.manualOverride != null }
                    val overriddenSum = overrides.sumOf { maxOf(0.0, it.manualOverride!!) }
                    val remainingProceeds = maxOf(0.0, cleanProceeds - overriddenSum)
                    val unoverridden = items.filter { it.manualOverride == null }

                    val map = mutableMapOf<String, Double>()
                    overrides.forEach { map[it.id] = maxOf(0.0, it.manualOverride!!) }

                    if (unoverridden.isNotEmpty()) {
                        val weights =
                            unoverridden.map {
                                it.id to (it.currentValuation ?: it.costBasis.takeIf { c -> c > 0.0 } ?: 1.0)
                            }
                        map.putAll(distributeWithPennyBalancing(remainingProceeds, weights))
                    }
                    map
                }
                LotAllocationMethod.EQUAL_SPLIT -> {
                    allocateEqualSplit(cleanProceeds, items.map { it.id })
                }
                LotAllocationMethod.CATALOG_RATIO -> {
                    val weights =
                        items.map {
                            val w = it.currentValuation ?: it.costBasis.takeIf { c -> c > 0.0 } ?: 1.0
                            it.id to maxOf(0.01, w)
                        }
                    distributeWithPennyBalancing(cleanProceeds, weights)
                }
            }

        var totalCostBasis = 0.0
        val results =
            items.map { item ->
                val soldPrice = proceedsMap[item.id] ?: 0.0
                val cost = item.costBasis
                totalCostBasis += cost
                val gainLoss = roundToCents(soldPrice - cost)
                LotDispositionResult(
                    itemId = item.id,
                    allocatedSoldPrice = soldPrice,
                    costBasis = cost,
                    realizedGainLoss = gainLoss,
                )
            }

        val roundedTotalCost = roundToCents(totalCostBasis)
        val netGainLoss = roundToCents(cleanProceeds - roundedTotalCost)
        val percentage =
            if (roundedTotalCost > 0.0) {
                roundToCents((netGainLoss / roundedTotalCost) * 100.0)
            } else {
                null
            }

        return LotDispositionSummary(
            items = results,
            totalCostBasis = roundedTotalCost,
            totalRealizedProceeds = cleanProceeds,
            netRealizedGainLoss = netGainLoss,
            percentageGainLoss = percentage,
        )
    }

    private fun allocateWithManualOverrides(
        totalCost: Double,
        items: List<LotAllocationItemInput>,
    ): Map<String, Double> {
        val overrides = items.filter { it.manualOverride != null }
        val overriddenSum = overrides.sumOf { maxOf(0.0, it.manualOverride!!) }
        val remainingCost = maxOf(0.0, totalCost - overriddenSum)
        val unoverridden = items.filter { it.manualOverride == null }

        val map = mutableMapOf<String, Double>()
        overrides.forEach { map[it.id] = maxOf(0.0, it.manualOverride!!) }

        if (unoverridden.isNotEmpty()) {
            val weights =
                unoverridden.map {
                    val w = it.catalogPrice ?: it.faceValue ?: 1.0
                    it.id to maxOf(0.01, w)
                }
            map.putAll(distributeWithPennyBalancing(remainingCost, weights))
        }

        return map
    }

    private fun allocateEqualSplit(
        totalAmount: Double,
        itemIds: List<String>,
    ): Map<String, Double> {
        val weights = itemIds.map { it to 1.0 }
        return distributeWithPennyBalancing(totalAmount, weights)
    }

    private fun allocateCatalogRatio(
        totalCost: Double,
        items: List<LotAllocationItemInput>,
    ): Map<String, Double> {
        val allHaveCatalogPrice = items.all { (it.catalogPrice ?: 0.0) > 0.0 }
        val weights =
            when {
                allHaveCatalogPrice -> items.map { it.id to (it.catalogPrice ?: 0.0) }
                items.all { (it.faceValue ?: 0.0) > 0.0 } -> items.map { it.id to (it.faceValue ?: 0.0) }
                else -> {
                    // Hybrid: use catalogPrice if present, otherwise faceValue, fallback 1.0
                    items.map {
                        val w =
                            it.catalogPrice?.takeIf { p -> p > 0.0 }
                                ?: it.faceValue?.takeIf { f -> f > 0.0 }
                                ?: 1.0
                        it.id to w
                    }
                }
            }
        return distributeWithPennyBalancing(totalCost, weights)
    }

    private fun distributeWithPennyBalancing(
        totalAmount: Double,
        weights: List<Pair<String, Double>>,
    ): Map<String, Double> {
        if (weights.isEmpty()) return emptyMap()

        val totalWeight = weights.sumOf { maxOf(0.0, it.second) }
        val effectiveWeights =
            if (totalWeight <= 0.0) {
                weights.map { it.first to 1.0 }
            } else {
                weights.map { it.first to maxOf(0.0, it.second) }
            }
        val effTotalWeight = effectiveWeights.sumOf { it.second }

        val totalCents = (totalAmount * 100.0).roundToLong()
        var allocatedCentsSum = 0L

        val preliminary =
            effectiveWeights.map { (id, weight) ->
                val ratio = if (effTotalWeight > 0.0) weight / effTotalWeight else 1.0 / effectiveWeights.size
                val exactCents = totalAmount * ratio * 100.0
                val cents = exactCents.toLong()
                allocatedCentsSum += cents
                Triple(id, cents, exactCents - cents)
            }

        var remainderCents = totalCents - allocatedCentsSum
        val sortedByFraction = preliminary.sortedByDescending { it.third }
        val finalCents = mutableMapOf<String, Long>()

        for (item in sortedByFraction) {
            val extra = if (remainderCents > 0) 1L else 0L
            if (remainderCents > 0) remainderCents--
            finalCents[item.first] = item.second + extra
        }

        return effectiveWeights.associate { (id, _) ->
            id to ((finalCents[id] ?: 0L) / 100.0)
        }
    }

    private fun roundToCents(amount: Double): Double = (amount * 100.0).roundToLong() / 100.0
}

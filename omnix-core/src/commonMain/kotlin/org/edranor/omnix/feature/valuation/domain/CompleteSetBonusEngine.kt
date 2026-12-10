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

package org.edranor.omnix.feature.valuation.domain

import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import kotlin.math.round

/**
 * Complete-set bonus contribution for a single 100%-complete collectible set.
 */
data class QualifyingCompleteSetBonus(
    val setId: String,
    val setName: String,
    val premiumPercent: Double,
    val memberValueInBase: Double,
    val bonusValueInBase: Double,
    val currencyCode: String,
)

/**
 * Aggregated complete-set valuation bonus across all qualifying 100%-complete sets
 * (with overlapping set members deduplicated so no specimen is double-counted).
 */
data class CompleteSetBonusSummary(
    val completeSetCount: Int = 0,
    val totalBonusValue: Double = 0.0,
    val currencyCode: String = "USD",
    val qualifyingSets: List<QualifyingCompleteSetBonus> = emptyList(),
)

/**
 * Pure domain calculator for upward complete-set valuation premiums.
 *
 * When a collectible set has a positive `completeSetPremiumPercent` and 100% of its member items
 * are owned in active inventory, computes a separate bonus line item (`memberSum * premiumPercent / 100`)
 * without mutating individual specimen valuations. Overlapping sets are evaluated highest-premium first
 * so each reference item contributes its value to at most one complete-set bonus.
 */
object CompleteSetBonusEngine {
    private val ACTIVE_OWNED_STATUSES = setOf(InventoryStatus.OWNED, InventoryStatus.IN_TRANSIT, InventoryStatus.FOR_SALE)

    /**
     * Evaluates all [sets] against active owned [inventoryItems] normalized into [baseCurrency].
     */
    fun computeCompleteSetBonuses(
        sets: List<CollectibleSetModel>,
        memberRefIdsBySetId: Map<String, Set<String>>,
        inventoryItems: List<InventoryItemModel>,
        ratesToBase: Map<String, Double>,
        baseCurrency: String,
    ): CompleteSetBonusSummary {
        val normalizedBase = baseCurrency.trim().uppercase().ifBlank { "USD" }
        val eligibleSets =
            sets
                .filter { (it.completeSetPremiumPercent ?: 0.0) > 0.0 }
                .sortedWith(
                    compareByDescending<CollectibleSetModel> { it.completeSetPremiumPercent ?: 0.0 }
                        .thenBy { it.name.lowercase() },
                )
        if (eligibleSets.isEmpty()) {
            return CompleteSetBonusSummary(currencyCode = normalizedBase)
        }

        val activeOwned = inventoryItems.filter { it.status in ACTIVE_OWNED_STATUSES && !it.referenceItemId.isNullOrBlank() }
        val ownedRefIds = activeOwned.mapNotNull { it.referenceItemId }.toSet()
        val bestValueByRefId = mutableMapOf<String, Double>()
        for (item in activeOwned) {
            val refId = item.referenceItemId ?: continue
            val currentVal = item.currentValue ?: continue
            val itemCurrency = item.currency?.takeIf { it.isNotBlank() } ?: normalizedBase
            val converted =
                ValuationWorkbenchEngine.convertCurrency(currentVal, itemCurrency, normalizedBase, ratesToBase)
                    ?: currentVal
            val prev = bestValueByRefId[refId]
            if (prev == null || converted > prev) {
                bestValueByRefId[refId] = converted
            }
        }

        val claimedRefIds = mutableSetOf<String>()
        val qualifying = mutableListOf<QualifyingCompleteSetBonus>()
        var totalBonus = 0.0

        for (set in eligibleSets) {
            val premiumPct = set.completeSetPremiumPercent ?: continue
            val members = memberRefIdsBySetId[set.id].orEmpty()
            if (members.isEmpty()) continue
            val expectedCount = maxOf(members.size, (set.expectedItemsCount ?: 0L).toInt())
            val ownedInSet = members.count { it in ownedRefIds }
            if (expectedCount <= 0 || ownedInSet < expectedCount) continue

            val unclaimedMembers = members.filter { it !in claimedRefIds }
            val memberSum = unclaimedMembers.sumOf { bestValueByRefId[it] ?: 0.0 }
            if (memberSum <= 0.0) continue

            val bonus = roundCents(memberSum * (premiumPct / 100.0))
            if (bonus <= 0.0) continue

            claimedRefIds.addAll(unclaimedMembers)
            totalBonus += bonus
            qualifying.add(
                QualifyingCompleteSetBonus(
                    setId = set.id,
                    setName = set.name,
                    premiumPercent = premiumPct,
                    memberValueInBase = roundCents(memberSum),
                    bonusValueInBase = bonus,
                    currencyCode = normalizedBase,
                ),
            )
        }

        return CompleteSetBonusSummary(
            completeSetCount = qualifying.size,
            totalBonusValue = roundCents(totalBonus),
            currencyCode = normalizedBase,
            qualifyingSets = qualifying,
        )
    }

    private fun roundCents(value: Double): Double = round(value * 100.0) / 100.0
}

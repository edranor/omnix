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

package org.edranor.omnix.feature.valuation.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.InventoryValuationHistoryModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel

/**
 * Persistence contract for the Collector-Assisted Valuation Workbench.
 */
interface ValuationRepository {
    /** Observes all collector-logged comparable market sales for [referenceItemId]. */
    fun getMarketComps(referenceItemId: String): Flow<List<MarketCompModel>>

    /** Observes all logged comparable market sales across the workspace. */
    fun getAllMarketComps(): Flow<List<MarketCompModel>>

    /** Inserts or updates a comparable market sale and returns its ID. */
    suspend fun saveMarketComp(comp: MarketCompModel): String

    /** Marks or unmarks a comparable sale as excluded from summary statistics. */
    suspend fun setMarketCompExcluded(
        id: String,
        excluded: Boolean,
    )

    /** Pins or unpins a comparable sale as a highlighted reference comp. */
    suspend fun setMarketCompPinned(
        id: String,
        pinned: Boolean,
    )

    /** Permanently deletes a comparable sale by [id]. */
    suspend fun deleteMarketComp(id: String)

    /** Observes state-based catalog guide baselines for [referenceItemId]. */
    fun getCatalogBaselines(referenceItemId: String): Flow<List<CatalogBaselineModel>>

    /** Observes all state-based catalog guide baselines across the workspace. */
    fun getAllCatalogBaselines(): Flow<List<CatalogBaselineModel>>

    /** Inserts or updates a state-based catalog baseline and returns its ID. */
    suspend fun saveCatalogBaseline(baseline: CatalogBaselineModel): String

    /** Permanently deletes a catalog baseline by [id]. */
    suspend fun deleteCatalogBaseline(id: String)

    /** Observes all configured realization percentage and bulk-floor rules ordered by priority. */
    fun getAllValuationRules(): Flow<List<ValuationRuleModel>>

    /** Inserts or updates a valuation rule and returns its ID. */
    suspend fun saveValuationRule(rule: ValuationRuleModel): String

    /** Permanently deletes a valuation rule by [id]. */
    suspend fun deleteValuationRule(id: String)

    /** Observes all cached precious-metal spot rates. */
    fun getAllMetalSpotRates(): Flow<List<MetalSpotRateModel>>

    /** Inserts or updates a precious-metal spot rate. */
    suspend fun saveMetalSpotRate(rate: MetalSpotRateModel)

    /** Deletes a cached precious-metal spot rate by [metalCode]. */
    suspend fun deleteMetalSpotRate(metalCode: String)

    /** Observes the append-only valuation history for [inventoryItemId]. */
    fun getInventoryValuationHistory(inventoryItemId: String): Flow<List<InventoryValuationHistoryModel>>

    /** Applies a valuation with provenance to [inventoryItemId] and optionally records a history entry. */
    @Suppress("LongParameterList")
    suspend fun applyInventoryValuation(
        inventoryItemId: String,
        value: Double,
        currencyCode: String,
        basis: ValuationBasis,
        reviewedAt: String,
        locked: Boolean,
        notes: String? = null,
        recordHistory: Boolean = true,
    )

    /** Sets or clears the valuation lock flag on [inventoryItemId]. */
    suspend fun setInventoryValuationLocked(
        inventoryItemId: String,
        locked: Boolean,
    )

    /** Deletes a single valuation history entry by [id]. */
    suspend fun deleteValuationHistoryEntry(id: String)

    /** Returns inventory item IDs with ACTIVE, RESERVED, or QUEUED Storefront listings (protected from batch rules). */
    suspend fun getProtectedStorefrontInventoryIds(): Set<String>

    /** Returns the current UTC date (`YYYY-MM-DD`) from SQLite. */
    suspend fun getCurrentUtcDate(): String

    /** Observes all portfolio-level valuation snapshots ordered by scope and date ascending. */
    fun getAllPortfolioSnapshots(): Flow<List<PortfolioValuationSnapshotModel>>

    /** Inserts or updates a portfolio-level valuation snapshot for `(snapshotDate, scopeKey)` and returns its ID. */
    suspend fun savePortfolioSnapshot(snapshot: PortfolioValuationSnapshotModel): String

    /** Permanently deletes a portfolio valuation snapshot by [id]. */
    suspend fun deletePortfolioSnapshot(id: String)

    /** Returns a map of `setId -> Set<referenceItemId>` for evaluating complete-set valuation bonuses. */
    suspend fun getAllSetMemberReferenceIds(): Map<String, Set<String>>
}

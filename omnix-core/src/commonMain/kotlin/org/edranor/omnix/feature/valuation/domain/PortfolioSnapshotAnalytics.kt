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

import kotlin.math.round

/**
 * Preset time range windows for filtering portfolio valuation trend snapshots.
 */
enum class SnapshotTimeRange(
    val displayLabel: String,
    val windowDays: Int?,
) {
    THREE_MONTHS("3M", 90),
    SIX_MONTHS("6M", 180),
    ONE_YEAR("1Y", 365),
    ALL("All", null),
}

/**
 * Period-over-period change summary between the first and last snapshot in a selected window.
 */
data class PortfolioSnapshotDelta(
    val startDate: String,
    val endDate: String,
    val currencyCode: String,
    val resaleDelta: Double,
    val resaleDeltaPercent: Double?,
    val replacementDelta: Double,
    val costBasisDelta: Double,
    val ownedCountDelta: Int,
)

/**
 * Pure domain helpers for building, filtering, and analyzing portfolio-level valuation snapshots.
 */
object PortfolioSnapshotAnalytics {
    /**
     * Converts a computed [ValuationPortfolioSummary] into a persistable [PortfolioValuationSnapshotModel].
     */
    fun fromSummary(
        summary: ValuationPortfolioSummary,
        snapshotDate: String,
        scopeKey: String = PortfolioValuationSnapshotModel.SCOPE_ALL,
        triggerSource: PortfolioSnapshotTrigger = PortfolioSnapshotTrigger.AUTO,
        notes: String? = null,
    ): PortfolioValuationSnapshotModel =
        PortfolioValuationSnapshotModel(
            snapshotDate = snapshotDate.trim().take(10),
            scopeKey = scopeKey.trim().ifEmpty { PortfolioValuationSnapshotModel.SCOPE_ALL },
            currencyCode = summary.baseCurrency.trim().uppercase().ifBlank { "USD" },
            ownedCount = summary.ownedCount.coerceAtLeast(0),
            valuedCount = summary.valuedCount.coerceAtLeast(0),
            totalResaleValue = roundCents(summary.totalEstimatedValue.coerceAtLeast(0.0)),
            keyResaleValue = roundCents(summary.keyEstimatedValue.coerceAtLeast(0.0)),
            bulkResaleValue = roundCents(summary.bulkEstimatedValue.coerceAtLeast(0.0)),
            totalReplacementValue = roundCents(summary.totalReplacementValue.coerceAtLeast(0.0)),
            totalCostBasis = roundCents(summary.totalCostBasis.coerceAtLeast(0.0)),
            triggerSource = triggerSource,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
        )

    /**
     * Filters [snapshots] to [scopeKey] and optional [range] relative to [todayIso] (or the latest
     * snapshot date when [todayIso] is null), sorted chronologically ascending by `snapshotDate`.
     */
    fun filterSnapshots(
        snapshots: List<PortfolioValuationSnapshotModel>,
        scopeKey: String = PortfolioValuationSnapshotModel.SCOPE_ALL,
        range: SnapshotTimeRange = SnapshotTimeRange.ALL,
        todayIso: String? = null,
    ): List<PortfolioValuationSnapshotModel> {
        val scoped =
            snapshots
                .filter { it.scopeKey == scopeKey }
                .sortedBy { it.snapshotDate }
        val windowDays = range.windowDays ?: return scoped
        if (scoped.isEmpty()) return emptyList()

        val anchorIso = todayIso?.take(10) ?: scoped.last().snapshotDate.take(10)
        val anchorDays = ValuationTriageEngine.parseIsoDateToEpochDays(anchorIso) ?: return scoped
        return scoped.filter { snap ->
            val snapDays = ValuationTriageEngine.parseIsoDateToEpochDays(snap.snapshotDate.take(10))
            snapDays == null || (anchorDays - snapDays) <= windowDays
        }
    }

    /**
     * Computes period delta between the first and last snapshot in [orderedSnapshots], or `null`
     * when fewer than 2 snapshots exist.
     */
    fun computeDelta(orderedSnapshots: List<PortfolioValuationSnapshotModel>): PortfolioSnapshotDelta? {
        if (orderedSnapshots.size < 2) return null
        val first = orderedSnapshots.first()
        val last = orderedSnapshots.last()
        val resaleDelta = roundCents(last.totalResaleValue - first.totalResaleValue)
        val resalePct =
            if (first.totalResaleValue > 0.0) {
                round((resaleDelta / first.totalResaleValue) * 1000.0) / 10.0
            } else {
                null
            }
        return PortfolioSnapshotDelta(
            startDate = first.snapshotDate,
            endDate = last.snapshotDate,
            currencyCode = last.currencyCode,
            resaleDelta = resaleDelta,
            resaleDeltaPercent = resalePct,
            replacementDelta = roundCents(last.totalReplacementValue - first.totalReplacementValue),
            costBasisDelta = roundCents(last.totalCostBasis - first.totalCostBasis),
            ownedCountDelta = last.ownedCount - first.ownedCount,
        )
    }

    private fun roundCents(value: Double): Double = round(value * 100.0) / 100.0
}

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

/**
 * Evidence-quality tier for an inventory specimen's current valuation.
 */
enum class ValuationConfidence(val displayLabel: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
    UNVALUED("Unvalued"),
}

/**
 * Computed confidence tier paired with a concise human-readable explanation of the backing evidence.
 */
data class ValuationConfidenceAssessment(
    val level: ValuationConfidence,
    val reason: String,
)

/**
 * Pure domain evaluator that classifies the reliability of a specimen's valuation based on its
 * provenance ([ValuationBasis]), lock/review freshness, comparable sales recency, and catalog edition age.
 */
object ValuationConfidenceEvaluator {
    const val DEFAULT_RECENCY_DAYS: Int = ValuationTriageEngine.DEFAULT_COMP_RECENCY_DAYS
    const val DEFAULT_CATALOG_FRESH_YEARS: Int = 5
    const val DEFAULT_LOW_VALUE_THRESHOLD: Double = ValuationTriageEngine.DEFAULT_KEY_ITEM_THRESHOLD

    /**
     * Evaluates the evidence quality of a specimen's valuation.
     *
     * Uncertified items whose value in base currency is below [lowValueThreshold] are treated as
     * common/bulk-tier items: [ValuationBasis.BULK_FLOOR] and older catalog rules resolve to
     * [ValuationConfidence.MEDIUM] rather than flagging false-alarm [ValuationConfidence.LOW] warnings.
     * Set [lowValueThreshold] to `0.0` to disable low-value leniency.
     */
    @Suppress("LongParameterList")
    fun evaluate(
        currentValue: Double?,
        basis: ValuationBasis,
        valuationLocked: Boolean = false,
        valuationReviewedAt: String? = null,
        marketState: String? = null,
        comps: List<MarketCompModel> = emptyList(),
        baselines: List<CatalogBaselineModel> = emptyList(),
        preferredCatalogNames: List<String> = emptyList(),
        todayIso: String? = null,
        recencyDays: Int = DEFAULT_RECENCY_DAYS,
        catalogFreshYears: Int = DEFAULT_CATALOG_FRESH_YEARS,
        fallbackBaseline: CatalogBaselineModel? = null,
        isCertified: Boolean = false,
        lowValueThreshold: Double = DEFAULT_LOW_VALUE_THRESHOLD,
        currentValueInBase: Double? = currentValue,
    ): ValuationConfidenceAssessment {
        if (currentValue == null) {
            return ValuationConfidenceAssessment(ValuationConfidence.UNVALUED, "No valuation recorded")
        }
        if (valuationLocked) {
            return ValuationConfidenceAssessment(ValuationConfidence.HIGH, "Valuation locked")
        }
        val isLowValueUncertified =
            !isCertified &&
                lowValueThreshold > 0.0 &&
                currentValueInBase != null &&
                currentValueInBase < lowValueThreshold
        val todayDays = todayIso?.take(10)?.let { ValuationTriageEngine.parseIsoDateToEpochDays(it) }
        return when (basis) {
            ValuationBasis.MELT_FLOOR ->
                ValuationConfidenceAssessment(ValuationConfidence.HIGH, "Precious metal melt floor")
            ValuationBasis.COMPS_MEDIAN ->
                evaluateCompsConfidence(comps, marketState, todayDays, recencyDays)
            ValuationBasis.MANUAL ->
                evaluateManualConfidence(valuationReviewedAt, todayDays, recencyDays)
            ValuationBasis.CATALOG_RULE ->
                evaluateCatalogRuleConfidence(
                    baselines = baselines,
                    marketState = marketState,
                    preferredCatalogNames = preferredCatalogNames,
                    todayIso = todayIso,
                    catalogFreshYears = catalogFreshYears,
                    fallbackBaseline = fallbackBaseline,
                    isLowValueUncertified = isLowValueUncertified,
                )
            ValuationBasis.PURCHASE_PRICE ->
                ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Acquisition cost basis")
            ValuationBasis.SET_PRORATA ->
                ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Pro-rata set allocation")
            ValuationBasis.FACE_VALUE ->
                ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Face value floor")
            ValuationBasis.BULK_FLOOR ->
                if (isLowValueUncertified) {
                    ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Bulk floor (low-value item)")
                } else {
                    ValuationConfidenceAssessment(ValuationConfidence.LOW, "Bulk floor estimate")
                }
        }
    }

    private fun evaluateCompsConfidence(
        comps: List<MarketCompModel>,
        marketState: String?,
        todayDays: Int?,
        recencyDays: Int,
    ): ValuationConfidenceAssessment {
        val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val activeComps = comps.filterNot { it.isExcluded }
        val matching =
            if (normalizedState != null) {
                activeComps.filter { it.marketState.equals(normalizedState, ignoreCase = true) }
                    .ifEmpty { activeComps }
            } else {
                activeComps
            }
        if (matching.isEmpty()) {
            return ValuationConfidenceAssessment(ValuationConfidence.LOW, "No active comparable sales logged")
        }
        if (todayDays == null) {
            val plural = if (matching.size == 1) "" else "s"
            return ValuationConfidenceAssessment(ValuationConfidence.HIGH, "${matching.size} comparable sale$plural")
        }
        val recentCount =
            matching.count { comp ->
                ValuationTriageEngine.isWithinRecencyWindow(comp.saleDate, todayDays, recencyDays)
            }
        return if (recentCount > 0) {
            val plural = if (recentCount == 1) "" else "s"
            ValuationConfidenceAssessment(ValuationConfidence.HIGH, "$recentCount recent comparable sale$plural")
        } else {
            val windowLabel = ValuationTriageEngine.formatRecencyWindowLabel(recencyDays)
            ValuationConfidenceAssessment(ValuationConfidence.LOW, "Comparable sales stale (>$windowLabel)")
        }
    }

    private fun evaluateManualConfidence(
        valuationReviewedAt: String?,
        todayDays: Int?,
        recencyDays: Int,
    ): ValuationConfidenceAssessment {
        val reviewedDate =
            valuationReviewedAt?.take(10)?.takeIf { it.isNotBlank() }
                ?: return ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Manual appraisal (unreviewed date)")
        if (todayDays == null) {
            return ValuationConfidenceAssessment(ValuationConfidence.HIGH, "Manual appraisal reviewed $reviewedDate")
        }
        val reviewedDays = ValuationTriageEngine.parseIsoDateToEpochDays(reviewedDate)
        return if (reviewedDays != null && (todayDays - reviewedDays) <= recencyDays) {
            ValuationConfidenceAssessment(ValuationConfidence.HIGH, "Manual appraisal reviewed recently")
        } else {
            val windowLabel = ValuationTriageEngine.formatRecencyWindowLabel(recencyDays)
            ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Manual appraisal (reviewed >$windowLabel ago)")
        }
    }

    @Suppress("LongParameterList")
    private fun evaluateCatalogRuleConfidence(
        baselines: List<CatalogBaselineModel>,
        marketState: String?,
        preferredCatalogNames: List<String>,
        todayIso: String?,
        catalogFreshYears: Int,
        fallbackBaseline: CatalogBaselineModel? = null,
        isLowValueUncertified: Boolean = false,
    ): ValuationConfidenceAssessment {
        val matchedBaseline =
            ValuationWorkbenchEngine.selectPreferredBaseline(baselines, marketState, preferredCatalogNames)
                ?: fallbackBaseline
                ?: ValuationWorkbenchEngine.selectPreferredBaseline(baselines, null, preferredCatalogNames)
                ?: return ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Catalog rule")
        val editionYear = ValuationWorkbenchEngine.parseCatalogEditionYear(matchedBaseline.catalogSource)
        val todayYear = todayIso?.take(4)?.toIntOrNull()
        return if (editionYear != null && todayYear != null && (todayYear - editionYear) > catalogFreshYears) {
            if (isLowValueUncertified) {
                ValuationConfidenceAssessment(
                    ValuationConfidence.MEDIUM,
                    "${matchedBaseline.catalogSource} (low-value item)",
                )
            } else {
                ValuationConfidenceAssessment(
                    ValuationConfidence.LOW,
                    "${matchedBaseline.catalogSource} (>${catalogFreshYears}y old)",
                )
            }
        } else {
            ValuationConfidenceAssessment(ValuationConfidence.MEDIUM, "Catalog rule (${matchedBaseline.catalogSource})")
        }
    }
}

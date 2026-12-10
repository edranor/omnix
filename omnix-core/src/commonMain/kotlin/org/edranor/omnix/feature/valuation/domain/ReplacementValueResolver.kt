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
 * Pure domain resolver for hybrid replacement / insurance valuation:
 * 1. Explicit per-item override (exact, not step-rounded)
 * 2. Otherwise, the maximum of:
 *    - Scaled % of matching state catalog baseline (or cross-state fallback baseline)
 *    - Derived from resale: `max(roundToStep(resale * multiplier, roundingStep), floor)`
 */
object ReplacementValueResolver {
    /**
     * Resolves a specimen's replacement / insurance value in [targetCurrency] using [defaults].
     */
    @Suppress("LongParameterList")
    fun resolve(
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        defaults: ReplacementDefaults,
        itemCurrency: String = targetCurrency,
        replacementValueOverride: Double? = null,
        currentValue: Double? = null,
        marketState: String? = null,
        baselines: List<CatalogBaselineModel> = emptyList(),
        preferredCatalogNames: List<String> = emptyList(),
        conditionMultiplier: Double = ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER,
        unitsPerSpecimen: Int = 1,
        formatMultiplier: Double = 1.0,
        crossStateFallback: CrossStateBaselineFallback? = null,
    ): ResolvedReplacementValue? {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val normalizedItemCurrency = itemCurrency.trim().uppercase().ifBlank { normalizedTarget }
        val normalizedState = marketState?.trim()?.lowercase()

        if (replacementValueOverride != null && replacementValueOverride >= 0.0) {
            val converted =
                ValuationWorkbenchEngine.convertCurrency(
                    replacementValueOverride,
                    normalizedItemCurrency,
                    normalizedTarget,
                    ratesToBase,
                ) ?: replacementValueOverride
            return ResolvedReplacementValue(
                amount = ValuationWorkbenchEngine.roundCents(converted),
                currencyCode = normalizedTarget,
                source = ReplacementValueSource.OVERRIDE,
                explanation = "Manual replacement override",
            )
        }

        val safeFloor = ValuationWorkbenchEngine.roundCents(defaults.floor.coerceAtLeast(0.0))
        val catalogCandidate =
            resolveCatalogCandidate(
                defaults = defaults,
                normalizedTarget = normalizedTarget,
                normalizedState = normalizedState,
                baselines = baselines,
                ratesToBase = ratesToBase,
                preferredCatalogNames = preferredCatalogNames,
                safeFloor = safeFloor,
                conditionMultiplier = conditionMultiplier.coerceAtLeast(0.0),
                unitsPerSpecimen = unitsPerSpecimen.coerceAtLeast(1),
                formatMultiplier = formatMultiplier.coerceAtLeast(0.0),
                crossStateFallback = crossStateFallback,
            )
        val resaleCandidate =
            resolveResaleCandidate(
                currentValue = currentValue,
                normalizedItemCurrency = normalizedItemCurrency,
                normalizedTarget = normalizedTarget,
                ratesToBase = ratesToBase,
                defaults = defaults,
                safeFloor = safeFloor,
            )

        return when {
            catalogCandidate != null && resaleCandidate != null ->
                if (resaleCandidate.amount > catalogCandidate.amount) resaleCandidate else catalogCandidate
            catalogCandidate != null -> catalogCandidate
            else -> resaleCandidate
        }
    }

    @Suppress("LongParameterList")
    private fun resolveCatalogCandidate(
        defaults: ReplacementDefaults,
        normalizedTarget: String,
        normalizedState: String?,
        baselines: List<CatalogBaselineModel>,
        ratesToBase: Map<String, Double>,
        preferredCatalogNames: List<String>,
        safeFloor: Double,
        conditionMultiplier: Double,
        unitsPerSpecimen: Int,
        formatMultiplier: Double,
        crossStateFallback: CrossStateBaselineFallback?,
    ): ResolvedReplacementValue? {
        if (!defaults.useCatalogBaseline) return null
        val directBaseline = ValuationWorkbenchEngine.selectPreferredBaseline(baselines, normalizedState, preferredCatalogNames)
        val usedCrossStateFallback = directBaseline == null && crossStateFallback != null
        val matchingBaseline = directBaseline ?: crossStateFallback?.baseline ?: return null
        val crossStateScale =
            if (usedCrossStateFallback) crossStateFallback.scaleFactor.coerceAtLeast(0.0) else 1.0
        val baselineConverted =
            ValuationWorkbenchEngine.convertCurrency(
                matchingBaseline.catalogValue,
                matchingBaseline.currencyCode,
                normalizedTarget,
                ratesToBase,
            )?.takeIf { it >= 0.0 } ?: return null

        val safePercent = defaults.catalogPercent.coerceAtLeast(0.0)
        val effectivePercent = safePercent * crossStateScale
        val formatFactor = unitsPerSpecimen * formatMultiplier
        val scaled =
            ValuationWorkbenchEngine.roundToStep(
                baselineConverted * (effectivePercent / 100.0) * conditionMultiplier * formatFactor,
                defaults.roundingStep,
            )
        val floorApplied = defaults.applyFloorToCatalogBaseline && safeFloor > scaled
        val effective = if (floorApplied) safeFloor else scaled
        val roundedPct = round(effectivePercent * 10.0) / 10.0
        val pctLabel = if (roundedPct % 1.0 == 0.0) "${roundedPct.toLong()}%" else "$roundedPct%"
        val condNote = ValuationWorkbenchEngine.formatConditionMultiplierNote(conditionMultiplier)
        val formatNote = ValuationWorkbenchEngine.formatMultipleNote(unitsPerSpecimen, formatMultiplier)
        val floorNote = if (floorApplied) ", min ${ValuationWorkbenchEngine.formatMoney(safeFloor, normalizedTarget)}" else ""
        val stateLabel = MarketStates.displayName(matchingBaseline.marketState)
        val stateQualifier = if (usedCrossStateFallback) "$stateLabel fallback" else stateLabel
        return ResolvedReplacementValue(
            amount = effective,
            currencyCode = normalizedTarget,
            source = ReplacementValueSource.CATALOG_BASELINE,
            explanation = "$pctLabel of ${matchingBaseline.catalogSource}$condNote$formatNote ($stateQualifier$floorNote)",
        )
    }

    @Suppress("LongParameterList")
    private fun resolveResaleCandidate(
        currentValue: Double?,
        normalizedItemCurrency: String,
        normalizedTarget: String,
        ratesToBase: Map<String, Double>,
        defaults: ReplacementDefaults,
        safeFloor: Double,
    ): ResolvedReplacementValue? {
        if (currentValue == null || currentValue < 0.0) return null
        val resaleInTarget =
            ValuationWorkbenchEngine.convertCurrency(
                currentValue,
                normalizedItemCurrency,
                normalizedTarget,
                ratesToBase,
            ) ?: currentValue
        val scaled = ValuationWorkbenchEngine.roundToStep(resaleInTarget * defaults.multiplier, defaults.roundingStep)
        val derived = maxOf(scaled, safeFloor)
        val floorText = ValuationWorkbenchEngine.formatMoney(safeFloor, normalizedTarget)
        return ResolvedReplacementValue(
            amount = derived,
            currencyCode = normalizedTarget,
            source = ReplacementValueSource.DERIVED_FROM_RESALE,
            explanation = "Derived (${defaults.multiplier}x resale, min $floorText)",
        )
    }
}

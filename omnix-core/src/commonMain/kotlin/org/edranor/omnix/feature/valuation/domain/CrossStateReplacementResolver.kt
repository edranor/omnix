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
 * Resolved cross-state catalog baseline fallback for auto-replacement valuation when an item
 * lacks a direct baseline for its own market state (e.g., an MH specimen deriving from an MNH baseline).
 *
 * @property baseline The catalog baseline from the cross-state rule's `sourceBaselineState`.
 * @property scaleFactor Relative state ratio applied to `catalogReplacementPercent` (e.g., `MH_pct / MNH_pct`),
 * defaulting to `1.0` when no direct `CATALOG_PERCENTAGE` rule exists for the source state.
 */
data class CrossStateBaselineFallback(
    val baseline: CatalogBaselineModel,
    val scaleFactor: Double = 1.0,
)

/**
 * Item scope and currency context shared across cross-state rule matching calls.
 */
private data class CrossStateRuleContext(
    val rules: List<ValuationRuleModel>,
    val baselines: List<CatalogBaselineModel>,
    val categoryId: String?,
    val countryId: String?,
    val issueYear: Int?,
    val targetCurrency: String,
    val ratesToBase: Map<String, Double>,
    val preferredCatalogNames: List<String>,
)

/**
 * Resolves cross-state catalog baseline fallbacks for auto-replacement valuation using the user's
 * configured [ValuationRuleModel] cross-state mappings (`sourceBaselineState`).
 */
object CrossStateReplacementResolver {
    /**
     * Returns a [CrossStateBaselineFallback] only when [useCatalogBaseline] is enabled, no direct
     * baseline exists for [marketState], and a matching cross-state rule maps [marketState] to another
     * state that has a catalog baseline.
     */
    @Suppress("LongParameterList")
    fun resolveFallbackIfNeeded(
        useCatalogBaseline: Boolean,
        rules: List<ValuationRuleModel>,
        baselines: List<CatalogBaselineModel>,
        categoryId: String?,
        countryId: String?,
        issueYear: Int?,
        marketState: String?,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        preferredCatalogNames: List<String> = emptyList(),
    ): CrossStateBaselineFallback? {
        if (!useCatalogBaseline || rules.isEmpty() || baselines.isEmpty()) return null
        val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        if (ValuationWorkbenchEngine.selectPreferredBaseline(baselines, normalizedState, preferredCatalogNames) != null) {
            return null
        }

        val matchedRule =
            ValuationWorkbenchEngine.findMatchingRule(
                rules = rules,
                categoryId = categoryId,
                countryId = countryId,
                issueYear = issueYear,
                marketState = normalizedState,
                catalogValueInTarget = null,
                targetCurrency = targetCurrency,
                ratesToBase = ratesToBase,
                baselines = baselines,
                preferredCatalogNames = preferredCatalogNames,
            ) ?: return null

        val sourceState =
            matchedRule.sourceBaselineState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                ?: return null
        if (sourceState == normalizedState) return null

        val fallbackBaseline =
            ValuationWorkbenchEngine.resolveBaselineForRule(
                rule = matchedRule,
                baselines = baselines,
                itemMarketState = normalizedState,
                preferredCatalogNames = preferredCatalogNames,
            ) ?: return null

        return resolveFallbackForMatchedRule(
            matchedRule = matchedRule,
            fallbackBaseline = fallbackBaseline,
            rules = rules,
            baselines = baselines,
            categoryId = categoryId,
            countryId = countryId,
            issueYear = issueYear,
            marketState = normalizedState,
            targetCurrency = targetCurrency,
            ratesToBase = ratesToBase,
            preferredCatalogNames = preferredCatalogNames,
        )
    }

    /**
     * Builds a [CrossStateBaselineFallback] directly from an already-resolved [matchedRule] and
     * [fallbackBaseline], avoiding redundant rule matching when the caller already evaluated rules.
     */
    @Suppress("LongParameterList")
    fun resolveFallbackForMatchedRule(
        matchedRule: ValuationRuleModel,
        fallbackBaseline: CatalogBaselineModel,
        rules: List<ValuationRuleModel>,
        baselines: List<CatalogBaselineModel>,
        categoryId: String?,
        countryId: String?,
        issueYear: Int?,
        marketState: String?,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        preferredCatalogNames: List<String> = emptyList(),
    ): CrossStateBaselineFallback? {
        val normalizedState = marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        val sourceState =
            matchedRule.sourceBaselineState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                ?: return null
        if (sourceState == normalizedState) return null

        val ctx =
            CrossStateRuleContext(
                rules = rules,
                baselines = baselines,
                categoryId = categoryId,
                countryId = countryId,
                issueYear = issueYear,
                targetCurrency = targetCurrency,
                ratesToBase = ratesToBase,
                preferredCatalogNames = preferredCatalogNames,
            )
        val scaleFactor = resolveProportionalStateScale(matchedRule, sourceState, fallbackBaseline, ctx)

        return CrossStateBaselineFallback(
            baseline = fallbackBaseline,
            scaleFactor = scaleFactor,
        )
    }

    private fun resolveProportionalStateScale(
        matchedRule: ValuationRuleModel,
        sourceState: String,
        fallbackBaseline: CatalogBaselineModel,
        ctx: CrossStateRuleContext,
    ): Double {
        if (matchedRule.ruleType != ValuationRuleType.CATALOG_PERCENTAGE) return 1.0
        val itemMultiplier = matchedRule.multiplier?.takeIf { it > 0.0 } ?: return 1.0
        val directSourceRules =
            ctx.rules.filter { rule ->
                rule.sourceBaselineState.isNullOrBlank() ||
                    rule.sourceBaselineState.equals(sourceState, ignoreCase = true)
            }
        val baselineInTarget =
            ValuationWorkbenchEngine.convertCurrency(
                fallbackBaseline.catalogValue,
                fallbackBaseline.currencyCode,
                ctx.targetCurrency,
                ctx.ratesToBase,
            )
        val sourceRule =
            ValuationWorkbenchEngine.findMatchingRule(
                rules = directSourceRules,
                categoryId = ctx.categoryId,
                countryId = ctx.countryId,
                issueYear = ctx.issueYear,
                marketState = sourceState,
                catalogValueInTarget = baselineInTarget,
                targetCurrency = ctx.targetCurrency,
                ratesToBase = ctx.ratesToBase,
                baselines = ctx.baselines,
                preferredCatalogNames = ctx.preferredCatalogNames,
            )
        val sourceMultiplier =
            sourceRule
                ?.takeIf { it.ruleType == ValuationRuleType.CATALOG_PERCENTAGE }
                ?.multiplier
                ?.takeIf { it > 0.0 }
                ?: return 1.0
        return itemMultiplier / sourceMultiplier
    }
}

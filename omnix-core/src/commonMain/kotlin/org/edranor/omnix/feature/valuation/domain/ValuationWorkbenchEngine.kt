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
 * Pure Kotlin domain engine for the Collector-Assisted Valuation Workbench.
 *
 * Handles:
 * - Currency normalization using `currency_rate.rate_to_base`
 * - State-stratified comparable sales statistics (never mixing Used & MNH)
 * - Transparent realization % and bulk-floor rule evaluation
 * - Side-by-side auditable [ValuationSuggestion] assembly for the Assisted Value Picker
 */
object ValuationWorkbenchEngine {
    const val DEFAULT_REPLACEMENT_MULTIPLIER: Double = 1.5
    const val DEFAULT_REPLACEMENT_FLOOR: Double = 0.10
    const val DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE: Boolean = true
    const val DEFAULT_REPLACEMENT_CATALOG_PERCENT: Double = 100.0
    const val DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG: Boolean = true
    const val DEFAULT_VALUATION_ROUNDING_STEP: Double = 0.05
    const val DEFAULT_CONDITION_MULTIPLIER: Double = 1.0
    val ALLOWED_ROUNDING_STEPS: List<Double> = listOf(0.01, 0.05, 0.10, 0.25, 0.50, 1.00)
    private val EDITION_YEAR_REGEX = Regex("\\b(19|20)\\d{2}\\b")

    /**
     * Extracts the last 4-digit catalog edition year (`1900..2100`) from [catalogSource], or `null` if undated.
     */
    fun parseCatalogEditionYear(catalogSource: String): Int? =
        EDITION_YEAR_REGEX
            .findAll(catalogSource)
            .mapNotNull { it.value.toIntOrNull()?.takeIf { year -> year in 1900..2100 } }
            .lastOrNull()

    /**
     * Deterministically selects the best [CatalogBaselineModel] from [baselines] for [marketState]:
     * 1. Filters to [marketState] (case-insensitive) when non-blank.
     * 2. Prefers baselines matching any name/code in [preferredCatalogNames] (e.g. country/category default catalog).
     * 3. Within the same publisher tier, prefers the highest edition year (`2026` > `2016` > undated).
     * 4. Tie-breaks by most recent `updatedAt` (descending), then `catalogSource` (ascending).
     */
    fun selectPreferredBaseline(
        baselines: List<CatalogBaselineModel>,
        marketState: String? = null,
        preferredCatalogNames: List<String> = emptyList(),
    ): CatalogBaselineModel? {
        val normalizedState = marketState?.trim()?.lowercase()
        val candidates =
            if (!normalizedState.isNullOrBlank()) {
                baselines.filter { it.marketState.equals(normalizedState, ignoreCase = true) }
            } else {
                baselines
            }
        if (candidates.isEmpty()) return null
        val normalizedPreferred =
            preferredCatalogNames
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .distinct()
        return candidates.minWith(
            compareBy<CatalogBaselineModel> { baseline ->
                if (normalizedPreferred.isEmpty() || matchesPreferredCatalog(baseline.catalogSource, normalizedPreferred)) {
                    0
                } else {
                    1
                }
            }.thenByDescending { parseCatalogEditionYear(it.catalogSource) ?: -1 }
                .thenByDescending { it.updatedAt.orEmpty() }
                .thenBy { it.catalogSource.lowercase() },
        )
    }

    private fun matchesPreferredCatalog(
        catalogSource: String,
        normalizedPreferred: List<String>,
    ): Boolean {
        val source = catalogSource.trim().lowercase()
        return normalizedPreferred.any { pref ->
            source == pref ||
                source.startsWith("$pref ") ||
                source.startsWith("$pref-") ||
                source.startsWith("$pref/")
        }
    }

    /**
     * Rounds [value] to the nearest multiple of [step] (e.g. `0.05`), snapping to 2 decimal places
     * to avoid binary floating-point drift. Falls back to `0.01` if [step] is non-positive.
     */
    fun roundToStep(
        value: Double,
        step: Double = DEFAULT_VALUATION_ROUNDING_STEP,
    ): Double {
        val safeStep = if (step > 0.0) step else 0.01
        val rounded = round(value / safeStep) * safeStep
        return round(rounded * 100.0) / 100.0
    }

    /**
     * Resolves a specimen's replacement / insurance value in [targetCurrency] using the hybrid hierarchy:
     * 1. Explicit per-item [replacementValueOverride] (if set — exact, not step-rounded)
     * 2. Otherwise, the maximum of:
     *    - [catalogReplacementPercent]% of matching state catalog baseline (when [useCatalogBaseline] is `true`
     *      and a baseline exists), rounded to [roundingStep] and clamped to [replacementFloor] when
     *      [applyFloorToCatalogBaseline] is `true`
     *    - Derived from [currentValue]: `max(roundToStep(currentValue * replacementMultiplier, roundingStep), replacementFloor)`
     */
    @Suppress("LongParameterList")
    fun resolveReplacementValue(
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        itemCurrency: String = targetCurrency,
        replacementValueOverride: Double? = null,
        currentValue: Double? = null,
        marketState: String? = null,
        baselines: List<CatalogBaselineModel> = emptyList(),
        replacementMultiplier: Double = DEFAULT_REPLACEMENT_MULTIPLIER,
        replacementFloor: Double = DEFAULT_REPLACEMENT_FLOOR,
        useCatalogBaseline: Boolean = DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        catalogReplacementPercent: Double = DEFAULT_REPLACEMENT_CATALOG_PERCENT,
        applyFloorToCatalogBaseline: Boolean = DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
        roundingStep: Double = DEFAULT_VALUATION_ROUNDING_STEP,
        preferredCatalogNames: List<String> = emptyList(),
        conditionMultiplier: Double = DEFAULT_CONDITION_MULTIPLIER,
    ): ResolvedReplacementValue? {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val normalizedItemCurrency = itemCurrency.trim().uppercase().ifBlank { normalizedTarget }
        val normalizedState = marketState?.trim()?.lowercase()

        if (replacementValueOverride != null && replacementValueOverride >= 0.0) {
            val converted =
                convertCurrency(replacementValueOverride, normalizedItemCurrency, normalizedTarget, ratesToBase)
                    ?: replacementValueOverride
            return ResolvedReplacementValue(
                amount = roundCents(converted),
                currencyCode = normalizedTarget,
                source = ReplacementValueSource.OVERRIDE,
                explanation = "Manual replacement override",
            )
        }

        val safeFloor = roundCents(replacementFloor.coerceAtLeast(0.0))
        val safeConditionMult = conditionMultiplier.coerceAtLeast(0.0)
        val matchingBaseline =
            if (useCatalogBaseline) {
                selectPreferredBaseline(baselines, normalizedState, preferredCatalogNames)
            } else {
                null
            }
        val baselineConverted =
            matchingBaseline?.let {
                convertCurrency(it.catalogValue, it.currencyCode, normalizedTarget, ratesToBase)
            }
        val catalogCandidate =
            if (matchingBaseline != null && baselineConverted != null && baselineConverted >= 0.0) {
                val safePercent = catalogReplacementPercent.coerceAtLeast(0.0)
                val scaled = roundToStep(baselineConverted * (safePercent / 100.0) * safeConditionMult, roundingStep)
                val floorApplied = applyFloorToCatalogBaseline && safeFloor > scaled
                val effective = if (floorApplied) safeFloor else scaled
                val pctLabel =
                    if (safePercent % 1.0 == 0.0) "${safePercent.toLong()}%" else "$safePercent%"
                val condNote = formatConditionMultiplierNote(safeConditionMult)
                val floorNote = if (floorApplied) ", min ${formatMoney(safeFloor, normalizedTarget)}" else ""
                val stateLabel = MarketStates.displayName(matchingBaseline.marketState)
                ResolvedReplacementValue(
                    amount = effective,
                    currencyCode = normalizedTarget,
                    source = ReplacementValueSource.CATALOG_BASELINE,
                    explanation = "$pctLabel of ${matchingBaseline.catalogSource}$condNote ($stateLabel$floorNote)",
                )
            } else {
                null
            }

        val resaleCandidate =
            if (currentValue != null && currentValue >= 0.0) {
                val resaleInTarget =
                    convertCurrency(currentValue, normalizedItemCurrency, normalizedTarget, ratesToBase)
                        ?: currentValue
                val scaled = roundToStep(resaleInTarget * replacementMultiplier, roundingStep)
                val derived = maxOf(scaled, safeFloor)
                ResolvedReplacementValue(
                    amount = derived,
                    currencyCode = normalizedTarget,
                    source = ReplacementValueSource.DERIVED_FROM_RESALE,
                    explanation = "Derived (${replacementMultiplier}x resale, min ${formatMoney(safeFloor, normalizedTarget)})",
                )
            } else {
                null
            }

        return when {
            catalogCandidate != null && resaleCandidate != null ->
                if (resaleCandidate.amount > catalogCandidate.amount) resaleCandidate else catalogCandidate
            catalogCandidate != null -> catalogCandidate
            else -> resaleCandidate
        }
    }

    /**
     * Converts [amount] from [fromCurrency] to [toCurrency] using a map of `currencyCode -> rateToBase`
     * (where `rateToBase` is the value of 1 unit of that currency in the workspace base currency).
     */
    fun convertCurrency(
        amount: Double,
        fromCurrency: String,
        toCurrency: String,
        ratesToBase: Map<String, Double>,
    ): Double? {
        val from = fromCurrency.trim().uppercase()
        val to = toCurrency.trim().uppercase()
        if (from == to) return amount
        val fromRate = ratesToBase[from]?.takeIf { it > 0.0 } ?: return null
        val toRate = ratesToBase[to]?.takeIf { it > 0.0 } ?: return null
        return (amount * fromRate) / toRate
    }

    /**
     * Summarizes [comps] grouped by discrete `marketState` (case-insensitive), normalized into [targetCurrency].
     * Comps marked `isExcluded = true` are counted in `excludedCount` and omitted from statistics.
     */
    fun summarizeCompsByState(
        comps: List<MarketCompModel>,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        roundingStep: Double = DEFAULT_VALUATION_ROUNDING_STEP,
    ): List<StateCompSummary> {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val grouped = comps.groupBy { it.marketState.trim().lowercase() }

        return grouped.entries.mapNotNull { (state, stateComps) ->
            val excludedCount = stateComps.count { it.isExcluded }
            val included = stateComps.filterNot { it.isExcluded }
            val normalizedTotals =
                included.mapNotNull { comp ->
                    convertCurrency(
                        amount = comp.totalPrice,
                        fromCurrency = comp.currencyCode,
                        toCurrency = normalizedTarget,
                        ratesToBase = ratesToBase,
                    )
                }.sorted()

            if (normalizedTotals.isEmpty()) return@mapNotNull null

            val median = computeMedian(normalizedTotals)
            val low = normalizedTotals.first()
            val high = normalizedTotals.last()
            val latestDate = included.map { it.saleDate }.maxOrNull()
            val pinned = included.firstOrNull { it.isPinned }

            StateCompSummary(
                marketState = state,
                includedCount = normalizedTotals.size,
                excludedCount = excludedCount,
                median = roundToStep(median, roundingStep),
                low = roundCents(low),
                high = roundCents(high),
                currencyCode = normalizedTarget,
                latestSaleDate = latestDate,
                pinnedComp = pinned,
            )
        }.sortedBy { it.marketState }
    }

    /**
     * Resolves the catalog baseline for a specific [rule], honoring optional cross-state derivation
     * ([ValuationRuleModel.sourceBaselineState]) and catalog publisher filter ([ValuationRuleModel.catalogSourceFilter]).
     */
    fun resolveBaselineForRule(
        rule: ValuationRuleModel,
        baselines: List<CatalogBaselineModel>,
        itemMarketState: String?,
        preferredCatalogNames: List<String> = emptyList(),
    ): CatalogBaselineModel? {
        val targetState =
            rule.sourceBaselineState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                ?: itemMarketState?.trim()?.lowercase()
        val sourceFilter = rule.catalogSourceFilter?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val filteredBaselines =
            if (sourceFilter != null) {
                baselines.filter { matchesPreferredCatalog(it.catalogSource, listOf(sourceFilter)) }
            } else {
                baselines
            }
        return selectPreferredBaseline(filteredBaselines, targetState, preferredCatalogNames)
    }

    /**
     * Selects the highest-priority matching [ValuationRuleModel] for an item context.
     */
    @Suppress("LongParameterList")
    fun findMatchingRule(
        rules: List<ValuationRuleModel>,
        categoryId: String?,
        countryId: String?,
        issueYear: Int?,
        marketState: String?,
        catalogValueInTarget: Double?,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        baselines: List<CatalogBaselineModel> = emptyList(),
        preferredCatalogNames: List<String> = emptyList(),
    ): ValuationRuleModel? {
        val normalizedState = marketState?.trim()?.lowercase()
        return rules
            .sortedByDescending { it.priority }
            .firstOrNull { rule ->
                val hasCatalogFilter = !rule.catalogSourceFilter.isNullOrBlank()
                val effectiveCatalogValue =
                    if (baselines.isNotEmpty()) {
                        val ruleBaseline = resolveBaselineForRule(rule, baselines, normalizedState, preferredCatalogNames)
                        if (hasCatalogFilter && ruleBaseline == null) {
                            return@firstOrNull false
                        }
                        ruleBaseline?.let {
                            convertCurrency(it.catalogValue, it.currencyCode, targetCurrency, ratesToBase)
                        }
                    } else {
                        if (hasCatalogFilter) return@firstOrNull false
                        catalogValueInTarget
                    }
                matchesScope(
                    rule = rule,
                    categoryId = categoryId,
                    countryId = countryId,
                    issueYear = issueYear,
                    marketState = normalizedState,
                    catalogValueInTarget = effectiveCatalogValue,
                    targetCurrency = targetCurrency,
                    ratesToBase = ratesToBase,
                )
            }
    }

    /**
     * Evaluates a single [ValuationRuleModel] against an optional [baseline], returning a transparent
     * [ValuationSuggestion] in [targetCurrency] if applicable.
     */
    @Suppress("LongParameterList")
    fun evaluateRule(
        rule: ValuationRuleModel,
        baseline: CatalogBaselineModel?,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        roundingStep: Double = DEFAULT_VALUATION_ROUNDING_STEP,
        conditionMultiplier: Double = DEFAULT_CONDITION_MULTIPLIER,
    ): ValuationSuggestion? {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        return when (rule.ruleType) {
            ValuationRuleType.CATALOG_PERCENTAGE -> {
                val base = baseline ?: return null
                val mult = rule.multiplier?.takeIf { it >= 0.0 } ?: return null
                val convertedBaseline =
                    convertCurrency(base.catalogValue, base.currencyCode, normalizedTarget, ratesToBase)
                        ?: return null
                val safeConditionMult = conditionMultiplier.coerceAtLeast(0.0)
                val computed = roundToStep(convertedBaseline * mult * safeConditionMult, roundingStep)
                val pct = round(mult * 100.0).toInt()
                val condNote = formatConditionMultiplierNote(safeConditionMult)
                ValuationSuggestion(
                    basis = ValuationBasis.CATALOG_RULE,
                    label = "${rule.name} ($pct% of ${base.catalogSource}$condNote)",
                    amount = computed,
                    currencyCode = normalizedTarget,
                    explanation = "$pct% × ${formatMoney(
                        convertedBaseline,
                        normalizedTarget,
                    )}$condNote (${MarketStates.displayName(base.marketState)})",
                )
            }
            ValuationRuleType.BULK_FLOOR -> {
                val floor = rule.fixedFloorValue?.takeIf { it >= 0.0 } ?: return null
                val convertedFloor =
                    convertCurrency(floor, rule.currencyCode, normalizedTarget, ratesToBase)
                        ?: return null
                ValuationSuggestion(
                    basis = ValuationBasis.BULK_FLOOR,
                    label = "${rule.name} (Bulk Floor)",
                    amount = roundCents(convertedFloor),
                    currencyCode = normalizedTarget,
                    explanation = "Fixed bulk floor rule (${rule.name})",
                )
            }
        }
    }

    /**
     * Assembles all transparent valuation signals side-by-side for the Inventory Assisted Value Picker.
     */
    @Suppress("LongParameterList", "LongMethod")
    fun buildSuggestions(
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        marketState: String?,
        categoryId: String?,
        countryId: String?,
        issueYear: Int?,
        purchasePrice: Double? = null,
        faceValueNum: Double? = null,
        faceValueCurrency: String? = null,
        metalSpec: PreciousMetalSpec? = null,
        spotRates: List<MetalSpotRateModel> = emptyList(),
        comps: List<MarketCompModel> = emptyList(),
        baselines: List<CatalogBaselineModel> = emptyList(),
        rules: List<ValuationRuleModel> = emptyList(),
        roundingStep: Double = DEFAULT_VALUATION_ROUNDING_STEP,
        preferredCatalogNames: List<String> = emptyList(),
        conditionMultiplier: Double = DEFAULT_CONDITION_MULTIPLIER,
    ): List<ValuationSuggestion> {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val normalizedState = marketState?.trim()?.lowercase()
        val suggestions = mutableListOf<ValuationSuggestion>()

        // 1. Logged Comps (matching state first, otherwise all available states)
        val summaries = summarizeCompsByState(comps, normalizedTarget, ratesToBase, roundingStep)
        val stateSummary =
            if (!normalizedState.isNullOrBlank()) {
                summaries.firstOrNull { it.marketState == normalizedState }
            } else {
                summaries.firstOrNull()
            }
        if (stateSummary != null) {
            val stateLabel = MarketStates.displayName(stateSummary.marketState)
            val dateHint = stateSummary.latestSaleDate?.let { ", latest $it" }.orEmpty()
            suggestions.add(
                ValuationSuggestion(
                    basis = ValuationBasis.COMPS_MEDIAN,
                    label = "Comparable Sales ($stateLabel)",
                    amount = stateSummary.median,
                    currencyCode = normalizedTarget,
                    explanation = "Median of ${stateSummary.includedCount} sale(s) (${formatMoney(
                        stateSummary.low,
                        normalizedTarget,
                    )}–${formatMoney(stateSummary.high, normalizedTarget)}$dateHint)",
                ),
            )
            stateSummary.pinnedComp?.let { pinned ->
                val pinnedTotal =
                    convertCurrency(pinned.totalPrice, pinned.currencyCode, normalizedTarget, ratesToBase)
                if (pinnedTotal != null) {
                    suggestions.add(
                        ValuationSuggestion(
                            basis = ValuationBasis.COMPS_MEDIAN,
                            label = "Pinned Sale (${pinned.sourceName})",
                            amount = roundCents(pinnedTotal),
                            currencyCode = normalizedTarget,
                            explanation = "${pinned.saleDate} • ${pinned.gradeLabel ?: stateLabel}",
                        ),
                    )
                }
            }
        }

        // 2. State-Based Catalog Baseline + Realization / Bulk-Floor Rule
        val matchingBaseline = selectPreferredBaseline(baselines, normalizedState, preferredCatalogNames)
        val baselineInTarget =
            matchingBaseline?.let {
                convertCurrency(it.catalogValue, it.currencyCode, normalizedTarget, ratesToBase)
            }
        val matchedRule =
            findMatchingRule(
                rules = rules,
                categoryId = categoryId,
                countryId = countryId,
                issueYear = issueYear,
                marketState = normalizedState ?: matchingBaseline?.marketState,
                catalogValueInTarget = baselineInTarget,
                targetCurrency = normalizedTarget,
                ratesToBase = ratesToBase,
                baselines = baselines,
                preferredCatalogNames = preferredCatalogNames,
            )
        if (matchedRule != null) {
            val ruleBaseline = resolveBaselineForRule(matchedRule, baselines, normalizedState, preferredCatalogNames)
            evaluateRule(
                matchedRule,
                ruleBaseline,
                normalizedTarget,
                ratesToBase,
                roundingStep,
                conditionMultiplier,
            )?.let {
                suggestions.add(it)
            }
        } else if (matchingBaseline != null && baselineInTarget != null) {
            val safeConditionMult = conditionMultiplier.coerceAtLeast(0.0)
            val condNote = formatConditionMultiplierNote(safeConditionMult)
            val baselineAmount =
                if (safeConditionMult == DEFAULT_CONDITION_MULTIPLIER) {
                    roundCents(baselineInTarget)
                } else {
                    roundToStep(baselineInTarget * safeConditionMult, roundingStep)
                }
            suggestions.add(
                ValuationSuggestion(
                    basis = ValuationBasis.CATALOG_RULE,
                    label = "Catalog Baseline (${matchingBaseline.catalogSource}$condNote)",
                    amount = baselineAmount,
                    currencyCode = normalizedTarget,
                    explanation = "100% of ${matchingBaseline.catalogSource}$condNote (${MarketStates.displayName(
                        matchingBaseline.marketState,
                    )})",
                ),
            )
        }

        // 3. Precious Metal Melt Floor
        if (metalSpec != null) {
            val spot = spotRates.firstOrNull { it.metalCode.equals(metalSpec.metalCode, ignoreCase = true) }
            if (spot != null) {
                val melt = MeltValueCalculator.calculateMeltValue(metalSpec, spot, normalizedTarget, ratesToBase)
                if (melt != null && melt > 0.0) {
                    val ozRounded = round(metalSpec.fineTroyOz * 10000.0) / 10000.0
                    suggestions.add(
                        ValuationSuggestion(
                            basis = ValuationBasis.MELT_FLOOR,
                            label = "Melt Value Floor (${metalSpec.metalCode})",
                            amount = roundToStep(melt, roundingStep),
                            currencyCode = normalizedTarget,
                            explanation = "$ozRounded oz fine ${metalSpec.metalCode} @ ${formatMoney(
                                spot.pricePerTroyOz,
                                spot.currencyCode,
                            )}/oz",
                        ),
                    )
                }
            }
        }

        // 4. Face Value Floor
        if (faceValueNum != null && faceValueNum > 0.0 && !faceValueCurrency.isNullOrBlank()) {
            val faceConverted = convertCurrency(faceValueNum, faceValueCurrency, normalizedTarget, ratesToBase)
            if (faceConverted != null && faceConverted > 0.0) {
                suggestions.add(
                    ValuationSuggestion(
                        basis = ValuationBasis.FACE_VALUE,
                        label = "Face Value Floor",
                        amount = roundCents(faceConverted),
                        currencyCode = normalizedTarget,
                        explanation = "Face value (${formatMoney(faceValueNum, faceValueCurrency)})",
                    ),
                )
            }
        }

        // 5. Cost Basis Reference
        if (purchasePrice != null && purchasePrice > 0.0) {
            suggestions.add(
                ValuationSuggestion(
                    basis = ValuationBasis.PURCHASE_PRICE,
                    label = "Cost Basis (Purchase Price)",
                    amount = roundCents(purchasePrice),
                    currencyCode = normalizedTarget,
                    explanation = "Recorded acquisition cost",
                ),
            )
        }

        return suggestions
    }

    /**
     * Maps a specimen's condition code/description to a canonical discrete market state when possible.
     */
    fun inferMarketStateFromCondition(conditionCode: String?): String? {
        if (conditionCode.isNullOrBlank()) return null
        val lower = conditionCode.trim().lowercase()
        return when {
            lower in setOf("mnh", "um", "u/m", "mint never hinged", "mint unhinged", "n.h.") -> "mint_unhinged"
            lower in setOf("mh", "mlh", "vlh", "mint hinged", "mint lightly hinged", "mint") -> "mint_hinged"
            lower in setOf("mng", "mint no gum", "ng") -> "mint_no_gum"
            lower == "cto" -> "cto"
            lower.contains("cover") || lower == "fdc" -> "on_cover"
            lower.contains("used") || lower in setOf("u", "fu", "vfu", "gu") -> "used"
            lower.startsWith("pcgs") || lower.startsWith("ngc") || lower.startsWith("pmg") -> "graded_ms_pf"
            lower in setOf("unc", "bu", "ms", "pf", "proof") -> "unc_raw"
            lower in setOf("xf", "ef", "au") -> "xf_au"
            lower in setOf("f", "vf", "fine", "very fine") -> "f_vf"
            lower in setOf("p", "g", "vg", "poor", "good", "very good") -> "g_vg"
            else -> null
        }
    }

    private fun matchesScope(
        rule: ValuationRuleModel,
        categoryId: String?,
        countryId: String?,
        issueYear: Int?,
        marketState: String?,
        catalogValueInTarget: Double?,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
    ): Boolean {
        if (rule.categoryId != null && rule.categoryId != categoryId) return false
        if (rule.countryId != null && rule.countryId != countryId) return false
        if (rule.yearFrom != null && (issueYear == null || issueYear < rule.yearFrom)) return false
        if (rule.yearTo != null && (issueYear == null || issueYear > rule.yearTo)) return false
        if (!rule.marketState.isNullOrBlank() && !rule.marketState.equals(marketState, ignoreCase = true)) return false

        if (rule.ruleType == ValuationRuleType.CATALOG_PERCENTAGE && catalogValueInTarget == null) {
            return false
        }

        if (rule.maxCatalogThreshold != null) {
            val catVal = catalogValueInTarget ?: return false
            val thresholdInTarget =
                convertCurrency(rule.maxCatalogThreshold, rule.currencyCode, targetCurrency, ratesToBase)
                    ?: return false
            if (catVal > thresholdInTarget) return false
        }
        return true
    }

    internal fun computeMedian(sortedValues: List<Double>): Double {
        require(sortedValues.isNotEmpty())
        val mid = sortedValues.size / 2
        return if (sortedValues.size % 2 == 1) {
            sortedValues[mid]
        } else {
            (sortedValues[mid - 1] + sortedValues[mid]) / 2.0
        }
    }

    private fun formatConditionMultiplierNote(conditionMultiplier: Double): String {
        if (kotlin.math.abs(conditionMultiplier - DEFAULT_CONDITION_MULTIPLIER) < 0.0001) return ""
        val formatted =
            if (conditionMultiplier % 1.0 == 0.0) {
                conditionMultiplier.toLong().toString()
            } else {
                conditionMultiplier.toString()
            }
        return " × ${formatted}x condition"
    }

    private fun roundCents(value: Double): Double = round(value * 100.0) / 100.0

    private fun formatMoney(
        value: Double,
        currency: String,
    ): String {
        val cents = round(value * 100.0).toLong()
        val whole = cents / 100
        val frac = kotlin.math.abs(cents % 100).toString().padStart(2, '0')
        return "$currency $whole.$frac"
    }
}

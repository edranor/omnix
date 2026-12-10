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
    const val DEFAULT_COMP_RECENCY_DAYS: Int = ValuationTriageEngine.DEFAULT_COMP_RECENCY_DAYS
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
        unitsPerSpecimen: Int = 1,
        formatMultiplier: Double = 1.0,
        crossStateFallback: CrossStateBaselineFallback? = null,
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
        val safeUnits = unitsPerSpecimen.coerceAtLeast(1)
        val safeFormatMult = formatMultiplier.coerceAtLeast(0.0)
        val formatFactor = safeUnits * safeFormatMult
        val directBaseline =
            if (useCatalogBaseline) {
                selectPreferredBaseline(baselines, normalizedState, preferredCatalogNames)
            } else {
                null
            }
        val usedCrossStateFallback = directBaseline == null && useCatalogBaseline && crossStateFallback != null
        val matchingBaseline = directBaseline ?: if (useCatalogBaseline) crossStateFallback?.baseline else null
        val crossStateScale =
            if (usedCrossStateFallback) {
                crossStateFallback.scaleFactor.coerceAtLeast(0.0)
            } else {
                1.0
            }
        val baselineConverted =
            matchingBaseline?.let {
                convertCurrency(it.catalogValue, it.currencyCode, normalizedTarget, ratesToBase)
            }
        val catalogCandidate =
            if (matchingBaseline != null && baselineConverted != null && baselineConverted >= 0.0) {
                val safePercent = catalogReplacementPercent.coerceAtLeast(0.0)
                val effectivePercent = safePercent * crossStateScale
                val scaled =
                    roundToStep(
                        baselineConverted * (effectivePercent / 100.0) * safeConditionMult * formatFactor,
                        roundingStep,
                    )
                val floorApplied = applyFloorToCatalogBaseline && safeFloor > scaled
                val effective = if (floorApplied) safeFloor else scaled
                val roundedPct = round(effectivePercent * 10.0) / 10.0
                val pctLabel =
                    if (roundedPct % 1.0 == 0.0) "${roundedPct.toLong()}%" else "$roundedPct%"
                val condNote = formatConditionMultiplierNote(safeConditionMult)
                val formatNote = formatMultipleNote(safeUnits, safeFormatMult)
                val floorNote = if (floorApplied) ", min ${formatMoney(safeFloor, normalizedTarget)}" else ""
                val stateLabel = MarketStates.displayName(matchingBaseline.marketState)
                val stateQualifier = if (usedCrossStateFallback) "$stateLabel fallback" else stateLabel
                ResolvedReplacementValue(
                    amount = effective,
                    currencyCode = normalizedTarget,
                    source = ReplacementValueSource.CATALOG_BASELINE,
                    explanation = "$pctLabel of ${matchingBaseline.catalogSource}$condNote$formatNote ($stateQualifier$floorNote)",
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
     *
     * When [todayIso] is provided, comps within the trailing [recencyDaysThreshold] days (default 730 / 24 months)
     * are prioritized for the median/range. If all included comps are older than the threshold, the median falls
     * back to the full set and [StateCompSummary.isStale] is marked `true`.
     */
    @Suppress("LongParameterList")
    fun summarizeCompsByState(
        comps: List<MarketCompModel>,
        targetCurrency: String,
        ratesToBase: Map<String, Double>,
        roundingStep: Double = DEFAULT_VALUATION_ROUNDING_STEP,
        todayIso: String? = null,
        recencyDaysThreshold: Int = DEFAULT_COMP_RECENCY_DAYS,
    ): List<StateCompSummary> {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val todayDays = todayIso?.take(10)?.let { ValuationTriageEngine.parseIsoDateToEpochDays(it) }
        val grouped = comps.groupBy { it.marketState.trim().lowercase() }

        return grouped.entries.mapNotNull { (state, stateComps) ->
            val excludedCount = stateComps.count { it.isExcluded }
            val included = stateComps.filterNot { it.isExcluded }
            val convertibleAll =
                included.mapNotNull { comp ->
                    convertCurrency(
                        amount = comp.totalPrice,
                        fromCurrency = comp.currencyCode,
                        toCurrency = normalizedTarget,
                        ratesToBase = ratesToBase,
                    )?.let { comp to it }
                }
            if (convertibleAll.isEmpty()) return@mapNotNull null

            val convertibleRecent =
                if (todayDays != null) {
                    convertibleAll.filter { (comp, _) ->
                        val saleDays = comp.saleDate.take(10).let { ValuationTriageEngine.parseIsoDateToEpochDays(it) }
                        saleDays == null || (todayDays - saleDays) <= recencyDaysThreshold
                    }
                } else {
                    convertibleAll
                }
            val isStale = todayDays != null && convertibleRecent.isEmpty()
            val statsPool = convertibleRecent.ifEmpty { convertibleAll }
            val normalizedTotals = statsPool.map { it.second }.sorted()

            val median = computeMedian(normalizedTotals)
            val low = normalizedTotals.first()
            val high = normalizedTotals.last()
            val latestDate = included.map { it.saleDate }.maxOrNull()
            val pinned = included.firstOrNull { it.isPinned }

            StateCompSummary(
                marketState = state,
                includedCount = convertibleAll.size,
                excludedCount = excludedCount,
                median = roundToStep(median, roundingStep),
                low = roundCents(low),
                high = roundCents(high),
                currencyCode = normalizedTarget,
                latestSaleDate = latestDate,
                pinnedComp = pinned,
                recentCount = convertibleRecent.size,
                isStale = isStale,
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
        unitsPerSpecimen: Int = 1,
        formatMultiplier: Double = 1.0,
    ): ValuationSuggestion? {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val safeUnits = unitsPerSpecimen.coerceAtLeast(1)
        val safeFormatMult = formatMultiplier.coerceAtLeast(0.0)
        val formatFactor = safeUnits * safeFormatMult
        val formatNote = formatMultipleNote(safeUnits, safeFormatMult)
        return when (rule.ruleType) {
            ValuationRuleType.CATALOG_PERCENTAGE -> {
                val base = baseline ?: return null
                val mult = rule.multiplier?.takeIf { it >= 0.0 } ?: return null
                val convertedBaseline =
                    convertCurrency(base.catalogValue, base.currencyCode, normalizedTarget, ratesToBase)
                        ?: return null
                val safeConditionMult = conditionMultiplier.coerceAtLeast(0.0)
                val computed = roundToStep(convertedBaseline * mult * safeConditionMult * formatFactor, roundingStep)
                val pct = round(mult * 100.0).toInt()
                val condNote = formatConditionMultiplierNote(safeConditionMult)
                ValuationSuggestion(
                    basis = ValuationBasis.CATALOG_RULE,
                    label = "${rule.name} ($pct% of ${base.catalogSource}$condNote$formatNote)",
                    amount = computed,
                    currencyCode = normalizedTarget,
                    explanation = "$pct% × ${formatMoney(
                        convertedBaseline,
                        normalizedTarget,
                    )}$condNote$formatNote (${MarketStates.displayName(base.marketState)})",
                )
            }
            ValuationRuleType.BULK_FLOOR -> {
                val floor = rule.fixedFloorValue?.takeIf { it >= 0.0 } ?: return null
                val convertedFloor =
                    convertCurrency(floor, rule.currencyCode, normalizedTarget, ratesToBase)
                        ?: return null
                val computed =
                    if (formatFactor == 1.0) {
                        roundCents(convertedFloor)
                    } else {
                        roundToStep(convertedFloor * formatFactor, roundingStep)
                    }
                ValuationSuggestion(
                    basis = ValuationBasis.BULK_FLOOR,
                    label = "${rule.name} (Bulk Floor$formatNote)",
                    amount = computed,
                    currencyCode = normalizedTarget,
                    explanation = "Fixed bulk floor rule (${rule.name})$formatNote",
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
        todayIso: String? = null,
        recencyDaysThreshold: Int = DEFAULT_COMP_RECENCY_DAYS,
        unitsPerSpecimen: Int = 1,
        formatMultiplier: Double = 1.0,
        certService: String? = null,
        certGrade: String? = null,
        faceValueText: String? = null,
        denominationName: String? = null,
        itemDetails: Map<String, String> = emptyMap(),
    ): List<ValuationSuggestion> {
        val normalizedTarget = targetCurrency.trim().uppercase().ifBlank { "USD" }
        val normalizedState = marketState?.trim()?.lowercase()
        val safeUnits = unitsPerSpecimen.coerceAtLeast(1)
        val safeFormatMult = formatMultiplier.coerceAtLeast(0.0)
        val formatFactor = safeUnits * safeFormatMult
        val formatNote = formatMultipleNote(safeUnits, safeFormatMult)
        val suggestions = mutableListOf<ValuationSuggestion>()

        // 0. Certified / Slabbed Grade-Matched Comps (highest specificity when certGrade is set)
        buildCertifiedGradeCompSuggestion(
            comps = comps,
            normalizedState = normalizedState,
            certService = certService,
            certGrade = certGrade,
            normalizedTarget = normalizedTarget,
            ratesToBase = ratesToBase,
            roundingStep = roundingStep,
            todayIso = todayIso,
            recencyDaysThreshold = recencyDaysThreshold,
            formatFactor = formatFactor,
            formatNote = formatNote,
        )?.let(suggestions::add)

        // 1. Logged Comps (matching state first, otherwise all available states)
        val summaries =
            summarizeCompsByState(
                comps = comps,
                targetCurrency = normalizedTarget,
                ratesToBase = ratesToBase,
                roundingStep = roundingStep,
                todayIso = todayIso,
                recencyDaysThreshold = recencyDaysThreshold,
            )
        val stateSummary =
            if (!normalizedState.isNullOrBlank()) {
                summaries.firstOrNull { it.marketState == normalizedState }
            } else {
                summaries.firstOrNull()
            }
        if (stateSummary != null) {
            val stateLabel = MarketStates.displayName(stateSummary.marketState)
            val compAmount =
                if (formatFactor == 1.0) stateSummary.median else roundToStep(stateSummary.median * formatFactor, roundingStep)
            suggestions.add(
                ValuationSuggestion(
                    basis = ValuationBasis.COMPS_MEDIAN,
                    label = "Comparable Sales ($stateLabel$formatNote)",
                    amount = compAmount,
                    currencyCode = normalizedTarget,
                    explanation = "${formatCompSummaryExplanation(stateSummary, normalizedTarget)}$formatNote",
                    isStale = stateSummary.isStale,
                ),
            )
            stateSummary.pinnedComp?.let { pinned ->
                buildPinnedCompSuggestion(
                    pinned = pinned,
                    stateLabel = stateLabel,
                    normalizedTarget = normalizedTarget,
                    ratesToBase = ratesToBase,
                    roundingStep = roundingStep,
                    formatFactor = formatFactor,
                    formatNote = formatNote,
                )?.let(suggestions::add)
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
                safeUnits,
                safeFormatMult,
            )?.let {
                suggestions.add(it)
            }
        } else if (matchingBaseline != null && baselineInTarget != null) {
            val safeConditionMult = conditionMultiplier.coerceAtLeast(0.0)
            val condNote = formatConditionMultiplierNote(safeConditionMult)
            val baselineAmount =
                if (safeConditionMult == DEFAULT_CONDITION_MULTIPLIER && formatFactor == 1.0) {
                    roundCents(baselineInTarget)
                } else {
                    roundToStep(baselineInTarget * safeConditionMult * formatFactor, roundingStep)
                }
            suggestions.add(
                ValuationSuggestion(
                    basis = ValuationBasis.CATALOG_RULE,
                    label = "Catalog Baseline (${matchingBaseline.catalogSource}$condNote$formatNote)",
                    amount = baselineAmount,
                    currencyCode = normalizedTarget,
                    explanation = "100% of ${matchingBaseline.catalogSource}$condNote$formatNote (${MarketStates.displayName(
                        matchingBaseline.marketState,
                    )})",
                ),
            )
        }

        // 3. Precious Metal Melt Floor
        buildMeltFloorSuggestion(
            metalSpec = metalSpec,
            spotRates = spotRates,
            normalizedTarget = normalizedTarget,
            ratesToBase = ratesToBase,
            roundingStep = roundingStep,
            safeUnits = safeUnits,
        )?.let(suggestions::add)

        // 4. Face Value Floor (suppressed for demonetized, pre-decimal, or used/cancelled postage)
        buildFaceValueFloorSuggestion(
            faceValueNum = faceValueNum,
            faceValueCurrency = faceValueCurrency,
            faceValueText = faceValueText,
            denominationName = denominationName,
            issueYear = issueYear,
            normalizedState = normalizedState,
            itemDetails = itemDetails,
            normalizedTarget = normalizedTarget,
            ratesToBase = ratesToBase,
            safeUnits = safeUnits,
        )?.let(suggestions::add)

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

    @Suppress("LongParameterList")
    private fun buildFaceValueFloorSuggestion(
        faceValueNum: Double?,
        faceValueCurrency: String?,
        faceValueText: String?,
        denominationName: String?,
        issueYear: Int?,
        normalizedState: String?,
        itemDetails: Map<String, String>,
        normalizedTarget: String,
        ratesToBase: Map<String, Double>,
        safeUnits: Int,
    ): ValuationSuggestion? {
        if (faceValueNum == null || faceValueNum <= 0.0 || faceValueCurrency.isNullOrBlank()) return null
        val validity =
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = faceValueCurrency,
                faceValueText = faceValueText,
                denominationName = denominationName,
                issueYear = issueYear,
                marketState = normalizedState,
                itemDetails = itemDetails,
            )
        if (!validity.isValid) return null
        val faceConverted = convertCurrency(faceValueNum, faceValueCurrency, normalizedTarget, ratesToBase) ?: return null
        if (faceConverted <= 0.0) return null
        val faceUnitsNote = if (safeUnits > 1) " × $safeUnits units" else ""
        return ValuationSuggestion(
            basis = ValuationBasis.FACE_VALUE,
            label = "Face Value Floor$faceUnitsNote",
            amount = roundCents(faceConverted * safeUnits),
            currencyCode = normalizedTarget,
            explanation = "Face value (${formatMoney(faceValueNum, faceValueCurrency)})$faceUnitsNote",
        )
    }

    /** Resolves a specimen's canonical discrete market state (delegates to [MarketStateResolver]). */
    fun resolveMarketState(
        explicitMarketState: String? = null,
        conditionCode: String? = null,
        conditionDescription: String? = null,
        certService: String? = null,
        certGrade: String? = null,
    ): String? =
        MarketStateResolver.resolveMarketState(
            explicitMarketState = explicitMarketState,
            conditionCode = conditionCode,
            conditionDescription = conditionDescription,
            certService = certService,
            certGrade = certGrade,
        )

    /** Returns `true` when [certService] matches a recognized third-party slab grading service. */
    fun isSlabGradingService(certService: String?): Boolean = MarketStateResolver.isSlabGradingService(certService)

    /** Returns `true` when a logged comp's [compGradeLabel] matches a specimen's [certGrade]. */
    fun matchesCertifiedGrade(
        compGradeLabel: String?,
        certGrade: String,
        certService: String? = null,
    ): Boolean = MarketStateResolver.matchesCertifiedGrade(compGradeLabel, certGrade, certService)

    /** Maps a specimen's condition code/description to a canonical discrete market state when possible. */
    fun inferMarketStateFromCondition(
        conditionCode: String?,
        conditionDescription: String? = null,
    ): String? = MarketStateResolver.inferMarketStateFromCondition(conditionCode, conditionDescription)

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

    private fun formatMultipleNote(
        unitsPerSpecimen: Int,
        formatMultiplier: Double,
    ): String {
        val unitsPart = if (unitsPerSpecimen > 1) " × $unitsPerSpecimen units" else ""
        val multPart =
            if (kotlin.math.abs(formatMultiplier - 1.0) >= 0.0001) {
                val formatted =
                    if (formatMultiplier % 1.0 == 0.0) formatMultiplier.toLong().toString() else formatMultiplier.toString()
                " × ${formatted}x format"
            } else {
                ""
            }
        return "$unitsPart$multPart"
    }

    @Suppress("LongParameterList")
    private fun buildCertifiedGradeCompSuggestion(
        comps: List<MarketCompModel>,
        normalizedState: String?,
        certService: String?,
        certGrade: String?,
        normalizedTarget: String,
        ratesToBase: Map<String, Double>,
        roundingStep: Double,
        todayIso: String?,
        recencyDaysThreshold: Int,
        formatFactor: Double,
        formatNote: String,
    ): ValuationSuggestion? {
        val cleanGrade = certGrade?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val matchedComps =
            comps.filter { comp ->
                !comp.isExcluded &&
                    (normalizedState.isNullOrBlank() || comp.marketState.equals(normalizedState, ignoreCase = true)) &&
                    matchesCertifiedGrade(comp.gradeLabel, cleanGrade, certService)
            }
        if (matchedComps.isEmpty()) return null

        val summary =
            summarizeCompsByState(
                comps = matchedComps,
                targetCurrency = normalizedTarget,
                ratesToBase = ratesToBase,
                roundingStep = roundingStep,
                todayIso = todayIso,
                recencyDaysThreshold = recencyDaysThreshold,
            ).firstOrNull() ?: return null

        val certDisplay = listOfNotNull(certService?.trim()?.takeIf { it.isNotEmpty() }, cleanGrade).joinToString(" ")
        val amount = if (formatFactor == 1.0) summary.median else roundToStep(summary.median * formatFactor, roundingStep)
        return ValuationSuggestion(
            basis = ValuationBasis.COMPS_MEDIAN,
            label = "Certified Comps ($certDisplay$formatNote)",
            amount = amount,
            currencyCode = normalizedTarget,
            explanation = "${formatCompSummaryExplanation(summary, normalizedTarget, qualifier = certDisplay)}$formatNote",
            isStale = summary.isStale,
        )
    }

    private fun formatCompSummaryExplanation(
        summary: StateCompSummary,
        normalizedTarget: String,
        qualifier: String = "",
    ): String {
        val qualPrefix = if (qualifier.isNotBlank()) "$qualifier " else ""
        val dateHint = summary.latestSaleDate?.let { ", latest $it" }.orEmpty()
        val rangeStr = "${formatMoney(summary.low, normalizedTarget)}–${formatMoney(summary.high, normalizedTarget)}"
        val countDesc =
            when {
                summary.isStale -> "Stale (>24m) • Median of ${summary.includedCount} older ${qualPrefix}sale(s)"
                summary.recentCount < summary.includedCount ->
                    "Median of ${summary.recentCount} recent ${qualPrefix}sale(s) (${summary.includedCount} total)"
                else -> "Median of ${summary.includedCount} ${qualPrefix}sale(s)"
            }
        return "$countDesc ($rangeStr$dateHint)"
    }

    @Suppress("LongParameterList")
    private fun buildMeltFloorSuggestion(
        metalSpec: PreciousMetalSpec?,
        spotRates: List<MetalSpotRateModel>,
        normalizedTarget: String,
        ratesToBase: Map<String, Double>,
        roundingStep: Double,
        safeUnits: Int,
    ): ValuationSuggestion? {
        val spec = metalSpec ?: return null
        val spot = spotRates.firstOrNull { it.metalCode.equals(spec.metalCode, ignoreCase = true) } ?: return null
        val melt = MeltValueCalculator.calculateMeltValue(spec, spot, normalizedTarget, ratesToBase) ?: return null
        if (melt <= 0.0) return null
        val ozRounded = round(spec.fineTroyOz * 10000.0) / 10000.0
        val meltUnitsNote = if (safeUnits > 1) " × $safeUnits units" else ""
        return ValuationSuggestion(
            basis = ValuationBasis.MELT_FLOOR,
            label = "Melt Value Floor (${spec.metalCode}$meltUnitsNote)",
            amount = roundToStep(melt * safeUnits, roundingStep),
            currencyCode = normalizedTarget,
            explanation = "$ozRounded oz fine ${spec.metalCode} @ ${formatMoney(
                spot.pricePerTroyOz,
                spot.currencyCode,
            )}/oz$meltUnitsNote",
        )
    }

    @Suppress("LongParameterList")
    private fun buildPinnedCompSuggestion(
        pinned: MarketCompModel,
        stateLabel: String,
        normalizedTarget: String,
        ratesToBase: Map<String, Double>,
        roundingStep: Double,
        formatFactor: Double,
        formatNote: String,
    ): ValuationSuggestion? {
        val pinnedTotal = convertCurrency(pinned.totalPrice, pinned.currencyCode, normalizedTarget, ratesToBase) ?: return null
        val pinnedAmount =
            if (formatFactor == 1.0) roundCents(pinnedTotal) else roundToStep(pinnedTotal * formatFactor, roundingStep)
        return ValuationSuggestion(
            basis = ValuationBasis.COMPS_MEDIAN,
            label = "Pinned Sale (${pinned.sourceName}$formatNote)",
            amount = pinnedAmount,
            currencyCode = normalizedTarget,
            explanation = "${pinned.saleDate} • ${pinned.gradeLabel ?: stateLabel}$formatNote",
        )
    }

    private fun roundCents(value: Double): Double = round(value * 100.0) / 100.0

    internal fun formatMoney(
        value: Double,
        currency: String,
    ): String {
        val cents = round(value * 100.0).toLong()
        val sign = if (cents < 0L) "-" else ""
        val absCents = kotlin.math.abs(cents)
        val whole = absCents / 100
        val frac = (absCents % 100).toString().padStart(2, '0')
        return "$sign$currency $whole.$frac"
    }
}

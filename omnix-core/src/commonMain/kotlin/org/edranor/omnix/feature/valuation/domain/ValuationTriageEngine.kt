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

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import kotlin.math.abs

/**
 * 80/20 Triage bucket identifying where collector valuation review has the highest impact.
 */
enum class TriageCategory(val displayLabel: String) {
    HIGH_VALUE_UNVALUED("High-Value Unvalued"),
    BELOW_MELT("Below Melt Floor"),
    LOW_CONFIDENCE("Low Confidence"),
    STALE_REVIEW("Stale Review"),
    BULK_CANDIDATE("Bulk Floor Candidates"),
}

/**
 * A single inventory specimen surfaced in the 80/20 Valuation Triage Queue.
 */
data class TriageItem(
    val category: TriageCategory,
    val inventoryItemId: String,
    val referenceItemId: String,
    val title: String,
    val catalogCode: String?,
    val conditionCode: String?,
    val currencyCode: String,
    val purchasePrice: Double?,
    val currentValue: Double?,
    val suggestedFloorValue: Double?,
    val reason: String,
)

/**
 * Result of dry-running realization % and bulk-floor rules against an owned inventory item.
 */
data class BatchRulePreviewItem(
    val inventoryItemId: String,
    val referenceItemId: String,
    val title: String,
    val catalogCode: String?,
    val conditionCode: String?,
    val currencyCode: String,
    val oldValue: Double?,
    val newValue: Double?,
    val basis: ValuationBasis?,
    val ruleName: String?,
    val skippedReason: String? = null,
    val projectedReplacementValue: Double? = null,
) {
    /** True when this item is eligible to be updated by a batch rule application. */
    val isApplicable: Boolean
        get() = skippedReason == null && newValue != null && (oldValue == null || abs(newValue - oldValue) >= 0.005)
}

/**
 * Sort order options for the Quick-Pricing Grid.
 */
enum class QuickPricingSort(val displayLabel: String) {
    DEFAULT("Default"),
    CATALOG_CODE("Catalog Code"),
    YEAR_ASC("Year (Oldest)"),
    YEAR_DESC("Year (Newest)"),
    TITLE("Title (A–Z)"),
}

/**
 * Filter criteria for the Quick-Pricing Grid in the Valuation Workbench.
 */
data class QuickPricingFilter(
    val searchQuery: String = "",
    val categoryId: String? = null,
    val countryId: String? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val ownedOnly: Boolean = false,
    val missingBaselineOnly: Boolean = false,
    val targetMarketState: String = ValuationTriageEngine.DEFAULT_MARKET_STATE,
    val targetCatalogSource: String? = null,
    val sortBy: QuickPricingSort = QuickPricingSort.DEFAULT,
)

/**
 * Collection-wide comparable sales summary for a single (referenceItemId, marketState) group.
 */
data class CompValuationDriftItem(
    val referenceItemId: String,
    val title: String,
    val catalogCode: String?,
    val marketState: String,
    val compCount: Int,
    val medianValue: Double,
    val currencyCode: String,
    val latestSaleDate: String?,
    val ownedInventoryItemId: String?,
    val currentValuation: Double?,
    val isLockedOrProtected: Boolean,
    val recentCompCount: Int = compCount,
    val isStaleComps: Boolean = false,
) {
    /** True when an owned specimen exists and its valuation differs meaningfully from [medianValue]. */
    val disagreesWithValuation: Boolean
        get() =
            ownedInventoryItemId != null &&
                (currentValuation == null || abs(currentValuation - medianValue) >= ValuationTriageEngine.BASELINE_VALUE_EPSILON)
}

/**
 * High-level valuation coverage and financial summary across owned inventory items.
 */
data class ValuationPortfolioSummary(
    val ownedCount: Int = 0,
    val valuedCount: Int = 0,
    val unvaluedCount: Int = 0,
    val lockedCount: Int = 0,
    val belowMeltCount: Int = 0,
    val staleCount: Int = 0,
    val totalEstimatedValue: Double = 0.0,
    val totalReplacementValue: Double = 0.0,
    val totalCostBasis: Double = 0.0,
    val baseCurrency: String = "USD",
    val keyItemThreshold: Double = ValuationTriageEngine.DEFAULT_KEY_ITEM_THRESHOLD,
    val keyItemCount: Int = 0,
    val keyEstimatedValue: Double = 0.0,
    val bulkItemCount: Int = 0,
    val bulkEstimatedValue: Double = 0.0,
    val bulkLiquidationPercent: Double = ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT,
    val estimatedLotLiquidationValue: Double = totalEstimatedValue,
    val completeSetCount: Int = 0,
    val completeSetBonusValue: Double = 0.0,
    val highConfidenceCount: Int = 0,
    val mediumConfidenceCount: Int = 0,
    val lowConfidenceCount: Int = 0,
) {
    /** Whole-number percentage of owned items that have a current valuation. */
    val coveragePercent: Int
        get() = if (ownedCount <= 0) 0 else ((valuedCount * 100.0) / ownedCount).toInt().coerceIn(0, 100)

    /** Difference between total estimated value and total cost basis in [baseCurrency]. */
    val unrealizedGainLoss: Double
        get() = totalEstimatedValue - totalCostBasis
}

/**
 * Pure Kotlin domain engine powering the 80/20 Valuation Triage Queue and safe Batch Rule Preview.
 */
object ValuationTriageEngine {
    private val ACTIVE_OWNED_STATUSES = setOf(InventoryStatus.OWNED, InventoryStatus.IN_TRANSIT, InventoryStatus.FOR_SALE)

    /**
     * Aggregates non-excluded [marketComps] by `(referenceItemId, marketState)` into median values
     * in [baseCurrency] and compares them against owned inventory valuations.
     */
    @Suppress("LongParameterList")
    fun summarizeMarketComps(
        marketComps: List<MarketCompModel>,
        inventoryItems: List<InventoryItemModel>,
        referenceItemsById: Map<String, ReferenceItemModel>,
        ratesToBase: Map<String, Double>,
        baseCurrency: String,
        protectedStorefrontInventoryIds: Set<String> = emptySet(),
        roundingStep: Double = ValuationWorkbenchEngine.DEFAULT_VALUATION_ROUNDING_STEP,
        todayIso: String? = null,
        recencyDaysThreshold: Int = DEFAULT_COMP_RECENCY_DAYS,
        marketStateForItem: (InventoryItemModel) -> String? = {
            ValuationWorkbenchEngine.inferMarketStateFromCondition(it.conditionCode)
        },
    ): List<CompValuationDriftItem> {
        val activeComps = marketComps.filter { !it.isExcluded }
        if (activeComps.isEmpty()) return emptyList()

        val todayDays = todayIso?.take(10)?.let { parseIsoDateToEpochDays(it) }
        val ownedByRef = inventoryItems.filter { it.status in ACTIVE_OWNED_STATUSES }.groupBy { it.referenceItemId }
        val grouped = activeComps.groupBy { it.referenceItemId to it.marketState.trim().lowercase().ifBlank { DEFAULT_MARKET_STATE } }

        return grouped.map { (key, comps) ->
            val (refId, stateCode) = key
            val ref = referenceItemsById[refId]
            val recentComps =
                comps.filter { comp ->
                    isWithinRecencyWindow(comp.saleDate, todayDays, recencyDaysThreshold)
                }
            val isStaleComps = todayDays != null && recentComps.isEmpty()
            val compsForMedian = recentComps.ifEmpty { comps }
            val convertedPrices =
                compsForMedian
                    .map {
                        ValuationWorkbenchEngine.convertCurrency(it.totalPrice, it.currencyCode, baseCurrency, ratesToBase)
                            ?: it.totalPrice
                    }.sorted()
            val median = ValuationWorkbenchEngine.computeMedian(convertedPrices)
            val ownedCandidates = ownedByRef[refId].orEmpty()
            val matchedInv =
                ownedCandidates.firstOrNull {
                    marketStateForItem(it).equals(stateCode, ignoreCase = true)
                } ?: ownedCandidates.firstOrNull()
            val currentValInBase =
                matchedInv?.currentValue?.let { v ->
                    ValuationWorkbenchEngine.convertCurrency(v, matchedInv.currency ?: baseCurrency, baseCurrency, ratesToBase)
                }
            val lockedOrProtected =
                matchedInv != null && (matchedInv.valuationLocked || matchedInv.id in protectedStorefrontInventoryIds)

            CompValuationDriftItem(
                referenceItemId = refId,
                title = ref?.displayTitle?.ifBlank { "Untitled Item" } ?: refId,
                catalogCode = ref?.catalogCode,
                marketState = stateCode,
                compCount = comps.size,
                medianValue = ValuationWorkbenchEngine.roundToStep(median, roundingStep),
                currencyCode = baseCurrency,
                latestSaleDate = comps.mapNotNull { it.saleDate.takeIf(String::isNotBlank) }.maxOrNull(),
                ownedInventoryItemId = matchedInv?.id,
                currentValuation = currentValInBase,
                isLockedOrProtected = lockedOrProtected,
                recentCompCount = recentComps.size,
                isStaleComps = isStaleComps,
            )
        }.sortedWith(compareByDescending<CompValuationDriftItem> { it.latestSaleDate.orEmpty() }.thenBy { it.title.lowercase() })
    }

    private class PortfolioSummaryAccumulator(
        private val keyItemThreshold: Double,
    ) {
        var valuedCount: Int = 0
        var lockedCount: Int = 0
        var totalEstimated: Double = 0.0
        var totalReplacement: Double = 0.0
        var totalCost: Double = 0.0
        var keyItemCount: Int = 0
        var keyEstimatedValue: Double = 0.0
        var bulkItemCount: Int = 0
        var bulkEstimatedValue: Double = 0.0
        var estimatedLotLiquidation: Double = 0.0
        var highConfidenceCount: Int = 0
        var mediumConfidenceCount: Int = 0
        var lowConfidenceCount: Int = 0

        fun recordEstimatedValue(
            convertedValue: Double,
            itemBulkPct: Double,
            confidence: ValuationConfidence,
            itemKeyThreshold: Double = keyItemThreshold,
        ) {
            valuedCount++
            totalEstimated += convertedValue
            if (convertedValue >= itemKeyThreshold) {
                keyItemCount++
                keyEstimatedValue += convertedValue
                estimatedLotLiquidation += convertedValue
            } else {
                bulkItemCount++
                bulkEstimatedValue += convertedValue
                estimatedLotLiquidation += convertedValue * (itemBulkPct / 100.0)
            }
            when (confidence) {
                ValuationConfidence.HIGH -> highConfidenceCount++
                ValuationConfidence.MEDIUM -> mediumConfidenceCount++
                ValuationConfidence.LOW -> lowConfidenceCount++
                ValuationConfidence.UNVALUED -> Unit
            }
        }

        fun toSummary(
            ownedCount: Int,
            triageItems: List<TriageItem>,
            baseCurrency: String,
            safeDefaultBulkPct: Double,
        ): ValuationPortfolioSummary =
            ValuationPortfolioSummary(
                ownedCount = ownedCount,
                valuedCount = valuedCount,
                unvaluedCount = ownedCount - valuedCount,
                lockedCount = lockedCount,
                belowMeltCount = triageItems.count { it.category == TriageCategory.BELOW_MELT },
                staleCount = triageItems.count { it.category == TriageCategory.STALE_REVIEW },
                totalEstimatedValue = totalEstimated,
                totalReplacementValue = totalReplacement,
                totalCostBasis = totalCost,
                baseCurrency = baseCurrency,
                keyItemThreshold = keyItemThreshold,
                keyItemCount = keyItemCount,
                keyEstimatedValue = keyEstimatedValue,
                bulkItemCount = bulkItemCount,
                bulkEstimatedValue = bulkEstimatedValue,
                bulkLiquidationPercent = safeDefaultBulkPct,
                estimatedLotLiquidationValue = estimatedLotLiquidation,
                highConfidenceCount = highConfidenceCount,
                mediumConfidenceCount = mediumConfidenceCount,
                lowConfidenceCount = lowConfidenceCount,
            )
    }

    /**
     * Computes collection-wide valuation coverage, total value, cost basis, and alert counts
     * across active owned inventory items, normalized into [baseCurrency].
     */
    @Suppress("LongParameterList")
    fun computePortfolioSummary(
        inventoryItems: List<InventoryItemModel>,
        triageItems: List<TriageItem>,
        ratesToBase: Map<String, Double>,
        baseCurrency: String,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>> = emptyMap(),
        replacementMultiplier: Double = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_MULTIPLIER,
        replacementFloor: Double = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_FLOOR,
        replacementUseCatalogBaseline: Boolean = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
        replacementCatalogPercent: Double = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
        replacementApplyFloorToCatalogBaseline: Boolean = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
        valuationRoundingStep: Double = ValuationWorkbenchEngine.DEFAULT_VALUATION_ROUNDING_STEP,
        referenceItemsById: Map<String, ReferenceItemModel> = emptyMap(),
        categoryReplacementOverrides: Map<String, ReplacementDefaults> = emptyMap(),
        preferredCatalogNamesForRef: (ReferenceItemModel) -> List<String> = { emptyList() },
        conditionMultiplierForItem: (InventoryItemModel) -> Double = {
            ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
        },
        marketStateForItem: (InventoryItemModel) -> String? = {
            ValuationWorkbenchEngine.inferMarketStateFromCondition(it.conditionCode)
        },
        keyItemThreshold: Double = DEFAULT_KEY_ITEM_THRESHOLD,
        bulkLiquidationPercent: Double = ReplacementValuationSettings.DEFAULT_BULK_LIQUIDATION_PERCENT,
        rules: List<ValuationRuleModel> = emptyList(),
        compsByRefId: Map<String, List<MarketCompModel>> = emptyMap(),
        todayIso: String? = null,
    ): ValuationPortfolioSummary {
        val owned = inventoryItems.filter { it.status in ACTIVE_OWNED_STATUSES }
        val acc = PortfolioSummaryAccumulator(keyItemThreshold)
        val safeDefaultBulkPct = bulkLiquidationPercent.coerceIn(0.0, 100.0)

        for (item in owned) {
            val itemCurrency = item.currency?.takeIf { it.isNotBlank() } ?: baseCurrency
            val ref = item.referenceItemId?.let { referenceItemsById[it] }
            val catDefaults = ref?.categoryId?.value?.let { categoryReplacementOverrides[it] }
            val itemBulkPct = (catDefaults?.bulkLiquidationPercent ?: safeDefaultBulkPct).coerceIn(0.0, 100.0)
            val inferredState = marketStateForItem(item)
            val itemBaselines = item.referenceItemId?.let { baselinesByRefId[it] }.orEmpty()
            val itemPreferredCatalogs = ref?.let(preferredCatalogNamesForRef).orEmpty()
            val useCatalog = catDefaults?.useCatalogBaseline ?: replacementUseCatalogBaseline
            val needsFallback =
                (useCatalog && item.replacementValue == null) ||
                    ValuationBasis.fromCode(item.valuationBasis) == ValuationBasis.CATALOG_RULE
            val crossStateFallback =
                CrossStateReplacementResolver.resolveFallbackIfNeeded(
                    useCatalogBaseline = needsFallback,
                    rules = rules,
                    baselines = itemBaselines,
                    categoryId = ref?.categoryId?.value,
                    countryId = ref?.countryId?.value,
                    issueYear = ref?.issueYear?.toInt(),
                    marketState = inferredState,
                    targetCurrency = baseCurrency,
                    ratesToBase = ratesToBase,
                    preferredCatalogNames = itemPreferredCatalogs,
                )

            if (item.valuationLocked) acc.lockedCount++
            val itemKeyThreshold = (catDefaults?.keyItemThreshold ?: keyItemThreshold).coerceAtLeast(0.0)
            item.currentValue?.let { v ->
                val converted = ValuationWorkbenchEngine.convertCurrency(v, itemCurrency, baseCurrency, ratesToBase) ?: v
                val confidence =
                    ValuationConfidenceEvaluator.evaluate(
                        currentValue = v,
                        basis = ValuationBasis.fromCode(item.valuationBasis),
                        valuationLocked = item.valuationLocked,
                        valuationReviewedAt = item.valuationReviewedAt,
                        marketState = inferredState,
                        comps = item.referenceItemId?.let { compsByRefId[it] }.orEmpty(),
                        baselines = itemBaselines,
                        preferredCatalogNames = itemPreferredCatalogs,
                        todayIso = todayIso,
                        fallbackBaseline = crossStateFallback?.baseline,
                        isCertified = item.certification != null,
                        lowValueThreshold = itemKeyThreshold,
                        currentValueInBase = converted,
                    ).level
                acc.recordEstimatedValue(converted, itemBulkPct, confidence, itemKeyThreshold)
            }
            item.purchasePrice?.let { cost ->
                acc.totalCost += ValuationWorkbenchEngine.convertCurrency(cost, itemCurrency, baseCurrency, ratesToBase) ?: cost
            }
            val itemDefaults =
                catDefaults ?: ReplacementDefaults(
                    multiplier = replacementMultiplier,
                    floor = replacementFloor,
                    useCatalogBaseline = replacementUseCatalogBaseline,
                    catalogPercent = replacementCatalogPercent,
                    applyFloorToCatalogBaseline = replacementApplyFloorToCatalogBaseline,
                    roundingStep = valuationRoundingStep,
                    bulkLiquidationPercent = safeDefaultBulkPct,
                )
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = baseCurrency,
                ratesToBase = ratesToBase,
                defaults = itemDefaults,
                itemCurrency = itemCurrency,
                replacementValueOverride = item.replacementValue,
                currentValue = item.currentValue,
                marketState = inferredState,
                baselines = itemBaselines,
                preferredCatalogNames = itemPreferredCatalogs,
                conditionMultiplier = conditionMultiplierForItem(item),
                unitsPerSpecimen = item.unitsPerSpecimen,
                formatMultiplier = item.formatMultiplier,
                crossStateFallback = crossStateFallback,
            )?.let { acc.totalReplacement += it.amount }
        }

        return acc.toSummary(owned.size, triageItems, baseCurrency, safeDefaultBulkPct)
    }

    /**
     * Classifies owned inventory items into 80/20 triage buckets so collectors spend time where it matters most.
     */
    @Suppress("LongParameterList")
    fun evaluateTriage(
        inventoryItems: List<InventoryItemModel>,
        referenceItemsById: Map<String, ReferenceItemModel>,
        spotRates: List<MetalSpotRateModel>,
        ratesToBase: Map<String, Double>,
        baseCurrency: String,
        todayIso: String,
        highValueThreshold: Double = 25.0,
        staleDaysThreshold: Int = 365,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>> = emptyMap(),
        compsByRefId: Map<String, List<MarketCompModel>> = emptyMap(),
        rules: List<ValuationRuleModel> = emptyList(),
        preferredCatalogNamesForRef: (ReferenceItemModel) -> List<String> = { emptyList() },
        marketStateForItem: (InventoryItemModel) -> String? = {
            ValuationWorkbenchEngine.inferMarketStateFromCondition(it.conditionCode)
        },
        lowConfidenceValueThreshold: Double = DEFAULT_KEY_ITEM_THRESHOLD,
        categoryReplacementOverrides: Map<String, ReplacementDefaults> = emptyMap(),
    ): List<TriageItem> {
        val results = mutableListOf<TriageItem>()
        val todayDays = parseIsoDateToEpochDays(todayIso)

        for (item in inventoryItems) {
            if (item.status !in ACTIVE_OWNED_STATUSES) continue
            val refId = item.referenceItemId ?: continue
            val ref = referenceItemsById[refId] ?: continue
            val itemCurrency = item.currency ?: baseCurrency
            val effectiveLowConfidenceThreshold =
                (ref.categoryId?.value?.let { categoryReplacementOverrides[it]?.keyItemThreshold } ?: lowConfidenceValueThreshold)
                    .coerceAtLeast(0.0)

            val refBaselines = baselinesByRefId[refId].orEmpty()
            val inferredState = marketStateForItem(item)
            val preferredCatalogNames = preferredCatalogNamesForRef(ref)
            val catalogBaselineInBase =
                resolveHighestRelevantBaselineInBase(
                    baselines = refBaselines,
                    inferredState = inferredState,
                    preferredCatalogNames = preferredCatalogNames,
                    baseCurrency = baseCurrency,
                    ratesToBase = ratesToBase,
                )
            val catalogHighThreshold =
                if (effectiveLowConfidenceThreshold > 0.0) {
                    minOf(highValueThreshold, effectiveLowConfidenceThreshold)
                } else {
                    highValueThreshold
                }

            evaluateHighValueUnvalued(
                item = item,
                ref = ref,
                itemCurrency = itemCurrency,
                baseCurrency = baseCurrency,
                highValueThreshold = highValueThreshold,
                catalogBaselineInBase = catalogBaselineInBase,
                catalogHighThreshold = catalogHighThreshold,
            )?.let { results.add(it) }
            evaluateBelowMelt(item, ref, itemCurrency, spotRates, ratesToBase)?.let { results.add(it) }
            evaluateLowConfidence(
                item = item,
                ref = ref,
                itemCurrency = itemCurrency,
                baseCurrency = baseCurrency,
                ratesToBase = ratesToBase,
                todayIso = todayIso,
                baselines = refBaselines,
                comps = compsByRefId[refId].orEmpty(),
                rules = rules,
                preferredCatalogNames = preferredCatalogNames,
                inferredState = inferredState,
                lowConfidenceValueThreshold = effectiveLowConfidenceThreshold,
            )?.let { results.add(it) }
            evaluateStaleReview(item, ref, itemCurrency, todayDays, staleDaysThreshold)?.let { results.add(it) }
            evaluateBulkCandidate(
                item = item,
                ref = ref,
                itemCurrency = itemCurrency,
                highValueThreshold = highValueThreshold,
                catalogBaselineInBase = catalogBaselineInBase,
                catalogHighThreshold = catalogHighThreshold,
            )?.let { results.add(it) }
        }

        return results
    }

    private fun evaluateBelowMelt(
        item: InventoryItemModel,
        ref: ReferenceItemModel,
        itemCurrency: String,
        spotRates: List<MetalSpotRateModel>,
        ratesToBase: Map<String, Double>,
    ): TriageItem? {
        val metalSpec = MeltValueCalculator.extractSpecFromDetails(ref.details) ?: return null
        val spot = spotRates.firstOrNull { it.metalCode.equals(metalSpec.metalCode, ignoreCase = true) } ?: return null
        val melt = MeltValueCalculator.calculateMeltValue(metalSpec, spot, itemCurrency, ratesToBase) ?: return null
        if (melt <= 0.0) return null

        val currentVal = item.currentValue
        val isBelow = currentVal == null || currentVal + 0.005 < melt
        if (!isBelow) return null

        return buildTriageItem(
            category = TriageCategory.BELOW_MELT,
            item = item,
            ref = ref,
            itemCurrency = itemCurrency,
            suggestedFloorValue = melt,
            reason = "Below ${metalSpec.metalCode} melt floor ($itemCurrency $melt)",
        )
    }

    private fun evaluateStaleReview(
        item: InventoryItemModel,
        ref: ReferenceItemModel,
        itemCurrency: String,
        todayDays: Int?,
        staleDaysThreshold: Int,
    ): TriageItem? {
        if (item.currentValue == null || todayDays == null) return null
        val reviewedDays = item.valuationReviewedAt?.take(10)?.let { parseIsoDateToEpochDays(it) }
        val isStale = reviewedDays == null || (todayDays - reviewedDays) >= staleDaysThreshold
        if (!isStale) return null

        val ageText =
            if (reviewedDays == null) {
                "Never formally reviewed"
            } else {
                "Last reviewed ${item.valuationReviewedAt?.take(10)}"
            }
        return buildTriageItem(TriageCategory.STALE_REVIEW, item, ref, itemCurrency, null, ageText)
    }

    @Suppress("LongParameterList")
    private fun evaluateLowConfidence(
        item: InventoryItemModel,
        ref: ReferenceItemModel,
        itemCurrency: String,
        baseCurrency: String,
        ratesToBase: Map<String, Double>,
        todayIso: String,
        baselines: List<CatalogBaselineModel>,
        comps: List<MarketCompModel>,
        rules: List<ValuationRuleModel>,
        preferredCatalogNames: List<String>,
        inferredState: String?,
        lowConfidenceValueThreshold: Double,
    ): TriageItem? {
        val currentVal = item.currentValue ?: return null
        if (item.valuationLocked) return null
        val convertedVal = ValuationWorkbenchEngine.convertCurrency(currentVal, itemCurrency, baseCurrency, ratesToBase) ?: currentVal
        if (convertedVal < lowConfidenceValueThreshold && item.certification == null) return null

        val basis = ValuationBasis.fromCode(item.valuationBasis)
        val crossStateBaseline =
            if (basis == ValuationBasis.CATALOG_RULE) {
                CrossStateReplacementResolver.resolveFallbackIfNeeded(
                    useCatalogBaseline = true,
                    rules = rules,
                    baselines = baselines,
                    categoryId = ref.categoryId?.value,
                    countryId = ref.countryId?.value,
                    issueYear = ref.issueYear?.toInt(),
                    marketState = inferredState,
                    targetCurrency = baseCurrency,
                    ratesToBase = ratesToBase,
                    preferredCatalogNames = preferredCatalogNames,
                )?.baseline
            } else {
                null
            }
        val assessment =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = currentVal,
                basis = basis,
                valuationLocked = false,
                valuationReviewedAt = item.valuationReviewedAt,
                marketState = inferredState,
                comps = comps,
                baselines = baselines,
                preferredCatalogNames = preferredCatalogNames,
                todayIso = todayIso,
                fallbackBaseline = crossStateBaseline,
                isCertified = item.certification != null,
                lowValueThreshold = lowConfidenceValueThreshold,
                currentValueInBase = convertedVal,
            )
        if (assessment.level != ValuationConfidence.LOW) return null

        val formattedValue = ValuationWorkbenchEngine.formatMoney(currentVal, itemCurrency)
        return buildTriageItem(
            category = TriageCategory.LOW_CONFIDENCE,
            item = item,
            ref = ref,
            itemCurrency = itemCurrency,
            suggestedFloorValue = null,
            reason = "$formattedValue • ${assessment.reason}",
        )
    }

    /**
     * Generates a pre-flight diff of applying [rules] to owned inventory items.
     *
     * Safeguards:
     * - Items with `valuationLocked == true` are ALWAYS skipped (`"Valuation Locked"`).
     * - Items in [protectedStorefrontInventoryIds] (`ACTIVE`, `RESERVED`, or `QUEUED` Storefront listings)
     *   are ALWAYS skipped (`"Active Storefront Listing"`) so BackOffice asking prices never drift silently.
     */
    @Suppress("LongParameterList")
    fun previewBatchRules(
        inventoryItems: List<InventoryItemModel>,
        referenceItemsById: Map<String, ReferenceItemModel>,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
        rules: List<ValuationRuleModel>,
        ratesToBase: Map<String, Double>,
        baseCurrency: String,
        protectedStorefrontInventoryIds: Set<String> = emptySet(),
        replacementSettings: ResolvedReplacementSettings? = null,
        preferredCatalogNamesForRef: (ReferenceItemModel) -> List<String> = { emptyList() },
        conditionMultiplierForItem: (InventoryItemModel) -> Double = {
            ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
        },
        marketStateForItem: (InventoryItemModel) -> String? = {
            ValuationWorkbenchEngine.inferMarketStateFromCondition(it.conditionCode)
        },
    ): List<BatchRulePreviewItem> {
        if (rules.isEmpty()) return emptyList()

        return inventoryItems.mapNotNull { item ->
            if (item.status !in ACTIVE_OWNED_STATUSES) return@mapNotNull null
            val refId = item.referenceItemId ?: return@mapNotNull null
            val ref = referenceItemsById[refId] ?: return@mapNotNull null
            val itemCurrency = item.currency ?: baseCurrency
            val safeTitle = ref.displayTitle.ifBlank { "Untitled Item" }

            if (item.id in protectedStorefrontInventoryIds) {
                return@mapNotNull skippedPreviewItem(item, refId, safeTitle, ref.catalogCode, itemCurrency, "Active Storefront Listing")
            }

            if (item.valuationLocked) {
                return@mapNotNull skippedPreviewItem(item, refId, safeTitle, ref.catalogCode, itemCurrency, "Valuation Locked")
            }

            val inferredState = marketStateForItem(item)
            val baselines = baselinesByRefId[refId].orEmpty()
            val preferredCatalogNames = preferredCatalogNamesForRef(ref)
            val matchingBaseline =
                ValuationWorkbenchEngine.selectPreferredBaseline(
                    baselines = baselines,
                    marketState = inferredState,
                    preferredCatalogNames = preferredCatalogNames,
                )
            val baselineInTarget =
                matchingBaseline?.let {
                    ValuationWorkbenchEngine.convertCurrency(it.catalogValue, it.currencyCode, itemCurrency, ratesToBase)
                }

            val matchedRule =
                ValuationWorkbenchEngine.findMatchingRule(
                    rules = rules,
                    categoryId = ref.categoryId?.value,
                    countryId = ref.countryId?.value,
                    issueYear = ref.issueYear?.toInt(),
                    marketState = inferredState ?: matchingBaseline?.marketState,
                    catalogValueInTarget = baselineInTarget,
                    targetCurrency = itemCurrency,
                    ratesToBase = ratesToBase,
                    baselines = baselines,
                    preferredCatalogNames = preferredCatalogNames,
                ) ?: return@mapNotNull null

            val ruleBaseline =
                ValuationWorkbenchEngine.resolveBaselineForRule(
                    rule = matchedRule,
                    baselines = baselines,
                    itemMarketState = inferredState,
                    preferredCatalogNames = preferredCatalogNames,
                )
            val effectiveDefaults = replacementSettings?.effectiveFor(ref.categoryId?.value)
            val effectiveRoundingStep =
                effectiveDefaults?.roundingStep ?: ValuationWorkbenchEngine.DEFAULT_VALUATION_ROUNDING_STEP
            val conditionMultiplier = conditionMultiplierForItem(item)
            val suggestion =
                ValuationWorkbenchEngine.evaluateRule(
                    rule = matchedRule,
                    baseline = ruleBaseline,
                    targetCurrency = itemCurrency,
                    ratesToBase = ratesToBase,
                    roundingStep = effectiveRoundingStep,
                    conditionMultiplier = conditionMultiplier,
                    unitsPerSpecimen = item.unitsPerSpecimen,
                    formatMultiplier = item.formatMultiplier,
                ) ?: return@mapNotNull null

            val projectedReplacement =
                resolveProjectedReplacement(
                    item = item,
                    ref = ref,
                    itemCurrency = itemCurrency,
                    suggestedAmount = suggestion.amount,
                    inferredState = inferredState,
                    directBaseline = matchingBaseline,
                    matchedRule = matchedRule,
                    ruleBaseline = ruleBaseline,
                    baselines = baselines,
                    rules = rules,
                    ratesToBase = ratesToBase,
                    effectiveDefaults = effectiveDefaults,
                    effectiveRoundingStep = effectiveRoundingStep,
                    preferredCatalogNames = preferredCatalogNames,
                    conditionMultiplier = conditionMultiplier,
                )

            BatchRulePreviewItem(
                inventoryItemId = item.id,
                referenceItemId = refId,
                title = safeTitle,
                catalogCode = ref.catalogCode,
                conditionCode = item.conditionCode,
                currencyCode = itemCurrency,
                oldValue = item.currentValue,
                newValue = suggestion.amount,
                basis = suggestion.basis,
                ruleName = matchedRule.name,
                skippedReason = null,
                projectedReplacementValue = projectedReplacement,
            )
        }
    }

    @Suppress("LongParameterList")
    private fun resolveProjectedReplacement(
        item: InventoryItemModel,
        ref: ReferenceItemModel,
        itemCurrency: String,
        suggestedAmount: Double,
        inferredState: String?,
        directBaseline: CatalogBaselineModel?,
        matchedRule: ValuationRuleModel,
        ruleBaseline: CatalogBaselineModel?,
        baselines: List<CatalogBaselineModel>,
        rules: List<ValuationRuleModel>,
        ratesToBase: Map<String, Double>,
        effectiveDefaults: ReplacementDefaults?,
        effectiveRoundingStep: Double,
        preferredCatalogNames: List<String>,
        conditionMultiplier: Double,
    ): Double? {
        val resolvedDefaults =
            effectiveDefaults ?: ReplacementDefaults(
                multiplier = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_MULTIPLIER,
                floor = ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_FLOOR,
                roundingStep = effectiveRoundingStep,
            )
        val needsCrossStateFallback =
            resolvedDefaults.useCatalogBaseline && item.replacementValue == null && directBaseline == null
        val crossStateFallback =
            if (needsCrossStateFallback && ruleBaseline != null) {
                CrossStateReplacementResolver.resolveFallbackForMatchedRule(
                    matchedRule = matchedRule,
                    fallbackBaseline = ruleBaseline,
                    rules = rules,
                    baselines = baselines,
                    categoryId = ref.categoryId?.value,
                    countryId = ref.countryId?.value,
                    issueYear = ref.issueYear?.toInt(),
                    marketState = inferredState,
                    targetCurrency = itemCurrency,
                    ratesToBase = ratesToBase,
                    preferredCatalogNames = preferredCatalogNames,
                )
            } else {
                null
            }
        return ValuationWorkbenchEngine.resolveReplacementValue(
            targetCurrency = itemCurrency,
            ratesToBase = ratesToBase,
            defaults = resolvedDefaults,
            itemCurrency = itemCurrency,
            replacementValueOverride = item.replacementValue,
            currentValue = suggestedAmount,
            marketState = inferredState,
            baselines = baselines,
            preferredCatalogNames = preferredCatalogNames,
            conditionMultiplier = conditionMultiplier,
            unitsPerSpecimen = item.unitsPerSpecimen,
            formatMultiplier = item.formatMultiplier,
            crossStateFallback = crossStateFallback,
        )?.amount
    }

    @Suppress("LongParameterList")
    private fun skippedPreviewItem(
        item: InventoryItemModel,
        referenceItemId: String,
        title: String,
        catalogCode: String?,
        currencyCode: String,
        reason: String,
    ): BatchRulePreviewItem =
        BatchRulePreviewItem(
            inventoryItemId = item.id,
            referenceItemId = referenceItemId,
            title = title,
            catalogCode = catalogCode,
            conditionCode = item.conditionCode,
            currencyCode = currencyCode,
            oldValue = item.currentValue,
            newValue = null,
            basis = null,
            ruleName = null,
            skippedReason = reason,
        )

    const val DEFAULT_MARKET_STATE: String = "used"
    const val BASELINE_VALUE_EPSILON: Double = 0.005
    const val DEFAULT_COMP_RECENCY_DAYS: Int = 730
    const val DEFAULT_KEY_ITEM_THRESHOLD: Double = 5.0
    private const val APPROX_DAYS_PER_MONTH: Int = 30

    /**
     * Returns `true` when [isoDate] falls within [recencyDays] of [todayDays] (or when either date is missing/unparseable).
     */
    internal fun isWithinRecencyWindow(
        isoDate: String?,
        todayDays: Int?,
        recencyDays: Int = DEFAULT_COMP_RECENCY_DAYS,
    ): Boolean {
        if (todayDays == null) return true
        val dateDays = isoDate?.take(10)?.let { parseIsoDateToEpochDays(it) }
        return dateDays == null || (todayDays - dateDays) <= recencyDays
    }

    /** Formats a recency window length in days as a concise label (e.g., `"24m"`, `"6m"`, `"45d"`). */
    internal fun formatRecencyWindowLabel(recencyDays: Int): String =
        when {
            recencyDays == DEFAULT_COMP_RECENCY_DAYS -> "24m"
            recencyDays > 0 && recencyDays % APPROX_DAYS_PER_MONTH == 0 -> "${recencyDays / APPROX_DAYS_PER_MONTH}m"
            else -> "${recencyDays}d"
        }

    /** Formats a structured catalog source label from an optional publisher name and edition year. */
    fun formatCatalogSource(
        publisherName: String?,
        editionYear: Int?,
    ): String {
        val pub = publisherName?.trim().orEmpty()
        return when {
            pub.isNotBlank() && editionYear != null -> "$pub $editionYear"
            pub.isNotBlank() -> pub
            editionYear != null -> "Catalog $editionYear"
            else -> ""
        }
    }

    /** Finds the baseline matching [marketState] and optional [catalogSource] (case-insensitive). */
    fun findMatchingBaseline(
        baselines: List<CatalogBaselineModel>,
        marketState: String,
        catalogSource: String? = null,
    ): CatalogBaselineModel? {
        val normalizedState = marketState.trim().ifBlank { DEFAULT_MARKET_STATE }
        val normalizedSource = catalogSource?.trim()?.takeIf { it.isNotEmpty() }
        return baselines.firstOrNull { baseline ->
            baseline.marketState.equals(normalizedState, ignoreCase = true) &&
                (normalizedSource == null || baseline.catalogSource.equals(normalizedSource, ignoreCase = true))
        }
    }

    /** Returns true when [newValue] + [currencyCode] differs meaningfully from [existing]. */
    fun isBaselineValueChanged(
        existing: CatalogBaselineModel?,
        newValue: Double,
        currencyCode: String,
    ): Boolean =
        existing == null ||
            kotlin.math.abs(existing.catalogValue - newValue) >= BASELINE_VALUE_EPSILON ||
            !existing.currencyCode.equals(currencyCode, ignoreCase = true)

    /**
     * Filters [referenceItems] for the Quick-Pricing Grid using category, country, year range,
     * ownership, missing-baseline status, and multi-token text search.
     */
    fun filterQuickPricingItems(
        referenceItems: List<ReferenceItemModel>,
        filter: QuickPricingFilter,
        ownedReferenceItemIds: Set<String> = emptySet(),
        baselinesByRefId: Map<String, List<CatalogBaselineModel>> = emptyMap(),
    ): List<ReferenceItemModel> {
        val tokens =
            filter.searchQuery
                .trim()
                .lowercase()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
        val normalizedState = filter.targetMarketState.trim().lowercase().ifBlank { DEFAULT_MARKET_STATE }

        val filtered =
            referenceItems.filter { ref ->
                matchesQuickPricingItem(ref, filter, tokens, normalizedState, ownedReferenceItemIds, baselinesByRefId)
            }
        return when (filter.sortBy) {
            QuickPricingSort.DEFAULT -> filtered
            QuickPricingSort.CATALOG_CODE ->
                filtered.sortedWith(
                    compareBy<ReferenceItemModel>(
                        { it.catalogCode.isNullOrBlank() },
                        { it.catalogCode?.lowercase().orEmpty() },
                        { it.issueYear ?: Long.MAX_VALUE },
                        { it.displayTitle.lowercase() },
                    ),
                )
            QuickPricingSort.YEAR_ASC ->
                filtered.sortedWith(
                    compareBy<ReferenceItemModel>(
                        { it.issueYear == null },
                        { it.issueYear ?: Long.MAX_VALUE },
                        { it.catalogCode?.lowercase().orEmpty() },
                        { it.displayTitle.lowercase() },
                    ),
                )
            QuickPricingSort.YEAR_DESC ->
                filtered.sortedWith(
                    compareBy<ReferenceItemModel>(
                        { it.issueYear == null },
                        { -(it.issueYear ?: Long.MIN_VALUE) },
                        { it.catalogCode?.lowercase().orEmpty() },
                        { it.displayTitle.lowercase() },
                    ),
                )
            QuickPricingSort.TITLE ->
                filtered.sortedBy { it.displayTitle.lowercase() }
        }
    }

    private fun matchesQuickPricingItem(
        ref: ReferenceItemModel,
        filter: QuickPricingFilter,
        tokens: List<String>,
        normalizedState: String,
        ownedReferenceItemIds: Set<String>,
        baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
    ): Boolean {
        val matchesCategory = filter.categoryId.isNullOrBlank() || ref.categoryId?.value == filter.categoryId
        val matchesCountry = filter.countryId.isNullOrBlank() || ref.countryId?.value == filter.countryId
        val itemYear = ref.issueYear?.toInt()
        val matchesYearFrom = filter.yearFrom == null || (itemYear != null && itemYear >= filter.yearFrom)
        val matchesYearTo = filter.yearTo == null || (itemYear != null && itemYear <= filter.yearTo)
        val matchesOwnership = !filter.ownedOnly || ref.id in ownedReferenceItemIds
        val matchesMissingBaseline =
            !filter.missingBaselineOnly ||
                findMatchingBaseline(
                    baselines = baselinesByRefId[ref.id].orEmpty(),
                    marketState = normalizedState,
                    catalogSource = filter.targetCatalogSource,
                ) == null

        return matchesCategory &&
            matchesCountry &&
            matchesYearFrom &&
            matchesYearTo &&
            matchesOwnership &&
            matchesMissingBaseline &&
            matchesSearchTokens(ref, tokens)
    }

    private fun matchesSearchTokens(
        ref: ReferenceItemModel,
        tokens: List<String>,
    ): Boolean {
        if (tokens.isEmpty()) return true
        val haystack =
            listOfNotNull(
                ref.displayTitle,
                ref.catalogCode,
                ref.countryName,
                ref.issueYear?.toString(),
                ref.faceValue,
            ).joinToString(" ").lowercase()
        return tokens.all { token -> haystack.contains(token) }
    }

    /**
     * Converts a `YYYY-MM-DD` ISO date string into an approximate monotonic day count for staleness comparison.
     */
    internal fun parseIsoDateToEpochDays(isoDate: String): Int? {
        val parts = isoDate.trim().take(10).split('-')
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return year * 365 + (year / 4) + (month - 1) * 30 + day
    }
}

private fun resolveHighestRelevantBaselineInBase(
    baselines: List<CatalogBaselineModel>,
    inferredState: String?,
    preferredCatalogNames: List<String>,
    baseCurrency: String,
    ratesToBase: Map<String, Double>,
): Double? {
    if (baselines.isEmpty()) return null
    val matched = ValuationWorkbenchEngine.selectPreferredBaseline(baselines, inferredState, preferredCatalogNames)
    if (matched != null) {
        return ValuationWorkbenchEngine.convertCurrency(matched.catalogValue, matched.currencyCode, baseCurrency, ratesToBase)
            ?: matched.catalogValue
    }
    return baselines
        .map { b ->
            ValuationWorkbenchEngine.convertCurrency(b.catalogValue, b.currencyCode, baseCurrency, ratesToBase)
                ?: b.catalogValue
        }.maxOrNull()
}

@Suppress("LongParameterList")
private fun evaluateHighValueUnvalued(
    item: InventoryItemModel,
    ref: ReferenceItemModel,
    itemCurrency: String,
    baseCurrency: String,
    highValueThreshold: Double,
    catalogBaselineInBase: Double?,
    catalogHighThreshold: Double,
): TriageItem? {
    if (item.currentValue != null) return null
    val cert = item.certification
    val cost = item.purchasePrice
    val isHighCost = cost != null && cost >= highValueThreshold
    val isHighCatalog = catalogBaselineInBase != null && catalogBaselineInBase >= catalogHighThreshold
    if (cert == null && !isHighCost && !isHighCatalog) return null

    val reason =
        when {
            cert != null -> "Certified (${cert.service}) with no valuation"
            isHighCost -> "Purchase cost $itemCurrency $cost with no valuation"
            else -> {
                val formatted = ValuationWorkbenchEngine.formatTrimmedNumber(catalogBaselineInBase ?: 0.0)
                "Catalog baseline $baseCurrency $formatted with no valuation"
            }
        }
    return buildTriageItem(TriageCategory.HIGH_VALUE_UNVALUED, item, ref, itemCurrency, cost, reason)
}

@Suppress("LongParameterList")
private fun evaluateBulkCandidate(
    item: InventoryItemModel,
    ref: ReferenceItemModel,
    itemCurrency: String,
    highValueThreshold: Double,
    catalogBaselineInBase: Double?,
    catalogHighThreshold: Double,
): TriageItem? {
    if (item.currentValue != null || item.valuationLocked || item.certification != null) return null
    val cost = item.purchasePrice
    if (cost != null && cost >= highValueThreshold) return null
    if (catalogBaselineInBase != null && catalogBaselineInBase >= catalogHighThreshold) return null

    return buildTriageItem(
        category = TriageCategory.BULK_CANDIDATE,
        item = item,
        ref = ref,
        itemCurrency = itemCurrency,
        suggestedFloorValue = null,
        reason = "Unvalued common item eligible for bulk floor",
    )
}

@Suppress("LongParameterList")
private fun buildTriageItem(
    category: TriageCategory,
    item: InventoryItemModel,
    ref: ReferenceItemModel,
    itemCurrency: String,
    suggestedFloorValue: Double?,
    reason: String,
): TriageItem =
    TriageItem(
        category = category,
        inventoryItemId = item.id,
        referenceItemId = ref.id,
        title = ref.displayTitle.ifBlank { "Untitled Item" },
        catalogCode = ref.catalogCode,
        conditionCode = item.conditionCode,
        currencyCode = itemCurrency,
        purchasePrice = item.purchasePrice,
        currentValue = item.currentValue,
        suggestedFloorValue = suggestedFloorValue,
        reason = reason,
    )

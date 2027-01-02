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

package org.edranor.omnix.feature.valuation.presentation

import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.BatchRulePreviewItem
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.CompValuationDriftItem
import org.edranor.omnix.feature.valuation.domain.CompleteSetBonusEngine
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationPortfolioSummary
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine

/**
 * Immutable snapshot of background-loaded valuation collections cached by [ValuationToolsViewModel]
 * so in-place recalculations and delegates always read a consistent set of inputs.
 */
internal data class ValuationCacheSnapshot(
    val inventory: List<InventoryItemModel> = emptyList(),
    val protectedIds: Set<String> = emptySet(),
    val comps: List<MarketCompModel> = emptyList(),
    val conditionsById: Map<Long, ConditionModel> = emptyMap(),
    val sets: List<CollectibleSetModel> = emptyList(),
    val setMembers: Map<String, Set<String>> = emptyMap(),
)

/**
 * Pure, self-contained evaluation inputs shared across full refreshes, in-place inventory
 * recalculations, and in-place baseline updates.
 */
internal data class ValuationEvaluationContext(
    val inventory: List<InventoryItemModel>,
    val referenceItemsById: Map<String, ReferenceItemModel>,
    val baselinesByRefId: Map<String, List<CatalogBaselineModel>>,
    val comps: List<MarketCompModel>,
    val spotRates: List<MetalSpotRateModel>,
    val rules: List<ValuationRuleModel>,
    val ratesToBase: Map<String, Double>,
    val baseCurrency: String,
    val todayIso: String,
    val protectedIds: Set<String>,
    val conditionsById: Map<Long, ConditionModel>,
    val sets: List<CollectibleSetModel>,
    val setMembers: Map<String, Set<String>>,
    val replacementSettings: ResolvedReplacementSettings,
    val preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
) {
    val compsByRefId: Map<String, List<MarketCompModel>> by lazy {
        comps.groupBy { it.referenceItemId }
    }

    fun marketStateForItem(item: InventoryItemModel): String? {
        val cond = item.conditionId?.let { conditionsById[it] }
        return ValuationWorkbenchEngine.resolveMarketState(
            explicitMarketState = cond?.marketState,
            conditionCode = cond?.code ?: item.conditionCode,
            conditionDescription = cond?.description,
            certService = item.certification?.service,
            certGrade = item.certification?.grade,
        )
    }

    fun conditionMultiplierForItem(item: InventoryItemModel): Double =
        item.conditionId?.let { conditionsById[it]?.valueMultiplier }
            ?: ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
}

/**
 * Aggregated outputs produced by [ValuationMetricsCalculator.evaluate].
 */
internal data class ValuationComputedMetrics(
    val refMap: Map<String, ReferenceItemModel>,
    val baselinesByRef: Map<String, List<CatalogBaselineModel>>,
    val ratesToBase: Map<String, Double>,
    val prefResolver: (ReferenceItemModel) -> List<String>,
    val triage: List<TriageItem>,
    val summary: ValuationPortfolioSummary,
    val preview: List<BatchRulePreviewItem>,
    val compSummaries: List<CompValuationDriftItem>,
    val ownedReferenceItemIds: Set<String>,
)

/**
 * Pure calculator unifying triage evaluation, portfolio summary + complete-set bonus attachment,
 * batch rule previews, and comparable sales drift summaries across all Valuation Workbench paths.
 */
internal object ValuationMetricsCalculator {
    private val OWNED_INVENTORY_STATUSES =
        setOf(
            InventoryStatus.OWNED,
            InventoryStatus.FOR_SALE,
            InventoryStatus.IN_TRANSIT,
        )

    fun buildRatesToBase(currencies: List<CurrencyModel>): Map<String, Double> =
        currencies.associate { it.code.uppercase() to it.rateToBase }

    fun buildReferenceItemMap(
        referenceItems: List<ReferenceItemModel>,
        additionalItems: List<ReferenceItemModel> = emptyList(),
    ): Map<String, ReferenceItemModel> =
        if (additionalItems.isEmpty()) {
            referenceItems.associateBy { it.id }
        } else {
            (referenceItems + additionalItems).associateBy { it.id }
        }

    fun buildPreferredCatalogResolver(
        publishers: List<PublisherModel>,
        categories: List<CategoryModel>,
        countryDefaultCatalogs: List<CountryDefaultCatalog>,
    ): (ReferenceItemModel) -> List<String> =
        { ref ->
            ValuationPreferencesStore.resolvePreferredCatalogNames(
                categoryId = ref.categoryId?.value,
                countryId = ref.countryId?.value,
                publishers = publishers,
                categories = categories,
                countryDefaultCatalogs = countryDefaultCatalogs,
            )
        }

    fun computeOwnedReferenceIds(inventory: List<InventoryItemModel>): Set<String> =
        inventory
            .asSequence()
            .filter { it.status in OWNED_INVENTORY_STATUSES }
            .mapNotNull { it.referenceItemId }
            .toSet()

    fun contextFromState(
        state: ValuationToolsUiState,
        cache: ValuationCacheSnapshot,
        todayIso: String,
        baselinesByRefOverride: Map<String, List<CatalogBaselineModel>>? = null,
    ): ValuationEvaluationContext =
        ValuationEvaluationContext(
            inventory = cache.inventory,
            referenceItemsById = buildReferenceItemMap(state.referenceItems, state.quickPricingResults),
            baselinesByRefId = baselinesByRefOverride ?: state.baselinesByRefId,
            comps = cache.comps,
            spotRates = state.spotRates,
            rules = state.rules,
            ratesToBase = buildRatesToBase(state.currencies),
            baseCurrency = state.baseCurrency,
            todayIso = todayIso,
            protectedIds = cache.protectedIds,
            conditionsById = cache.conditionsById,
            sets = cache.sets,
            setMembers = cache.setMembers,
            replacementSettings = state.replacementSettings,
            preferredCatalogResolver =
                buildPreferredCatalogResolver(
                    publishers = state.publishers,
                    categories = state.categories,
                    countryDefaultCatalogs = state.countryDefaultCatalogs,
                ),
        )

    fun evaluate(
        context: ValuationEvaluationContext,
        includeCompSummaries: Boolean = true,
    ): ValuationComputedMetrics {
        val triage = evaluateTriage(context)
        val summary = computePortfolioSummary(context, triage)
        val preview = previewBatchRules(context)
        val compSummaries = if (includeCompSummaries) summarizeMarketComps(context) else emptyList()
        return ValuationComputedMetrics(
            refMap = context.referenceItemsById,
            baselinesByRef = context.baselinesByRefId,
            ratesToBase = context.ratesToBase,
            prefResolver = context.preferredCatalogResolver,
            triage = triage,
            summary = summary,
            preview = preview,
            compSummaries = compSummaries,
            ownedReferenceItemIds = computeOwnedReferenceIds(context.inventory),
        )
    }

    private fun evaluateTriage(context: ValuationEvaluationContext): List<TriageItem> =
        ValuationTriageEngine.evaluateTriage(
            inventoryItems = context.inventory,
            referenceItemsById = context.referenceItemsById,
            spotRates = context.spotRates,
            ratesToBase = context.ratesToBase,
            baseCurrency = context.baseCurrency,
            todayIso = context.todayIso,
            baselinesByRefId = context.baselinesByRefId,
            compsByRefId = context.compsByRefId,
            rules = context.rules,
            preferredCatalogNamesForRef = context.preferredCatalogResolver,
            marketStateForItem = context::marketStateForItem,
            lowConfidenceValueThreshold = context.replacementSettings.databaseDefault.keyItemThreshold,
            categoryReplacementOverrides = context.replacementSettings.categoryOverrides,
        )

    private fun computePortfolioSummary(
        context: ValuationEvaluationContext,
        triage: List<TriageItem>,
    ): ValuationPortfolioSummary {
        val defaults = context.replacementSettings.databaseDefault
        val baseSummary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = context.inventory,
                triageItems = triage,
                ratesToBase = context.ratesToBase,
                baseCurrency = context.baseCurrency,
                baselinesByRefId = context.baselinesByRefId,
                replacementMultiplier = defaults.multiplier,
                replacementFloor = defaults.floor,
                replacementUseCatalogBaseline = defaults.useCatalogBaseline,
                replacementCatalogPercent = defaults.catalogPercent,
                replacementApplyFloorToCatalogBaseline = defaults.applyFloorToCatalogBaseline,
                valuationRoundingStep = defaults.roundingStep,
                referenceItemsById = context.referenceItemsById,
                categoryReplacementOverrides = context.replacementSettings.categoryOverrides,
                preferredCatalogNamesForRef = context.preferredCatalogResolver,
                conditionMultiplierForItem = context::conditionMultiplierForItem,
                marketStateForItem = context::marketStateForItem,
                keyItemThreshold = defaults.keyItemThreshold,
                bulkLiquidationPercent = defaults.bulkLiquidationPercent,
                rules = context.rules,
                compsByRefId = context.compsByRefId,
                todayIso = context.todayIso,
            )
        val setBonus =
            CompleteSetBonusEngine.computeCompleteSetBonuses(
                sets = context.sets,
                memberRefIdsBySetId = context.setMembers,
                inventoryItems = context.inventory,
                ratesToBase = context.ratesToBase,
                baseCurrency = context.baseCurrency,
            )
        return baseSummary.copy(
            completeSetCount = setBonus.completeSetCount,
            completeSetBonusValue = setBonus.totalBonusValue,
        )
    }

    private fun previewBatchRules(context: ValuationEvaluationContext): List<BatchRulePreviewItem> =
        ValuationTriageEngine.previewBatchRules(
            inventoryItems = context.inventory,
            referenceItemsById = context.referenceItemsById,
            baselinesByRefId = context.baselinesByRefId,
            rules = context.rules,
            ratesToBase = context.ratesToBase,
            baseCurrency = context.baseCurrency,
            protectedStorefrontInventoryIds = context.protectedIds,
            replacementSettings = context.replacementSettings,
            preferredCatalogNamesForRef = context.preferredCatalogResolver,
            conditionMultiplierForItem = context::conditionMultiplierForItem,
            marketStateForItem = context::marketStateForItem,
        )

    private fun summarizeMarketComps(context: ValuationEvaluationContext): List<CompValuationDriftItem> =
        ValuationTriageEngine.summarizeMarketComps(
            marketComps = context.comps,
            inventoryItems = context.inventory,
            referenceItemsById = context.referenceItemsById,
            ratesToBase = context.ratesToBase,
            baseCurrency = context.baseCurrency,
            protectedStorefrontInventoryIds = context.protectedIds,
            roundingStep = context.replacementSettings.databaseDefault.roundingStep,
            todayIso = context.todayIso,
            marketStateForItem = context::marketStateForItem,
        )
}

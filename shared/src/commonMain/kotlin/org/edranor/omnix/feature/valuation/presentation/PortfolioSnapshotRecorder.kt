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

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotAnalytics
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotTrigger
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings
import org.edranor.omnix.feature.valuation.domain.TriageItem
import org.edranor.omnix.feature.valuation.domain.ValuationPortfolioSummary
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * Bundled inputs for capturing portfolio-level snapshots across `ALL` and each owned category.
 */
internal data class SnapshotCaptureInput(
    val overallSummary: ValuationPortfolioSummary,
    val inventory: List<InventoryItemModel>,
    val refMap: Map<String, ReferenceItemModel>,
    val triage: List<TriageItem>,
    val ratesToBase: Map<String, Double>,
    val baseCurrency: String,
    val baselinesByRef: Map<String, List<CatalogBaselineModel>>,
    val replacementSettings: ResolvedReplacementSettings,
    val preferredCatalogResolver: (ReferenceItemModel) -> List<String>,
    val conditionsById: Map<Long, ConditionModel>,
    val todayIso: String,
    val triggerSource: PortfolioSnapshotTrigger = PortfolioSnapshotTrigger.AUTO,
    val notes: String? = null,
    val rules: List<ValuationRuleModel> = emptyList(),
)

/**
 * Captures and persists portfolio-level valuation snapshots for the overall collection (`ALL`)
 * and each category with owned specimens.
 */
internal object PortfolioSnapshotRecorder {
    /**
     * Upserts today's portfolio snapshots when owned items exist (or always for [PortfolioSnapshotTrigger.MANUAL])
     * and returns the refreshed list of all persisted snapshots.
     */
    suspend fun captureAndLoadSnapshots(
        valuationRepository: ValuationRepository,
        input: SnapshotCaptureInput,
    ): List<PortfolioValuationSnapshotModel> {
        val shouldPersist = input.overallSummary.ownedCount > 0 || input.triggerSource == PortfolioSnapshotTrigger.MANUAL
        if (shouldPersist) {
            valuationRepository.savePortfolioSnapshot(
                PortfolioSnapshotAnalytics.fromSummary(
                    summary = input.overallSummary,
                    snapshotDate = input.todayIso,
                    scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                    triggerSource = input.triggerSource,
                    notes = input.notes,
                ),
            )
            val byCategory =
                input.inventory
                    .groupBy { item -> item.referenceItemId?.let { input.refMap[it]?.categoryId?.value } }
                    .filterKeys { !it.isNullOrBlank() }

            for ((categoryId, categoryItems) in byCategory) {
                val catKey = categoryId ?: continue
                val catSummary =
                    ValuationTriageEngine.computePortfolioSummary(
                        inventoryItems = categoryItems,
                        triageItems = input.triage,
                        ratesToBase = input.ratesToBase,
                        baseCurrency = input.baseCurrency,
                        baselinesByRefId = input.baselinesByRef,
                        replacementMultiplier = input.replacementSettings.databaseDefault.multiplier,
                        replacementFloor = input.replacementSettings.databaseDefault.floor,
                        replacementUseCatalogBaseline = input.replacementSettings.databaseDefault.useCatalogBaseline,
                        replacementCatalogPercent = input.replacementSettings.databaseDefault.catalogPercent,
                        replacementApplyFloorToCatalogBaseline =
                            input.replacementSettings.databaseDefault.applyFloorToCatalogBaseline,
                        valuationRoundingStep = input.replacementSettings.databaseDefault.roundingStep,
                        referenceItemsById = input.refMap,
                        categoryReplacementOverrides = input.replacementSettings.categoryOverrides,
                        preferredCatalogNamesForRef = input.preferredCatalogResolver,
                        conditionMultiplierForItem = { item ->
                            item.conditionId?.let { input.conditionsById[it]?.valueMultiplier }
                                ?: ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
                        },
                        marketStateForItem = { item ->
                            val cond = item.conditionId?.let { input.conditionsById[it] }
                            ValuationWorkbenchEngine.resolveMarketState(
                                explicitMarketState = cond?.marketState,
                                conditionCode = cond?.code ?: item.conditionCode,
                                conditionDescription = cond?.description,
                                certService = item.certification?.service,
                                certGrade = item.certification?.grade,
                            )
                        },
                        keyItemThreshold = input.replacementSettings.databaseDefault.keyItemThreshold,
                        bulkLiquidationPercent = input.replacementSettings.databaseDefault.bulkLiquidationPercent,
                        rules = input.rules,
                    )
                if (catSummary.ownedCount > 0) {
                    valuationRepository.savePortfolioSnapshot(
                        PortfolioSnapshotAnalytics.fromSummary(
                            summary = catSummary,
                            snapshotDate = input.todayIso,
                            scopeKey = catKey,
                            triggerSource = input.triggerSource,
                            notes = input.notes,
                        ),
                    )
                }
            }
        }
        return valuationRepository.getAllPortfolioSnapshots().firstOrNull().orEmpty()
    }
}

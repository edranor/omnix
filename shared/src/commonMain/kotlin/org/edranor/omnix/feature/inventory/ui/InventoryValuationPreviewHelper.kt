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

package org.edranor.omnix.feature.inventory.ui

import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.valuation.domain.CrossStateReplacementResolver
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchUiState
import org.edranor.omnix.feature.valuation.ui.formatTwoDecimals

/**
 * Resolved valuation context and auto-derived replacement hint for the Inventory Allocation Dialog's Valuation tab.
 */
internal data class InventoryValuationPreview(
    val activeCertService: String?,
    val activeCertGrade: String?,
    val conditionMultiplier: Double,
    val unitsPerSpecimen: Int,
    val formatMultiplier: Double,
    val derivedReplacementHint: String,
)

/**
 * Pure helper computing the derived replacement preview and normalized specimen inputs for
 * [InventoryAllocationDialog] without cluttering the Compose tree.
 */
internal object InventoryValuationPreviewHelper {
    private val FALLBACK_DEFAULTS =
        ReplacementDefaults(
            multiplier = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER,
            floor = SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR,
            useCatalogBaseline = SettingsRepository.DEFAULT_REPLACEMENT_USE_CATALOG_BASELINE,
            catalogPercent = SettingsRepository.DEFAULT_REPLACEMENT_CATALOG_PERCENT,
            applyFloorToCatalogBaseline = SettingsRepository.DEFAULT_REPLACEMENT_APPLY_FLOOR_TO_CATALOG,
            roundingStep = SettingsRepository.DEFAULT_VALUATION_ROUNDING_STEP,
        )

    @Suppress("LongParameterList")
    fun computePreview(
        valuationState: ValuationWorkbenchUiState?,
        catalogItem: ReferenceItemModel?,
        itemCategoryId: String?,
        selectedCondition: ConditionModel?,
        fallbackConditionCode: String?,
        certServiceStr: String,
        certGradeStr: String,
        currency: String,
        currentValueStr: String,
        unitsPerSpecimenStr: String,
        formatMultiplierStr: String,
    ): InventoryValuationPreview {
        val activeCertService = certServiceStr.trim().takeIf { it.isNotEmpty() }
        val activeCertGrade = certGradeStr.trim().takeIf { it.isNotEmpty() }
        val conditionMultiplier =
            selectedCondition?.valueMultiplier ?: ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER
        val parsedUnits = (unitsPerSpecimenStr.toIntOrNull() ?: 1).coerceAtLeast(1)
        val parsedFormatMult = (formatMultiplierStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0)

        val inferredMarketState =
            ValuationWorkbenchEngine.resolveMarketState(
                explicitMarketState = selectedCondition?.marketState,
                conditionCode = selectedCondition?.code ?: fallbackConditionCode,
                conditionDescription = selectedCondition?.description,
                certService = activeCertService,
                certGrade = activeCertGrade,
            )
        val effectiveDefaults =
            valuationState?.effectiveReplacementDefaults(itemCategoryId) ?: FALLBACK_DEFAULTS
        val preferredCatalogNames =
            valuationState?.preferredCatalogNames(itemCategoryId, catalogItem?.countryId?.value).orEmpty()
        val ratesToBase = valuationState?.ratesToBase ?: emptyMap()
        val baselines = valuationState?.catalogBaselines.orEmpty()

        val crossStateFallback =
            CrossStateReplacementResolver.resolveFallbackIfNeeded(
                useCatalogBaseline = effectiveDefaults.useCatalogBaseline,
                rules = valuationState?.valuationRules.orEmpty(),
                baselines = baselines,
                categoryId = itemCategoryId,
                countryId = catalogItem?.countryId?.value,
                issueYear = catalogItem?.issueYear?.toInt(),
                marketState = inferredMarketState,
                targetCurrency = currency,
                ratesToBase = ratesToBase,
                preferredCatalogNames = preferredCatalogNames,
            )
        val derivedReplacement =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = currency,
                ratesToBase = ratesToBase,
                defaults = effectiveDefaults,
                itemCurrency = currency,
                replacementValueOverride = null,
                currentValue = currentValueStr.toDoubleOrNull(),
                marketState = inferredMarketState,
                baselines = baselines,
                preferredCatalogNames = preferredCatalogNames,
                conditionMultiplier = conditionMultiplier,
                unitsPerSpecimen = parsedUnits,
                formatMultiplier = parsedFormatMult,
                crossStateFallback = crossStateFallback,
            )
        val hint =
            derivedReplacement?.let {
                "Auto: ${it.currencyCode} ${formatTwoDecimals(it.amount)} (${it.source.displayLabel})"
            } ?: "Auto from catalog or resale"

        return InventoryValuationPreview(
            activeCertService = activeCertService,
            activeCertGrade = activeCertGrade,
            conditionMultiplier = conditionMultiplier,
            unitsPerSpecimen = parsedUnits,
            formatMultiplier = parsedFormatMult,
            derivedReplacementHint = hint,
        )
    }
}

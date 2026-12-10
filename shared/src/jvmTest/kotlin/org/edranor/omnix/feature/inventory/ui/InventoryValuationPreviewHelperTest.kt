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

import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InventoryValuationPreviewHelperTest {
    @Test
    fun computePreviewAppliesCrossStateFallbackAndFormatsHint() {
        val valState =
            ValuationWorkbenchUiState(
                currencies = listOf(CurrencyModel(code = "GBP", name = "Pound", symbol = "£", isBase = true, rateToBase = 1.0)),
                catalogBaselines =
                    listOf(
                        CatalogBaselineModel(
                            id = "b_mnh",
                            referenceItemId = "gb461",
                            catalogSource = "Stanley Gibbons 2015",
                            marketState = "mint_unhinged",
                            catalogValue = 70.0,
                            currencyCode = "GBP",
                        ),
                    ),
                valuationRules =
                    listOf(
                        ValuationRuleModel(
                            id = "r_mnh",
                            name = "MNH",
                            priority = 10,
                            categoryId = "stamps",
                            marketState = "mint_unhinged",
                            ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                            multiplier = 0.25,
                        ),
                        ValuationRuleModel(
                            id = "r_mh",
                            name = "MH from MNH",
                            priority = 10,
                            categoryId = "stamps",
                            marketState = "mint_hinged",
                            sourceBaselineState = "mint_unhinged",
                            ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                            multiplier = 0.10,
                        ),
                    ),
                replacementValueMultiplier = 1.5,
                replacementValueFloor = 0.10,
                replacementUseCatalogBaseline = true,
                replacementCatalogPercent = 50.0,
            )
        val ref =
            ReferenceItemModel(
                id = "gb461",
                categoryId = CategoryId("stamps"),
                countryId = CountryId("gb"),
                issueYear = 1937L,
                title = "King George VI",
            )
        val condition =
            ConditionModel(
                id = 1L,
                categoryId = "stamps",
                code = "MH",
                description = "Mint Hinged",
                valueMultiplier = 1.0,
            )

        val preview =
            InventoryValuationPreviewHelper.computePreview(
                valuationState = valState,
                catalogItem = ref,
                itemCategoryId = "stamps",
                selectedCondition = condition,
                fallbackConditionCode = null,
                certServiceStr = "  ",
                certGradeStr = "",
                currency = "GBP",
                currentValueStr = "7.00",
                unitsPerSpecimenStr = "1",
                formatMultiplierStr = "1.0",
            )

        assertEquals(null, preview.activeCertService)
        assertEquals(1, preview.unitsPerSpecimen)
        assertTrue(preview.derivedReplacementHint.contains("GBP 14.00"))
        assertTrue(preview.derivedReplacementHint.contains("Catalog Baseline"))

        val emptyPreview =
            InventoryValuationPreviewHelper.computePreview(
                valuationState = null,
                catalogItem = null,
                itemCategoryId = null,
                selectedCondition = null,
                fallbackConditionCode = null,
                certServiceStr = "",
                certGradeStr = "",
                currency = "GBP",
                currentValueStr = "",
                unitsPerSpecimenStr = "0",
                formatMultiplierStr = "-1",
            )
        assertEquals(1, emptyPreview.unitsPerSpecimen)
        assertEquals(0.0, emptyPreview.formatMultiplier)
        assertEquals("Auto from catalog or resale", emptyPreview.derivedReplacementHint)
    }
}

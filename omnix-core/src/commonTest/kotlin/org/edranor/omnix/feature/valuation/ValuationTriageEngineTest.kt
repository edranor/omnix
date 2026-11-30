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

package org.edranor.omnix.feature.valuation

import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.CertificationDetails
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ValuationTriageEngineTest {
    private val rates = mapOf("USD" to 1.0, "GBP" to 1.25)

    private fun sampleRef(
        id: String,
        title: String,
        categoryId: String = "cat_coins",
        issueYear: Long = 1921L,
        details: Map<String, String> = emptyMap(),
    ): ReferenceItemModel =
        ReferenceItemModel(
            id = id,
            categoryId = CategoryId(categoryId),
            countryId = CountryId("co_us"),
            title = title,
            issueYear = issueYear,
            catalogCode = "KM 110",
            details = details,
        )

    @Test
    fun evaluateTriageIdentifiesHighValueUnvaluedBelowMeltStaleAndBulk() {
        val silverRef =
            sampleRef(
                id = "ref_silver",
                title = "Morgan Dollar 1921",
                details = mapOf("Weight" to "26.73 g", "Composition" to "Silver (.900)"),
            )
        val stampRef = sampleRef(id = "ref_stamp", title = "Common 1980 10p", categoryId = "cat_stamps", issueYear = 1980L)

        val items =
            listOf(
                // High-value certified unvalued + below melt
                InventoryItemModel(
                    id = "inv_cert",
                    referenceItemId = "ref_silver",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    conditionCode = "XF",
                    financialDetails = FinancialDetails(currency = "USD", purchasePrice = 45.0, currentValue = null),
                    certification = CertificationDetails("PCGS", "12345", "MS63"),
                ),
                // Valued below melt + stale review (> 365 days)
                InventoryItemModel(
                    id = "inv_stale_melt",
                    referenceItemId = "ref_silver",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    conditionCode = "VF",
                    financialDetails =
                        FinancialDetails(
                            currency = "USD",
                            purchasePrice = 15.0,
                            currentValue = 18.0,
                            valuationReviewedAt = "2024-01-01",
                        ),
                ),
                // Common unvalued bulk candidate
                InventoryItemModel(
                    id = "inv_common",
                    referenceItemId = "ref_stamp",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    conditionCode = "Used",
                    financialDetails = FinancialDetails(currency = "USD", purchasePrice = null, currentValue = null),
                ),
            )

        val triage =
            ValuationTriageEngine.evaluateTriage(
                inventoryItems = items,
                referenceItemsById = mapOf("ref_silver" to silverRef, "ref_stamp" to stampRef),
                spotRates = listOf(MetalSpotRateModel("XAG", 30.0, "USD")),
                ratesToBase = rates,
                baseCurrency = "USD",
                todayIso = "2026-11-30",
            )

        assertTrue(triage.any { it.inventoryItemId == "inv_cert" && it.category == TriageCategory.HIGH_VALUE_UNVALUED })
        assertTrue(triage.any { it.inventoryItemId == "inv_stale_melt" && it.category == TriageCategory.BELOW_MELT })
        assertTrue(triage.any { it.inventoryItemId == "inv_stale_melt" && it.category == TriageCategory.STALE_REVIEW })
        assertTrue(triage.any { it.inventoryItemId == "inv_common" && it.category == TriageCategory.BULK_CANDIDATE })
    }

    @Test
    fun previewBatchRulesSkipsLockedAndActiveStorefrontListings() {
        val ref = sampleRef(id = "ref_1", title = "Penny Black", categoryId = "cat_stamps", issueYear = 1840L)
        val baseline =
            CatalogBaselineModel(
                id = "b1",
                referenceItemId = "ref_1",
                marketState = "used",
                catalogValue = 200.0,
                currencyCode = "GBP",
                catalogSource = "SG 2026",
            )
        val rule =
            ValuationRuleModel(
                id = "r1",
                name = "Classic 35%",
                categoryId = "cat_stamps",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.35,
                currencyCode = "GBP",
                priority = 10,
            )

        val invUnlocked =
            InventoryItemModel(
                id = "inv_open",
                referenceItemId = "ref_1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 50.0, valuationLocked = false),
            )
        val invLocked =
            InventoryItemModel(
                id = "inv_locked",
                referenceItemId = "ref_1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 120.0, valuationLocked = true),
            )
        val invListed =
            InventoryItemModel(
                id = "inv_listed",
                referenceItemId = "ref_1",
                conditionId = null,
                status = InventoryStatus.FOR_SALE,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 95.0, valuationLocked = false),
            )

        val preview =
            ValuationTriageEngine.previewBatchRules(
                inventoryItems = listOf(invUnlocked, invLocked, invListed),
                referenceItemsById = mapOf("ref_1" to ref),
                baselinesByRefId = mapOf("ref_1" to listOf(baseline)),
                rules = listOf(rule),
                ratesToBase = rates,
                baseCurrency = "GBP",
                protectedStorefrontInventoryIds = setOf("inv_listed"),
            )

        val openRow = preview.first { it.inventoryItemId == "inv_open" }
        assertTrue(openRow.isApplicable)
        assertEquals(70.0, openRow.newValue)
        assertEquals(ValuationBasis.CATALOG_RULE, openRow.basis)

        val lockedRow = preview.first { it.inventoryItemId == "inv_locked" }
        assertFalse(lockedRow.isApplicable)
        assertNotNull(lockedRow.skippedReason)
        assertTrue(lockedRow.skippedReason!!.contains("Locked"))

        val listedRow = preview.first { it.inventoryItemId == "inv_listed" }
        assertFalse(listedRow.isApplicable)
        assertNotNull(listedRow.skippedReason)
        assertTrue(listedRow.skippedReason!!.contains("Storefront"))
    }
}

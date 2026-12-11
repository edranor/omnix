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
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.QuickPricingFilter
import org.edranor.omnix.feature.valuation.domain.QuickPricingSort
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.TriageItem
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
        assertTrue(lockedRow.skippedReason.contains("Locked"))

        val listedRow = preview.first { it.inventoryItemId == "inv_listed" }
        assertFalse(listedRow.isApplicable)
        assertNotNull(listedRow.skippedReason)
        assertTrue(listedRow.skippedReason.contains("Storefront"))
    }

    @Test
    fun triageAndBatchPreviewUseDisplayTitleFallbackWhenTitleIsNull() {
        val refWithDerived =
            ReferenceItemModel(
                id = "ref_derived",
                title = null,
                countryName = "Great Britain",
                issueYear = 1953,
                faceValue = "1 Shilling",
                catalogCode = "KM#890",
            )
        val refEmpty =
            ReferenceItemModel(
                id = "ref_empty",
                title = null,
            )
        val invDerived =
            InventoryItemModel(
                id = "inv_derived",
                referenceItemId = "ref_derived",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails = FinancialDetails(currency = "GBP", purchasePrice = 50.0, currentValue = null),
            )
        val invEmpty =
            InventoryItemModel(
                id = "inv_empty",
                referenceItemId = "ref_empty",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails = FinancialDetails(currency = "GBP", purchasePrice = 50.0, currentValue = null),
            )

        val triage =
            ValuationTriageEngine.evaluateTriage(
                inventoryItems = listOf(invDerived, invEmpty),
                referenceItemsById = mapOf("ref_derived" to refWithDerived, "ref_empty" to refEmpty),
                spotRates = emptyList(),
                ratesToBase = rates,
                baseCurrency = "GBP",
                todayIso = "2026-12-07",
            )

        val derivedRow = triage.first { it.inventoryItemId == "inv_derived" }
        assertEquals("Great Britain 1953 One Shilling", derivedRow.title)
        val emptyRow = triage.first { it.inventoryItemId == "inv_empty" }
        assertEquals("Untitled Item", emptyRow.title)

        val rule =
            ValuationRuleModel(
                id = "r1",
                name = "Bulk",
                ruleType = ValuationRuleType.BULK_FLOOR,
                fixedFloorValue = 0.25,
                currencyCode = "GBP",
            )
        val preview =
            ValuationTriageEngine.previewBatchRules(
                inventoryItems = listOf(invDerived, invEmpty),
                referenceItemsById = mapOf("ref_derived" to refWithDerived, "ref_empty" to refEmpty),
                baselinesByRefId = emptyMap(),
                rules = listOf(rule),
                ratesToBase = rates,
                baseCurrency = "GBP",
            )
        assertEquals("Great Britain 1953 One Shilling", preview.first { it.inventoryItemId == "inv_derived" }.title)
        assertEquals("Untitled Item", preview.first { it.inventoryItemId == "inv_empty" }.title)
    }

    @Test
    fun filterQuickPricingItemsAppliesCategoryCountryYearOwnershipBaselineAndSearch() {
        val gbStamp =
            ReferenceItemModel(
                id = "ref_gb_stamp",
                title = "Penny Black",
                categoryId = CategoryId("cat_stp"),
                countryId = CountryId("gb"),
                countryName = "Great Britain",
                issueYear = 1840,
                catalogCode = "SG1",
            )
        val gbCoin =
            ReferenceItemModel(
                id = "ref_gb_coin",
                title = "Crown",
                categoryId = CategoryId("cat_cn"),
                countryId = CountryId("gb"),
                countryName = "Great Britain",
                issueYear = 1953,
                catalogCode = "KM894",
            )
        val frStamp =
            ReferenceItemModel(
                id = "ref_fr_stamp",
                title = "Ceres 20c",
                categoryId = CategoryId("cat_stp"),
                countryId = CountryId("fr"),
                countryName = "France",
                issueYear = 1849,
                catalogCode = "YT3",
            )
        val all = listOf(gbStamp, gbCoin, frStamp)
        val owned = setOf("ref_gb_stamp", "ref_gb_coin")
        val baselines =
            mapOf(
                "ref_gb_stamp" to
                    listOf(
                        CatalogBaselineModel(
                            referenceItemId = "ref_gb_stamp",
                            marketState = "used",
                            catalogValue = 300.0,
                            currencyCode = "GBP",
                            catalogSource = "SG",
                        ),
                    ),
            )

        // Category + Country
        val gbStamps =
            ValuationTriageEngine.filterQuickPricingItems(
                all,
                QuickPricingFilter(categoryId = "cat_stp", countryId = "gb"),
            )
        assertEquals(listOf("ref_gb_stamp"), gbStamps.map { it.id })

        // Year range
        val modern =
            ValuationTriageEngine.filterQuickPricingItems(
                all,
                QuickPricingFilter(yearFrom = 1900, yearTo = 1960),
            )
        assertEquals(listOf("ref_gb_coin"), modern.map { it.id })

        // Owned only + Missing baseline for "used"
        val ownedMissing =
            ValuationTriageEngine.filterQuickPricingItems(
                all,
                QuickPricingFilter(ownedOnly = true, missingBaselineOnly = true, targetMarketState = "used"),
                ownedReferenceItemIds = owned,
                baselinesByRefId = baselines,
            )
        assertEquals(listOf("ref_gb_coin"), ownedMissing.map { it.id })

        // Multi-token search across country + year + title
        val searchMatch =
            ValuationTriageEngine.filterQuickPricingItems(
                all,
                QuickPricingFilter(searchQuery = "france 1849 ceres"),
            )
        assertEquals(listOf("ref_fr_stamp"), searchMatch.map { it.id })

        // Missing baseline scoped to a specific catalog source (SG 2026 vs existing SG)
        val missingSg2026 =
            ValuationTriageEngine.filterQuickPricingItems(
                all,
                QuickPricingFilter(
                    ownedOnly = true,
                    missingBaselineOnly = true,
                    targetMarketState = "used",
                    targetCatalogSource = "SG 2026",
                ),
                ownedReferenceItemIds = owned,
                baselinesByRefId = baselines,
            )
        assertEquals(listOf("ref_gb_stamp", "ref_gb_coin"), missingSg2026.map { it.id })

        // Sorting by year ascending and catalog code
        val byYearAsc =
            ValuationTriageEngine.filterQuickPricingItems(
                listOf(gbCoin, frStamp, gbStamp),
                QuickPricingFilter(sortBy = QuickPricingSort.YEAR_ASC),
            )
        assertEquals(listOf("ref_gb_stamp", "ref_fr_stamp", "ref_gb_coin"), byYearAsc.map { it.id })

        val byCode =
            ValuationTriageEngine.filterQuickPricingItems(
                listOf(frStamp, gbStamp, gbCoin),
                QuickPricingFilter(sortBy = QuickPricingSort.CATALOG_CODE),
            )
        assertEquals(listOf("ref_gb_coin", "ref_gb_stamp", "ref_fr_stamp"), byCode.map { it.id })
    }

    @Test
    fun formatCatalogSourceHandlesPublisherAndEditionCombinations() {
        assertEquals("Stanley Gibbons 2026", ValuationTriageEngine.formatCatalogSource(" Stanley Gibbons ", 2026))
        assertEquals("Stanley Gibbons", ValuationTriageEngine.formatCatalogSource("Stanley Gibbons", null))
        assertEquals("Catalog 2025", ValuationTriageEngine.formatCatalogSource("   ", 2025))
        assertEquals("Catalog 2025", ValuationTriageEngine.formatCatalogSource(null, 2025))
        assertEquals("", ValuationTriageEngine.formatCatalogSource(null, null))
    }

    @Test
    fun findMatchingBaselineAndDirtyCheckRespectStateSourceValueAndCurrency() {
        val sg2025 =
            CatalogBaselineModel(
                id = "b1",
                referenceItemId = "ref1",
                marketState = "used",
                catalogValue = 12.50,
                currencyCode = "GBP",
                catalogSource = "SG 2025",
            )
        val sg2026 =
            CatalogBaselineModel(
                id = "b2",
                referenceItemId = "ref1",
                marketState = "used",
                catalogValue = 15.00,
                currencyCode = "GBP",
                catalogSource = "SG 2026",
            )
        val list = listOf(sg2025, sg2026)

        assertEquals("b2", ValuationTriageEngine.findMatchingBaseline(list, "USED", "sg 2026")?.id)
        assertEquals("b1", ValuationTriageEngine.findMatchingBaseline(list, "used", null)?.id)
        assertEquals(null, ValuationTriageEngine.findMatchingBaseline(list, "mnh", "SG 2026"))

        assertFalse(ValuationTriageEngine.isBaselineValueChanged(sg2026, 15.002, "gbp"))
        assertTrue(ValuationTriageEngine.isBaselineValueChanged(sg2026, 15.01, "GBP"))
        assertTrue(ValuationTriageEngine.isBaselineValueChanged(sg2026, 15.00, "EUR"))
        assertTrue(ValuationTriageEngine.isBaselineValueChanged(null, 15.00, "GBP"))
    }

    @Test
    fun computePortfolioSummaryConvertsCurrenciesAndCountsCoverageAndAlerts() {
        val rates = mapOf("GBP" to 1.0, "USD" to 0.8)
        val ownedValued =
            InventoryItemModel(
                id = "i1",
                referenceItemId = "r1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", purchasePrice = 100.0, currentValue = 150.0, valuationLocked = true),
            )
        val ownedUsdUnvalued =
            InventoryItemModel(
                id = "i2",
                referenceItemId = "r2",
                conditionId = null,
                status = InventoryStatus.FOR_SALE,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "USD", purchasePrice = 50.0, currentValue = null),
            )
        val soldIgnored =
            InventoryItemModel(
                id = "i3",
                referenceItemId = "r3",
                conditionId = null,
                status = InventoryStatus.SOLD,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", purchasePrice = 999.0, currentValue = 999.0),
            )
        val triage =
            listOf(
                TriageItem(TriageCategory.BELOW_MELT, "i1", "r1", "Coin", null, null, "GBP", 100.0, 150.0, 200.0, "Below melt"),
                TriageItem(TriageCategory.STALE_REVIEW, "i1", "r1", "Coin", null, null, "GBP", 100.0, 150.0, null, "Stale"),
            )

        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = listOf(ownedValued, ownedUsdUnvalued, soldIgnored),
                triageItems = triage,
                ratesToBase = rates,
                baseCurrency = "GBP",
            )

        assertEquals(2, summary.ownedCount)
        assertEquals(1, summary.valuedCount)
        assertEquals(1, summary.unvaluedCount)
        assertEquals(50, summary.coveragePercent)
        assertEquals(1, summary.lockedCount)
        assertEquals(1, summary.belowMeltCount)
        assertEquals(1, summary.staleCount)
        assertEquals(150.0, summary.totalEstimatedValue, 0.001)
        assertEquals(140.0, summary.totalCostBasis, 0.001)
        assertEquals(10.0, summary.unrealizedGainLoss, 0.001)
    }

    @Test
    fun summarizeMarketCompsComputesMedianExcludesFlaggedAndDetectsValuationDrift() {
        val rates = mapOf("GBP" to 1.0, "USD" to 0.8)
        val ref = ReferenceItemModel(id = "r1", title = "Penny Black", catalogCode = "SG1")
        val inv =
            InventoryItemModel(
                id = "i1",
                referenceItemId = "r1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 80.0),
            )
        val comps =
            listOf(
                MarketCompModel(
                    id = "c1",
                    referenceItemId = "r1",
                    marketState = "used",
                    salePrice = 100.0,
                    currencyCode = "GBP",
                    saleDate = "2026-10-01",
                    sourceName = "eBay",
                ),
                MarketCompModel(
                    id = "c2",
                    referenceItemId = "r1",
                    marketState = "used",
                    salePrice = 150.0,
                    currencyCode = "USD",
                    saleDate = "2026-11-15",
                    sourceName = "Delcampe",
                ),
                MarketCompModel(
                    id = "c3",
                    referenceItemId = "r1",
                    marketState = "used",
                    salePrice = 999.0,
                    currencyCode = "GBP",
                    saleDate = "2026-12-01",
                    sourceName = "Outlier",
                    isExcluded = true,
                ),
            )

        val rows =
            ValuationTriageEngine.summarizeMarketComps(
                marketComps = comps,
                inventoryItems = listOf(inv),
                referenceItemsById = mapOf("r1" to ref),
                ratesToBase = rates,
                baseCurrency = "GBP",
            )

        assertEquals(1, rows.size)
        val row = rows.first()
        assertEquals(2, row.compCount)
        // c1 = 100 GBP, c2 = 150 * 0.8 = 120 GBP -> median = 110 GBP
        assertEquals(110.0, row.medianValue, 0.001)
        assertEquals("2026-11-15", row.latestSaleDate)
        assertEquals("i1", row.ownedInventoryItemId)
        assertTrue(row.disagreesWithValuation)
        assertFalse(row.isLockedOrProtected)
    }

    @Test
    fun computePortfolioSummaryAggregatesHybridReplacementValues() {
        val invOverride =
            InventoryItemModel(
                id = "i1",
                referenceItemId = "r1",
                conditionId = 1L,
                conditionCode = "MNH",
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 100.0, replacementValue = 180.0),
            )
        val invCatalog =
            InventoryItemModel(
                id = "i2",
                referenceItemId = "r2",
                conditionId = 2L,
                conditionCode = "Used",
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 20.0),
            )
        val invCommon =
            InventoryItemModel(
                id = "i3",
                referenceItemId = "r3",
                conditionId = 2L,
                conditionCode = "Used",
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 0.01),
            )
        val baselinesByRef =
            mapOf(
                "r2" to
                    listOf(
                        CatalogBaselineModel(
                            id = "b1",
                            referenceItemId = "r2",
                            marketState = "used",
                            catalogValue = 65.0,
                            currencyCode = "GBP",
                            catalogSource = "SG 2026",
                        ),
                    ),
            )

        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = listOf(invOverride, invCatalog, invCommon),
                triageItems = emptyList(),
                ratesToBase = rates,
                baseCurrency = "GBP",
                baselinesByRefId = baselinesByRef,
            )

        // Resale: 100 + 20 + 0.01 = 120.01
        assertEquals(120.01, summary.totalEstimatedValue, 0.001)
        // Replacement: 180 (override) + 65 (catalog baseline) + 0.10 (derived floor) = 245.10
        assertEquals(245.10, summary.totalReplacementValue, 0.001)

        // Custom multiplier & floor from Settings should be respected
        val customSummary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = listOf(invCommon),
                triageItems = emptyList(),
                ratesToBase = rates,
                baseCurrency = "GBP",
                replacementMultiplier = 2.0,
                replacementFloor = 0.05,
            )
        assertEquals(0.05, customSummary.totalReplacementValue, 0.001)

        // Per-category overrides apply independently within the same multi-category database
        val invNote =
            InventoryItemModel(
                id = "i4",
                referenceItemId = "r4",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 0.01),
            )
        val multiCategorySummary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = listOf(invCommon, invNote),
                triageItems = emptyList(),
                ratesToBase = rates,
                baseCurrency = "GBP",
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                referenceItemsById =
                    mapOf(
                        "r3" to ReferenceItemModel(id = "r3", title = "Common Stamp", categoryId = CategoryId("cat_stamps")),
                        "r4" to ReferenceItemModel(id = "r4", title = "Common Note", categoryId = CategoryId("cat_notes")),
                    ),
                categoryReplacementOverrides =
                    mapOf(
                        "cat_stamps" to
                            org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(
                                multiplier = 2.0,
                                floor = 0.05,
                            ),
                        "cat_notes" to
                            org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(
                                multiplier = 1.4,
                                floor = 0.50,
                            ),
                    ),
            )
        // 0.05 (stamp floor) + 0.50 (banknote floor) = 0.55
        assertEquals(0.55, multiCategorySummary.totalReplacementValue, 0.001)
    }

    @Test
    fun previewBatchRulesComputesProjectedReplacementUsingCategoryOverridesAndItemOverrides() {
        val stampRef = ReferenceItemModel(id = "r_stp", title = "Common Stamp", categoryId = CategoryId("cat_stamps"))
        val noteRef = ReferenceItemModel(id = "r_note", title = "Common Note", categoryId = CategoryId("cat_notes"))
        val invStamp =
            InventoryItemModel(
                id = "i_stp",
                referenceItemId = "r_stp",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = null),
            )
        val invNoteWithOverride =
            InventoryItemModel(
                id = "i_note",
                referenceItemId = "r_note",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = null, replacementValue = 2.00),
            )
        val bulkRule =
            ValuationRuleModel(
                id = "bulk_1",
                name = "Bulk 1p",
                ruleType = ValuationRuleType.BULK_FLOOR,
                fixedFloorValue = 0.01,
                currencyCode = "GBP",
                priority = 10,
            )
        val settings =
            org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings(
                databaseDefault =
                    org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(multiplier = 1.5, floor = 0.10),
                appDefault =
                    org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(multiplier = 1.5, floor = 0.10),
                hasDatabaseOverride = false,
                categoryOverrides =
                    mapOf(
                        "cat_stamps" to
                            org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(multiplier = 2.0, floor = 0.05),
                    ),
            )

        val preview =
            ValuationTriageEngine.previewBatchRules(
                inventoryItems = listOf(invStamp, invNoteWithOverride),
                referenceItemsById = mapOf("r_stp" to stampRef, "r_note" to noteRef),
                baselinesByRefId = emptyMap(),
                rules = listOf(bulkRule),
                ratesToBase = rates,
                baseCurrency = "GBP",
                replacementSettings = settings,
            )

        val stampRow = preview.first { it.inventoryItemId == "i_stp" }
        assertEquals(0.01, stampRow.newValue!!, 0.001)
        assertEquals(0.05, stampRow.projectedReplacementValue!!, 0.001)

        val noteRow = preview.first { it.inventoryItemId == "i_note" }
        assertEquals(0.01, noteRow.newValue!!, 0.001)
        // Manual replacement override (2.00) is preserved
        assertEquals(2.00, noteRow.projectedReplacementValue!!, 0.001)
    }

    @Test
    fun summarizeMarketCompsPrioritizesRecentSalesAndFlagsStaleGroups() {
        val refRecent = ReferenceItemModel(id = "r_recent", title = "Penny Black", catalogCode = "SG 1")
        val refStale = ReferenceItemModel(id = "r_stale", title = "Old Comp Only", catalogCode = "SG 2")
        val comps =
            listOf(
                // Old 2021 comp (outside 24-month window from 2026-12-10)
                MarketCompModel(
                    id = "c_old",
                    referenceItemId = "r_recent",
                    marketState = "used",
                    salePrice = 50.0,
                    currencyCode = "GBP",
                    saleDate = "2021-05-01",
                    sourceName = "eBay Sold",
                ),
                // Recent 2026 comp (inside 24-month window)
                MarketCompModel(
                    id = "c_new",
                    referenceItemId = "r_recent",
                    marketState = "used",
                    salePrice = 120.0,
                    currencyCode = "GBP",
                    saleDate = "2026-06-15",
                    sourceName = "eBay Sold",
                ),
                // Stale-only item (all comps older than 24 months)
                MarketCompModel(
                    id = "c_stale_only",
                    referenceItemId = "r_stale",
                    marketState = "used",
                    salePrice = 30.0,
                    currencyCode = "GBP",
                    saleDate = "2022-01-10",
                    sourceName = "Delcampe",
                ),
            )

        val summaries =
            ValuationTriageEngine.summarizeMarketComps(
                marketComps = comps,
                inventoryItems = emptyList(),
                referenceItemsById = mapOf("r_recent" to refRecent, "r_stale" to refStale),
                ratesToBase = rates,
                baseCurrency = "GBP",
                todayIso = "2026-12-10",
            )

        val recentRow = summaries.first { it.referenceItemId == "r_recent" }
        assertEquals(2, recentRow.compCount)
        assertEquals(1, recentRow.recentCompCount)
        assertFalse(recentRow.isStaleComps)
        // Median uses recent comp only (120.0), not average with 2021 comp (85.0)
        assertEquals(120.0, recentRow.medianValue, 0.01)

        val staleRow = summaries.first { it.referenceItemId == "r_stale" }
        assertEquals(1, staleRow.compCount)
        assertEquals(0, staleRow.recentCompCount)
        assertTrue(staleRow.isStaleComps)
        assertEquals(30.0, staleRow.medianValue, 0.01)
    }

    @Test
    fun computePortfolioSummaryBreaksDownKeyVersusBulkItems() {
        fun ownedItem(
            id: String,
            refId: String,
            currentValue: Double?,
        ) = InventoryItemModel(
            id = id,
            referenceItemId = refId,
            conditionId = null,
            status = InventoryStatus.OWNED,
            customAttributes = "{}",
            financialDetails = FinancialDetails(currency = "GBP", currentValue = currentValue),
        )

        val items =
            listOf(
                ownedItem(id = "i1", refId = "r1", currentValue = 50.0),
                ownedItem(id = "i2", refId = "r2", currentValue = 5.0),
                ownedItem(id = "i3", refId = "r3", currentValue = 0.10),
                ownedItem(id = "i4", refId = "r4", currentValue = 0.50),
                ownedItem(id = "i5", refId = "r5", currentValue = null),
            )

        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = items,
                triageItems = emptyList(),
                ratesToBase = rates,
                baseCurrency = "GBP",
                keyItemThreshold = 5.0,
            )

        assertEquals(2, summary.keyItemCount)
        assertEquals(55.0, summary.keyEstimatedValue, 0.001)
        assertEquals(2, summary.bulkItemCount)
        assertEquals(0.60, summary.bulkEstimatedValue, 0.001)
        assertEquals(55.60, summary.totalEstimatedValue, 0.001)
    }

    @Test
    fun evaluateTriageSurfacesLowConfidenceKeyAndCertifiedItemsWithoutSpammingBulkItems() {
        val refOldCat = ReferenceItemModel(id = "r_old_cat", title = "GB 461", issueYear = 1937L)
        val refStaleComp = ReferenceItemModel(id = "r_stale_comp", title = "Morgan Dollar", issueYear = 1921L)
        val refBulk = ReferenceItemModel(id = "r_bulk", title = "Common 1p", issueYear = 1990L)
        val refCertLow = ReferenceItemModel(id = "r_cert", title = "Slabbed Cent", issueYear = 1909L)

        val oldMnhBaseline =
            CatalogBaselineModel(
                id = "b_old",
                referenceItemId = "r_old_cat",
                catalogSource = "Stanley Gibbons 2015",
                marketState = "mint_unhinged",
                catalogValue = 70.0,
                currencyCode = "GBP",
            )
        val freshUsedBaseline =
            CatalogBaselineModel(
                id = "b_fresh_used",
                referenceItemId = "r_old_cat",
                catalogSource = "Stanley Gibbons 2026",
                marketState = "used",
                catalogValue = 2.0,
                currencyCode = "GBP",
            )
        val mhCrossRule =
            ValuationRuleModel(
                id = "r_mh",
                name = "MH from MNH",
                priority = 10,
                marketState = "mint_hinged",
                sourceBaselineState = "mint_unhinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.10,
            )
        val staleComp =
            MarketCompModel(
                id = "c_stale",
                referenceItemId = "r_stale_comp",
                marketState = "unc_raw",
                salePrice = 45.0,
                currencyCode = "GBP",
                saleDate = "2022-01-10",
                sourceName = "eBay",
            )

        val items =
            listOf(
                // Unlocked key MH item using 2015 cross-state MNH baseline (£7.00 >= £5.00) -> FLAGGED
                InventoryItemModel(
                    id = "inv_old_cat",
                    referenceItemId = "r_old_cat",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "MH",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 7.0,
                            valuationBasis = ValuationBasis.CATALOG_RULE.name,
                            valuationReviewedAt = "2026-10-01",
                        ),
                ),
                // Unlocked key item relying on stale comps (£45.00) -> FLAGGED
                InventoryItemModel(
                    id = "inv_stale_comp",
                    referenceItemId = "r_stale_comp",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "UNC",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 45.0,
                            valuationBasis = ValuationBasis.COMPS_MEDIAN.name,
                            valuationReviewedAt = "2026-10-01",
                        ),
                ),
                // Locked item relying on old catalog -> NOT flagged (locked is HIGH confidence)
                InventoryItemModel(
                    id = "inv_locked",
                    referenceItemId = "r_old_cat",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "MNH",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 17.50,
                            valuationBasis = ValuationBasis.CATALOG_RULE.name,
                            valuationLocked = true,
                            valuationReviewedAt = "2026-10-01",
                        ),
                ),
                // Common uncertified £0.10 bulk-floor item -> NOT spammed into Low Confidence triage
                InventoryItemModel(
                    id = "inv_bulk",
                    referenceItemId = "r_bulk",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "Used",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 0.10,
                            valuationBasis = ValuationBasis.BULK_FLOOR.name,
                            valuationReviewedAt = "2026-10-01",
                        ),
                ),
                // Certified item sitting on a bulk floor even below £5.00 -> FLAGGED
                InventoryItemModel(
                    id = "inv_cert_bulk",
                    referenceItemId = "r_cert",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "UNC",
                    customAttributes = "{}",
                    certification = CertificationDetails(service = "PCGS", certNumber = "123456", grade = "MS-64"),
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 2.0,
                            valuationBasis = ValuationBasis.BULK_FLOOR.name,
                            valuationReviewedAt = "2026-10-01",
                        ),
                ),
            )

        val triage =
            ValuationTriageEngine.evaluateTriage(
                inventoryItems = items,
                referenceItemsById =
                    mapOf(
                        refOldCat.id to refOldCat,
                        refStaleComp.id to refStaleComp,
                        refBulk.id to refBulk,
                        refCertLow.id to refCertLow,
                    ),
                spotRates = emptyList(),
                ratesToBase = rates,
                baseCurrency = "GBP",
                todayIso = "2026-12-10",
                baselinesByRefId = mapOf("r_old_cat" to listOf(oldMnhBaseline, freshUsedBaseline)),
                compsByRefId = mapOf("r_stale_comp" to listOf(staleComp)),
                rules = listOf(mhCrossRule),
            )

        val lowConfidence = triage.filter { it.category == TriageCategory.LOW_CONFIDENCE }
        assertEquals(setOf("inv_old_cat", "inv_stale_comp", "inv_cert_bulk"), lowConfidence.map { it.inventoryItemId }.toSet())
        assertTrue(lowConfidence.first { it.inventoryItemId == "inv_old_cat" }.reason.contains("2015"))
        assertTrue(lowConfidence.first { it.inventoryItemId == "inv_stale_comp" }.reason.contains("stale"))
    }

    @Test
    fun evaluateTriage_routesHighCatalogBaselineUnvaluedItemsOutOfBulkCandidates() {
        val refHigh = sampleRef(id = "ref_509", title = "GB 509 2s.6d. yellow-green", categoryId = "cat_stamps", issueYear = 1951L)
        val refLow = sampleRef(id = "ref_common", title = "GB Common 1d", categoryId = "cat_stamps", issueYear = 1951L)

        val invHigh =
            InventoryItemModel(
                id = "inv_509",
                referenceItemId = "ref_509",
                conditionId = null,
                status = InventoryStatus.OWNED,
                conditionCode = "MH",
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", purchasePrice = null, currentValue = null),
            )
        val invLow =
            InventoryItemModel(
                id = "inv_common",
                referenceItemId = "ref_common",
                conditionId = null,
                status = InventoryStatus.OWNED,
                conditionCode = "Used",
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", purchasePrice = null, currentValue = null),
            )

        val highBaseline =
            CatalogBaselineModel(
                id = "b_509",
                referenceItemId = "ref_509",
                marketState = "mint_unhinged",
                catalogValue = 7.50,
                currencyCode = "GBP",
                catalogSource = "Stanley Gibbons 2026",
            )
        val lowBaseline =
            CatalogBaselineModel(
                id = "b_common",
                referenceItemId = "ref_common",
                marketState = "used",
                catalogValue = 0.40,
                currencyCode = "GBP",
                catalogSource = "Stanley Gibbons 2026",
            )

        val triage =
            ValuationTriageEngine.evaluateTriage(
                inventoryItems = listOf(invHigh, invLow),
                referenceItemsById = mapOf(refHigh.id to refHigh, refLow.id to refLow),
                spotRates = emptyList(),
                ratesToBase = mapOf("GBP" to 1.0),
                baseCurrency = "GBP",
                todayIso = "2026-12-11",
                baselinesByRefId = mapOf(refHigh.id to listOf(highBaseline), refLow.id to listOf(lowBaseline)),
            )

        val highUnvalued = triage.filter { it.category == TriageCategory.HIGH_VALUE_UNVALUED }
        val bulkCandidates = triage.filter { it.category == TriageCategory.BULK_CANDIDATE }

        assertEquals(listOf("inv_509"), highUnvalued.map { it.inventoryItemId })
        assertTrue(highUnvalued.single().reason.contains("7.5"))
        assertEquals(listOf("inv_common"), bulkCandidates.map { it.inventoryItemId })
    }
}

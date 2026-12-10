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

import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.SpecimenFormat
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.CompleteSetBonusEngine
import org.edranor.omnix.feature.valuation.domain.CrossStateReplacementResolver
import org.edranor.omnix.feature.valuation.domain.FaceValueResolver
import org.edranor.omnix.feature.valuation.domain.FaceValueValidityGuard
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MarketStateResolver
import org.edranor.omnix.feature.valuation.domain.MeltValueCalculator
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotAnalytics
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotTrigger
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.PreciousMetalSpec
import org.edranor.omnix.feature.valuation.domain.QuickCompPriceParser
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import org.edranor.omnix.feature.valuation.domain.ReplacementValueSource
import org.edranor.omnix.feature.valuation.domain.ResearchLinkBuilder
import org.edranor.omnix.feature.valuation.domain.ResearchLinkTemplate
import org.edranor.omnix.feature.valuation.domain.ResearchQueryContext
import org.edranor.omnix.feature.valuation.domain.ResearchQueryMode
import org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings
import org.edranor.omnix.feature.valuation.domain.SnapshotTimeRange
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationConfidence
import org.edranor.omnix.feature.valuation.domain.ValuationConfidenceEvaluator
import org.edranor.omnix.feature.valuation.domain.ValuationPortfolioSummary
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValuationEnginesTest {
    private val ratesToBase =
        mapOf(
            "USD" to 1.0,
            "GBP" to 1.25,
            "EUR" to 1.10,
        )

    @Test
    fun researchLinkBuilderFiltersByCategoryAndAppendsNegativeKeywords() {
        val ctx =
            ResearchQueryContext(
                categoryCode = "stamps",
                countryName = "Great Britain",
                issueYear = 1840,
                title = "Penny Black",
                catalogCode = "SG 1",
                faceValue = "1d",
                marketState = "used",
            )
        val links = ResearchLinkBuilder.buildLinks(ctx)
        val ids = links.map { it.templateId }

        assertTrue("ebay_sold" in ids)
        assertTrue("hipstamp" in ids)
        assertTrue("delcampe" in ids)
        assertTrue("coinarchives" !in ids)
        assertTrue("numista" !in ids)

        val ebay = links.first { it.templateId == "ebay_sold" }
        assertTrue(ebay.queryText.contains("Great Britain"))
        assertTrue(ebay.queryText.contains("1840"))
        assertTrue(ebay.queryText.contains("SG 1"))
        assertTrue(ebay.queryText.contains("-lot"))
        assertTrue(ebay.queryText.contains("-reprint"))
        assertTrue(ebay.url.contains("LH_Sold=1"))
        assertTrue(ebay.url.contains("Great%20Britain"))
    }

    @Test
    fun meltValueCalculatorComputesMorganDollarSilverMeltAccurately() {
        // US Morgan Dollar: 26.73g, 90% silver => ~0.77344 oz fine silver
        val spec =
            MeltValueCalculator.extractSpecFromDetails(
                mapOf(
                    "Weight" to "26.73 g",
                    "Composition" to "Silver (.900)",
                ),
            )
        assertNotNull(spec)
        assertEquals("XAG", spec.metalCode)
        assertEquals(26.73, spec.weightGrams, 0.001)
        assertEquals(0.900, spec.fineness, 0.001)

        val spot = MetalSpotRateModel(metalCode = "XAG", pricePerTroyOz = 30.0, currencyCode = "USD")
        val meltUsd = MeltValueCalculator.calculateMeltValue(spec, spot, "USD", ratesToBase)
        assertNotNull(meltUsd)
        // 26.73 * 0.9 / 31.1034768 * 30 = 23.203 -> 23.20
        assertEquals(23.20, meltUsd, 0.01)

        val meltGbp = MeltValueCalculator.calculateMeltValue(spec, spot, "GBP", ratesToBase)
        assertNotNull(meltGbp)
        // 23.203 / 1.25 = 18.56
        assertEquals(18.56, meltGbp, 0.02)
    }

    @Test
    fun meltValueCalculatorReturnsNullForBaseMetal() {
        val spec =
            MeltValueCalculator.extractSpecFromDetails(
                mapOf("Weight" to "5.0 g", "Composition" to "Copper-Nickel"),
            )
        assertNull(spec)
    }

    @Test
    fun summarizeCompsStratifiesByStateExcludesOutliersAndNormalizesCurrency() {
        val comps =
            listOf(
                MarketCompModel(
                    id = "c1",
                    referenceItemId = "ref1",
                    marketState = "used",
                    salePrice = 100.0,
                    shippingCost = 5.0,
                    currencyCode = "GBP",
                    saleDate = "2026-09-01",
                    sourceName = "eBay Sold",
                ),
                MarketCompModel(
                    id = "c2",
                    referenceItemId = "ref1",
                    marketState = "used",
                    salePrice = 125.0,
                    shippingCost = 0.0,
                    // 125 / 1.25 = 100 GBP
                    currencyCode = "USD",
                    saleDate = "2026-10-01",
                    sourceName = "HipStamp",
                    isPinned = true,
                ),
                MarketCompModel(
                    id = "c3",
                    referenceItemId = "ref1",
                    marketState = "used",
                    salePrice = 9999.0,
                    shippingCost = 0.0,
                    currencyCode = "GBP",
                    saleDate = "2026-10-02",
                    sourceName = "eBay Sold",
                    isExcluded = true,
                ),
                MarketCompModel(
                    id = "c4",
                    referenceItemId = "ref1",
                    marketState = "mint_unhinged",
                    salePrice = 2000.0,
                    shippingCost = 0.0,
                    currencyCode = "GBP",
                    saleDate = "2026-10-10",
                    sourceName = "Heritage",
                ),
            )

        val summaries = ValuationWorkbenchEngine.summarizeCompsByState(comps, "GBP", ratesToBase)
        assertEquals(2, summaries.size)

        val used = summaries.first { it.marketState == "used" }
        assertEquals(2, used.includedCount)
        assertEquals(1, used.excludedCount)
        assertEquals(100.0, used.low, 0.01)
        assertEquals(105.0, used.high, 0.01)
        assertEquals(102.5, used.median, 0.01)
        assertEquals("c2", used.pinnedComp?.id)

        val mnh = summaries.first { it.marketState == "mint_unhinged" }
        assertEquals(1, mnh.includedCount)
        assertEquals(2000.0, mnh.median, 0.01)
    }

    @Test
    fun bulkFloorRulePreventsCommonItemInflationAndRespectsThreshold() {
        val bulkRule =
            ValuationRuleModel(
                id = "r_bulk",
                name = "Modern Common Bulk Floor",
                categoryId = "stamps",
                yearFrom = 1960,
                marketState = "used",
                ruleType = ValuationRuleType.BULK_FLOOR,
                maxCatalogThreshold = 1.00,
                fixedFloorValue = 0.05,
                currencyCode = "GBP",
                priority = 10,
            )
        val pctRule =
            ValuationRuleModel(
                id = "r_pct",
                name = "Standard 35% of Catalog",
                categoryId = "stamps",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.35,
                currencyCode = "GBP",
                priority = 1,
            )

        val commonBaseline =
            CatalogBaselineModel(
                id = "b1",
                referenceItemId = "ref_common",
                marketState = "used",
                catalogValue = 0.40,
                currencyCode = "GBP",
                catalogSource = "SG 2026",
            )
        val rareBaseline =
            CatalogBaselineModel(
                id = "b2",
                referenceItemId = "ref_rare",
                marketState = "used",
                catalogValue = 200.0,
                currencyCode = "GBP",
                catalogSource = "SG 2026",
            )

        val commonSuggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "used",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1985,
                baselines = listOf(commonBaseline),
                rules = listOf(bulkRule, pctRule),
            )
        val commonRuleSuggestion = commonSuggestions.first { it.basis == ValuationBasis.BULK_FLOOR }
        assertEquals(0.05, commonRuleSuggestion.amount, 0.001)

        val rareSuggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "used",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1985,
                baselines = listOf(rareBaseline),
                rules = listOf(bulkRule, pctRule),
            )
        val rareRuleSuggestion = rareSuggestions.first { it.basis == ValuationBasis.CATALOG_RULE }
        assertEquals(70.0, rareRuleSuggestion.amount, 0.01)
    }

    @Test
    fun catalogPercentageRuleSkipsWhenBaselineMissingAllowingLowerPriorityBulkFloor() {
        val mhPctRule =
            ValuationRuleModel(
                id = "r_mh_pct",
                name = "Resale MH % of Catalog",
                categoryId = "stamps",
                marketState = "mint_hinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.25,
                currencyCode = "GBP",
                priority = 20,
            )
        val mhBulkFloorRule =
            ValuationRuleModel(
                id = "r_mh_floor",
                name = "MH Bulk Floor",
                categoryId = "stamps",
                marketState = "mint_hinged",
                ruleType = ValuationRuleType.BULK_FLOOR,
                fixedFloorValue = 0.05,
                currencyCode = "GBP",
                priority = 10,
            )
        val mnhOnlyBaseline =
            CatalogBaselineModel(
                id = "b_mnh",
                referenceItemId = "ref_1",
                marketState = "mint_unhinged",
                catalogValue = 10.0,
                currencyCode = "GBP",
                catalogSource = "SG 2026",
            )
        val mhBaseline =
            CatalogBaselineModel(
                id = "b_mh",
                referenceItemId = "ref_2",
                marketState = "mint_hinged",
                catalogValue = 40.0,
                currencyCode = "GBP",
                catalogSource = "SG 2026",
            )

        // Without an MH baseline, the higher-priority % rule is skipped and the Bulk Floor rule applies
        val withoutMhBaseline =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "mint_hinged",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1955,
                baselines = listOf(mnhOnlyBaseline),
                rules = listOf(mhPctRule, mhBulkFloorRule),
            )
        val floorSuggestion = withoutMhBaseline.first { it.basis == ValuationBasis.BULK_FLOOR }
        assertEquals(0.05, floorSuggestion.amount, 0.001)

        // With an MH baseline, the higher-priority % rule wins
        val withMhBaseline =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "mint_hinged",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1955,
                baselines = listOf(mnhOnlyBaseline, mhBaseline),
                rules = listOf(mhPctRule, mhBulkFloorRule),
            )
        val pctSuggestion = withMhBaseline.first { it.basis == ValuationBasis.CATALOG_RULE }
        assertEquals(10.0, pctSuggestion.amount, 0.001)
    }

    @Test
    fun buildSuggestionsIncludesMeltFloorAndCostBasis() {
        val suggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
                marketState = "xf_au",
                categoryId = "coins",
                countryId = "us",
                issueYear = 1921,
                purchasePrice = 28.50,
                metalSpec = PreciousMetalSpec("XAG", 26.73, 0.900),
                spotRates = listOf(MetalSpotRateModel("XAG", 30.0, "USD")),
            )

        val melt = suggestions.firstOrNull { it.basis == ValuationBasis.MELT_FLOOR }
        val cost = suggestions.firstOrNull { it.basis == ValuationBasis.PURCHASE_PRICE }
        assertNotNull(melt)
        assertNotNull(cost)
        assertEquals(23.20, melt.amount, 0.01)
        assertEquals(28.50, cost.amount, 0.01)
    }

    @Test
    fun researchLinkBuilderMatchesShortCategoryCodesAndDisplayNames() {
        val stampLinks =
            ResearchLinkBuilder.buildLinks(
                ResearchQueryContext(
                    categoryCode = "STP",
                    countryName = "Great Britain",
                    title = "Penny Black",
                ),
            )
        assertTrue(stampLinks.any { it.templateId == "hipstamp" })
        assertTrue(stampLinks.none { it.templateId == "coinarchives" })

        val coinLinks =
            ResearchLinkBuilder.buildLinks(
                ResearchQueryContext(
                    categoryCode = "Coins",
                    countryName = "United States",
                    title = "Morgan Dollar",
                ),
            )
        assertTrue(coinLinks.any { it.templateId == "coinarchives" })
        assertTrue(coinLinks.any { it.templateId == "numista" })
        assertTrue(coinLinks.none { it.templateId == "hipstamp" })
    }

    @Test
    fun resolveReplacementValuePrioritizesOverrideThenCatalogBaselineThenDerivedResale() {
        val baselines =
            listOf(
                CatalogBaselineModel(
                    id = "b1",
                    referenceItemId = "r1",
                    marketState = "used",
                    catalogValue = 40.0,
                    currencyCode = "USD",
                    catalogSource = "SG 2026",
                ),
            )

        // 1. Explicit per-item override wins over catalog baseline and resale
        val override =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
                itemCurrency = "GBP",
                replacementValueOverride = 50.0,
                currentValue = 20.0,
                marketState = "used",
                baselines = baselines,
            )
        assertNotNull(override)
        assertEquals(ReplacementValueSource.OVERRIDE, override.source)
        assertEquals(62.50, override.amount, 0.01)

        // 2. State catalog baseline wins when no override is set
        val fromCatalog =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
                currentValue = 10.0,
                marketState = "used",
                baselines = baselines,
            )
        assertNotNull(fromCatalog)
        assertEquals(ReplacementValueSource.CATALOG_BASELINE, fromCatalog.source)
        assertEquals(40.0, fromCatalog.amount, 0.01)

        // 3. Derived from resale applies multiplier (10.0 * 1.5 = 15.0)
        val derivedScaled =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
                currentValue = 10.0,
                marketState = "mint_unhinged",
                baselines = baselines,
            )
        assertNotNull(derivedScaled)
        assertEquals(ReplacementValueSource.DERIVED_FROM_RESALE, derivedScaled.source)
        assertEquals(15.0, derivedScaled.amount, 0.01)

        // 4. Derived from penny resale clamps to retail replacement floor (0.01 * 1.5 -> 0.10)
        val derivedFloor =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
                currentValue = 0.01,
            )
        assertNotNull(derivedFloor)
        assertEquals(ReplacementValueSource.DERIVED_FROM_RESALE, derivedFloor.source)
        assertEquals(ValuationWorkbenchEngine.DEFAULT_REPLACEMENT_FLOOR, derivedFloor.amount, 0.001)

        // 5. Returns null when no override, baseline, or resale exists
        val empty =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
            )
        assertEquals(null, empty)
    }

    @Test
    fun resolveReplacementValueSupportsScaledCatalogPercentAndResaleOnlyMode() {
        val baselines =
            listOf(
                CatalogBaselineModel(
                    id = "b1",
                    referenceItemId = "r1",
                    marketState = "used",
                    catalogValue = 40.0,
                    currencyCode = "GBP",
                    catalogSource = "SG 2026",
                ),
            )

        // 1. 30% of catalog baseline (£12.00) beats 1.5x resale (£6.00 * 1.5 = £9.00)
        val scaledCatalog =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = 6.0,
                marketState = "used",
                baselines = baselines,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
            )
        assertNotNull(scaledCatalog)
        assertEquals(ReplacementValueSource.CATALOG_BASELINE, scaledCatalog.source)
        assertEquals(12.0, scaledCatalog.amount, 0.01)
        assertTrue(scaledCatalog.explanation.startsWith("30% of SG 2026"))

        // 2. When 1.5x resale (£10.00 * 1.5 = £15.00) exceeds 30% catalog (£12.00), max() picks resale-derived
        val resaleBeatsCatalog =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = 10.0,
                marketState = "used",
                baselines = baselines,
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
            )
        assertNotNull(resaleBeatsCatalog)
        assertEquals(ReplacementValueSource.DERIVED_FROM_RESALE, resaleBeatsCatalog.source)
        assertEquals(15.0, resaleBeatsCatalog.amount, 0.01)

        // 3. Disabling catalog baseline derives from resale even when catalog % would be higher (6.0 * 1.5 = 9.0)
        val resaleOnly =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = 6.0,
                marketState = "used",
                baselines = baselines,
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                useCatalogBaseline = false,
                catalogReplacementPercent = 30.0,
            )
        assertNotNull(resaleOnly)
        assertEquals(ReplacementValueSource.DERIVED_FROM_RESALE, resaleOnly.source)
        assertEquals(9.0, resaleOnly.amount, 0.01)
    }

    @Test
    fun roundToStepRoundsCalculatedValuesToConfiguredIncrement() {
        assertEquals(0.10, ValuationWorkbenchEngine.roundToStep(0.09, 0.05), 0.0001)
        assertEquals(0.20, ValuationWorkbenchEngine.roundToStep(0.1875, 0.05), 0.0001)
        assertEquals(0.09, ValuationWorkbenchEngine.roundToStep(0.09, 0.01), 0.0001)
        assertEquals(1.30, ValuationWorkbenchEngine.roundToStep(1.27, 0.10), 0.0001)
        assertEquals(12.25, ValuationWorkbenchEngine.roundToStep(12.34, 0.25), 0.0001)
        assertEquals(13.00, ValuationWorkbenchEngine.roundToStep(12.60, 1.00), 0.0001)
        // Non-positive step falls back safely to 0.01
        assertEquals(0.09, ValuationWorkbenchEngine.roundToStep(0.09, 0.0), 0.0001)
    }

    @Test
    fun resolveReplacementValueAppliesCatalogFloorToggleAndRoundingStepWhileKeepingOverridesExact() {
        val lowBaseline =
            listOf(
                CatalogBaselineModel(
                    id = "b_low",
                    referenceItemId = "gb464",
                    marketState = "used",
                    catalogValue = 0.30,
                    currencyCode = "GBP",
                    catalogSource = "SG 2015",
                ),
            )

        // 1. GB464 case: resale=0.10 (1.5x = 0.15) vs 30% of 0.30 catalog (0.10) -> max is 0.15
        val gb464 =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = 0.10,
                marketState = "used",
                baselines = lowBaseline,
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                applyFloorToCatalogBaseline = true,
                roundingStep = 0.05,
            )
        assertNotNull(gb464)
        assertEquals(ReplacementValueSource.DERIVED_FROM_RESALE, gb464.source)
        assertEquals(0.15, gb464.amount, 0.0001)

        // 2. No resale set: 30% of 0.30 = 0.09; with applyFloorToCatalogBaseline=true and floor=0.10 -> 0.10
        val withFloorExact =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = null,
                marketState = "used",
                baselines = lowBaseline,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                applyFloorToCatalogBaseline = true,
                roundingStep = 0.01,
            )
        assertNotNull(withFloorExact)
        assertEquals(ReplacementValueSource.CATALOG_BASELINE, withFloorExact.source)
        assertEquals(0.10, withFloorExact.amount, 0.0001)
        assertTrue(withFloorExact.explanation.contains("min GBP 0.10"))

        // 3. No resale set: with applyFloorToCatalogBaseline=false and roundingStep=0.01 -> exact 0.09
        val noFloorExact =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = null,
                marketState = "used",
                baselines = lowBaseline,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                applyFloorToCatalogBaseline = false,
                roundingStep = 0.01,
            )
        assertNotNull(noFloorExact)
        assertEquals(0.09, noFloorExact.amount, 0.0001)

        // 4. No resale set: with applyFloorToCatalogBaseline=false and default roundingStep=0.05 -> 0.09 rounds to 0.10
        val noFloorRounded =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = null,
                marketState = "used",
                baselines = lowBaseline,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                applyFloorToCatalogBaseline = false,
                roundingStep = 0.05,
            )
        assertNotNull(noFloorRounded)
        assertEquals(0.10, noFloorRounded.amount, 0.0001)

        // 5. Manual override stays exact (not rounded to 0.05 step)
        val manualOverride =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                replacementValueOverride = 0.07,
                roundingStep = 0.05,
            )
        assertNotNull(manualOverride)
        assertEquals(0.07, manualOverride.amount, 0.0001)
    }

    @Test
    fun evaluateRuleRoundsCatalogPercentageButKeepsBulkFloorExact() {
        val baseline =
            CatalogBaselineModel(
                id = "b1",
                referenceItemId = "r1",
                marketState = "used",
                catalogValue = 0.30,
                currencyCode = "GBP",
                catalogSource = "SG 2015",
            )
        val pctRule =
            ValuationRuleModel(
                id = "r_pct",
                name = "30% Catalog",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.30,
                currencyCode = "GBP",
            )
        val bulkRule =
            ValuationRuleModel(
                id = "r_bulk",
                name = "2p Bulk Floor",
                ruleType = ValuationRuleType.BULK_FLOOR,
                fixedFloorValue = 0.02,
                currencyCode = "GBP",
            )

        // 30% of 0.30 = 0.09 -> rounds to 0.10 with 0.05 step
        val pctResult = ValuationWorkbenchEngine.evaluateRule(pctRule, baseline, "GBP", ratesToBase, roundingStep = 0.05)
        assertNotNull(pctResult)
        assertEquals(0.10, pctResult.amount, 0.0001)

        // Fixed bulk floor of 0.02 stays exact even when roundingStep is 0.05
        val bulkResult = ValuationWorkbenchEngine.evaluateRule(bulkRule, baseline, "GBP", ratesToBase, roundingStep = 0.05)
        assertNotNull(bulkResult)
        assertEquals(0.02, bulkResult.amount, 0.0001)
    }

    @Test
    fun selectPreferredBaselineRanksDefaultPublisherFirstThenHighestEditionYear() {
        val baselines =
            listOf(
                CatalogBaselineModel(
                    id = "b_afa",
                    referenceItemId = "gb461",
                    marketState = "used",
                    catalogValue = 50.0,
                    currencyCode = "GBP",
                    catalogSource = "AFA 2026",
                ),
                CatalogBaselineModel(
                    id = "b_sg15",
                    referenceItemId = "gb461",
                    marketState = "used",
                    catalogValue = 60.0,
                    currencyCode = "GBP",
                    catalogSource = "Stanley Gibbons 2015",
                ),
                CatalogBaselineModel(
                    id = "b_sg16",
                    referenceItemId = "gb461",
                    marketState = "used",
                    catalogValue = 70.0,
                    currencyCode = "GBP",
                    catalogSource = "Stanley Gibbons 2016",
                ),
                CatalogBaselineModel(
                    id = "b_sg_undated",
                    referenceItemId = "gb461",
                    marketState = "used",
                    catalogValue = 55.0,
                    currencyCode = "GBP",
                    catalogSource = "Stanley Gibbons",
                ),
            )

        // 1. With preferred publisher Stanley Gibbons / SG, picks Stanley Gibbons 2016 (not AFA 2026, not SG 2015)
        val preferredSg =
            ValuationWorkbenchEngine.selectPreferredBaseline(
                baselines = baselines,
                marketState = "used",
                preferredCatalogNames = listOf("Stanley Gibbons", "SG"),
            )
        assertEquals("b_sg16", preferredSg?.id)

        // 2. Without a preferred publisher, picks highest edition year (AFA 2026) instead of alphabetical first
        val noPreference =
            ValuationWorkbenchEngine.selectPreferredBaseline(
                baselines = baselines.reversed(),
                marketState = "used",
                preferredCatalogNames = emptyList(),
            )
        assertEquals("b_afa", noPreference?.id)

        // 3. When preferred publisher has no baseline, falls back to highest edition year of available catalogs
        val preferredScott =
            ValuationWorkbenchEngine.selectPreferredBaseline(
                baselines = baselines,
                marketState = "used",
                preferredCatalogNames = listOf("Scott"),
            )
        assertEquals("b_afa", preferredScott?.id)

        // 4. resolveReplacementValue uses the preferred baseline (30% of SG 2016 £70.00 = £21.00)
        val replacement =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = 5.0,
                marketState = "used",
                baselines = baselines,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                preferredCatalogNames = listOf("Stanley Gibbons", "SG"),
            )
        assertNotNull(replacement)
        assertEquals(ReplacementValueSource.CATALOG_BASELINE, replacement.source)
        assertEquals(21.0, replacement.amount, 0.01)
        assertTrue(replacement.explanation.contains("Stanley Gibbons 2016"))
    }

    @Test
    fun conditionQualityMultiplierScalesCatalogRulesAndReplacementWithoutDoubleDiscounting() {
        val baseline =
            CatalogBaselineModel(
                id = "b_sg16",
                referenceItemId = "gb461",
                marketState = "used",
                catalogValue = 70.0,
                currencyCode = "GBP",
                catalogSource = "Stanley Gibbons 2016",
            )
        val pctRule =
            ValuationRuleModel(
                id = "r_pct",
                name = "15% Used",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.15,
                currencyCode = "GBP",
            )
        val bulkRule =
            ValuationRuleModel(
                id = "r_bulk",
                name = "5p Bulk Floor",
                ruleType = ValuationRuleType.BULK_FLOOR,
                fixedFloorValue = 0.05,
                currencyCode = "GBP",
            )

        // 1. Faulty copy (0.25x): 70.0 * 15% * 0.25 = 2.625 -> banker's round to 0.05 = 2.60
        val faultyResale =
            ValuationWorkbenchEngine.evaluateRule(
                rule = pctRule,
                baseline = baseline,
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                roundingStep = 0.05,
                conditionMultiplier = 0.25,
            )
        assertNotNull(faultyResale)
        assertEquals(2.60, faultyResale.amount, 0.001)
        assertTrue(faultyResale.explanation.contains("0.25x condition"))

        // 2. Superb copy (1.25x): 70.0 * 15% * 1.25 = 13.125 -> banker's round to 0.05 = 13.10
        val superbResale =
            ValuationWorkbenchEngine.evaluateRule(
                rule = pctRule,
                baseline = baseline,
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                roundingStep = 0.05,
                conditionMultiplier = 1.25,
            )
        assertNotNull(superbResale)
        assertEquals(13.10, superbResale.amount, 0.001)

        // 3. Fixed bulk floor stays exact regardless of conditionMultiplier
        val bulkUnscaled =
            ValuationWorkbenchEngine.evaluateRule(
                rule = bulkRule,
                baseline = baseline,
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                roundingStep = 0.05,
                conditionMultiplier = 0.25,
            )
        assertNotNull(bulkUnscaled)
        assertEquals(0.05, bulkUnscaled.amount, 0.001)

        // 4. Replacement for faulty copy: catalog 30% * 70 * 0.25 = 5.25 vs resale 2.65 * 1.5 = 4.00 -> 5.25
        val faultyReplacement =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = faultyResale.amount,
                marketState = "used",
                baselines = listOf(baseline),
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                roundingStep = 0.05,
                conditionMultiplier = 0.25,
            )
        assertNotNull(faultyReplacement)
        assertEquals(ReplacementValueSource.CATALOG_BASELINE, faultyReplacement.source)
        assertEquals(5.25, faultyReplacement.amount, 0.001)
        assertTrue(faultyReplacement.explanation.contains("0.25x condition"))

        // 5. Resale-derived replacement does NOT double-discount currentValue (2.60 * 1.5 = 3.90)
        val resaleOnlyFaulty =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                currentValue = 2.60,
                marketState = "used",
                baselines = listOf(baseline),
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                useCatalogBaseline = false,
                roundingStep = 0.05,
                conditionMultiplier = 0.25,
            )
        assertNotNull(resaleOnlyFaulty)
        assertEquals(ReplacementValueSource.DERIVED_FROM_RESALE, resaleOnlyFaulty.source)
        assertEquals(3.90, resaleOnlyFaulty.amount, 0.001)
    }

    @Test
    fun crossStateBaselineSourceAndCatalogFilterOnRules() {
        val baselines =
            listOf(
                CatalogBaselineModel(
                    id = "b_mnh_sg",
                    referenceItemId = "gb461",
                    marketState = "mint_unhinged",
                    catalogValue = 70.0,
                    currencyCode = "GBP",
                    catalogSource = "Stanley Gibbons 2016",
                ),
                CatalogBaselineModel(
                    id = "b_mnh_scott",
                    referenceItemId = "gb461",
                    marketState = "mint_unhinged",
                    catalogValue = 40.0,
                    currencyCode = "GBP",
                    catalogSource = "Scott 2025",
                ),
                CatalogBaselineModel(
                    id = "b_used_sg",
                    referenceItemId = "gb461",
                    marketState = "used",
                    catalogValue = 0.30,
                    currencyCode = "GBP",
                    catalogSource = "Stanley Gibbons 2016",
                ),
            )

        val mhDirectRule =
            ValuationRuleModel(
                id = "r_mh_direct",
                name = "MH Direct 20%",
                marketState = "mint_hinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.20,
                currencyCode = "GBP",
                priority = 20,
            )
        val mhFromMnhSgRule =
            ValuationRuleModel(
                id = "r_mh_from_mnh_sg",
                name = "MH from SG MNH 10%",
                marketState = "mint_hinged",
                sourceBaselineState = "mint_unhinged",
                catalogSourceFilter = "Stanley Gibbons",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.10,
                currencyCode = "GBP",
                priority = 10,
            )
        val mhFromMnhScottRule =
            ValuationRuleModel(
                id = "r_mh_from_mnh_scott",
                name = "MH from Scott MNH 25%",
                marketState = "mint_hinged",
                sourceBaselineState = "mint_unhinged",
                catalogSourceFilter = "Scott",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.25,
                currencyCode = "GBP",
                priority = 5,
            )

        // 1. MH item with no MH baseline skips mhDirectRule and matches SG MNH rule (10% of £70 = £7.00)
        val sgSuggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "mint_hinged",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1937,
                baselines = baselines,
                rules = listOf(mhDirectRule, mhFromMnhSgRule, mhFromMnhScottRule),
            )
        val sgRuleSuggestion = sgSuggestions.first { it.basis == ValuationBasis.CATALOG_RULE }
        assertEquals(7.00, sgRuleSuggestion.amount, 0.001)
        assertTrue(sgRuleSuggestion.label.contains("Stanley Gibbons 2016"))

        // 2. When only Scott baseline exists, SG-filtered rule is skipped and Scott rule matches (25% of £40 = £10.00)
        val scottOnlySuggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "mint_hinged",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1937,
                baselines = baselines.filter { it.catalogSource.startsWith("Scott") },
                rules = listOf(mhDirectRule, mhFromMnhSgRule, mhFromMnhScottRule),
            )
        val scottRuleSuggestion = scottOnlySuggestions.first { it.basis == ValuationBasis.CATALOG_RULE }
        assertEquals(10.00, scottRuleSuggestion.amount, 0.001)
        assertTrue(scottRuleSuggestion.label.contains("Scott 2025"))
    }

    @Test
    fun researchLinkTemplatesRespectEnabledFlagAndPersistRoundTrip() {
        val customTemplates =
            listOf(
                ResearchLinkTemplate(
                    id = "ebay_uk",
                    name = "eBay UK Sold",
                    urlTemplate = "https://www.ebay.co.uk/sch/i.html?_nkw={query}&LH_Sold=1&LH_Complete=1",
                    categories = emptyList(),
                    negativeKeywords = listOf("reprint"),
                    enabled = true,
                ),
                ResearchLinkTemplate(
                    id = "hipstamp",
                    name = "HipStamp",
                    urlTemplate = "https://www.hipstamp.com/search?keywords={query}",
                    categories = listOf("stamps"),
                    enabled = false,
                ),
            )

        val encoded = ResearchLinkBuilder.encodeTemplates(customTemplates)
        val decoded = ResearchLinkBuilder.decodeTemplatesOrDefault(encoded)
        assertEquals(customTemplates, decoded)

        // Blank or malformed JSON falls back safely to DEFAULT_TEMPLATES
        assertEquals(ResearchLinkBuilder.DEFAULT_TEMPLATES, ResearchLinkBuilder.decodeTemplatesOrDefault(""))
        assertEquals(ResearchLinkBuilder.DEFAULT_TEMPLATES, ResearchLinkBuilder.decodeTemplatesOrDefault("{bad json"))

        // Disabled templates are omitted from built links
        val links =
            ResearchLinkBuilder.buildLinks(
                context =
                    ResearchQueryContext(
                        categoryCode = "stamps",
                        countryName = "Great Britain",
                        issueYear = 1937,
                        catalogCode = "SG 461",
                    ),
                templates = decoded,
            )
        assertEquals(1, links.size)
        assertEquals("ebay_uk", links.first().templateId)
        assertTrue(links.first().url.startsWith("https://www.ebay.co.uk/"))
    }

    @Test
    fun summarizeCompsByStatePrioritizesTrailing24MonthsAndFlagsStaleComps() {
        val mixedComps =
            listOf(
                MarketCompModel(
                    id = "old_1",
                    referenceItemId = "ref1",
                    marketState = "used",
                    salePrice = 200.0,
                    currencyCode = "GBP",
                    saleDate = "2022-01-15",
                    sourceName = "eBay",
                ),
                MarketCompModel(
                    id = "rec_1",
                    referenceItemId = "ref1",
                    marketState = "used",
                    salePrice = 50.0,
                    currencyCode = "GBP",
                    saleDate = "2025-06-01",
                    sourceName = "eBay",
                ),
                MarketCompModel(
                    id = "rec_2",
                    referenceItemId = "ref1",
                    marketState = "used",
                    salePrice = 60.0,
                    currencyCode = "GBP",
                    saleDate = "2026-08-01",
                    sourceName = "Delcampe",
                ),
            )
        val staleOnlyComps =
            listOf(
                MarketCompModel(
                    id = "stale_1",
                    referenceItemId = "ref1",
                    marketState = "mint_unhinged",
                    salePrice = 90.0,
                    currencyCode = "GBP",
                    saleDate = "2021-03-10",
                    sourceName = "eBay",
                ),
                MarketCompModel(
                    id = "stale_2",
                    referenceItemId = "ref1",
                    marketState = "mint_unhinged",
                    salePrice = 110.0,
                    currencyCode = "GBP",
                    saleDate = "2022-05-20",
                    sourceName = "Heritage",
                ),
            )

        val summaries =
            ValuationWorkbenchEngine.summarizeCompsByState(
                comps = mixedComps + staleOnlyComps,
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                todayIso = "2026-12-10",
            )

        val used = summaries.first { it.marketState == "used" }
        assertEquals(3, used.includedCount)
        assertEquals(2, used.recentCount)
        assertFalse(used.isStale)
        assertEquals(55.0, used.median, 0.01)
        assertEquals(50.0, used.low, 0.01)
        assertEquals(60.0, used.high, 0.01)

        val mnh = summaries.first { it.marketState == "mint_unhinged" }
        assertEquals(2, mnh.includedCount)
        assertEquals(0, mnh.recentCount)
        assertTrue(mnh.isStale)
        assertEquals(100.0, mnh.median, 0.01)

        val recentSuggestion =
            ValuationWorkbenchEngine
                .buildSuggestions(
                    targetCurrency = "GBP",
                    ratesToBase = ratesToBase,
                    marketState = "used",
                    categoryId = "stamps",
                    countryId = "gb",
                    issueYear = 1937,
                    comps = mixedComps,
                    todayIso = "2026-12-10",
                ).first { it.basis == ValuationBasis.COMPS_MEDIAN }
        assertFalse(recentSuggestion.isStale)
        assertEquals(55.0, recentSuggestion.amount, 0.01)
        assertTrue(recentSuggestion.explanation.contains("2 recent sale(s) (3 total)"))

        val staleSuggestion =
            ValuationWorkbenchEngine
                .buildSuggestions(
                    targetCurrency = "GBP",
                    ratesToBase = ratesToBase,
                    marketState = "mint_unhinged",
                    categoryId = "stamps",
                    countryId = "gb",
                    issueYear = 1937,
                    comps = staleOnlyComps,
                    todayIso = "2026-12-10",
                ).first { it.basis == ValuationBasis.COMPS_MEDIAN }
        assertTrue(staleSuggestion.isStale)
        assertEquals(100.0, staleSuggestion.amount, 0.01)
        assertTrue(staleSuggestion.explanation.contains("Stale (>24m)"))
    }

    @Test
    fun resolveMarketStatePrefersExplicitMappingAndHandlesCustomConditionNames() {
        // Explicit marketState always wins even for custom/opaque condition codes
        assertEquals(
            "used",
            ValuationWorkbenchEngine.resolveMarketState(
                explicitMarketState = " USED ",
                conditionCode = "SPACEFILLER",
                conditionDescription = "Mint Never Hinged",
            ),
        )

        // Token & phrase inference handles custom compound condition names cleanly
        assertEquals("mint_unhinged", ValuationWorkbenchEngine.resolveMarketState(conditionCode = "Superb MNH"))
        assertEquals("used", ValuationWorkbenchEngine.resolveMarketState(conditionCode = "VF Used"))
        assertEquals("mint_unhinged", ValuationWorkbenchEngine.resolveMarketState(conditionCode = "Postfrisch"))
        assertEquals("mint_hinged", ValuationWorkbenchEngine.resolveMarketState(conditionCode = "Fine Mint Hinged"))
        assertEquals("graded_ms_pf", ValuationWorkbenchEngine.resolveMarketState(conditionCode = "NGC MS-65"))
        assertEquals("unc_raw", ValuationWorkbenchEngine.resolveMarketState(conditionCode = "MS65"))
        assertEquals(
            "used",
            ValuationWorkbenchEngine.resolveMarketState(
                conditionCode = "GRADE_1",
                conditionDescription = "Very Fine Used Stamp",
            ),
        )
        assertNull(
            ValuationWorkbenchEngine.resolveMarketState(
                conditionCode = "SPACEFILLER",
                conditionDescription = "Damaged placeholder",
            ),
        )
    }

    @Test
    fun portfolioSnapshotAnalyticsFiltersByScopeAndRangeAndComputesDelta() {
        val summary =
            ValuationPortfolioSummary(
                ownedCount = 10,
                valuedCount = 8,
                unvaluedCount = 2,
                totalEstimatedValue = 420.555,
                totalReplacementValue = 650.0,
                totalCostBasis = 300.0,
                baseCurrency = "gbp",
                keyItemCount = 3,
                keyEstimatedValue = 400.0,
                bulkItemCount = 5,
                bulkEstimatedValue = 20.555,
            )
        val built =
            PortfolioSnapshotAnalytics.fromSummary(
                summary = summary,
                snapshotDate = "2026-12-10",
                triggerSource = PortfolioSnapshotTrigger.MANUAL,
                notes = "  SG 2026 refresh  ",
            )
        assertEquals("GBP", built.currencyCode)
        assertEquals(420.56, built.totalResaleValue, 0.001)
        assertEquals(80, built.coveragePercent)
        assertEquals("SG 2026 refresh", built.notes)

        val snapshots =
            listOf(
                PortfolioValuationSnapshotModel(
                    id = "s1",
                    snapshotDate = "2025-11-01",
                    scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                    currencyCode = "GBP",
                    ownedCount = 5,
                    valuedCount = 5,
                    totalResaleValue = 200.0,
                    totalReplacementValue = 300.0,
                    totalCostBasis = 150.0,
                ),
                PortfolioValuationSnapshotModel(
                    id = "s2",
                    snapshotDate = "2026-10-01",
                    scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                    currencyCode = "GBP",
                    ownedCount = 8,
                    valuedCount = 8,
                    totalResaleValue = 400.0,
                    totalReplacementValue = 600.0,
                    totalCostBasis = 250.0,
                ),
                PortfolioValuationSnapshotModel(
                    id = "s3",
                    snapshotDate = "2026-12-10",
                    scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                    currencyCode = "GBP",
                    ownedCount = 10,
                    valuedCount = 9,
                    totalResaleValue = 460.0,
                    totalReplacementValue = 690.0,
                    totalCostBasis = 275.0,
                ),
                PortfolioValuationSnapshotModel(
                    id = "s_cat",
                    snapshotDate = "2026-12-10",
                    scopeKey = "cat_stamps",
                    currencyCode = "GBP",
                    ownedCount = 6,
                    valuedCount = 6,
                    totalResaleValue = 300.0,
                    totalReplacementValue = 450.0,
                    totalCostBasis = 200.0,
                ),
            )

        val threeMonth =
            PortfolioSnapshotAnalytics.filterSnapshots(
                snapshots = snapshots,
                scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                range = SnapshotTimeRange.THREE_MONTHS,
                todayIso = "2026-12-10",
            )
        assertEquals(listOf("s2", "s3"), threeMonth.map { it.id })

        val delta = PortfolioSnapshotAnalytics.computeDelta(threeMonth)
        assertNotNull(delta)
        assertEquals("2026-10-01", delta.startDate)
        assertEquals("2026-12-10", delta.endDate)
        assertEquals(60.0, delta.resaleDelta, 0.001)
        assertEquals(15.0, delta.resaleDeltaPercent!!, 0.001)
        assertEquals(90.0, delta.replacementDelta, 0.001)
        assertEquals(25.0, delta.costBasisDelta, 0.001)
        assertEquals(2, delta.ownedCountDelta)

        // Category scope isolates cleanly and returns null delta for single point
        val stampsOnly =
            PortfolioSnapshotAnalytics.filterSnapshots(
                snapshots = snapshots,
                scopeKey = "cat_stamps",
                range = SnapshotTimeRange.ALL,
                todayIso = "2026-12-10",
            )
        assertEquals(1, stampsOnly.size)
        assertNull(PortfolioSnapshotAnalytics.computeDelta(stampsOnly))
    }

    @Test
    fun bulkLiquidationPercentDiscountsBulkItemsWithoutAlteringKeyOrItemizedTotals() {
        val settings =
            ReplacementValuationSettings.resolveAll(
                allDatabaseSettings =
                    mapOf(
                        ReplacementValuationSettings.KEY_BULK_LIQUIDATION_PERCENT to "25",
                        ReplacementValuationSettings.categoryBulkLiquidationPercentKey("cat_coins") to "100",
                    ),
            )
        assertEquals(25.0, settings.databaseDefault.bulkLiquidationPercent, 0.001)
        assertEquals(100.0, settings.effectiveFor("cat_coins").bulkLiquidationPercent, 0.001)
        assertEquals(25.0, settings.effectiveFor("cat_stamps").bulkLiquidationPercent, 0.001)

        val refs =
            mapOf(
                "r_key" to ReferenceItemModel(id = "r_key", categoryId = CategoryId("cat_stamps"), title = "Key Stamp"),
                "r_bulk_stamp" to ReferenceItemModel(id = "r_bulk_stamp", categoryId = CategoryId("cat_stamps"), title = "Common Stamp"),
                "r_bulk_coin" to ReferenceItemModel(id = "r_bulk_coin", categoryId = CategoryId("cat_coins"), title = "Common Coin"),
            )
        val inventory =
            listOf(
                InventoryItemModel(
                    id = "i1",
                    referenceItemId = "r_key",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 100.0),
                ),
                InventoryItemModel(
                    id = "i2",
                    referenceItemId = "r_bulk_stamp",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 2.0),
                ),
                InventoryItemModel(
                    id = "i3",
                    referenceItemId = "r_bulk_coin",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 2.0),
                ),
            )
        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = inventory,
                triageItems = emptyList(),
                ratesToBase = ratesToBase,
                baseCurrency = "GBP",
                referenceItemsById = refs,
                categoryReplacementOverrides =
                    mapOf(
                        "cat_coins" to ReplacementDefaults(1.5, 0.10, bulkLiquidationPercent = 100.0),
                    ),
                bulkLiquidationPercent = 25.0,
            )
        assertEquals(104.0, summary.totalEstimatedValue, 0.001)
        assertEquals(100.0, summary.keyEstimatedValue, 0.001)
        assertEquals(4.0, summary.bulkEstimatedValue, 0.001)
        // Key £100 + Bulk stamp £2 @ 25% (£0.50) + Bulk coin £2 @ 100% (£2.00) = £102.50
        assertEquals(102.50, summary.estimatedLotLiquidationValue, 0.001)
    }

    @Test
    fun intactMultiplesScaleCatalogRulesAndReplacementWithoutDoubleScalingResale() {
        val baseline =
            CatalogBaselineModel(
                id = "b_block",
                referenceItemId = "ref_block",
                marketState = "mint_unhinged",
                catalogValue = 10.0,
                currencyCode = "GBP",
                catalogSource = "Stanley Gibbons 2026",
            )
        val pctRule =
            ValuationRuleModel(
                id = "r_mnh",
                name = "MNH 20%",
                categoryId = "stamps",
                marketState = "mint_unhinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.20,
                currencyCode = "GBP",
                priority = 10,
            )

        // Plate Block of 4 (4 units × 1.25 format multiplier = 5.0x single unit)
        val plateBlock = SpecimenFormat.PLATE_BLOCK
        val ruleSuggestion =
            ValuationWorkbenchEngine.evaluateRule(
                rule = pctRule,
                baseline = baseline,
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                roundingStep = 0.05,
                unitsPerSpecimen = plateBlock.defaultUnits,
                formatMultiplier = plateBlock.defaultMultiplier,
            )
        assertNotNull(ruleSuggestion)
        // £10.00 × 20% × 4 × 1.25 = £10.00
        assertEquals(10.00, ruleSuggestion.amount, 0.001)
        assertTrue(ruleSuggestion.label.contains("4 units"))
        assertTrue(ruleSuggestion.label.contains("1.25x format"))

        // Replacement: catalog candidate = £10 × 30% × 4 × 1.25 = £15.00;
        // resale candidate = £10 × 1.5 = £15.00 (NOT double-scaled by 4 × 1.25!)
        val replacement =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                itemCurrency = "GBP",
                currentValue = 10.00,
                marketState = "mint_unhinged",
                baselines = listOf(baseline),
                replacementMultiplier = 1.5,
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                roundingStep = 0.05,
                unitsPerSpecimen = plateBlock.defaultUnits,
                formatMultiplier = plateBlock.defaultMultiplier,
            )
        assertNotNull(replacement)
        assertEquals(15.00, replacement.amount, 0.001)
    }

    @Test
    fun completeSetBonusAwardsOnlyCompleteSetsAndPreventsOverlapDoubleCounting() {
        val highSet =
            CollectibleSetModel(
                id = "set_high",
                categoryId = "stamps",
                name = "KGVI Coronation Complete",
                expectedItemsCount = 2L,
                completeSetPremiumPercent = 20.0,
            )
        val overlapSet =
            CollectibleSetModel(
                id = "set_overlap",
                categoryId = "stamps",
                name = "1937 Year Set",
                expectedItemsCount = 3L,
                completeSetPremiumPercent = 10.0,
            )
        val incompleteSet =
            CollectibleSetModel(
                id = "set_incomplete",
                categoryId = "stamps",
                name = "Definitives",
                expectedItemsCount = 3L,
                completeSetPremiumPercent = 15.0,
            )

        val members =
            mapOf(
                "set_high" to setOf("r1", "r2"),
                "set_overlap" to setOf("r1", "r2", "r3"),
                "set_incomplete" to setOf("r1", "r3", "r_missing"),
            )
        val inventory =
            listOf(
                InventoryItemModel(
                    id = "i1",
                    referenceItemId = "r1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 50.0),
                ),
                InventoryItemModel(
                    id = "i2",
                    referenceItemId = "r2",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 50.0),
                ),
                InventoryItemModel(
                    id = "i3",
                    referenceItemId = "r3",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 40.0),
                ),
            )

        val bonus =
            CompleteSetBonusEngine.computeCompleteSetBonuses(
                sets = listOf(incompleteSet, overlapSet, highSet),
                memberRefIdsBySetId = members,
                inventoryItems = inventory,
                ratesToBase = ratesToBase,
                baseCurrency = "GBP",
            )

        // set_high claims r1+r2 (£100) @ 20% = £20.00
        // set_overlap is complete (r1+r2+r3), only unclaimed r3 (£40) @ 10% = £4.00 (no double-counting!)
        // set_incomplete is missing r_missing -> £0.00
        assertEquals(2, bonus.completeSetCount)
        assertEquals(24.00, bonus.totalBonusValue, 0.001)
        assertEquals(listOf("set_high", "set_overlap"), bonus.qualifyingSets.map { it.setId })
    }

    @Test
    fun certificationGradingResolvesMarketStateSurfacesGradeMatchedCompsAndEnrichesResearchLinks() {
        // PCGS / NGC slabbed coin upgrades raw UNC condition to graded_ms_pf, while explicit condition override wins
        assertEquals(
            "graded_ms_pf",
            ValuationWorkbenchEngine.resolveMarketState(
                conditionCode = "UNC",
                certService = "PCGS",
                certGrade = "MS-65",
            ),
        )
        assertEquals(
            "unc_raw",
            ValuationWorkbenchEngine.resolveMarketState(
                explicitMarketState = "unc_raw",
                conditionCode = "UNC",
                certService = "PCGS",
                certGrade = "MS-65",
            ),
        )
        // Philatelic authenticity certificate (BPA / RPS) preserves stamp state (mint_unhinged)
        assertEquals(
            "mint_unhinged",
            ValuationWorkbenchEngine.resolveMarketState(
                conditionCode = "MNH",
                certService = "BPA",
                certGrade = "XF-90",
            ),
        )

        // Grade matching handles formatting variations and avoids cross-service / partial-digit false matches
        assertTrue(ValuationWorkbenchEngine.matchesCertifiedGrade("PCGS MS 65", "MS-65", "PCGS"))
        assertTrue(ValuationWorkbenchEngine.matchesCertifiedGrade("MS65", "PCGS MS-65", "PCGS"))
        assertTrue(ValuationWorkbenchEngine.matchesCertifiedGrade("PCGS MS-65", "PCGS MS-65", "PCGS Gold Shield"))
        assertFalse(ValuationWorkbenchEngine.matchesCertifiedGrade("NGC MS-65", "MS-65", "PCGS Gold Shield"))
        assertFalse(ValuationWorkbenchEngine.matchesCertifiedGrade("NGC MS-65", "MS-65", "PCGS"))
        assertFalse(ValuationWorkbenchEngine.matchesCertifiedGrade("MS-65", "MS-6", "PCGS"))
        assertFalse(ValuationWorkbenchEngine.matchesCertifiedGrade("MS-165", "65", "PCGS"))

        // All SLAB_GRADING_SERVICES (including PSA, CGC, BGS, SGC, CAC) infer graded_ms_pf from condition text
        assertEquals("graded_ms_pf", ValuationWorkbenchEngine.inferMarketStateFromCondition("PSA 10"))
        assertEquals("graded_ms_pf", ValuationWorkbenchEngine.inferMarketStateFromCondition("CGC 9.8"))

        // Certified grade label formatter avoids duplicating service prefix and returns null when grade is blank
        assertEquals("PCGS MS-65", MarketStateResolver.formatCertifiedGradeLabel("PCGS", "MS-65"))
        assertEquals("PCGS MS-65", MarketStateResolver.formatCertifiedGradeLabel("PCGS", "PCGS MS-65"))
        assertEquals("PCGS MS-65", MarketStateResolver.formatCertifiedGradeLabel("PCGS Gold Shield", "PCGS MS-65"))
        assertEquals("MS-65", MarketStateResolver.formatCertifiedGradeLabel(null, "MS-65"))
        assertNull(MarketStateResolver.formatCertifiedGradeLabel("PCGS", "  "))

        // Grade-matched comps surface first with exact MS-65 median, separate from broader MS-63 comps
        val comps =
            listOf(
                MarketCompModel(
                    id = "c_63",
                    referenceItemId = "coin_1",
                    marketState = "graded_ms_pf",
                    gradeLabel = "PCGS MS-63",
                    salePrice = 100.0,
                    currencyCode = "USD",
                    saleDate = "2026-06-01",
                    sourceName = "Heritage",
                ),
                MarketCompModel(
                    id = "c_65_a",
                    referenceItemId = "coin_1",
                    marketState = "graded_ms_pf",
                    gradeLabel = "PCGS MS65",
                    salePrice = 500.0,
                    currencyCode = "USD",
                    saleDate = "2026-08-01",
                    sourceName = "Heritage",
                ),
                MarketCompModel(
                    id = "c_65_b",
                    referenceItemId = "coin_1",
                    marketState = "graded_ms_pf",
                    gradeLabel = "MS-65",
                    salePrice = 540.0,
                    currencyCode = "USD",
                    saleDate = "2026-09-01",
                    sourceName = "eBay",
                ),
                MarketCompModel(
                    id = "c_65_ngc",
                    referenceItemId = "coin_1",
                    marketState = "graded_ms_pf",
                    gradeLabel = "NGC MS-65",
                    salePrice = 300.0,
                    currencyCode = "USD",
                    saleDate = "2026-09-10",
                    sourceName = "eBay",
                ),
            )

        val suggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "USD",
                ratesToBase = ratesToBase,
                marketState = "graded_ms_pf",
                categoryId = "coins",
                countryId = "us",
                issueYear = 1921,
                comps = comps,
                todayIso = "2026-12-10",
                certService = "PCGS",
                certGrade = "MS-65",
            )
        assertTrue(suggestions.isNotEmpty())
        val first = suggestions.first()
        assertTrue(first.label.contains("Certified Comps (PCGS MS-65)"))
        // Median of 500 & 540 (excluding MS-63 and NGC MS-65) = 520.00
        assertEquals(520.0, first.amount, 0.01)

        // Research links include actual certService + certGrade without duplicating hardcoded PCGS
        val query =
            ResearchLinkBuilder.buildQueryText(
                ResearchQueryContext(
                    categoryCode = "coins",
                    countryName = "United States",
                    issueYear = 1921,
                    title = "Morgan Dollar",
                    marketState = "graded_ms_pf",
                    certService = "NGC",
                    certGrade = "MS-65",
                ),
            )
        assertTrue(query.contains("NGC"))
        assertTrue(query.contains("MS-65"))
        assertFalse(query.contains("PCGS"))
    }

    @Test
    fun crossStateFallbackDerivesProportionalAutoReplacementForMissingStateBaselines() {
        val mnhBaseline =
            CatalogBaselineModel(
                id = "b_mnh",
                referenceItemId = "gb461",
                catalogSource = "Stanley Gibbons 2015",
                marketState = "mint_unhinged",
                catalogValue = 70.0,
                currencyCode = "GBP",
            )
        val mnhRule =
            ValuationRuleModel(
                id = "r_mnh",
                name = "MNH Realization",
                priority = 10,
                categoryId = "stamps",
                marketState = "mint_unhinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.25,
            )
        val mhCrossRule =
            ValuationRuleModel(
                id = "r_mh",
                name = "MH from MNH",
                priority = 10,
                categoryId = "stamps",
                marketState = "mint_hinged",
                sourceBaselineState = "mint_unhinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.10,
            )

        // 1. Direct baseline present -> no cross-state fallback needed
        val directFallback =
            CrossStateReplacementResolver.resolveFallbackIfNeeded(
                useCatalogBaseline = true,
                rules = listOf(mnhRule, mhCrossRule),
                baselines = listOf(mnhBaseline),
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1937,
                marketState = "mint_unhinged",
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
            )
        assertNull(directFallback)

        // 2. MH with MNH rule + MH cross-state rule -> proportional scale 0.10 / 0.25 = 0.40
        // 50% catalog replacement * 0.40 = 20% of £70 = £14.00 (beats 1.5x £7.00 = £10.50)
        val proportionalFallback =
            CrossStateReplacementResolver.resolveFallbackIfNeeded(
                useCatalogBaseline = true,
                rules = listOf(mnhRule, mhCrossRule),
                baselines = listOf(mnhBaseline),
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1937,
                marketState = "mint_hinged",
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
            )
        assertNotNull(proportionalFallback)
        assertEquals(0.40, proportionalFallback.scaleFactor, 0.001)

        val resolvedProportional =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                itemCurrency = "GBP",
                currentValue = 7.0,
                marketState = "mint_hinged",
                baselines = listOf(mnhBaseline),
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                useCatalogBaseline = true,
                catalogReplacementPercent = 50.0,
                crossStateFallback = proportionalFallback,
            )
        assertNotNull(resolvedProportional)
        assertEquals(ReplacementValueSource.CATALOG_BASELINE, resolvedProportional.source)
        assertEquals(14.00, resolvedProportional.amount, 0.001)
        assertTrue(resolvedProportional.explanation.contains("20%"))
        assertTrue(resolvedProportional.explanation.contains("fallback"))

        // 3. MH with ONLY cross-state rule (no MNH rule) -> scale 1.0 -> 30% of £70 = £21.00, even when unvalued
        val unscaledFallback =
            CrossStateReplacementResolver.resolveFallbackIfNeeded(
                useCatalogBaseline = true,
                rules = listOf(mhCrossRule),
                baselines = listOf(mnhBaseline),
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1937,
                marketState = "mint_hinged",
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
            )
        assertNotNull(unscaledFallback)
        assertEquals(1.0, unscaledFallback.scaleFactor, 0.001)

        val unvaluedReplacement =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                itemCurrency = "GBP",
                currentValue = null,
                marketState = "mint_hinged",
                baselines = listOf(mnhBaseline),
                useCatalogBaseline = true,
                catalogReplacementPercent = 30.0,
                crossStateFallback = unscaledFallback,
            )
        assertNotNull(unvaluedReplacement)
        assertEquals(21.00, unvaluedReplacement.amount, 0.001)

        // 4. End-to-end portfolio summary + batch preview reflect proportional cross-state replacement (£14.00)
        val ref =
            ReferenceItemModel(
                id = "gb461",
                categoryId = CategoryId("stamps"),
                countryId = CountryId("gb"),
                issueYear = 1937L,
                title = "King George VI",
            )
        val mhItem =
            InventoryItemModel(
                id = "inv_mh",
                referenceItemId = "gb461",
                conditionId = null,
                status = InventoryStatus.OWNED,
                conditionCode = "MH",
                customAttributes = "{}",
                financialDetails = FinancialDetails(currency = "GBP", currentValue = 7.0),
            )
        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = listOf(mhItem),
                triageItems = emptyList(),
                ratesToBase = ratesToBase,
                baseCurrency = "GBP",
                baselinesByRefId = mapOf("gb461" to listOf(mnhBaseline)),
                replacementMultiplier = 1.5,
                replacementFloor = 0.10,
                replacementUseCatalogBaseline = true,
                replacementCatalogPercent = 50.0,
                referenceItemsById = mapOf("gb461" to ref),
                rules = listOf(mnhRule, mhCrossRule),
            )
        assertEquals(14.00, summary.totalReplacementValue, 0.001)

        val preview =
            ValuationTriageEngine.previewBatchRules(
                inventoryItems = listOf(mhItem),
                referenceItemsById = mapOf("gb461" to ref),
                baselinesByRefId = mapOf("gb461" to listOf(mnhBaseline)),
                rules = listOf(mnhRule, mhCrossRule),
                ratesToBase = ratesToBase,
                baseCurrency = "GBP",
                replacementSettings =
                    ResolvedReplacementSettings(
                        appDefault =
                            ReplacementDefaults(
                                multiplier = 1.5,
                                floor = 0.10,
                                useCatalogBaseline = true,
                                catalogPercent = 50.0,
                            ),
                        databaseDefault =
                            ReplacementDefaults(
                                multiplier = 1.5,
                                floor = 0.10,
                                useCatalogBaseline = true,
                                catalogPercent = 50.0,
                            ),
                        hasDatabaseOverride = true,
                    ),
            )
        assertEquals(1, preview.size)
        assertEquals(7.00, preview.first().newValue ?: 0.0, 0.001)
        assertEquals(14.00, preview.first().projectedReplacementValue ?: 0.0, 0.001)
    }

    @Test
    fun valuationConfidenceEvaluatorClassifiesEvidenceQualityAndAggregatesPortfolioCounts() {
        val today = "2026-12-10"
        val recentComp =
            MarketCompModel(
                id = "c_recent",
                referenceItemId = "r1",
                marketState = "mint_unhinged",
                salePrice = 50.0,
                currencyCode = "GBP",
                saleDate = "2026-08-01",
                sourceName = "eBay",
            )
        val staleComp =
            MarketCompModel(
                id = "c_stale",
                referenceItemId = "r2",
                marketState = "mint_unhinged",
                salePrice = 40.0,
                currencyCode = "GBP",
                saleDate = "2022-01-15",
                sourceName = "eBay",
            )
        val freshBaseline =
            CatalogBaselineModel(
                id = "b_fresh",
                referenceItemId = "r3",
                catalogSource = "Stanley Gibbons 2025",
                marketState = "mint_unhinged",
                catalogValue = 70.0,
                currencyCode = "GBP",
            )
        val oldBaseline =
            CatalogBaselineModel(
                id = "b_old",
                referenceItemId = "r4",
                catalogSource = "Stanley Gibbons 2015",
                marketState = "mint_unhinged",
                catalogValue = 70.0,
                currencyCode = "GBP",
            )

        // Unvalued
        assertEquals(
            ValuationConfidence.UNVALUED,
            ValuationConfidenceEvaluator.evaluate(null, ValuationBasis.MANUAL, todayIso = today).level,
        )
        // Locked overrides even BULK_FLOOR to HIGH
        assertEquals(
            ValuationConfidence.HIGH,
            ValuationConfidenceEvaluator.evaluate(0.10, ValuationBasis.BULK_FLOOR, valuationLocked = true, todayIso = today).level,
        )
        // Melt floor -> HIGH
        assertEquals(
            ValuationConfidence.HIGH,
            ValuationConfidenceEvaluator.evaluate(35.0, ValuationBasis.MELT_FLOOR, todayIso = today).level,
        )
        // Comps: recent -> HIGH, stale -> LOW
        assertEquals(
            ValuationConfidence.HIGH,
            ValuationConfidenceEvaluator.evaluate(
                50.0,
                ValuationBasis.COMPS_MEDIAN,
                marketState = "mint_unhinged",
                comps = listOf(recentComp),
                todayIso = today,
            ).level,
        )
        assertEquals(
            ValuationConfidence.LOW,
            ValuationConfidenceEvaluator.evaluate(
                40.0,
                ValuationBasis.COMPS_MEDIAN,
                marketState = "mint_unhinged",
                comps = listOf(staleComp),
                todayIso = today,
            ).level,
        )
        // Manual: recent review -> HIGH, old/missing review -> MEDIUM
        assertEquals(
            ValuationConfidence.HIGH,
            ValuationConfidenceEvaluator.evaluate(25.0, ValuationBasis.MANUAL, valuationReviewedAt = "2026-01-10", todayIso = today).level,
        )
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(25.0, ValuationBasis.MANUAL, valuationReviewedAt = "2023-01-10", todayIso = today).level,
        )
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(25.0, ValuationBasis.MANUAL, valuationReviewedAt = null, todayIso = today).level,
        )
        // Catalog rule: fresh edition -> MEDIUM, >5y old edition -> LOW
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(
                14.0,
                ValuationBasis.CATALOG_RULE,
                marketState = "mint_unhinged",
                baselines = listOf(freshBaseline),
                todayIso = today,
            ).level,
        )
        assertEquals(
            ValuationConfidence.LOW,
            ValuationConfidenceEvaluator.evaluate(
                14.0,
                ValuationBasis.CATALOG_RULE,
                marketState = "mint_unhinged",
                baselines = listOf(oldBaseline),
                todayIso = today,
            ).level,
        )
        // Purchase price / Set Pro-Rata / Face Value -> MEDIUM; Bulk Floor -> LOW
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(10.0, ValuationBasis.PURCHASE_PRICE, todayIso = today).level,
        )
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(10.0, ValuationBasis.SET_PRORATA, todayIso = today).level,
        )
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(1.0, ValuationBasis.FACE_VALUE, todayIso = today).level,
        )
        // Low-value uncertified Bulk Floor (< 5.00) -> MEDIUM; key-value or threshold=0 -> LOW
        assertEquals(
            ValuationConfidence.MEDIUM,
            ValuationConfidenceEvaluator.evaluate(0.10, ValuationBasis.BULK_FLOOR, todayIso = today).level,
        )
        assertEquals(
            ValuationConfidence.LOW,
            ValuationConfidenceEvaluator.evaluate(6.00, ValuationBasis.BULK_FLOOR, todayIso = today).level,
        )

        // End-to-end portfolio summary aggregation:
        // 1 HIGH (recent comps), 2 MEDIUM (fresh catalog + 0.10 low-value bulk floor), 1 LOW (14.0 old catalog)
        val inventory =
            listOf(
                InventoryItemModel(
                    id = "i_high",
                    referenceItemId = "r1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "MNH",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 50.0,
                            valuationBasis = ValuationBasis.COMPS_MEDIAN.name,
                        ),
                ),
                InventoryItemModel(
                    id = "i_med",
                    referenceItemId = "r3",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "MNH",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 14.0,
                            valuationBasis = ValuationBasis.CATALOG_RULE.name,
                        ),
                ),
                InventoryItemModel(
                    id = "i_low_old_cat",
                    referenceItemId = "r4",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "MNH",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 14.0,
                            valuationBasis = ValuationBasis.CATALOG_RULE.name,
                        ),
                ),
                InventoryItemModel(
                    id = "i_low_bulk",
                    referenceItemId = "r5",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "Used",
                    customAttributes = "{}",
                    financialDetails =
                        FinancialDetails(
                            currency = "GBP",
                            currentValue = 0.10,
                            valuationBasis = ValuationBasis.BULK_FLOOR.name,
                        ),
                ),
                InventoryItemModel(
                    id = "i_unvalued",
                    referenceItemId = "r6",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "Used",
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = null),
                ),
            )

        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = inventory,
                triageItems = emptyList(),
                ratesToBase = ratesToBase,
                baseCurrency = "GBP",
                baselinesByRefId =
                    mapOf(
                        "r3" to listOf(freshBaseline),
                        "r4" to listOf(oldBaseline),
                    ),
                compsByRefId = mapOf("r1" to listOf(recentComp)),
                todayIso = today,
            )
        assertEquals(4, summary.valuedCount)
        assertEquals(1, summary.highConfidenceCount)
        assertEquals(2, summary.mediumConfidenceCount)
        assertEquals(1, summary.lowConfidenceCount)
    }

    @Test
    fun lowValueThresholdControlsConfidenceForBulkAndOldCatalogItems() {
        val today = "2026-12-10"
        val oldCatalogBaseline =
            CatalogBaselineModel(
                id = "b_old_gb464",
                referenceItemId = "gb464",
                catalogSource = "Stanley Gibbons 2015",
                marketState = "used",
                catalogValue = 0.30,
                currencyCode = "GBP",
            )

        // Low-value uncertified stamp (0.10 < 5.00 default threshold) -> MEDIUM for both Bulk Floor and >5y Catalog Rule
        val lowValBulk =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 0.10,
                basis = ValuationBasis.BULK_FLOOR,
                todayIso = today,
            )
        assertEquals(ValuationConfidence.MEDIUM, lowValBulk.level)
        assertTrue(lowValBulk.reason.contains("low-value"))

        val lowValOldCatalog =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 0.10,
                basis = ValuationBasis.CATALOG_RULE,
                marketState = "used",
                baselines = listOf(oldCatalogBaseline),
                todayIso = today,
            )
        assertEquals(ValuationConfidence.MEDIUM, lowValOldCatalog.level)
        assertTrue(lowValOldCatalog.reason.contains("Stanley Gibbons 2015"))
        assertTrue(lowValOldCatalog.reason.contains("low-value"))

        // Certified low-value item still gets flagged LOW (never silenced)
        val certifiedLowVal =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 0.10,
                basis = ValuationBasis.CATALOG_RULE,
                marketState = "used",
                baselines = listOf(oldCatalogBaseline),
                todayIso = today,
                isCertified = true,
            )
        assertEquals(ValuationConfidence.LOW, certifiedLowVal.level)

        // Setting threshold to 0.0 disables low-value leniency
        val disabledThreshold =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 0.10,
                basis = ValuationBasis.CATALOG_RULE,
                marketState = "used",
                baselines = listOf(oldCatalogBaseline),
                todayIso = today,
                lowValueThreshold = 0.0,
            )
        assertEquals(ValuationConfidence.LOW, disabledThreshold.level)

        // Raising threshold to 10.0 treats a 7.50 uncertified item as low-value (MEDIUM), while default 5.0 flags it LOW
        val atDefaultThreshold =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 7.50,
                basis = ValuationBasis.CATALOG_RULE,
                marketState = "used",
                baselines = listOf(oldCatalogBaseline),
                todayIso = today,
                lowValueThreshold = 5.0,
            )
        assertEquals(ValuationConfidence.LOW, atDefaultThreshold.level)

        val atRaisedThreshold =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 7.50,
                basis = ValuationBasis.CATALOG_RULE,
                marketState = "used",
                baselines = listOf(oldCatalogBaseline),
                todayIso = today,
                lowValueThreshold = 10.0,
            )
        assertEquals(ValuationConfidence.MEDIUM, atRaisedThreshold.level)

        // Currency-normalized base value governs the threshold check
        val convertedAboveThreshold =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 2.0,
                currentValueInBase = 6.0,
                basis = ValuationBasis.BULK_FLOOR,
                todayIso = today,
                lowValueThreshold = 5.0,
            )
        assertEquals(ValuationConfidence.LOW, convertedAboveThreshold.level)
    }

    @Test
    fun faceValueValidityGuardSuppressesDemonetizedPreDecimalAndUsedPostageWhileAllowingModernIssues() {
        // 1. Modern valid decimal UK stamp (MNH) & modern US half dollar (circulated coin) -> allowed
        assertTrue(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
                denominationName = "Pound",
                issueYear = 2024,
                marketState = "mint_unhinged",
            ).isValid,
        )
        assertTrue(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "USD",
                faceValueText = "1/2 Dollar",
                denominationName = "Dollar",
                issueYear = 1980,
                marketState = "f_vf",
            ).isValid,
        )

        // 2. Used / cancelled / on-cover postage -> suppressed
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
                issueYear = 2024,
                marketState = "used",
            ).isValid,
        )
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
                issueYear = 2024,
                marketState = "cto",
            ).isValid,
        )
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
                issueYear = 2024,
                marketState = "on_cover",
            ).isValid,
        )

        // 3. Pre-decimal UK issue (1937 ½d / 2/6 / 10/-) -> suppressed by year & denomination text
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "½d",
                issueYear = 1937,
                marketState = "mint_unhinged",
            ).isValid,
        )
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "10/-",
                issueYear = null,
                marketState = "mint_unhinged",
            ).isValid,
        )
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "2/6",
                issueYear = null,
                marketState = "mint_unhinged",
            ).isValid,
        )

        // 4. Obsolete pre-Euro currencies (DEM, FRF, ITL) -> suppressed
        assertFalse(FaceValueValidityGuard.evaluate(faceValueCurrency = "DEM", issueYear = 1995, marketState = "mint_unhinged").isValid)
        assertFalse(FaceValueValidityGuard.evaluate(faceValueCurrency = "FRF", issueYear = 1998, marketState = "mint_unhinged").isValid)
        assertFalse(FaceValueValidityGuard.evaluate(faceValueCurrency = "EUR", issueYear = 1985, marketState = "mint_unhinged").isValid)

        // 5. Explicit item detail overrides take precedence
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
                issueYear = 2010,
                marketState = "mint_unhinged",
                itemDetails = mapOf("demonetized" to "true"),
            ).isValid,
        )
        assertTrue(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "1d",
                issueYear = 1937,
                marketState = "mint_unhinged",
                itemDetails = mapOf("legal_tender" to "true"),
            ).isValid,
        )
        // Shared catalog valid_postage=true must NOT allow face value floor on a Used / CTO / On Cover specimen
        assertFalse(
            FaceValueValidityGuard.evaluate(
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
                issueYear = 2024,
                marketState = "used",
                itemDetails = mapOf("valid_postage" to "true"),
            ).isValid,
        )

        // 6. End-to-end buildSuggestions suppresses Face Value Floor on pre-decimal 1937 UK stamp, keeps it on 2024 MNH stamp
        val preDecimalSuggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "mint_unhinged",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 1937,
                faceValueNum = 0.5,
                faceValueCurrency = "GBP",
                faceValueText = "½d",
            )
        assertTrue(preDecimalSuggestions.none { it.basis == ValuationBasis.FACE_VALUE })

        val modernSuggestions =
            ValuationWorkbenchEngine.buildSuggestions(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                marketState = "mint_unhinged",
                categoryId = "stamps",
                countryId = "gb",
                issueYear = 2024,
                faceValueNum = 1.0,
                faceValueCurrency = "GBP",
                faceValueText = "£1.00",
            )
        val faceSuggestion = modernSuggestions.firstOrNull { it.basis == ValuationBasis.FACE_VALUE }
        assertNotNull(faceSuggestion)
        assertEquals(1.00, faceSuggestion.amount, 0.001)
    }

    @Test
    fun formatMoneyPreservesNegativeSignForSubUnitAmounts() {
        assertEquals("-GBP 0.50", ValuationWorkbenchEngine.formatMoney(-0.50, "GBP"))
        assertEquals("-USD 1.25", ValuationWorkbenchEngine.formatMoney(-1.25, "USD"))
        assertEquals("GBP 0.00", ValuationWorkbenchEngine.formatMoney(-0.001, "GBP"))
        assertEquals("GBP 12.05", ValuationWorkbenchEngine.formatMoney(12.05, "GBP"))
    }

    @Test
    fun recencyWindowHelpersFormatCustomWindowsAndReflectInConfidenceReasons() {
        assertEquals("24m", ValuationTriageEngine.formatRecencyWindowLabel(730))
        assertEquals("6m", ValuationTriageEngine.formatRecencyWindowLabel(180))
        assertEquals("45d", ValuationTriageEngine.formatRecencyWindowLabel(45))

        val olderComp =
            MarketCompModel(
                id = "c_old",
                referenceItemId = "r1",
                marketState = "mint_unhinged",
                salePrice = 50.0,
                currencyCode = "GBP",
                saleDate = "2026-01-01",
                sourceName = "eBay",
            )
        val assessment =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 50.0,
                basis = ValuationBasis.COMPS_MEDIAN,
                marketState = "mint_unhinged",
                comps = listOf(olderComp),
                todayIso = "2026-12-10",
                recencyDays = 180,
            )
        assertEquals(ValuationConfidence.LOW, assessment.level)
        assertTrue(assessment.reason.contains(">6m"))
    }

    @Test
    fun catalogRuleConfidenceUsesCrossStateFallbackBaselineInsteadOfUnrelatedStateBaseline() {
        val oldMnhBaseline =
            CatalogBaselineModel(
                id = "b_mnh_2015",
                referenceItemId = "gb461",
                catalogSource = "Stanley Gibbons 2015",
                marketState = "mint_unhinged",
                catalogValue = 70.0,
                currencyCode = "GBP",
            )
        val freshUsedBaseline =
            CatalogBaselineModel(
                id = "b_used_2026",
                referenceItemId = "gb461",
                catalogSource = "Stanley Gibbons 2026",
                marketState = "used",
                catalogValue = 5.0,
                currencyCode = "GBP",
            )
        val mhCrossRule =
            ValuationRuleModel(
                id = "r_mh",
                name = "MH from MNH",
                priority = 10,
                categoryId = "stamps",
                marketState = "mint_hinged",
                sourceBaselineState = "mint_unhinged",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                multiplier = 0.10,
            )

        // Direct check: MH specimen backed by 2015 MNH cross-state baseline is LOW even when a 2026 Used baseline exists
        val assessment =
            ValuationConfidenceEvaluator.evaluate(
                currentValue = 7.0,
                basis = ValuationBasis.CATALOG_RULE,
                marketState = "mint_hinged",
                baselines = listOf(oldMnhBaseline, freshUsedBaseline),
                todayIso = "2026-12-10",
                fallbackBaseline = oldMnhBaseline,
            )
        assertEquals(ValuationConfidence.LOW, assessment.level)
        assertTrue(assessment.reason.contains("2015"))

        // End-to-end portfolio summary resolves the cross-state baseline once and classifies the MH item as LOW confidence
        val ref =
            ReferenceItemModel(
                id = "gb461",
                categoryId = CategoryId("stamps"),
                countryId = CountryId("gb"),
                issueYear = 1937L,
                title = "King George VI",
            )
        val mhItem =
            InventoryItemModel(
                id = "inv_mh",
                referenceItemId = "gb461",
                conditionId = null,
                status = InventoryStatus.OWNED,
                conditionCode = "MH",
                customAttributes = "{}",
                financialDetails =
                    FinancialDetails(
                        currency = "GBP",
                        currentValue = 7.0,
                        valuationBasis = ValuationBasis.CATALOG_RULE.name,
                    ),
            )
        val summary =
            ValuationTriageEngine.computePortfolioSummary(
                inventoryItems = listOf(mhItem),
                triageItems = emptyList(),
                ratesToBase = ratesToBase,
                baseCurrency = "GBP",
                baselinesByRefId = mapOf("gb461" to listOf(oldMnhBaseline, freshUsedBaseline)),
                referenceItemsById = mapOf("gb461" to ref),
                rules = listOf(mhCrossRule),
                todayIso = "2026-12-10",
            )
        assertEquals(0, summary.mediumConfidenceCount)
        assertEquals(1, summary.lowConfidenceCount)
    }

    @Test
    fun resolveReplacementValueDefaultsOverloadMatchesScalarOverload() {
        val baseline =
            CatalogBaselineModel(
                id = "b1",
                referenceItemId = "gb461",
                catalogSource = "Stanley Gibbons 2016",
                marketState = "mint_unhinged",
                catalogValue = 70.0,
                currencyCode = "GBP",
            )
        val defaults =
            ReplacementDefaults(
                multiplier = 1.5,
                floor = 0.25,
                useCatalogBaseline = true,
                catalogPercent = 30.0,
                applyFloorToCatalogBaseline = true,
                roundingStep = 0.05,
            )
        val fromDefaults =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                defaults = defaults,
                itemCurrency = "GBP",
                currentValue = 10.0,
                marketState = "mint_unhinged",
                baselines = listOf(baseline),
            )
        val fromScalars =
            ValuationWorkbenchEngine.resolveReplacementValue(
                targetCurrency = "GBP",
                ratesToBase = ratesToBase,
                itemCurrency = "GBP",
                currentValue = 10.0,
                marketState = "mint_unhinged",
                baselines = listOf(baseline),
                replacementMultiplier = defaults.multiplier,
                replacementFloor = defaults.floor,
                useCatalogBaseline = defaults.useCatalogBaseline,
                catalogReplacementPercent = defaults.catalogPercent,
                applyFloorToCatalogBaseline = defaults.applyFloorToCatalogBaseline,
                roundingStep = defaults.roundingStep,
            )
        assertEquals(fromScalars, fromDefaults)
        assertNotNull(fromDefaults)
        assertEquals(21.00, fromDefaults.amount, 0.001)
    }

    @Test
    fun formatTrimmedNumberStripsTrailingPointZeroWithoutAlteringFractions() {
        assertEquals("20", ValuationWorkbenchEngine.formatTrimmedNumber(20.0))
        assertEquals("1.25", ValuationWorkbenchEngine.formatTrimmedNumber(1.25))
        assertEquals("0", ValuationWorkbenchEngine.formatTrimmedNumber(0.0))
        assertEquals("0.7", ValuationWorkbenchEngine.formatTrimmedNumber(0.7))
    }

    @Test
    fun faceValueResolverConvertsMajorAndMinorUnitsConservativelyAndSkipsAmbiguousItems() {
        // UK decimal 50p -> 0.50 GBP
        val uk50p =
            ReferenceItemModel(
                id = "uk_50p",
                countryName = "United Kingdom",
                issueYear = 2024L,
                faceValue = "50p",
                faceValueNum = 50.0,
                denominationName = "British penny",
                denominationSymbol = "p",
            )
        val resolved50p = FaceValueResolver.resolve(uk50p)
        assertNotNull(resolved50p)
        assertEquals("GBP", resolved50p.currencyCode)
        assertEquals(0.50, resolved50p.amount, 0.001)

        // UK £1.00 -> 1.00 GBP
        val ukPound =
            ReferenceItemModel(
                id = "uk_1gbp",
                countryName = "United Kingdom",
                issueYear = 2024L,
                faceValue = "£1.00",
                faceValueNum = 1.0,
                denominationName = "Pound sterling",
                denominationSymbol = "£",
            )
        val resolvedPound = FaceValueResolver.resolve(ukPound)
        assertNotNull(resolvedPound)
        assertEquals("GBP", resolvedPound.currencyCode)
        assertEquals(1.00, resolvedPound.amount, 0.001)

        // US 25¢ -> 0.25 USD
        val usQuarter =
            ReferenceItemModel(
                id = "us_25c",
                countryName = "United States",
                issueYear = 1990L,
                faceValue = "25¢",
                faceValueNum = 25.0,
                denominationName = "United States cent",
                denominationSymbol = "¢",
            )
        val resolvedQuarter = FaceValueResolver.resolve(usQuarter)
        assertNotNull(resolvedQuarter)
        assertEquals("USD", resolvedQuarter.currencyCode)
        assertEquals(0.25, resolvedQuarter.amount, 0.001)

        // Pre-decimal UK ½d -> returns null (never wrongly treated as £0.50)
        val ukPreDecimal =
            ReferenceItemModel(
                id = "gb462",
                countryName = "United Kingdom",
                issueYear = 1937L,
                faceValue = "½d",
                faceValueNum = 0.5,
                denominationName = "Penny",
                denominationSymbol = "d",
            )
        assertNull(FaceValueResolver.resolve(ukPreDecimal))

        // Foreign pound (Egyptian pound) is NOT misclassified as GBP
        val egyptPound =
            ReferenceItemModel(
                id = "eg_1",
                countryName = "Egypt",
                issueYear = 2020L,
                faceValue = "1 £",
                faceValueNum = 1.0,
                denominationName = "Egyptian pound",
                denominationSymbol = "£",
            )
        assertNull(FaceValueResolver.resolve(egyptPound))
    }

    @Test
    fun researchQueryBuilderProducesConcisePublisherQueriesAndRegionalEbayUrls() {
        val gb462 =
            ReferenceItemModel(
                id = "gb462",
                categoryCode = "stamps",
                countryName = "United Kingdom of Great Britain & Northern Ireland",
                countryCode = "GB",
                issueYear = 1937L,
                title = "King George VI - ½d",
                faceValue = "½d",
                catalogCode = "GB 462",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "Mi", name = "Michel", value = "GB 202"),
                        CatalogReference(code = "Sg", name = "Stanley Gibbons", value = "GB 462"),
                    ),
            )

        val ctx =
            ResearchQueryContext.fromReferenceItem(
                item = gb462,
                marketState = "used",
                preferredCatalogNames = listOf("Stanley Gibbons", "SG"),
            )
        assertEquals("SG 462", ctx.preferredCatalogCode)
        assertEquals(ResearchQueryMode.CATALOG_REF, ResearchLinkBuilder.defaultModeFor(ctx))

        // Catalog # mode produces a crisp, high-hit query without verbose country or duplicate face value
        val catalogQuery = ResearchLinkBuilder.buildQueryText(ctx, mode = ResearchQueryMode.CATALOG_REF)
        assertEquals("Great Britain SG 462 Used", catalogQuery)

        // Title & Year mode avoids duplicating ½d already in title and strips separator punctuation
        val titleQuery = ResearchLinkBuilder.buildQueryText(ctx, mode = ResearchQueryMode.TITLE_YEAR)
        assertEquals("Great Britain 1937 King George VI ½d Used", titleQuery)

        // Regional eBay defaults adapt default ebay.com URL for GBP/AUD/CAD without touching custom URLs
        val gbpLinks =
            ResearchLinkBuilder.buildLinksForQuery(
                queryText = "Great Britain SG 462 green",
                categoryCode = "stamps",
                baseCurrency = "GBP",
            )
        val ebayUk = gbpLinks.first { it.templateId == "ebay_sold" }
        assertTrue(ebayUk.url.startsWith("https://www.ebay.co.uk/sch/i.html"))
        assertTrue(ebayUk.queryText.contains("Great Britain SG 462 green"))
        assertTrue(ebayUk.queryText.contains("-lot"))

        val hipstamp = gbpLinks.first { it.templateId == "hipstamp" }
        assertEquals("Great Britain SG 462 green", hipstamp.queryText)

        val audLinks = ResearchLinkBuilder.buildLinksForQuery("Australia SG 1", "stamps", baseCurrency = "AUD")
        assertTrue(audLinks.first { it.templateId == "ebay_sold" }.url.startsWith("https://www.ebay.com.au/sch/i.html"))

        val cadLinks = ResearchLinkBuilder.buildLinksForQuery("Canada Scott 1", "stamps", baseCurrency = "CAD")
        assertTrue(cadLinks.first { it.templateId == "ebay_sold" }.url.startsWith("https://www.ebay.ca/sch/i.html"))

        // Custom eBay template URL is preserved verbatim even when baseCurrency is GBP
        val customEbayDe =
            listOf(
                ResearchLinkTemplate(
                    id = "ebay_sold",
                    name = "eBay DE Sold",
                    urlTemplate = "https://www.ebay.de/sch/i.html?_nkw={query}&LH_Sold=1",
                ),
            )
        val deLinks = ResearchLinkBuilder.buildLinksForQuery("Germany Michel 1", "stamps", customEbayDe, baseCurrency = "GBP")
        assertTrue(deLinks.first().url.startsWith("https://www.ebay.de/sch/i.html"))

        // Items without a catalog code automatically fall back to Title & Year mode
        val noCodeCtx =
            ResearchQueryContext(
                categoryCode = "coins",
                countryName = "United States of America",
                issueYear = 1921,
                title = "Morgan Dollar",
                marketState = "unc_raw",
            )
        assertEquals(ResearchQueryMode.TITLE_YEAR, ResearchLinkBuilder.defaultModeFor(noCodeCtx))
        assertEquals(
            "United States 1921 Morgan Dollar UNC",
            ResearchLinkBuilder.buildQueryText(noCodeCtx, mode = ResearchQueryMode.CATALOG_REF),
        )
    }

    @Test
    fun quickCompPriceParserExtractsPositivePricesAcrossDelimitersAndCurrencyPrefixes() {
        assertEquals(
            listOf(12.50, 14.0, 11.25),
            QuickCompPriceParser.parsePrices("£12.50, 14, £11.25"),
        )
        assertEquals(
            listOf(5.0, 7.5, 9.25),
            QuickCompPriceParser.parsePrices("GBP 5.00; $7.50\n€9.25"),
        )
        assertEquals(
            listOf(3.50),
            QuickCompPriceParser.parsePrices("0, -5, invalid, 3.50"),
        )
        assertTrue(QuickCompPriceParser.parsePrices("   ").isEmpty())
    }
}

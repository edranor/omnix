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

import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValuationMetricsCalculatorTest {
    private val defaultReplacementSettings =
        ResolvedReplacementSettings(
            databaseDefault = ReplacementDefaults(multiplier = 1.25, floor = 1.0),
            appDefault = ReplacementDefaults(multiplier = 1.25, floor = 1.0),
            hasDatabaseOverride = false,
        )

    private fun refItem(
        id: String,
        title: String = "Item $id",
        categoryId: String = "cat_stamps",
        countryId: String = "co_us",
    ): ReferenceItemModel =
        ReferenceItemModel(
            id = id,
            categoryId = CategoryId(categoryId),
            countryId = CountryId(countryId),
            title = title,
        )

    private fun invItem(
        id: String,
        refId: String?,
        status: InventoryStatus = InventoryStatus.OWNED,
        currentValue: Double? = null,
        conditionId: Long? = null,
        conditionCode: String? = null,
    ): InventoryItemModel =
        InventoryItemModel(
            id = id,
            referenceItemId = refId,
            conditionId = conditionId,
            status = status,
            customAttributes = "{}",
            conditionCode = conditionCode,
            financialDetails =
                FinancialDetails(
                    currentValue = currentValue,
                    currency = "USD",
                ),
        )

    @Test
    fun buildRatesToBase_normalizesCurrencyCodesToUppercase() {
        val rates =
            ValuationMetricsCalculator.buildRatesToBase(
                listOf(
                    CurrencyModel(code = "usd", name = "US Dollar", symbol = "$", rateToBase = 1.0, isBase = true),
                    CurrencyModel(code = "gbp", name = "British Pound", symbol = "£", rateToBase = 1.27),
                ),
            )
        assertEquals(mapOf("USD" to 1.0, "GBP" to 1.27), rates)
    }

    @Test
    fun buildReferenceItemMap_mergesPrimaryAndAdditionalItems() {
        val ref1 = refItem("ref-1", title = "Primary 1")
        val ref2 = refItem("ref-2", title = "Primary 2")
        val ref2Updated = refItem("ref-2", title = "Updated 2")
        val ref3 = refItem("ref-3", title = "Extra 3")

        val primaryOnly = ValuationMetricsCalculator.buildReferenceItemMap(listOf(ref1, ref2))
        assertEquals(setOf("ref-1", "ref-2"), primaryOnly.keys)

        val merged = ValuationMetricsCalculator.buildReferenceItemMap(listOf(ref1, ref2), listOf(ref2Updated, ref3))
        assertEquals(setOf("ref-1", "ref-2", "ref-3"), merged.keys)
        assertEquals("Updated 2", merged["ref-2"]?.title)
    }

    @Test
    fun computeOwnedReferenceIds_includesOnlyActiveInventoryStatuses() {
        val owned =
            ValuationMetricsCalculator.computeOwnedReferenceIds(
                listOf(
                    invItem("i1", "ref-owned", InventoryStatus.OWNED),
                    invItem("i2", "ref-for-sale", InventoryStatus.FOR_SALE),
                    invItem("i3", "ref-transit", InventoryStatus.IN_TRANSIT),
                    invItem("i4", "ref-sold", InventoryStatus.SOLD),
                    invItem("i5", "ref-wanted", InventoryStatus.WANTED),
                    invItem("i6", null, InventoryStatus.OWNED),
                ),
            )
        assertEquals(setOf("ref-owned", "ref-for-sale", "ref-transit"), owned)
    }

    @Test
    fun evaluationContext_resolvesMarketStateAndConditionMultiplierFromCache() {
        val condition =
            ConditionModel(
                id = 7L,
                code = "MNH",
                description = "Mint Never Hinged",
                categoryId = "cat_stamps",
                marketState = "mint_unhinged",
                valueMultiplier = 1.4,
            )
        val context =
            ValuationEvaluationContext(
                inventory = emptyList(),
                referenceItemsById = emptyMap(),
                baselinesByRefId = emptyMap(),
                comps = emptyList(),
                spotRates = emptyList(),
                rules = emptyList(),
                ratesToBase = mapOf("USD" to 1.0),
                baseCurrency = "USD",
                todayIso = "2026-06-01",
                protectedIds = emptySet(),
                conditionsById = mapOf(7L to condition),
                sets = emptyList(),
                setMembers = emptyMap(),
                replacementSettings = defaultReplacementSettings,
                preferredCatalogResolver = { emptyList() },
            )

        val withCond = invItem("i1", "ref-1", conditionId = 7L)
        val withoutCond = invItem("i2", "ref-1", conditionId = null)

        assertEquals("mint_unhinged", context.marketStateForItem(withCond))
        assertEquals(1.4, context.conditionMultiplierForItem(withCond))
        assertEquals(ValuationWorkbenchEngine.DEFAULT_CONDITION_MULTIPLIER, context.conditionMultiplierForItem(withoutCond))
    }

    @Test
    fun evaluate_unifiesTriageSummarySetBonusPreviewAndComps() {
        val category = CategoryModel(id = "cat_stamps", code = "stamps", name = "Stamps", schemaDefinition = "[]")
        val pubSg = PublisherModel(id = "pub_sg", code = "SG", name = "Stanley Gibbons", isPricingCatalog = true)
        val pubScott = PublisherModel(id = "pub_scott", code = "SC", name = "Scott", isPricingCatalog = true)
        val countryDefault = CountryDefaultCatalog(countryId = "co_us", categoryId = "cat_stamps", publisherId = "pub_scott")
        val ref1 = refItem("ref-1", title = "Key Stamp", categoryId = "cat_stamps", countryId = "co_us")
        val ref2 = refItem("ref-2", title = "Companion Stamp", categoryId = "cat_stamps", countryId = "co_us")
        val inv1 = invItem("inv-1", "ref-1", currentValue = 10.0)
        val inv2 = invItem("inv-2", "ref-2", currentValue = 10.0)
        val baselines =
            listOf(
                CatalogBaselineModel(
                    id = "b1",
                    referenceItemId = "ref-1",
                    marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                    catalogValue = 100.0,
                    currencyCode = "USD",
                    catalogSource = "Stanley Gibbons",
                ),
                CatalogBaselineModel(
                    id = "b2",
                    referenceItemId = "ref-1",
                    marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                    catalogValue = 40.0,
                    currencyCode = "USD",
                    catalogSource = "Scott",
                ),
            )
        val rule =
            ValuationRuleModel(
                id = "r1",
                name = "50% Realization",
                ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                categoryId = "cat_stamps",
                multiplier = 0.5,
            )
        val comp =
            MarketCompModel(
                id = "c1",
                referenceItemId = "ref-1",
                marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                salePrice = 30.0,
                currencyCode = "USD",
                saleDate = "2026-05-20",
                sourceName = "eBay",
            )
        val completeSet =
            CollectibleSetModel(
                id = "set-1",
                categoryId = "cat_stamps",
                name = "US Pair",
                completeSetPremiumPercent = 20.0,
            )
        val cache =
            ValuationCacheSnapshot(
                inventory = listOf(inv1, inv2),
                protectedIds = setOf("inv-2"),
                comps = listOf(comp),
                conditionsById = emptyMap(),
                sets = listOf(completeSet),
                setMembers = mapOf("set-1" to setOf("ref-1", "ref-2")),
            )
        val state =
            ValuationToolsUiState(
                categories = listOf(category),
                countryDefaultCatalogs = listOf(countryDefault),
                publishers = listOf(pubSg, pubScott),
                currencies = listOf(CurrencyModel(code = "USD", name = "US Dollar", symbol = "$", rateToBase = 1.0, isBase = true)),
                baseCurrency = "USD",
                rules = listOf(rule),
                referenceItems = listOf(ref1, ref2),
                baselinesByRefId = baselines.groupBy { it.referenceItemId },
                replacementSettings = defaultReplacementSettings,
            )

        val fullContext = ValuationMetricsCalculator.contextFromState(state, cache, todayIso = "2026-06-01")
        val fullMetrics = ValuationMetricsCalculator.evaluate(fullContext, includeCompSummaries = true)

        assertEquals(setOf("ref-1", "ref-2"), fullMetrics.ownedReferenceItemIds)
        // Preferred catalog (Scott = 40.0) * 0.5 = 20.0.
        assertEquals(20.0, fullMetrics.preview.single { it.inventoryItemId == "inv-1" }.newValue)
        // Complete set bonus attached (20% of 20.0 = 4.0).
        assertEquals(1, fullMetrics.summary.completeSetCount)
        assertEquals(4.0, fullMetrics.summary.completeSetBonusValue)
        // Market comp summary computed when includeCompSummaries = true.
        assertEquals(1, fullMetrics.compSummaries.size)
        assertEquals(30.0, fullMetrics.compSummaries.single().medianValue)

        // Baseline-only evaluation skips comp summaries and applies override baselines to triage.
        val unvaluedCache = cache.copy(inventory = listOf(invItem("inv-1", "ref-1", currentValue = null)))
        val highBaselineOverride =
            mapOf(
                "ref-1" to
                    listOf(
                        CatalogBaselineModel(
                            id = "b-high",
                            referenceItemId = "ref-1",
                            marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                            catalogValue = 500.0,
                            currencyCode = "USD",
                            catalogSource = "Scott",
                        ),
                    ),
            )
        val baselineContext =
            ValuationMetricsCalculator.contextFromState(
                state = state,
                cache = unvaluedCache,
                todayIso = "2026-06-01",
                baselinesByRefOverride = highBaselineOverride,
            )
        val baselineMetrics = ValuationMetricsCalculator.evaluate(baselineContext, includeCompSummaries = false)

        assertTrue(baselineMetrics.compSummaries.isEmpty())
        assertEquals(TriageCategory.HIGH_VALUE_UNVALUED, baselineMetrics.triage.single().category)
    }
}

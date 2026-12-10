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

package org.edranor.omnix.feature.valuation.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.InventoryValuationHistoryModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotTrigger
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository

/**
 * SQLDelight implementation of [ValuationRepository].
 */
class ValuationRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ValuationRepository {
    private val valQueries = database.valuationQueries
    private val coreQueries = database.collectiblesQueries

    override fun getMarketComps(referenceItemId: String): Flow<List<MarketCompModel>> =
        valQueries.getMarketCompsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    MarketCompModel(
                        id = r.id,
                        referenceItemId = r.reference_item_id,
                        marketState = r.market_state,
                        gradeLabel = r.grade_label,
                        salePrice = r.sale_price,
                        shippingCost = r.shipping_cost,
                        currencyCode = r.currency_code,
                        saleDate = r.sale_date,
                        sourceName = r.source_name,
                        sourceUrl = r.source_url,
                        isExcluded = r.is_excluded != 0L,
                        isPinned = r.is_pinned != 0L,
                        notes = r.notes,
                        createdAt = r.created_at,
                    )
                }
            }

    override fun getAllMarketComps(): Flow<List<MarketCompModel>> =
        valQueries.getAllMarketComps()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    MarketCompModel(
                        id = r.id,
                        referenceItemId = r.reference_item_id,
                        marketState = r.market_state,
                        gradeLabel = r.grade_label,
                        salePrice = r.sale_price,
                        shippingCost = r.shipping_cost,
                        currencyCode = r.currency_code,
                        saleDate = r.sale_date,
                        sourceName = r.source_name,
                        sourceUrl = r.source_url,
                        isExcluded = r.is_excluded != 0L,
                        isPinned = r.is_pinned != 0L,
                        notes = r.notes,
                        createdAt = r.created_at,
                    )
                }
            }

    override suspend fun saveMarketComp(comp: MarketCompModel): String =
        withContext(dispatcher) {
            val id = comp.id.ifBlank { generateUuidString() }
            valQueries.upsertMarketComp(
                id = id,
                referenceItemId = comp.referenceItemId,
                marketState = comp.marketState.trim().lowercase(),
                gradeLabel = comp.gradeLabel?.trim()?.takeIf { it.isNotEmpty() },
                salePrice = comp.salePrice.coerceAtLeast(0.0),
                shippingCost = comp.shippingCost.coerceAtLeast(0.0),
                currencyCode = comp.currencyCode.trim().uppercase().ifBlank { "USD" },
                saleDate = comp.saleDate.trim(),
                sourceName = comp.sourceName.trim(),
                sourceUrl = comp.sourceUrl?.trim()?.takeIf { it.isNotEmpty() },
                isExcluded = if (comp.isExcluded) 1L else 0L,
                isPinned = if (comp.isPinned) 1L else 0L,
                notes = comp.notes?.trim()?.takeIf { it.isNotEmpty() },
            )
            id
        }

    override suspend fun setMarketCompExcluded(
        id: String,
        excluded: Boolean,
    ) {
        withContext(dispatcher) {
            valQueries.setMarketCompExcluded(
                isExcluded = if (excluded) 1L else 0L,
                id = id,
            )
        }
    }

    override suspend fun setMarketCompPinned(
        id: String,
        pinned: Boolean,
    ) {
        withContext(dispatcher) {
            valQueries.setMarketCompPinned(
                isPinned = if (pinned) 1L else 0L,
                id = id,
            )
        }
    }

    override suspend fun deleteMarketComp(id: String) {
        withContext(dispatcher) {
            valQueries.deleteMarketComp(id)
        }
    }

    override fun getCatalogBaselines(referenceItemId: String): Flow<List<CatalogBaselineModel>> =
        valQueries.getCatalogBaselinesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    CatalogBaselineModel(
                        id = r.id,
                        referenceItemId = r.reference_item_id,
                        marketState = r.market_state,
                        catalogValue = r.catalog_value,
                        currencyCode = r.currency_code,
                        catalogSource = r.catalog_source,
                        updatedAt = r.updated_at,
                    )
                }
            }

    override fun getAllCatalogBaselines(): Flow<List<CatalogBaselineModel>> =
        valQueries.getAllCatalogBaselines()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    CatalogBaselineModel(
                        id = r.id,
                        referenceItemId = r.reference_item_id,
                        marketState = r.market_state,
                        catalogValue = r.catalog_value,
                        currencyCode = r.currency_code,
                        catalogSource = r.catalog_source,
                        updatedAt = r.updated_at,
                    )
                }
            }

    override suspend fun saveCatalogBaseline(baseline: CatalogBaselineModel): String =
        withContext(dispatcher) {
            val id = baseline.id.ifBlank { generateUuidString() }
            valQueries.upsertCatalogBaseline(
                id = id,
                referenceItemId = baseline.referenceItemId,
                marketState = baseline.marketState.trim().lowercase(),
                catalogValue = baseline.catalogValue.coerceAtLeast(0.0),
                currencyCode = baseline.currencyCode.trim().uppercase().ifBlank { "USD" },
                catalogSource = baseline.catalogSource.trim(),
            )
            id
        }

    override suspend fun deleteCatalogBaseline(id: String) {
        withContext(dispatcher) {
            valQueries.deleteCatalogBaseline(id)
        }
    }

    override fun getAllValuationRules(): Flow<List<ValuationRuleModel>> =
        valQueries.getAllValuationRules()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    ValuationRuleModel(
                        id = r.id,
                        name = r.name,
                        categoryId = r.category_id,
                        countryId = r.country_id,
                        yearFrom = r.year_from?.toInt(),
                        yearTo = r.year_to?.toInt(),
                        marketState = r.market_state,
                        sourceBaselineState = r.source_baseline_state,
                        catalogSourceFilter = r.catalog_source_filter,
                        ruleType = ValuationRuleType.fromCode(r.rule_type),
                        multiplier = r.multiplier,
                        maxCatalogThreshold = r.max_catalog_threshold,
                        fixedFloorValue = r.fixed_floor_value,
                        currencyCode = r.currency_code,
                        priority = r.priority.toInt(),
                        createdAt = r.created_at,
                    )
                }
            }

    override suspend fun saveValuationRule(rule: ValuationRuleModel): String =
        withContext(dispatcher) {
            val id = rule.id.ifBlank { generateUuidString() }
            valQueries.upsertValuationRule(
                id = id,
                name = rule.name.trim(),
                categoryId = rule.categoryId,
                countryId = rule.countryId,
                yearFrom = rule.yearFrom?.toLong(),
                yearTo = rule.yearTo?.toLong(),
                marketState = rule.marketState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
                sourceBaselineState = rule.sourceBaselineState?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
                catalogSourceFilter = rule.catalogSourceFilter?.trim()?.takeIf { it.isNotEmpty() },
                ruleType = rule.ruleType.name,
                multiplier = rule.multiplier,
                maxCatalogThreshold = rule.maxCatalogThreshold,
                fixedFloorValue = rule.fixedFloorValue,
                currencyCode = rule.currencyCode.trim().uppercase().ifBlank { "USD" },
                priority = rule.priority.toLong(),
            )
            id
        }

    override suspend fun deleteValuationRule(id: String) {
        withContext(dispatcher) {
            valQueries.deleteValuationRule(id)
        }
    }

    override fun getAllMetalSpotRates(): Flow<List<MetalSpotRateModel>> =
        valQueries.getAllMetalSpotRates()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    MetalSpotRateModel(
                        metalCode = r.metal_code,
                        pricePerTroyOz = r.price_per_troy_oz,
                        currencyCode = r.currency_code,
                        sourceName = r.source_name,
                        updatedAt = r.updated_at,
                    )
                }
            }

    override suspend fun saveMetalSpotRate(rate: MetalSpotRateModel) {
        withContext(dispatcher) {
            valQueries.upsertMetalSpotRate(
                metalCode = rate.metalCode.trim().uppercase(),
                pricePerTroyOz = rate.pricePerTroyOz.coerceAtLeast(0.0),
                currencyCode = rate.currencyCode.trim().uppercase().ifBlank { "USD" },
                sourceName = rate.sourceName.trim().ifBlank { "Manual" },
            )
        }
    }

    override suspend fun deleteMetalSpotRate(metalCode: String) {
        withContext(dispatcher) {
            valQueries.deleteMetalSpotRate(metalCode.trim().uppercase())
        }
    }

    override fun getInventoryValuationHistory(inventoryItemId: String): Flow<List<InventoryValuationHistoryModel>> =
        coreQueries.getValuationHistoryForInventoryItem(inventoryItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    InventoryValuationHistoryModel(
                        id = r.id,
                        inventoryItemId = r.inventory_item_id,
                        valuationDate = r.valuation_date,
                        valuationDateNum = r.valuation_date_num,
                        value = r.value_,
                        currency = r.currency,
                        valuationBasis = ValuationBasis.fromCode(r.valuation_type),
                        notes = r.notes,
                        createdAt = r.created_at,
                    )
                }
            }

    override suspend fun applyInventoryValuation(
        inventoryItemId: String,
        value: Double,
        currencyCode: String,
        basis: ValuationBasis,
        reviewedAt: String,
        locked: Boolean,
        notes: String?,
        recordHistory: Boolean,
    ) {
        withContext(dispatcher) {
            val normalizedCurrency = currencyCode.trim().uppercase().ifBlank { "USD" }
            val safeValue = value.coerceAtLeast(0.0)
            database.transaction {
                // Ensure currency exists in currency_rate to satisfy FK on inventory_item_financial / history
                if (coreQueries.getCurrencyRateByCode(normalizedCurrency).executeAsOneOrNull() == null) {
                    coreQueries.insertCurrencyRate(
                        code = normalizedCurrency,
                        name = normalizedCurrency,
                        symbol = normalizedCurrency,
                        rate_to_base = 1.0,
                        is_base = 0L,
                    )
                }

                val existingFin = coreQueries.getInventoryItemFinancial(inventoryItemId).executeAsOneOrNull()
                if (existingFin == null) {
                    coreQueries.insertInventoryItemFinancial(
                        inventory_item_id = inventoryItemId,
                        currency = normalizedCurrency,
                        purchase_price = null,
                        original_purchase_price = null,
                        original_currency = null,
                        cost_additional = 0.0,
                        current_value = safeValue,
                        replacement_value = null,
                        sold_price = null,
                    )
                }

                val effectiveReviewedAt =
                    reviewedAt.trim().ifBlank { valQueries.currentUtcDate().executeAsOne() }

                valQueries.updateInventoryValuationProvenance(
                    currency = normalizedCurrency,
                    currentValue = safeValue,
                    valuationBasis = basis.name,
                    valuationReviewedAt = effectiveReviewedAt,
                    valuationLocked = if (locked) 1L else 0L,
                    inventoryItemId = inventoryItemId,
                )

                if (recordHistory) {
                    val dateOnly = effectiveReviewedAt.take(10)
                    coreQueries.insertInventoryItemValuation(
                        id = generateUuidString(),
                        inventory_item_id = inventoryItemId,
                        valuation_date = dateOnly,
                        valuation_date_num = parseDateToNum(dateOnly),
                        value_ = safeValue,
                        currency = normalizedCurrency,
                        valuation_type = basis.name,
                        notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                    )
                }
            }
        }
    }

    override suspend fun setInventoryValuationLocked(
        inventoryItemId: String,
        locked: Boolean,
    ) {
        withContext(dispatcher) {
            database.transaction {
                if (coreQueries.getInventoryItemFinancial(inventoryItemId).executeAsOneOrNull() == null) {
                    if (coreQueries.getCurrencyRateByCode("USD").executeAsOneOrNull() == null) {
                        coreQueries.insertCurrencyRate(
                            code = "USD",
                            name = "USD",
                            symbol = "USD",
                            rate_to_base = 1.0,
                            is_base = 0L,
                        )
                    }
                    coreQueries.insertInventoryItemFinancial(
                        inventory_item_id = inventoryItemId,
                        currency = "USD",
                        purchase_price = null,
                        original_purchase_price = null,
                        original_currency = null,
                        cost_additional = 0.0,
                        current_value = null,
                        replacement_value = null,
                        sold_price = null,
                    )
                }
                valQueries.setInventoryValuationLocked(
                    valuationLocked = if (locked) 1L else 0L,
                    inventoryItemId = inventoryItemId,
                )
            }
        }
    }

    override suspend fun deleteValuationHistoryEntry(id: String) {
        withContext(dispatcher) {
            valQueries.deleteInventoryItemValuationHistoryEntry(id)
        }
    }

    override suspend fun getProtectedStorefrontInventoryIds(): Set<String> =
        withContext(dispatcher) {
            valQueries.getProtectedStorefrontInventoryIds().executeAsList().toSet()
        }

    override suspend fun getCurrentUtcDate(): String =
        withContext(dispatcher) {
            valQueries.currentUtcDate().executeAsOne()
        }

    override fun getAllPortfolioSnapshots(): Flow<List<PortfolioValuationSnapshotModel>> =
        valQueries.getAllPortfolioSnapshots()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows ->
                rows.map { r ->
                    PortfolioValuationSnapshotModel(
                        id = r.id,
                        snapshotDate = r.snapshot_date,
                        scopeKey = r.scope_key,
                        currencyCode = r.currency_code,
                        ownedCount = r.owned_count.toInt(),
                        valuedCount = r.valued_count.toInt(),
                        totalResaleValue = r.total_resale_value,
                        keyResaleValue = r.key_resale_value,
                        bulkResaleValue = r.bulk_resale_value,
                        totalReplacementValue = r.total_replacement_value,
                        totalCostBasis = r.total_cost_basis,
                        triggerSource = PortfolioSnapshotTrigger.fromCode(r.trigger_source),
                        notes = r.notes,
                        createdAt = r.created_at,
                    )
                }
            }

    override suspend fun savePortfolioSnapshot(snapshot: PortfolioValuationSnapshotModel): String =
        withContext(dispatcher) {
            val id = snapshot.id.ifBlank { generateUuidString() }
            valQueries.upsertPortfolioSnapshot(
                id = id,
                snapshotDate = snapshot.snapshotDate.trim().take(10),
                scopeKey = snapshot.scopeKey.trim().ifEmpty { PortfolioValuationSnapshotModel.SCOPE_ALL },
                currencyCode = snapshot.currencyCode.trim().uppercase().ifBlank { "USD" },
                ownedCount = snapshot.ownedCount.coerceAtLeast(0).toLong(),
                valuedCount = snapshot.valuedCount.coerceAtLeast(0).toLong(),
                totalResaleValue = snapshot.totalResaleValue.coerceAtLeast(0.0),
                keyResaleValue = snapshot.keyResaleValue.coerceAtLeast(0.0),
                bulkResaleValue = snapshot.bulkResaleValue.coerceAtLeast(0.0),
                totalReplacementValue = snapshot.totalReplacementValue.coerceAtLeast(0.0),
                totalCostBasis = snapshot.totalCostBasis.coerceAtLeast(0.0),
                triggerSource = snapshot.triggerSource.name,
                notes = snapshot.notes?.trim()?.takeIf { it.isNotEmpty() },
            )
            id
        }

    override suspend fun deletePortfolioSnapshot(id: String) {
        withContext(dispatcher) {
            valQueries.deletePortfolioSnapshot(id)
        }
    }

    override suspend fun getAllSetMemberReferenceIds(): Map<String, Set<String>> =
        withContext(dispatcher) {
            valQueries
                .getAllCollectibleSetMemberIds()
                .executeAsList()
                .groupBy({ it.set_id }, { it.reference_item_id })
                .mapValues { (_, ids) -> ids.toSet() }
        }
}

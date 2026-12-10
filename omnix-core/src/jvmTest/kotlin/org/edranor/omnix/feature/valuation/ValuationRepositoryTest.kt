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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotTrigger
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValuationRepositoryTest {
    private fun createTestDatabase(): Triple<JdbcSqliteDriver, OmnixDatabase, ValuationRepositoryImpl> {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        val db = OmnixDatabase(driver)
        val repo = ValuationRepositoryImpl(db)
        return Triple(driver, db, repo)
    }

    private fun seedReferenceAndInventory(driver: JdbcSqliteDriver): Pair<String, String> {
        driver.execute(
            null,
            "INSERT INTO category_schema (id, code, name, schema_definition, inventory_schema_definition) VALUES ('cat_stamps', 'stamps', 'Stamps', '[]', '[]');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO reference_item (id, category_id, country_id, title, issue_year, face_value, face_value_num, details) VALUES ('ref_1', 'cat_stamps', 'co_various', 'Penny Black 1d', 1840, '1d', 1.0, '{}');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status, acquisition_date, acquired_from, custom_attributes) VALUES ('inv_1', 'ref_1', 'OWNED', '2025-01-10', 'Dealer', '{}');",
            0,
        )
        return "ref_1" to "inv_1"
    }

    @Test
    fun marketCompsBaselinesRulesAndSpotRatesPersistCleanly() =
        runTest {
            val (driver, _, repo) = createTestDatabase()
            val (refId, _) = seedReferenceAndInventory(driver)

            val compId =
                repo.saveMarketComp(
                    MarketCompModel(
                        referenceItemId = refId,
                        marketState = "used",
                        gradeLabel = "VF 4-margin",
                        salePrice = 140.0,
                        shippingCost = 5.0,
                        currencyCode = "GBP",
                        saleDate = "2026-10-15",
                        sourceName = "eBay Sold",
                        sourceUrl = "https://example.com/lot/1",
                    ),
                )
            repo.setMarketCompPinned(compId, true)
            val comps = repo.getMarketComps(refId).first()
            assertEquals(1, comps.size)
            assertTrue(comps.first().isPinned)
            assertFalse(comps.first().isExcluded)

            repo.setMarketCompExcluded(compId, true)
            assertTrue(repo.getMarketComps(refId).first().first().isExcluded)

            repo.saveCatalogBaseline(
                CatalogBaselineModel(
                    referenceItemId = refId,
                    marketState = "used",
                    catalogValue = 375.0,
                    currencyCode = "GBP",
                    catalogSource = "SG 2026",
                ),
            )
            // Upsert same (refId, marketState, catalogSource) updates value in place
            repo.saveCatalogBaseline(
                CatalogBaselineModel(
                    referenceItemId = refId,
                    marketState = "used",
                    catalogValue = 400.0,
                    currencyCode = "GBP",
                    catalogSource = "SG 2026",
                ),
            )
            val baselines = repo.getCatalogBaselines(refId).first()
            assertEquals(1, baselines.size)
            assertEquals(400.0, baselines.first().catalogValue, 0.001)

            repo.saveValuationRule(
                ValuationRuleModel(
                    name = "GB Classic 35%",
                    categoryId = "cat_stamps",
                    marketState = "mint_hinged",
                    sourceBaselineState = "mint_unhinged",
                    catalogSourceFilter = "Stanley Gibbons",
                    ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                    multiplier = 0.35,
                    currencyCode = "GBP",
                    priority = 5,
                ),
            )
            val savedRules = repo.getAllValuationRules().first()
            assertEquals(1, savedRules.size)
            assertEquals("mint_unhinged", savedRules.first().sourceBaselineState)
            assertEquals("Stanley Gibbons", savedRules.first().catalogSourceFilter)

            repo.saveMetalSpotRate(MetalSpotRateModel("XAG", 31.50, "USD", "Manual"))
            assertEquals(31.50, repo.getAllMetalSpotRates().first().first().pricePerTroyOz, 0.001)
        }

    @Test
    fun applyInventoryValuationRecordsHistoryAndPreservesProvenanceOnFinancialUpsert() =
        runTest {
            val (driver, db, repo) = createTestDatabase()
            val (_, invId) = seedReferenceAndInventory(driver)

            repo.applyInventoryValuation(
                inventoryItemId = invId,
                value = 145.0,
                currencyCode = "GBP",
                basis = ValuationBasis.COMPS_MEDIAN,
                reviewedAt = "2026-11-30T12:00:00Z",
                locked = true,
                notes = "Based on 3 eBay sold comps",
            )

            // Simulate an existing caller (e.g. SyncMergeEngine or InventoryRepository) updating financial columns
            db.collectiblesQueries.insertInventoryItemFinancial(
                inventory_item_id = invId,
                currency = "GBP",
                purchase_price = 90.0,
                original_purchase_price = 90.0,
                original_currency = "GBP",
                cost_additional = 2.0,
                current_value = 145.0,
                replacement_value = null,
                sold_price = null,
            )

            val row = db.collectiblesQueries.getInventoryItemFinancial(invId).executeAsOne()
            assertEquals("COMPS_MEDIAN", row.valuation_basis)
            assertEquals("2026-11-30T12:00:00Z", row.valuation_reviewed_at)
            assertEquals(1L, row.valuation_locked)
            assertEquals(90.0, row.purchase_price)

            val history = repo.getInventoryValuationHistory(invId).first()
            assertEquals(1, history.size)
            assertEquals(ValuationBasis.COMPS_MEDIAN, history.first().valuationBasis)
            assertEquals(145.0, history.first().value, 0.001)
        }

    @Test
    fun ensureValuationSchemaUpgradesLegacy100ValuationHistoryConstraint() =
        runTest {
            val (driver, db, repo) = createTestDatabase()
            val (_, invId) = seedReferenceAndInventory(driver)

            // Simulate a pre-workbench 1.0.0 database with the old restrictive CHECK constraint
            driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            driver.execute(null, "DROP TABLE inventory_item_valuation_history;", 0)
            driver.execute(
                null,
                """
                CREATE TABLE inventory_item_valuation_history (
                    id TEXT PRIMARY KEY,
                    inventory_item_id TEXT NOT NULL REFERENCES inventory_item(id) ON DELETE CASCADE,
                    valuation_date TEXT NOT NULL,
                    valuation_date_num INTEGER,
                    value REAL NOT NULL,
                    currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                    valuation_type TEXT NOT NULL DEFAULT 'REVALUATION' CHECK (valuation_type IN ('PURCHASE', 'INSURANCE_APPRAISAL', 'REVALUATION', 'OFFER')),
                    notes TEXT,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (inventory_item_id, valuation_date_num, valuation_type)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            // Re-run startup migration on the existing v1 database
            DatabaseMigrationManager().migrateIfNeeded(driver)

            // Applying COMPS_MEDIAN with blank reviewedAt (resolved via SQLite date('now')) must succeed
            repo.applyInventoryValuation(
                inventoryItemId = invId,
                value = 88.5,
                currencyCode = "USD",
                basis = ValuationBasis.COMPS_MEDIAN,
                reviewedAt = "",
                locked = false,
                notes = "Upgraded legacy 1.0.0 DB test",
            )
            val history = repo.getInventoryValuationHistory(invId).first()
            assertEquals(1, history.size)
            assertEquals(ValuationBasis.COMPS_MEDIAN, history.first().valuationBasis)
            assertTrue(history.first().valuationDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
            assertEquals("USD", db.collectiblesQueries.getInventoryItemFinancial(invId).executeAsOne().currency)
        }

    @Test
    fun setInventoryValuationLockedCreatesFinancialRowWhenMissing() =
        runTest {
            val (driver, db, repo) = createTestDatabase()
            val (_, invId) = seedReferenceAndInventory(driver)

            // Confirm no financial row exists initially
            assertEquals(null, db.collectiblesQueries.getInventoryItemFinancial(invId).executeAsOneOrNull())

            repo.setInventoryValuationLocked(invId, locked = true)

            val fin = db.collectiblesQueries.getInventoryItemFinancial(invId).executeAsOne()
            assertEquals(1L, fin.valuation_locked)
        }

    @Test
    fun protectedStorefrontIdsAndBulkQueriesWorkCorrectly() =
        runTest {
            val (driver, _, repo) = createTestDatabase()
            val (refId, invId) = seedReferenceAndInventory(driver)

            driver.execute(
                null,
                "INSERT INTO inventory_item_storefront (inventory_item_id, listing_status, sku) VALUES ('$invId', 'ACTIVE', 'SKU-1');",
                0,
            )

            val protectedIds = repo.getProtectedStorefrontInventoryIds()
            assertTrue(invId in protectedIds)

            repo.saveMarketComp(
                MarketCompModel(
                    referenceItemId = refId,
                    marketState = "used",
                    salePrice = 50.0,
                    currencyCode = "GBP",
                    saleDate = "2026-11-01",
                    sourceName = "eBay Sold",
                ),
            )
            repo.saveCatalogBaseline(
                CatalogBaselineModel(
                    referenceItemId = refId,
                    marketState = "used",
                    catalogValue = 120.0,
                    currencyCode = "GBP",
                    catalogSource = "SG 2026",
                ),
            )

            assertEquals(1, repo.getAllMarketComps().first().size)
            assertEquals(1, repo.getAllCatalogBaselines().first().size)
            assertTrue(repo.getCurrentUtcDate().matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        }

    @Test
    fun omnixExportDataRoundTripsValuationEntities() {
        val exportData =
            org.edranor.omnix.exporter.OmnixExportData(
                dbSchemaVersion = 1L,
                categoryName = "Stamps",
                marketComps =
                    listOf(
                        MarketCompModel(
                            id = "comp_1",
                            referenceItemId = "ref_1",
                            marketState = "used",
                            salePrice = 120.0,
                            shippingCost = 5.0,
                            currencyCode = "GBP",
                            saleDate = "2026-10-01",
                            sourceName = "eBay Sold",
                        ),
                    ),
                catalogBaselines =
                    listOf(
                        CatalogBaselineModel(
                            id = "base_1",
                            referenceItemId = "ref_1",
                            marketState = "used",
                            catalogValue = 350.0,
                            currencyCode = "GBP",
                            catalogSource = "SG 2026",
                        ),
                    ),
                valuationRules =
                    listOf(
                        ValuationRuleModel(
                            id = "rule_1",
                            name = "GB 35%",
                            ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                            multiplier = 0.35,
                            currencyCode = "GBP",
                            priority = 10,
                        ),
                    ),
                metalSpotRates = listOf(MetalSpotRateModel("XAG", 31.0, "USD", "Manual")),
            )

        val encoded =
            org.edranor.omnix.core.serialization.AppJson.encodeToString(
                org.edranor.omnix.exporter.OmnixExportData.serializer(),
                exportData,
            )
        val decoded =
            org.edranor.omnix.core.serialization.AppJson.decodeFromString(
                org.edranor.omnix.exporter.OmnixExportData.serializer(),
                encoded,
            )

        assertEquals(1, decoded.marketComps?.size)
        assertEquals(125.0, decoded.marketComps?.first()?.totalPrice)
        assertEquals(1, decoded.catalogBaselines?.size)
        assertEquals(350.0, decoded.catalogBaselines?.first()?.catalogValue)
        assertEquals(1, decoded.valuationRules?.size)
        assertEquals(0.35, decoded.valuationRules?.first()?.multiplier)
        assertEquals(1, decoded.metalSpotRates?.size)
        assertEquals("XAG", decoded.metalSpotRates?.first()?.metalCode)
    }

    @Test
    fun portfolioSnapshotCrudUpsertsSameDayAndPreservesManualNote() =
        runTest {
            val (_, _, repo) = createTestDatabase()

            val manualId =
                repo.savePortfolioSnapshot(
                    PortfolioValuationSnapshotModel(
                        snapshotDate = "2026-12-10",
                        scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                        currencyCode = "GBP",
                        ownedCount = 12,
                        valuedCount = 10,
                        totalResaleValue = 400.0,
                        keyResaleValue = 380.0,
                        bulkResaleValue = 20.0,
                        totalReplacementValue = 600.0,
                        totalCostBasis = 250.0,
                        triggerSource = PortfolioSnapshotTrigger.MANUAL,
                        notes = "After SG 2026 update",
                    ),
                )

            // Same-day AUTO refresh updates totals while keeping MANUAL trigger and note intact
            repo.savePortfolioSnapshot(
                PortfolioValuationSnapshotModel(
                    snapshotDate = "2026-12-10",
                    scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                    currencyCode = "GBP",
                    ownedCount = 13,
                    valuedCount = 11,
                    totalResaleValue = 425.0,
                    keyResaleValue = 405.0,
                    bulkResaleValue = 20.0,
                    totalReplacementValue = 640.0,
                    totalCostBasis = 260.0,
                    triggerSource = PortfolioSnapshotTrigger.AUTO,
                    notes = null,
                ),
            )

            // Earlier date snapshot is stored separately and returned chronologically ascending
            repo.savePortfolioSnapshot(
                PortfolioValuationSnapshotModel(
                    snapshotDate = "2026-11-01",
                    scopeKey = PortfolioValuationSnapshotModel.SCOPE_ALL,
                    currencyCode = "GBP",
                    ownedCount = 10,
                    valuedCount = 8,
                    totalResaleValue = 350.0,
                    totalReplacementValue = 520.0,
                    totalCostBasis = 220.0,
                    triggerSource = PortfolioSnapshotTrigger.AUTO,
                ),
            )

            val all = repo.getAllPortfolioSnapshots().first()
            assertEquals(2, all.size)
            assertEquals("2026-11-01", all[0].snapshotDate)
            assertEquals("2026-12-10", all[1].snapshotDate)
            assertEquals(manualId, all[1].id)
            assertEquals(425.0, all[1].totalResaleValue, 0.001)
            assertEquals(640.0, all[1].totalReplacementValue, 0.001)
            assertEquals(PortfolioSnapshotTrigger.MANUAL, all[1].triggerSource)
            assertEquals("After SG 2026 update", all[1].notes)

            repo.deletePortfolioSnapshot(manualId)
            val remaining = repo.getAllPortfolioSnapshots().first()
            assertEquals(1, remaining.size)
            assertEquals("2026-11-01", remaining.first().snapshotDate)
        }

    @Test
    fun specimenFormatAndCollectibleSetPremiumPersistCleanly() =
        runTest {
            val (driver, db, repo) = createTestDatabase()
            val (refId, invId) = seedReferenceAndInventory(driver)
            db.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)
            val invRepo =
                org.edranor.omnix.feature.inventory.data.InventoryRepository(
                    db,
                    dispatcher = kotlinx.coroutines.Dispatchers.Unconfined,
                )
            val setRepo =
                org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(
                    db,
                    dispatcher = kotlinx.coroutines.Dispatchers.Unconfined,
                )

            val existing = invRepo.getInventoryItemById(invId).first()!!
            invRepo.updateInventoryItem(
                existing.copy(
                    financialDetails =
                        org.edranor.omnix.feature.inventory.domain.FinancialDetails(
                            currency = "USD",
                            currentValue = 25.0,
                            specimenFormat = org.edranor.omnix.feature.inventory.domain.SpecimenFormat.PLATE_BLOCK.name,
                            unitsPerSpecimen = 4,
                            formatMultiplier = 1.25,
                        ),
                ),
            )
            val reloadedInv = invRepo.getInventoryItemById(invId).first()!!
            assertEquals("PLATE_BLOCK", reloadedInv.specimenFormat)
            assertEquals(4, reloadedInv.unitsPerSpecimen)
            assertEquals(1.25, reloadedInv.formatMultiplier, 0.0001)

            val setId =
                setRepo.saveSet(
                    org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                        id = "",
                        categoryId = "cat_stamps",
                        name = "Complete Commemorative Set",
                        expectedItemsCount = 1L,
                        completeSetPremiumPercent = 15.0,
                    ),
                )
            setRepo.addItemToSet(setId, refId)
            val reloadedSet = setRepo.getSetById(setId).first()!!
            assertEquals(15.0, reloadedSet.completeSetPremiumPercent!!, 0.0001)
            val memberMap = repo.getAllSetMemberReferenceIds()
            assertEquals(setOf(refId), memberMap[setId])
        }
}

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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotTrigger
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.ReplacementDefaults
import org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PortfolioSnapshotRecorderTest {
    @Test
    fun captureAndLoadSnapshotsPropagatesCrossStateRulesIntoPerCategorySnapshots() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val repository = ValuationRepositoryImpl(database)

            val mnhBaseline =
                CatalogBaselineModel(
                    id = "b_mnh",
                    referenceItemId = "gb461",
                    catalogSource = "Stanley Gibbons 2015",
                    marketState = "mint_unhinged",
                    catalogValue = 70.0,
                    currencyCode = "GBP",
                )
            val rules =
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
                )
            val ref =
                ReferenceItemModel(
                    id = "gb461",
                    categoryId = CategoryId("stamps"),
                    countryId = CountryId("gb"),
                    issueYear = 1937L,
                    title = "King George VI",
                )
            val item =
                InventoryItemModel(
                    id = "inv_mh",
                    referenceItemId = "gb461",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    conditionCode = "MH",
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(currency = "GBP", currentValue = 7.0),
                )
            val defaults =
                ReplacementDefaults(
                    multiplier = 1.5,
                    floor = 0.10,
                    useCatalogBaseline = true,
                    catalogPercent = 50.0,
                )
            val replacementSettings =
                ResolvedReplacementSettings(
                    appDefault = defaults,
                    databaseDefault = defaults,
                    hasDatabaseOverride = true,
                )
            val ratesToBase = mapOf("GBP" to 1.0)
            val overallSummary =
                ValuationTriageEngine.computePortfolioSummary(
                    inventoryItems = listOf(item),
                    triageItems = emptyList(),
                    ratesToBase = ratesToBase,
                    baseCurrency = "GBP",
                    baselinesByRefId = mapOf("gb461" to listOf(mnhBaseline)),
                    replacementMultiplier = defaults.multiplier,
                    replacementFloor = defaults.floor,
                    replacementUseCatalogBaseline = defaults.useCatalogBaseline,
                    replacementCatalogPercent = defaults.catalogPercent,
                    referenceItemsById = mapOf("gb461" to ref),
                    rules = rules,
                )

            val snapshots =
                PortfolioSnapshotRecorder.captureAndLoadSnapshots(
                    valuationRepository = repository,
                    input =
                        SnapshotCaptureInput(
                            overallSummary = overallSummary,
                            inventory = listOf(item),
                            refMap = mapOf("gb461" to ref),
                            triage = emptyList(),
                            ratesToBase = ratesToBase,
                            baseCurrency = "GBP",
                            baselinesByRef = mapOf("gb461" to listOf(mnhBaseline)),
                            replacementSettings = replacementSettings,
                            preferredCatalogResolver = { emptyList() },
                            conditionsById = emptyMap(),
                            todayIso = "2026-12-10",
                            triggerSource = PortfolioSnapshotTrigger.AUTO,
                            rules = rules,
                        ),
                )

            val allSnapshot = snapshots.firstOrNull { it.scopeKey == PortfolioValuationSnapshotModel.SCOPE_ALL }
            val stampsSnapshot = snapshots.firstOrNull { it.scopeKey == "stamps" }
            assertNotNull(allSnapshot)
            assertNotNull(stampsSnapshot)
            assertEquals(14.00, allSnapshot.totalReplacementValue, 0.001)
            assertEquals(14.00, stampsSnapshot.totalReplacementValue, 0.001)

            driver.close()
        }
}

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ValuationToolsBulkFloorTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun applyBulkFloorToCandidates_valuesCandidatesAndClearsTriage() =
        runBlocking {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            DatabaseMigrationManager().migrateIfNeeded(driver)
            val database = OmnixDatabase(driver)

            val valuationRepo = ValuationRepositoryImpl(database, testDispatcher)
            val inventoryRepo = InventoryRepository(database, testDispatcher)
            val referenceRepo = ReferenceItemsRepository(database, driver, testDispatcher)
            val databaseSettingsRepo = DatabaseSettingsRepository(database, testDispatcher)
            val categoriesRepo =
                CategoriesRepository(
                    database,
                    CategoryGradingDefaultsManager(databaseSettingsRepo),
                    null,
                    testDispatcher,
                )
            val countriesRepo = CountriesRepository(database, testDispatcher)

            driver.execute(
                null,
                "INSERT INTO category_schema (id, code, name, schema_definition, inventory_schema_definition) VALUES ('cat_stamps', 'stamps', 'Stamps', '[]', '[]');",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO reference_item (id, category_id, country_id, title, issue_year, face_value, face_value_num, details) VALUES ('ref-1', 'cat_stamps', 'co_various', 'Common Stamp A', 1980, '1p', 1.0, '{}');",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO reference_item (id, category_id, country_id, title, issue_year, face_value, face_value_num, details) VALUES ('ref-2', 'cat_stamps', 'co_various', 'Common Stamp B', 1981, '2p', 2.0, '{}');",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO inventory_item (id, reference_item_id, status, custom_attributes) VALUES ('inv-1', 'ref-1', 'OWNED', '{}');",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO inventory_item (id, reference_item_id, status, custom_attributes) VALUES ('inv-2', 'ref-2', 'OWNED', '{}');",
                0,
            )

            val viewModel =
                ValuationToolsViewModel(
                    valuationRepository = valuationRepo,
                    inventoryRepository = inventoryRepo,
                    referenceItemsRepository = referenceRepo,
                    categoriesRepository = categoriesRepo,
                    countriesRepository = countriesRepo,
                )

            val loadedState =
                withTimeout(5_000) {
                    viewModel.state.first { !it.isLoading && it.triageItems.any { t -> t.category == TriageCategory.BULK_CANDIDATE } }
                }
            val initialCandidates = loadedState.triageItems.filter { it.category == TriageCategory.BULK_CANDIDATE }
            assertEquals(2, initialCandidates.size)

            viewModel.applyBulkFloorToCandidates(floorValue = 0.05, currencyCode = "USD")

            val updatedState =
                withTimeout(5_000) {
                    viewModel.state.first { it.triageItems.none { t -> t.category == TriageCategory.BULK_CANDIDATE } }
                }
            assertTrue(updatedState.triageItems.none { it.category == TriageCategory.BULK_CANDIDATE })

            val updatedItems = inventoryRepo.getAllInventoryItems().first()
            assertEquals(2, updatedItems.size)
            updatedItems.forEach { item ->
                assertEquals(0.05, item.currentValue)
                assertEquals(ValuationBasis.BULK_FLOOR.name, item.valuationBasis)
            }
        }
}

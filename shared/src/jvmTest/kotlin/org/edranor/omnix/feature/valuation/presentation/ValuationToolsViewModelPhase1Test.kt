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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.TriageCategory
import org.edranor.omnix.feature.valuation.domain.ValuationRuleModel
import org.edranor.omnix.feature.valuation.domain.ValuationRuleType
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValuationToolsViewModelPhase1Test {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private data class TestFixture(
        val driver: JdbcSqliteDriver,
        val database: OmnixDatabase,
        val valuationRepo: ValuationRepositoryImpl,
        val inventoryRepo: InventoryRepository,
        val referenceRepo: ReferenceItemsRepository,
        val categoriesRepo: CategoriesRepository,
        val countriesRepo: CountriesRepository,
        val publishersRepo: PublishersRepository,
    )

    private fun createFixture(): TestFixture {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        val database = OmnixDatabase(driver)
        val databaseSettingsRepo = DatabaseSettingsRepository(database, testDispatcher)
        return TestFixture(
            driver = driver,
            database = database,
            valuationRepo = ValuationRepositoryImpl(database, testDispatcher),
            inventoryRepo = InventoryRepository(database, testDispatcher),
            referenceRepo = ReferenceItemsRepository(database, driver, testDispatcher),
            categoriesRepo =
                CategoriesRepository(
                    database,
                    CategoryGradingDefaultsManager(databaseSettingsRepo),
                    null,
                    testDispatcher,
                ),
            countriesRepo = CountriesRepository(database, testDispatcher),
            publishersRepo = PublishersRepository(database, testDispatcher),
        )
    }

    @Test
    fun setQuickInventoryValuation_rejectsNonFiniteValues() =
        runBlocking {
            val f = createFixture()
            f.driver.execute(
                null,
                "INSERT INTO category_schema (id, code, name, schema_definition, inventory_schema_definition) VALUES ('cat_stamps', 'stamps', 'Stamps', '[]', '[]');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO reference_item (id, category_id, country_id, title, issue_year, face_value, face_value_num, details) VALUES ('ref-1', 'cat_stamps', 'co_various', 'Stamp A', 1980, '1p', 1.0, '{}');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO inventory_item (id, reference_item_id, status, custom_attributes) VALUES ('inv-1', 'ref-1', 'OWNED', '{}');",
                0,
            )

            val vm =
                ValuationToolsViewModel(
                    valuationRepository = f.valuationRepo,
                    inventoryRepository = f.inventoryRepo,
                    referenceItemsRepository = f.referenceRepo,
                    categoriesRepository = f.categoriesRepo,
                    countriesRepository = f.countriesRepo,
                    ioDispatcher = testDispatcher,
                    computeDispatcher = testDispatcher,
                )

            val loaded =
                withTimeout(5_000) {
                    vm.state.first { !it.isLoading && it.triageItems.isNotEmpty() }
                }
            val item = loaded.triageItems.first()

            vm.setQuickInventoryValuation(item, Double.NaN)
            vm.setQuickInventoryValuation(item, Double.POSITIVE_INFINITY)
            vm.setQuickInventoryValuation(item, Double.NEGATIVE_INFINITY)

            val unchanged = f.inventoryRepo.getAllInventoryItems().first().single()
            assertNull(unchanged.currentValue)

            vm.setQuickInventoryValuation(item, 12.50)
            val saved =
                withTimeout(5_000) {
                    f.inventoryRepo.getAllInventoryItems().first { it.single().currentValue == 12.50 }
                }
            assertEquals(12.50, saved.single().currentValue)
        }

    @Test
    fun saveQuickBaseline_recomputesTriageItemsInPlace() =
        runBlocking {
            val f = createFixture()
            f.driver.execute(
                null,
                "INSERT INTO category_schema (id, code, name, schema_definition, inventory_schema_definition) VALUES ('cat_stamps', 'stamps', 'Stamps', '[]', '[]');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO reference_item (id, category_id, country_id, title, issue_year, face_value, face_value_num, details) VALUES ('ref-1', 'cat_stamps', 'co_various', 'Key Stamp', 1930, '1£', 1.0, '{}');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO inventory_item (id, reference_item_id, status, custom_attributes) VALUES ('inv-1', 'ref-1', 'OWNED', '{}');",
                0,
            )

            val vm =
                ValuationToolsViewModel(
                    valuationRepository = f.valuationRepo,
                    inventoryRepository = f.inventoryRepo,
                    referenceItemsRepository = f.referenceRepo,
                    categoriesRepository = f.categoriesRepo,
                    countriesRepository = f.countriesRepo,
                    ioDispatcher = testDispatcher,
                    computeDispatcher = testDispatcher,
                )

            val initial =
                withTimeout(5_000) {
                    vm.state.first { !it.isLoading && it.triageItems.isNotEmpty() }
                }
            assertEquals(TriageCategory.BULK_CANDIDATE, initial.triageItems.single().category)

            // Adding a high-value baseline should promote the unvalued item out of BULK_CANDIDATE into UNVALUED_HIGH_PRIORITY.
            vm.saveQuickBaseline(
                referenceItemId = "ref-1",
                marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                catalogValue = 500.0,
                currencyCode = "USD",
                catalogSource = "Scott",
            )

            val updated =
                withTimeout(5_000) {
                    vm.state.first { state ->
                        state.baselinesByRefId["ref-1"].orEmpty().isNotEmpty() &&
                            state.triageItems.any { it.category == TriageCategory.HIGH_VALUE_UNVALUED }
                    }
                }
            assertEquals(TriageCategory.HIGH_VALUE_UNVALUED, updated.triageItems.single().category)
        }

    @Test
    fun initialRefresh_usesCountryDefaultCatalogsForBatchPreview() =
        runBlocking {
            val f = createFixture()
            f.driver.execute(
                null,
                "INSERT INTO category_schema (id, code, name, schema_definition, inventory_schema_definition) VALUES ('cat_stamps', 'stamps', 'Stamps', '[]', '[]');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO country (id, code, name, display_name) VALUES ('co_us', 'US', 'United States', 'USA');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO publisher (id, code, name, is_pricing_catalog) VALUES ('pub_sg', 'SG', 'Stanley Gibbons', 1);",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO publisher (id, code, name, is_pricing_catalog) VALUES ('pub_scott', 'SC', 'Scott', 1);",
                0,
            )
            f.countriesRepo.setCountryDefaultPublisher(
                countryId = "co_us",
                categoryId = "cat_stamps",
                catalogId = "pub_scott",
            )
            f.driver.execute(
                null,
                "INSERT INTO reference_item (id, category_id, country_id, title, issue_year, face_value, face_value_num, details) VALUES ('ref-1', 'cat_stamps', 'co_us', 'US Stamp', 1950, '3c', 0.03, '{}');",
                0,
            )
            f.driver.execute(
                null,
                "INSERT INTO inventory_item (id, reference_item_id, status, custom_attributes) VALUES ('inv-1', 'ref-1', 'OWNED', '{}');",
                0,
            )
            f.valuationRepo.saveCatalogBaseline(
                CatalogBaselineModel(
                    referenceItemId = "ref-1",
                    marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                    catalogValue = 100.0,
                    currencyCode = "USD",
                    catalogSource = "Stanley Gibbons",
                ),
            )
            f.valuationRepo.saveCatalogBaseline(
                CatalogBaselineModel(
                    referenceItemId = "ref-1",
                    marketState = ValuationTriageEngine.DEFAULT_MARKET_STATE,
                    catalogValue = 40.0,
                    currencyCode = "USD",
                    catalogSource = "Scott",
                ),
            )
            f.valuationRepo.saveValuationRule(
                ValuationRuleModel(
                    id = "rule-1",
                    name = "50% Realization",
                    ruleType = ValuationRuleType.CATALOG_PERCENTAGE,
                    categoryId = "cat_stamps",
                    multiplier = 0.5,
                ),
            )

            val vm =
                ValuationToolsViewModel(
                    valuationRepository = f.valuationRepo,
                    inventoryRepository = f.inventoryRepo,
                    referenceItemsRepository = f.referenceRepo,
                    categoriesRepository = f.categoriesRepo,
                    countriesRepository = f.countriesRepo,
                    optionalRepos = ValuationToolsOptionalRepos(publishersRepository = f.publishersRepo),
                    ioDispatcher = testDispatcher,
                    computeDispatcher = testDispatcher,
                )

            val loaded =
                withTimeout(5_000) {
                    vm.state.first { !it.isLoading && it.batchPreviewItems.isNotEmpty() }
                }
            val preview = loaded.batchPreviewItems.single()
            // 50% of Scott (40.0) = 20.0 (would be 50.0 if countryDefaultCatalogs were ignored and Stanley Gibbons were picked).
            assertEquals(20.0, preview.newValue)
        }

    @Test
    fun onCleared_unbindsCatalogPagePhotoBridge() =
        runBlocking {
            val f = createFixture()
            val tracker = DefaultActiveItemTracker()
            val store = ViewModelStore()
            val owner =
                object : ViewModelStoreOwner {
                    override val viewModelStore: ViewModelStore = store
                }
            val vm =
                ViewModelProvider.create(
                    owner = owner,
                    factory =
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(
                                modelClass: KClass<T>,
                                extras: CreationExtras,
                            ): T =
                                ValuationToolsViewModel(
                                    valuationRepository = f.valuationRepo,
                                    inventoryRepository = f.inventoryRepo,
                                    referenceItemsRepository = f.referenceRepo,
                                    categoriesRepository = f.categoriesRepo,
                                    countriesRepository = f.countriesRepo,
                                    platformDeps = ValuationToolsPlatformDeps(activeItemTracker = tracker),
                                    ioDispatcher = testDispatcher,
                                    computeDispatcher = testDispatcher,
                                ) as T
                        },
                )[ValuationToolsViewModel::class]

            vm.bindCatalogPagePhotoBridge { _, _ -> }
            assertTrue(tracker.hasSpecimenPhotoReceiver())

            store.clear()
            assertFalse(tracker.hasSpecimenPhotoReceiver())
        }

    @Test
    fun refresh_clearsLoadingAndSetsStatusMessageOnFailure() =
        runBlocking {
            val f = createFixture()
            val failingCategoriesRepo =
                object : org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository by f.categoriesRepo {
                    override fun getAllCategories(
                        limit: Long,
                        offset: Long,
                    ): Flow<List<CategoryModel>> = flow { throw IllegalStateException("database offline") }
                }

            val vm =
                ValuationToolsViewModel(
                    valuationRepository = f.valuationRepo,
                    inventoryRepository = f.inventoryRepo,
                    referenceItemsRepository = f.referenceRepo,
                    categoriesRepository = failingCategoriesRepo,
                    countriesRepository = f.countriesRepo,
                    ioDispatcher = testDispatcher,
                    computeDispatcher = testDispatcher,
                )

            val failedState =
                withTimeout(5_000) {
                    vm.state.first { !it.isLoading && it.statusMessage != null }
                }
            assertFalse(failedState.isLoading)
            assertNotNull(failedState.statusMessage)
            assertTrue(failedState.statusMessage.contains("database offline"))
        }

    @Test
    fun saveAndDeleteRule_recoverFromRepositoryFailure() =
        runBlocking {
            val f = createFixture()
            val failingValuationRepo =
                object : org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository by f.valuationRepo {
                    override suspend fun saveValuationRule(rule: ValuationRuleModel): String = error("write failed")

                    override suspend fun deleteValuationRule(id: String) {
                        error("delete failed")
                    }
                }

            val vm =
                ValuationToolsViewModel(
                    valuationRepository = failingValuationRepo,
                    inventoryRepository = f.inventoryRepo,
                    referenceItemsRepository = f.referenceRepo,
                    categoriesRepository = f.categoriesRepo,
                    countriesRepository = f.countriesRepo,
                    ioDispatcher = testDispatcher,
                    computeDispatcher = testDispatcher,
                )

            withTimeout(5_000) {
                vm.state.first { !it.isLoading }
            }

            vm.saveRule(ValuationRuleModel(name = "Broken Rule", multiplier = 0.5))
            val saveFailed =
                withTimeout(5_000) {
                    vm.state.first { it.statusMessage.orEmpty().contains("write failed") }
                }
            assertTrue(saveFailed.statusMessage.orEmpty().contains("write failed"))

            vm.deleteRule("rule-1")
            val deleteFailed =
                withTimeout(5_000) {
                    vm.state.first { it.statusMessage.orEmpty().contains("delete failed") }
                }
            assertTrue(deleteFailed.statusMessage.orEmpty().contains("delete failed"))
        }
}

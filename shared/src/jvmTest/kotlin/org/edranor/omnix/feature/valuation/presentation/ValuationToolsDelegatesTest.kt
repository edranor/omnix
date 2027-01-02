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
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreferences
import org.edranor.omnix.feature.valuation.domain.BaselineImportPreviewRow
import org.edranor.omnix.feature.valuation.domain.BaselineImportRowStatus
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValuationToolsDelegatesTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private data class DbFixture(
        val driver: JdbcSqliteDriver,
        val valuationRepo: ValuationRepositoryImpl,
        val referenceRepo: ReferenceItemsRepository,
    )

    private fun createDbFixture(): DbFixture {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        val database = OmnixDatabase(driver)
        return DbFixture(
            driver = driver,
            valuationRepo = ValuationRepositoryImpl(database, testDispatcher),
            referenceRepo = ReferenceItemsRepository(database, driver, testDispatcher),
        )
    }

    @Test
    fun buildEffectiveQuickPricingQuery_handlesBlankCountryAndEscaping() {
        val countries =
            listOf(
                CountryModel(id = "co_us", code = "US", name = "United States"),
                CountryModel(id = "co_quoted", code = "QT", name = "Test \"Quoted\" Land"),
            )

        assertEquals("penny", buildEffectiveQuickPricingQuery("  penny  ", null, countries))
        assertEquals("country = \"United States\"", buildEffectiveQuickPricingQuery("", "co_us", countries))
        assertEquals(
            "country = \"United States\" AND (issue_year = 1950)",
            buildEffectiveQuickPricingQuery("issue_year = 1950", "co_us", countries),
        )
        assertEquals(
            "country = \"Test \\\"Quoted\\\" Land\"",
            buildEffectiveQuickPricingQuery("", "co_quoted", countries),
        )
    }

    @Test
    fun quickPricingGridHandler_searchFailureClearsSpinnerAndSetsStatus() =
        runBlocking {
            val f = createDbFixture()
            val failingRefRepo =
                object : org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository by f.referenceRepo {
                    override fun searchReferenceItemsPaged(
                        query: String,
                        limit: Long,
                        offset: Long,
                        categoryId: String?,
                        sortQuery: String?,
                    ): Flow<List<ReferenceItemModel>> = flow { throw IllegalStateException("search offline") }
                }
            val scope = CoroutineScope(SupervisorJob() + testDispatcher)
            try {
                val stateFlow = MutableStateFlow(ValuationToolsUiState())
                val handler =
                    QuickPricingGridHandler(
                        scope = scope,
                        stateFlow = stateFlow,
                        referenceItemsRepository = failingRefRepo,
                        valuationRepository = f.valuationRepo,
                        settingsRepository = null,
                        ioDispatcher = testDispatcher,
                        onRefreshBaselinesInPlace = { _, _ -> },
                    )

                handler.updateSearch(query = "stamp", categoryId = "cat_stamps", countryId = null)

                val state = stateFlow.value
                assertFalse(state.isSearchingQuickPricing)
                assertNotNull(state.statusMessage)
                assertTrue(state.statusMessage.contains("search offline"))
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun quickPricingGridHandler_updateGridCascadesEditionYearOnPublisherChange() =
        runBlocking {
            val f = createDbFixture()
            val scope = CoroutineScope(SupervisorJob() + testDispatcher)
            try {
                val pubA = PublisherModel(id = "pub_a", code = "A", name = "Catalog A", isPricingCatalog = true)
                val pubB = PublisherModel(id = "pub_b", code = "B", name = "Catalog B", isPricingCatalog = true)
                val stateFlow =
                    MutableStateFlow(
                        ValuationToolsUiState(
                            quickPricingCategoryId = "cat_stamps",
                            quickPricingCountryId = "co_us",
                            publishers = listOf(pubA, pubB),
                            countryDefaultCatalogs =
                                listOf(
                                    CountryDefaultCatalog(
                                        countryId = "co_us",
                                        categoryId = "cat_stamps",
                                        publisherId = "pub_b",
                                        defaultEditionYear = 2024,
                                    ),
                                ),
                            currentYear = 2026,
                            quickPricingGrid =
                                QuickPricingGridState(
                                    selectedPublisherId = "pub_a",
                                    selectedEditionYear = 2022,
                                ),
                        ),
                    )
                val handler =
                    QuickPricingGridHandler(
                        scope = scope,
                        stateFlow = stateFlow,
                        referenceItemsRepository = f.referenceRepo,
                        valuationRepository = f.valuationRepo,
                        settingsRepository = SettingsRepository(MapSettings()),
                        ioDispatcher = testDispatcher,
                        onRefreshBaselinesInPlace = { _, _ -> },
                    )

                handler.updateGrid { it.copy(selectedPublisherId = "pub_b") }
                assertEquals(2024, stateFlow.value.quickPricingGrid.selectedEditionYear)
                assertTrue(stateFlow.value.quickPricingGrid.editionYearInitialized)
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun quickPricingGridHandler_saveAndDeleteBaselineInvokeRefreshCallback() =
        runBlocking {
            val f = createDbFixture()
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
            val scope = CoroutineScope(SupervisorJob() + testDispatcher)
            try {
                val stateFlow = MutableStateFlow(ValuationToolsUiState())
                val calls = mutableListOf<Pair<Set<String>, String>>()
                val handler =
                    QuickPricingGridHandler(
                        scope = scope,
                        stateFlow = stateFlow,
                        referenceItemsRepository = f.referenceRepo,
                        valuationRepository = f.valuationRepo,
                        settingsRepository = null,
                        ioDispatcher = testDispatcher,
                        onRefreshBaselinesInPlace = { keys, msg -> calls += keys to msg },
                    )

                handler.saveBaseline("ref-1", "used", 25.0, "USD", "Scott")

                val saved = f.valuationRepo.getAllCatalogBaselines().first().single()
                assertEquals(25.0, saved.catalogValue)
                assertEquals(setOf(quickPricingDraftKey("ref-1", "used")), calls.single().first)

                handler.deleteBaseline(saved.id, "ref-1", "used")
                assertTrue(f.valuationRepo.getAllCatalogBaselines().first().isEmpty())
                assertEquals(2, calls.size)
                assertEquals("Deleted catalog baseline.", calls.last().second)
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun baselineImportHandler_fetchesOpenCodeModelsUsingSettingsKeyOnDemand() =
        runBlocking {
            val settingsRepo = SettingsRepository(MapSettings())
            settingsRepo.upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY, "  oc-live-secret  ")
            var capturedUrl: String? = null
            var capturedKey: String? = null
            val scope = CoroutineScope(SupervisorJob() + testDispatcher)
            try {
                val stateFlow = MutableStateFlow(ValuationToolsUiState())
                val handler =
                    BaselineImportHandler(
                        scope = scope,
                        stateFlow = stateFlow,
                        deps =
                            BaselineImportDeps(
                                settingsRepository = settingsRepo,
                                openCodeModelsFetcher = { url, key ->
                                    capturedUrl = url
                                    capturedKey = key
                                    Result.success(listOf("kimi-k2.5"))
                                },
                            ),
                        ioDispatcher = testDispatcher,
                        computeDispatcher = testDispatcher,
                        onCommitBaselines = {},
                    )

                val result = handler.fetchOpenCodeModels("https://opencode.ai/zen/go/v1")
                assertEquals(listOf("kimi-k2.5"), result.getOrThrow())
                assertEquals("https://opencode.ai/zen/go/v1", capturedUrl)
                assertEquals("oc-live-secret", capturedKey)

                settingsRepo.upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY, "   ")
                handler.fetchOpenCodeModels("https://opencode.ai/zen/go/v1")
                assertNull(capturedKey)
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun baselineImportHandler_commitPhotoBridgeAndPreferences() =
        runBlocking {
            val settingsRepo = SettingsRepository(MapSettings())
            val tracker = DefaultActiveItemTracker()
            val committed = mutableListOf<List<CatalogBaselineModel>>()
            val scope = CoroutineScope(SupervisorJob() + testDispatcher)
            try {
                val existing =
                    CatalogBaselineModel(
                        id = "existing-id",
                        referenceItemId = "ref-1",
                        marketState = "used",
                        catalogValue = 10.0,
                        currencyCode = "USD",
                        catalogSource = "Scott",
                    )
                val stateFlow =
                    MutableStateFlow(
                        ValuationToolsUiState(baselinesByRefId = mapOf("ref-1" to listOf(existing))),
                    )
                val handler =
                    BaselineImportHandler(
                        scope = scope,
                        stateFlow = stateFlow,
                        deps =
                            BaselineImportDeps(
                                settingsRepository = settingsRepo,
                                activeItemTracker = tracker,
                            ),
                        ioDispatcher = testDispatcher,
                        computeDispatcher = testDispatcher,
                        onCommitBaselines = { committed += it },
                    )

                handler.bindPhotoBridge { _, _ -> }
                assertTrue(tracker.hasSpecimenPhotoReceiver())
                handler.unbindPhotoBridge()
                assertFalse(tracker.hasSpecimenPhotoReceiver())

                val prefs = BaselineImportPreferences(publisherId = "pub_scott", editionYear = "2025")
                handler.savePreferences(prefs)
                assertEquals(prefs, stateFlow.value.baselineImportPrefs)

                handler.commit(emptyList())
                assertTrue(committed.isEmpty())

                handler.commit(
                    listOf(
                        BaselineImportPreviewRow(
                            rowKey = "row-1",
                            referenceItemId = "ref-1",
                            title = "Stamp 1",
                            matchedCatalogCode = "US-1",
                            rawCatalogCode = "US-1",
                            marketState = "USED",
                            oldValue = 10.0,
                            newValue = 15.0,
                            currencyCode = "USD",
                            catalogSource = "scott",
                            editionYear = 2025,
                            status = BaselineImportRowStatus.UPDATE,
                        ),
                        BaselineImportPreviewRow(
                            rowKey = "row-2",
                            referenceItemId = "ref-1",
                            title = "Stamp 1",
                            matchedCatalogCode = "US-1",
                            rawCatalogCode = "US-1",
                            marketState = "mint_unhinged",
                            oldValue = null,
                            newValue = 40.0,
                            currencyCode = "USD",
                            catalogSource = "Scott",
                            editionYear = 2025,
                            status = BaselineImportRowStatus.NEW,
                        ),
                    ),
                )
                assertEquals(1, committed.size)
                assertEquals("existing-id", committed.single()[0].id)
                assertEquals(15.0, committed.single()[0].catalogValue)
                assertEquals("", committed.single()[1].id)
                assertEquals(40.0, committed.single()[1].catalogValue)
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun quickPricingGridHandler_saveAndDeleteBaselineRecoverFromRepoFailures() =
        runBlocking {
            val f = createDbFixture()
            val failingValuationRepo =
                object : org.edranor.omnix.feature.valuation.domain.repository.ValuationRepository by f.valuationRepo {
                    override suspend fun saveCatalogBaseline(baseline: CatalogBaselineModel): String = error("disk full")

                    override suspend fun deleteCatalogBaseline(id: String) {
                        error("db locked")
                    }
                }
            val scope = CoroutineScope(SupervisorJob() + testDispatcher)
            try {
                val stateFlow = MutableStateFlow(ValuationToolsUiState())
                val handler =
                    QuickPricingGridHandler(
                        scope = scope,
                        stateFlow = stateFlow,
                        referenceItemsRepository = f.referenceRepo,
                        valuationRepository = failingValuationRepo,
                        settingsRepository = null,
                        ioDispatcher = testDispatcher,
                        onRefreshBaselinesInPlace = { _, _ -> },
                    )

                handler.saveBaseline("ref-1", "used", 12.0, "USD", "Scott")
                assertTrue(stateFlow.value.statusMessage.orEmpty().contains("disk full"))

                handler.deleteBaseline("b-1", "ref-1", "used")
                assertTrue(stateFlow.value.statusMessage.orEmpty().contains("db locked"))
            } finally {
                scope.cancel()
            }
        }

    @Test
    fun splitImportFilePath_handlesRootNestedRelativeAndBlankPaths() {
        assertNull(splitImportFilePath("   "))
        assertNull(splitImportFilePath("/"))
        assertNull(splitImportFilePath("C:\\"))
        assertEquals("." to "baselines.csv", splitImportFilePath("baselines.csv"))
        assertEquals("/" to "baselines.csv", splitImportFilePath("/baselines.csv"))
        assertEquals("C:\\" to "baselines.csv", splitImportFilePath("C:\\baselines.csv"))
        assertEquals("C:/" to "baselines.csv", splitImportFilePath("C:/baselines.csv"))
        assertEquals("/tmp/imports" to "baselines.json", splitImportFilePath("/tmp/imports/baselines.json"))
        assertEquals("C:\\imports" to "data.csv", splitImportFilePath("C:\\imports\\data.csv"))
    }
}

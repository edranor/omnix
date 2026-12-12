@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.settings.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.junit.After
import org.junit.Before

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var viewModel: SettingsViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        val rulesManager = org.edranor.omnix.feature.catalog.domain.TransformationRulesManager(databaseSettingsRepository)
        viewModel = SettingsViewModel(settingsRepository, repository, rulesManager, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @org.junit.Test
    fun testUpdateFontScaleMultiplier() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateFontScaleMultiplier(1.5f))
            advanceUntilIdle()
            kotlin.test.assertEquals(1.5f, viewModel.state.value.fontScaleMultiplier)
        }

    @org.junit.Test
    fun testUpdateDefaultBackupLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultBackupLocation("/backup"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/backup", viewModel.state.value.defaultBackupLocation)
        }

    @org.junit.Test
    fun testUpdateBackupOnExit() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertFalse(viewModel.state.value.backupOnExit)
            viewModel.processIntent(SettingsViewModel.Intent.UpdateBackupOnExit(true))
            advanceUntilIdle()
            kotlin.test.assertTrue(viewModel.state.value.backupOnExit)
            kotlin.test.assertTrue(settingsRepository.backupOnExit.value)
        }

    @org.junit.Test
    fun testUpdateDefaultImportLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultImportLocation("/import"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/import", viewModel.state.value.defaultImportLocation)
        }

    @org.junit.Test
    fun testUpdateCatalogScansLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateCatalogScansLocation("/scans"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/scans", viewModel.state.value.catalogScansLocation)
            kotlin.test.assertEquals("/scans", settingsRepository.catalogScansLocation.value)
        }

    @org.junit.Test
    fun testUpdateCompsDownloadsLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateCompsDownloadsLocation("/downloads/comps"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/downloads/comps", viewModel.state.value.compsDownloadsLocation)
            kotlin.test.assertEquals("/downloads/comps", settingsRepository.compsDownloadsLocation.value)
        }

    @org.junit.Test
    fun testUpdateDefaultExportLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultExportLocation("/export"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/export", viewModel.state.value.defaultExportLocation)
        }

    @org.junit.Test
    fun testUpdateReferenceDataLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateReferenceDataLocation("/refdata"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/refdata", viewModel.state.value.referenceDataLocation)
        }

    @org.junit.Test
    fun testUpdatePluginsLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdatePluginsLocation("/plugins"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/plugins", viewModel.state.value.pluginsLocation)
        }

    @org.junit.Test
    fun testUpdateDefaultDatabaseLocation() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultDatabaseLocation("/db"))
            advanceUntilIdle()
            kotlin.test.assertEquals("/db", viewModel.state.value.defaultDatabaseLocation)
        }

    @org.junit.Test
    fun testUpdateSyncDesktopAddress() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertEquals("", viewModel.state.value.syncDesktopAddress)
            viewModel.processIntent(SettingsViewModel.Intent.UpdateSyncDesktopAddress("192.168.1.150:8765"))
            advanceUntilIdle()
            kotlin.test.assertEquals("192.168.1.150:8765", viewModel.state.value.syncDesktopAddress)
            kotlin.test.assertEquals("192.168.1.150:8765", settingsRepository.syncDesktopAddress.value)
        }

    @org.junit.Test
    fun testUpdateAndGenerateSyncMobileKey() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertEquals("", viewModel.state.value.syncMobileKey)
            viewModel.processIntent(SettingsViewModel.Intent.UpdateSyncMobileKey("MY-TEST-KEY"))
            advanceUntilIdle()
            kotlin.test.assertEquals("MY-TEST-KEY", viewModel.state.value.syncMobileKey)
            kotlin.test.assertEquals("MY-TEST-KEY", settingsRepository.syncMobileKey.value)

            viewModel.processIntent(SettingsViewModel.Intent.GenerateSyncMobileKey)
            advanceUntilIdle()
            val generated = viewModel.state.value.syncMobileKey
            kotlin.test.assertEquals(8, generated.length)
            kotlin.test.assertEquals(generated, settingsRepository.syncMobileKey.value)
        }

    @org.junit.Test
    fun testReapplyFormattingRules() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertFalse(viewModel.state.value.isMigrating)
            kotlin.test.assertFalse(viewModel.state.value.showMigrationCompleteDialog)

            viewModel.processIntent(SettingsViewModel.Intent.ReapplyFormattingRules)

            advanceUntilIdle()

            kotlin.test.assertFalse(viewModel.state.value.isMigrating)
            kotlin.test.assertEquals(1f, viewModel.state.value.migrationProgress)
            kotlin.test.assertTrue(viewModel.state.value.showMigrationCompleteDialog)

            viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog)
            kotlin.test.assertFalse(viewModel.state.value.showMigrationCompleteDialog)
        }

    @org.junit.Test
    fun testAlbumEasyCustomFontsLifecycle() =
        kotlinx.coroutines.test.runTest {
            // Initial state empty
            kotlin.test.assertTrue(viewModel.state.value.albumEasyCustomFonts.isEmpty())

            // Add custom font
            val font1 = AlbumEasyCustomFont(alias = "TNR", fontName = "Times New Roman")
            viewModel.processIntent(SettingsViewModel.Intent.AddAlbumEasyCustomFont(font1))
            advanceUntilIdle()
            kotlin.test.assertEquals(1, viewModel.state.value.albumEasyCustomFonts.size)
            kotlin.test.assertEquals("TNR", viewModel.state.value.albumEasyCustomFonts[0].alias)
            kotlin.test.assertEquals("Times New Roman", viewModel.state.value.albumEasyCustomFonts[0].fontName)

            // Add second font
            val font2 = AlbumEasyCustomFont(alias = "ROB", fontName = "Roboto")
            viewModel.processIntent(SettingsViewModel.Intent.AddAlbumEasyCustomFont(font2))
            advanceUntilIdle()
            kotlin.test.assertEquals(2, viewModel.state.value.albumEasyCustomFonts.size)

            // Update font1
            val updatedFont1 = font1.copy(fontName = "Times New Roman Bold")
            viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyCustomFont("TNR", updatedFont1))
            advanceUntilIdle()
            val found = viewModel.state.value.albumEasyCustomFonts.find { it.alias == "TNR" }
            kotlin.test.assertNotNull(found)
            kotlin.test.assertEquals("Times New Roman Bold", found.fontName)

            // Delete font1
            viewModel.processIntent(SettingsViewModel.Intent.DeleteAlbumEasyCustomFont("TNR"))
            advanceUntilIdle()
            kotlin.test.assertEquals(1, viewModel.state.value.albumEasyCustomFonts.size)
            kotlin.test.assertEquals("ROB", viewModel.state.value.albumEasyCustomFonts[0].alias)
        }

    @org.junit.Test
    fun testApiServerSettingsAndLifecycle() =
        kotlinx.coroutines.test.runTest {
            val fakeServer = FakeApiServer()
            val vm =
                SettingsViewModel(
                    settingsRepository = settingsRepository,
                    repository = repository,
                    rulesManager = org.edranor.omnix.feature.catalog.domain.TransformationRulesManager(databaseSettingsRepository),
                    dispatcher = testDispatcher,
                    apiServer = fakeServer,
                )
            advanceUntilIdle()

            // Initial state check
            kotlin.test.assertTrue(vm.state.value.apiServerEnabled)
            kotlin.test.assertEquals(8765, vm.state.value.apiServerPort)

            // Update port
            vm.processIntent(SettingsViewModel.Intent.UpdateApiServerPort(9090))
            advanceUntilIdle()
            kotlin.test.assertEquals(9090, vm.state.value.apiServerPort)
            kotlin.test.assertEquals(9090, settingsRepository.apiServerPort.value)

            // Disable server
            vm.processIntent(SettingsViewModel.Intent.UpdateApiServerEnabled(false))
            advanceUntilIdle()
            kotlin.test.assertFalse(vm.state.value.apiServerEnabled)
            kotlin.test.assertFalse(settingsRepository.apiServerEnabled.value)
            kotlin.test.assertTrue(fakeServer.stopped)

            // Enable server
            vm.processIntent(SettingsViewModel.Intent.UpdateApiServerEnabled(true))
            advanceUntilIdle()
            kotlin.test.assertTrue(vm.state.value.apiServerEnabled)
            kotlin.test.assertTrue(settingsRepository.apiServerEnabled.value)
            kotlin.test.assertEquals(9090, fakeServer.startedPort)

            // Restart server
            vm.processIntent(SettingsViewModel.Intent.RestartApiServer)
            advanceUntilIdle()
            kotlin.test.assertEquals(9090, fakeServer.startedPort)
        }

    @org.junit.Test
    fun testUpdateNavigationShortcutsMode() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertEquals(
                org.edranor.omnix.ui.navigation.NavigationShortcutsMode.BOTH,
                viewModel.state.value.navigationShortcutsMode,
            )
            viewModel.processIntent(
                SettingsViewModel.Intent.UpdateNavigationShortcutsMode(
                    org.edranor.omnix.ui.navigation.NavigationShortcutsMode.FUNCTION_KEYS,
                ),
            )
            advanceUntilIdle()
            kotlin.test.assertEquals(
                org.edranor.omnix.ui.navigation.NavigationShortcutsMode.FUNCTION_KEYS,
                viewModel.state.value.navigationShortcutsMode,
            )
            kotlin.test.assertEquals(
                org.edranor.omnix.ui.navigation.NavigationShortcutsMode.FUNCTION_KEYS,
                settingsRepository.navigationShortcutsMode.value,
            )
        }

    @org.junit.Test
    fun testLargeReportSettings() =
        kotlinx.coroutines.test.runTest {
            // Check defaults
            kotlin.test.assertTrue(viewModel.state.value.largeReportWarningEnabled)
            kotlin.test.assertEquals(500, viewModel.state.value.largeReportThreshold)

            // Update warning enabled to false
            viewModel.processIntent(SettingsViewModel.Intent.UpdateLargeReportWarningEnabled(false))
            advanceUntilIdle()
            kotlin.test.assertFalse(viewModel.state.value.largeReportWarningEnabled)
            kotlin.test.assertFalse(settingsRepository.largeReportWarningEnabled.value)

            // Update threshold to 1000
            viewModel.processIntent(SettingsViewModel.Intent.UpdateLargeReportThreshold(1000))
            advanceUntilIdle()
            kotlin.test.assertEquals(1000, viewModel.state.value.largeReportThreshold)
            kotlin.test.assertEquals(1000, settingsRepository.largeReportThreshold.value)
        }

    @org.junit.Test
    fun testDefaultCurrencySetting() =
        kotlinx.coroutines.test.runTest {
            // Default currency initially empty (falls back to system locale)
            kotlin.test.assertEquals("", viewModel.state.value.defaultCurrency)
            kotlin.test.assertEquals("", settingsRepository.defaultCurrency.value)

            // Update to explicit GBP
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultCurrency("GBP"))
            advanceUntilIdle()
            kotlin.test.assertEquals("GBP", viewModel.state.value.defaultCurrency)
            kotlin.test.assertEquals("GBP", settingsRepository.defaultCurrency.value)
            val baseGbp = database.collectiblesQueries.getAllCurrencyRates().executeAsList().firstOrNull { it.is_base == 1L }?.code
            kotlin.test.assertEquals("GBP", baseGbp)

            // Update to EUR
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultCurrency("EUR"))
            advanceUntilIdle()
            kotlin.test.assertEquals("EUR", viewModel.state.value.defaultCurrency)
            kotlin.test.assertEquals("EUR", settingsRepository.defaultCurrency.value)
            val baseEur = database.collectiblesQueries.getAllCurrencyRates().executeAsList().firstOrNull { it.is_base == 1L }?.code
            kotlin.test.assertEquals("EUR", baseEur)

            // Reset back to empty (system default)
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultCurrency(""))
            advanceUntilIdle()
            kotlin.test.assertEquals("", viewModel.state.value.defaultCurrency)
            kotlin.test.assertEquals("", settingsRepository.defaultCurrency.value)
            val baseDefault = database.collectiblesQueries.getAllCurrencyRates().executeAsList().firstOrNull { it.is_base == 1L }?.code
            val systemDefault = org.edranor.omnix.core.utils.getDefaultSystemCurrency()
            kotlin.test.assertEquals(systemDefault, baseDefault)
        }

    @org.junit.Test
    fun testExchangeRatesSettings() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertEquals(
                SettingsRepository.DEFAULT_EXCHANGE_RATES_PRIMARY_URL,
                viewModel.state.value.exchangeRatesPrimaryUrl,
            )
            kotlin.test.assertEquals(
                SettingsRepository.DEFAULT_EXCHANGE_RATES_SECONDARY_URL,
                viewModel.state.value.exchangeRatesSecondaryUrl,
            )
            kotlin.test.assertEquals("", viewModel.state.value.exchangeRatesCustomScript)

            viewModel.processIntent(SettingsViewModel.Intent.UpdateExchangeRatesPrimaryUrl("https://myapi.com/{base}"))
            viewModel.processIntent(SettingsViewModel.Intent.UpdateExchangeRatesSecondaryUrl("https://backup.com/{base}"))
            viewModel.processIntent(SettingsViewModel.Intent.UpdateExchangeRatesCustomScript("function parseExchangeRates() {}"))
            advanceUntilIdle()

            kotlin.test.assertEquals("https://myapi.com/{base}", viewModel.state.value.exchangeRatesPrimaryUrl)
            kotlin.test.assertEquals("https://backup.com/{base}", viewModel.state.value.exchangeRatesSecondaryUrl)
            kotlin.test.assertEquals("function parseExchangeRates() {}", viewModel.state.value.exchangeRatesCustomScript)

            viewModel.processIntent(SettingsViewModel.Intent.ResetExchangeRatesSettings)
            advanceUntilIdle()

            kotlin.test.assertEquals(
                SettingsRepository.DEFAULT_EXCHANGE_RATES_PRIMARY_URL,
                viewModel.state.value.exchangeRatesPrimaryUrl,
            )
            kotlin.test.assertEquals(
                SettingsRepository.DEFAULT_EXCHANGE_RATES_SECONDARY_URL,
                viewModel.state.value.exchangeRatesSecondaryUrl,
            )
            kotlin.test.assertEquals("", viewModel.state.value.exchangeRatesCustomScript)
        }

    @org.junit.Test
    fun testDefaultAcquisitionLocation() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertEquals("New Acquisitions", settingsRepository.defaultAcquisitionLocation.value)
            settingsRepository.updateDefaultAcquisitionLocation("Diecast Shelf 1")
            kotlin.test.assertEquals("Diecast Shelf 1", settingsRepository.defaultAcquisitionLocation.value)
            settingsRepository.updateDefaultAcquisitionLocation("   ")
            kotlin.test.assertEquals("New Acquisitions", settingsRepository.defaultAcquisitionLocation.value)
        }

    @org.junit.Test
    fun testAiVisionAndOpenCodeSettingsPersistence() =
        kotlinx.coroutines.test.runTest {
            viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultVisionProvider("opencode"))
            viewModel.processIntent(SettingsViewModel.Intent.UpdateGeminiApiKey("gem-123"))
            viewModel.processIntent(SettingsViewModel.Intent.UpdateOpenCodeApiKey("oc-456"))
            viewModel.processIntent(
                SettingsViewModel.Intent.UpdateAiVisionSettings(
                    geminiModel = "gemini-2.5-pro",
                    ollamaModel = "qwen3-vl:8b",
                    ollamaUrl = "http://127.0.0.1:11434",
                    opencodeModel = "kimi-k2.5",
                    opencodeUrl = "https://opencode.ai/zen/go/v1",
                ),
            )
            advanceUntilIdle()

            kotlin.test.assertEquals("opencode", viewModel.state.value.defaultVisionProvider)
            kotlin.test.assertEquals("gem-123", viewModel.state.value.geminiApiKey)
            kotlin.test.assertEquals("oc-456", viewModel.state.value.opencodeApiKey)
            kotlin.test.assertEquals("gemini-2.5-pro", viewModel.state.value.geminiVisionModel)
            kotlin.test.assertEquals("qwen3-vl:8b", viewModel.state.value.ollamaVisionModel)
            kotlin.test.assertEquals("kimi-k2.5", viewModel.state.value.opencodeVisionModel)
            kotlin.test.assertEquals("https://opencode.ai/zen/go/v1", viewModel.state.value.opencodeUrl)
            kotlin.test.assertEquals(
                "oc-456",
                settingsRepository.getSetting(
                    org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest.SETTING_OPENCODE_API_KEY,
                ),
            )
        }

    private class FakeApiServer : org.edranor.omnix.feature.api.ApiServer {
        private val _status =
            kotlinx.coroutines.flow.MutableStateFlow(org.edranor.omnix.feature.api.ApiServerStatus.STOPPED)
        override val status: kotlinx.coroutines.flow.StateFlow<org.edranor.omnix.feature.api.ApiServerStatus> = _status

        private val _boundPort = kotlinx.coroutines.flow.MutableStateFlow(8765)
        override val boundPort: kotlinx.coroutines.flow.StateFlow<Int> = _boundPort

        private val _lastError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
        override val lastError: kotlinx.coroutines.flow.StateFlow<String?> = _lastError

        var startedPort: Int? = null
        var stopped: Boolean = false

        override fun start(port: Int): Boolean {
            startedPort = port
            _boundPort.value = port
            _status.value = org.edranor.omnix.feature.api.ApiServerStatus.RUNNING
            return true
        }

        override fun stop() {
            stopped = true
            _status.value = org.edranor.omnix.feature.api.ApiServerStatus.STOPPED
        }
    }
}

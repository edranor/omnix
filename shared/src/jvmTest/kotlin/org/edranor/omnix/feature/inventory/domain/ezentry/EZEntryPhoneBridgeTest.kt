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

package org.edranor.omnix.feature.inventory.domain.ezentry

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.utils.DocumentScannerProvider
import org.edranor.omnix.core.utils.QrCodeGenerator
import org.edranor.omnix.core.utils.ScannerDeviceInfo
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.api.ApiServer
import org.edranor.omnix.feature.api.ApiServerStatus
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.inventory.presentation.ezentry.EZEntryViewModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepositoryImpl
import org.edranor.omnix.feature.referencedata.data.ConditionsRepositoryImpl
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.importer.ColnectVariantNormalizer
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EZEntryPhoneBridgeTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeApiServer(
        override val localIpAddress: String? = "192.168.1.50",
        override val availableLanIpAddresses: List<String> = listOf("192.168.1.50", "192.168.50.186"),
    ) : ApiServer {
        private val _status = MutableStateFlow(ApiServerStatus.STOPPED)
        override val status: StateFlow<ApiServerStatus> = _status.asStateFlow()

        private val _boundPort = MutableStateFlow(8765)
        override val boundPort: StateFlow<Int> = _boundPort.asStateFlow()

        private val _lastError = MutableStateFlow<String?>(null)
        override val lastError: StateFlow<String?> = _lastError.asStateFlow()

        override fun start(port: Int): Boolean {
            _boundPort.value = if (port > 0) port else 8765
            _status.value = ApiServerStatus.RUNNING
            return true
        }

        override fun stop() {
            _status.value = ApiServerStatus.STOPPED
        }
    }

    private class FakeDocumentScannerProvider(
        private val scanners: List<ScannerDeviceInfo>,
        private val sampleBytes: ByteArray,
    ) : DocumentScannerProvider {
        var lastScannedDeviceId: String? = null
        var lastScannedDpi: Int? = null

        override val isSupported: Boolean = true

        override suspend fun listScanners(): Result<List<ScannerDeviceInfo>> = Result.success(scanners)

        override suspend fun scanImage(
            deviceId: String,
            dpi: Int,
        ): Result<ByteArray> {
            lastScannedDeviceId = deviceId
            lastScannedDpi = dpi
            return Result.success(sampleBytes)
        }
    }

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `phone bridge multi-IP selection and scanner capture update EZEntry state`() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val db = OmnixDatabase(driver)
            db.collectiblesQueries.insertCategory("cat_coins", "COINS", "Coins", "[]", "[]", null)

            val settingsRepo = SettingsRepository(MapSettings())
            val gradingDefaults = CategoryGradingDefaultsManager(null)
            val categoriesRepo = CategoriesRepositoryImpl(db, gradingDefaults, dispatcher = testDispatcher)
            val conditionsRepo = ConditionsRepositoryImpl(db, dispatcher = testDispatcher)
            val variantsRepo = VariantsRepository(database = db, normalizer = ColnectVariantNormalizer())
            val publishersRepo = PublishersRepository(db)
            val refRepo =
                ReferenceItemsRepository(
                    database = db,
                    driver = driver,
                    variantsRepository = variantsRepo,
                    publishersRepository = publishersRepo,
                    dispatcher = testDispatcher,
                )
            val imgRepo = ImageRepository(db)
            val invRepo = InventoryRepository(db, driver = driver, dispatcher = testDispatcher)
            val storefrontRepo = StorefrontRepositoryImpl(db)
            val submitUseCase =
                EZEntrySubmitUseCase(
                    database = db,
                    referenceItemsRepository = refRepo,
                    publishersRepository = publishersRepo,
                    imageRepository = imgRepo,
                    inventoryRepository = invRepo,
                    storefrontRepository = storefrontRepo,
                    storefrontApiClient = StorefrontApiClient(),
                    settingsRepository = settingsRepo,
                )
            val fakeServer = FakeApiServer()
            val fakeScanner =
                FakeDocumentScannerProvider(
                    scanners =
                        listOf(
                            ScannerDeviceInfo("plustek:libusb:001:004", "Plustek OpticFilm 8200i", "PLUSTEK"),
                            ScannerDeviceInfo("epson2:net:192.168.50.10", "Epson Perfection V600", "EPSON2"),
                        ),
                    sampleBytes = createTestJpegBytes(),
                )
            val tracker = DefaultActiveItemTracker()
            val viewModel =
                EZEntryViewModel(
                    categoriesRepository = categoriesRepo,
                    conditionsRepository = conditionsRepo,
                    gradingDefaultsManager = gradingDefaults,
                    inventoryRepository = invRepo,
                    settingsRepository = settingsRepo,
                    intakeQueryTokenizer = IntakeQueryTokenizer(driver, testDispatcher),
                    britishCoinConcordanceResolver = BritishCoinConcordanceResolver(),
                    numistaReferenceResolver = NumistaReferenceResolver(HttpClient(), { "" }),
                    submitUseCase = submitUseCase,
                    activeItemTracker = tracker,
                    apiServer = fakeServer,
                    documentScanner = fakeScanner,
                )

            try {
                advanceUntilIdle()
                assertNull(viewModel.state.value.cameraBridgeUrl)

                // Verify scanner discovery and sticky defaults
                assertEquals(2, viewModel.state.value.availableScanners.size)
                assertEquals("plustek:libusb:001:004", viewModel.state.value.selectedScannerId)

                viewModel.selectScanner("epson2:net:192.168.50.10")
                viewModel.selectScannerDpi(600)
                advanceUntilIdle()
                assertEquals("epson2:net:192.168.50.10", settingsRepo.getEZEntryStickyDefaults().scannerDeviceId)
                assertEquals(600, settingsRepo.getEZEntryStickyDefaults().scannerDpi)

                viewModel.scanSpecimenFromScanner()
                advanceUntilIdle()
                assertEquals("epson2:net:192.168.50.10", fakeScanner.lastScannedDeviceId)
                assertEquals(600, fakeScanner.lastScannedDpi)
                assertEquals(1, viewModel.state.value.specimenPhotos.size)

                // Start bridge server and switch LAN IP
                viewModel.startCameraBridgeServer()
                advanceUntilIdle()

                assertEquals(listOf("192.168.1.50", "192.168.50.186"), viewModel.state.value.availableLanIps)
                assertEquals("192.168.1.50", viewModel.state.value.selectedLanIp)
                val initialUrl = viewModel.state.value.cameraBridgeUrl
                assertEquals("http://192.168.1.50:8765/camera?mode=clip&itemId=__ezentry__", initialUrl)

                viewModel.selectCameraBridgeIp("192.168.50.186")
                advanceUntilIdle()
                val switchedUrl = viewModel.state.value.cameraBridgeUrl
                assertEquals("http://192.168.50.186:8765/camera?mode=clip&itemId=__ezentry__", switchedUrl)

                val qrMatrix = QrCodeGenerator.generate(requireNotNull(switchedUrl))
                assertNotNull(qrMatrix)
                assertTrue(qrMatrix.isNotEmpty())
                assertEquals(qrMatrix.size, qrMatrix[0].size)
            } finally {
                driver.close()
            }
        }

    private fun createTestJpegBytes(): ByteArray {
        val image = BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB)
        val out = ByteArrayOutputStream()
        ImageIO.write(image, "jpg", out)
        return out.toByteArray()
    }
}

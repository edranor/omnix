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

package org.edranor.omnix.feature.storefront

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.DatabaseMigrationManager
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.data.CountriesRepositoryImpl
import org.edranor.omnix.feature.referencedata.data.isRestrictedCountryJurisdiction
import org.edranor.omnix.feature.referencedata.data.resolveDefaultCountryChannel
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.feature.storefront.domain.BulkPublishChannelMode
import org.edranor.omnix.feature.storefront.domain.BulkPublishStorefrontUseCase
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BulkPublishStorefrontUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var countriesRepository: CountriesRepositoryImpl
    private lateinit var referenceRepository: ReferenceItemsRepositoryImpl
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var storefrontRepository: StorefrontRepositoryImpl
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var useCase: BulkPublishStorefrontUseCase
    private lateinit var server: HttpServer
    private var port: Int = 0
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DatabaseMigrationManager().migrateIfNeeded(driver)

        database = OmnixDatabase(driver)
        database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 1.0, 1L)
        database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.3, 0L)
        countriesRepository = CountriesRepositoryImpl(database, testDispatcher)
        referenceRepository = ReferenceItemsRepositoryImpl(database, driver, testDispatcher)
        inventoryRepository = InventoryRepository(database, testDispatcher)
        storefrontRepository = StorefrontRepositoryImpl(database, testDispatcher)
        settingsRepository = SettingsRepository(MapSettings())

        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port

        server.createContext("/api/v1/images/check") { exchange ->
            val resp = """{"missing":[]}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
            exchange.responseBody.write(resp.toByteArray())
            exchange.close()
        }

        server.createContext("/api/v1/listings/batch") { exchange ->
            val body = exchange.requestBody.bufferedReader().readText()
            val invIds = Regex(""""inventoryItemId"\s*:\s*"([^"]+)"""").findAll(body).map { it.groupValues[1] }.toList()
            val resultsJson =
                invIds.joinToString(",") { id ->
                    """{"storefrontListingId":"lst_mock_$id","inventoryItemId":"$id","status":"ACTIVE"}"""
                }
            val resp = """{"total":${invIds.size},"successful":${invIds.size},"failed":0,"results":[$resultsJson],"errors":[]}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
            exchange.responseBody.write(resp.toByteArray())
            exchange.close()
        }

        server.createContext("/api/v1/listings") { exchange ->
            val resp = """{"storefrontListingId":"lst_mock_123","inventoryItemId":"mock_inv","status":"ACTIVE"}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
            exchange.responseBody.write(resp.toByteArray())
            exchange.close()
        }

        server.start()

        settingsRepository.updateStorefrontUrl("http://127.0.0.1:$port")
        settingsRepository.updateStorefrontApiToken("test_token")

        val apiClient = StorefrontApiClient(HttpClient())

        useCase =
            BulkPublishStorefrontUseCase(
                apiClient = apiClient,
                storefrontRepository = storefrontRepository,
                referenceItemsRepository = referenceRepository,
                inventoryRepository = inventoryRepository,
                countriesRepository = countriesRepository,
                settingsRepository = settingsRepository,
                database = database,
                dispatcher = testDispatcher,
            )
    }

    @After
    fun tearDown() {
        server.stop(0)
        driver.close()
    }

    @Test
    fun testRestrictedCountryJurisdictionDetection() {
        assertTrue(isRestrictedCountryJurisdiction("Iran", "IR"))
        assertTrue(isRestrictedCountryJurisdiction("cuba", "CU"))
        assertTrue(isRestrictedCountryJurisdiction("North Korea", "KP"))
        assertTrue(isRestrictedCountryJurisdiction("Syria", "SY"))
        assertTrue(isRestrictedCountryJurisdiction("Sudan", "SD"))

        assertFalse(isRestrictedCountryJurisdiction("Great Britain", "GB"))
        assertFalse(isRestrictedCountryJurisdiction("United States", "US"))
        assertFalse(isRestrictedCountryJurisdiction("Australia", "AU"))
        assertFalse(isRestrictedCountryJurisdiction("France", "FR"))
    }

    @Test
    fun testResolveDefaultCountryChannel() {
        assertEquals("DIRECT", resolveDefaultCountryChannel("Iran", "IR"))
        assertEquals("DIRECT", resolveDefaultCountryChannel("Cuba", "CU"))
        assertEquals("DIRECT", resolveDefaultCountryChannel("North Korea", "KP"))
        assertEquals("DIRECT", resolveDefaultCountryChannel("Great Britain", "GB"))
        assertEquals("DIRECT", resolveDefaultCountryChannel("United States", "US"))
        // Explicit override respected
        assertEquals("COLNECT", resolveDefaultCountryChannel("Iran", "IR", "COLNECT"))
    }

    @Test
    fun testPreparePlan_CountryDefaults_routesRestrictedToDirectAndOthersToEbay() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val cubaCountryId = countriesRepository.addCountry("Cuba", "CU", "Cuba", "DIRECT")
            val iranCountryId = countriesRepository.addCountry("Iran", "IR", "Iran", "DIRECT")

            val items =
                listOf(
                    createMockItemDetails("inv_uk_1", "ref_uk_1", "1949 Half Crown", ukCountryId, "Great Britain"),
                    createMockItemDetails("inv_cuba_1", "ref_cuba_1", "1915 20 Centavos", cubaCountryId, "Cuba"),
                    createMockItemDetails("inv_iran_1", "ref_iran_1", "1310 1 Rial", iranCountryId, "Iran"),
                )

            val plan = useCase.preparePlan(items, BulkPublishChannelMode.CountryDefault)

            assertEquals(3, plan.totalSelected)
            assertEquals(3, plan.eligibleItems.size)
            assertEquals(0, plan.skippedItems.size)
            assertEquals(2, plan.restrictedCountryCount)
            assertEquals(listOf("Cuba", "Iran"), plan.restrictedCountryNames)

            val ukCandidate = plan.eligibleItems.find { it.inventoryItem.id == "inv_uk_1" }!!
            assertEquals(StorefrontTargetChannel.EBAY, ukCandidate.resolvedChannel)
            assertFalse(ukCandidate.isRestrictedJurisdiction)

            val cubaCandidate = plan.eligibleItems.find { it.inventoryItem.id == "inv_cuba_1" }!!
            assertEquals(StorefrontTargetChannel.DIRECT, cubaCandidate.resolvedChannel)
            assertTrue(cubaCandidate.isRestrictedJurisdiction)

            val iranCandidate = plan.eligibleItems.find { it.inventoryItem.id == "inv_iran_1" }!!
            assertEquals(StorefrontTargetChannel.DIRECT, iranCandidate.resolvedChannel)
            assertTrue(iranCandidate.isRestrictedJurisdiction)

            assertEquals(1, plan.channelCounts["EBAY"])
            assertEquals(2, plan.channelCounts["DIRECT"])
        }

    @Test
    fun testPreparePlan_OverrideEbay_withKeepRestrictedDirect_protectsRestrictedCountries() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val cubaCountryId = countriesRepository.addCountry("Cuba", "CU", "Cuba", "DIRECT")

            val items =
                listOf(
                    createMockItemDetails("inv_uk_1", "ref_uk_1", "1949 Half Crown", ukCountryId, "Great Britain"),
                    createMockItemDetails("inv_cuba_1", "ref_cuba_1", "1915 20 Centavos", cubaCountryId, "Cuba"),
                )

            // User overrides to EBAY, but keeps safeguard enabled
            val plan =
                useCase.preparePlan(
                    items = items,
                    channelMode = BulkPublishChannelMode.Override(StorefrontTargetChannel.EBAY),
                    keepRestrictedDirect = true,
                )

            val ukCandidate = plan.eligibleItems.find { it.inventoryItem.id == "inv_uk_1" }!!
            assertEquals(StorefrontTargetChannel.EBAY, ukCandidate.resolvedChannel)

            val cubaCandidate = plan.eligibleItems.find { it.inventoryItem.id == "inv_cuba_1" }!!
            assertEquals(StorefrontTargetChannel.DIRECT, cubaCandidate.resolvedChannel, "Cuba must stay DIRECT under safety clamp")
        }

    @Test
    fun testPreparePlan_OverrideEbay_withoutKeepRestrictedDirect_forcesEbay() =
        runTest(testDispatcher) {
            val cubaCountryId = countriesRepository.addCountry("Cuba", "CU", "Cuba", "DIRECT")

            val items =
                listOf(
                    createMockItemDetails("inv_cuba_1", "ref_cuba_1", "1915 20 Centavos", cubaCountryId, "Cuba"),
                )

            // User overrides to EBAY and explicitly unchecks safeguard
            val plan =
                useCase.preparePlan(
                    items = items,
                    channelMode = BulkPublishChannelMode.Override(StorefrontTargetChannel.EBAY),
                    keepRestrictedDirect = false,
                )

            val cubaCandidate = plan.eligibleItems.find { it.inventoryItem.id == "inv_cuba_1" }!!
            assertEquals(StorefrontTargetChannel.EBAY, cubaCandidate.resolvedChannel)
        }

    @Test
    fun testPreparePlan_filtersSoldAndPricelessItems() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")

            val validItem = createMockItemDetails("inv_1", "ref_1", "Coin 1", ukCountryId, "Great Britain")
            val soldItem =
                createMockItemDetails(
                    "inv_2",
                    "ref_2",
                    "Coin 2",
                    ukCountryId,
                    "Great Britain",
                    status = InventoryStatus.SOLD,
                )
            val noPriceItem =
                createMockItemDetails(
                    "inv_3",
                    "ref_3",
                    "Coin 3",
                    ukCountryId,
                    "Great Britain",
                    price = 0.0,
                )

            val plan = useCase.preparePlan(listOf(validItem, soldItem, noPriceItem), BulkPublishChannelMode.CountryDefault)

            assertEquals(3, plan.totalSelected)
            assertEquals(1, plan.eligibleItems.size)
            assertEquals(2, plan.skippedItems.size)
            assertEquals("Item is marked as SOLD", plan.skippedItems.find { it.inventoryItem.id == "inv_2" }?.skipReason)
            assertEquals("Missing asking price", plan.skippedItems.find { it.inventoryItem.id == "inv_3" }?.skipReason)
        }

    @Test
    fun testExecutePublish_successUpdatesDatabaseRecord() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val item = createMockItemDetails("inv_pub_1", "ref_pub_1", "1935 Crown", ukCountryId, "Great Britain")

            val plan = useCase.preparePlan(listOf(item), BulkPublishChannelMode.CountryDefault)
            assertEquals(1, plan.eligibleItems.size)

            var lastProgress = 0 to 0
            val result =
                useCase.executePublish(plan.eligibleItems) { progress ->
                    lastProgress = progress.currentIndex to progress.totalCount
                }

            assertEquals(1, result.successCount)
            assertEquals(0, result.failedCount)
            assertEquals(1 to 1, lastProgress)

            val storefrontRecord = storefrontRepository.getStorefrontListingSync("inv_pub_1")
            assertEquals(StorefrontListingStatus.ACTIVE, storefrontRecord?.listingStatus)
            assertEquals(StorefrontTargetChannel.EBAY, storefrontRecord?.targetChannel)
        }

    @Test
    fun testPreparePlan_withOnlyCatalogImages_isEligibleAndFlagsCatalogOnly() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val item =
                createMockItemDetails(
                    invId = "inv_cat_only",
                    refId = "ref_cat_only",
                    title = "1935 Crown Catalog Only",
                    countryId = ukCountryId,
                    countryName = "Great Britain",
                    hasSpecimenImage = false,
                    hasCatalogImage = true,
                )

            val plan = useCase.preparePlan(listOf(item), BulkPublishChannelMode.CountryDefault)

            assertEquals(1, plan.eligibleItems.size)
            assertEquals(0, plan.skippedItems.size)
            assertEquals(1, plan.catalogOnlyImageCount)

            val candidate = plan.eligibleItems.first()
            assertTrue(candidate.isEligible)
            assertTrue(candidate.hasOnlyCatalogImages)
            assertFalse(candidate.hasCopyrightRestrictedImages)
            assertEquals(0, plan.copyrightRestrictedImageCount)
            assertEquals(listOf("cat_hash_ref_cat_only"), candidate.photoHashes)
        }

    @Test
    fun testPreparePlan_restrictedImagesTriggerCopyrightNotice() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val item =
                createMockItemDetails(
                    invId = "inv_restricted_img",
                    refId = "ref_restricted_img",
                    title = "Coin with Colnect Image",
                    countryId = ukCountryId,
                    countryName = "Great Britain",
                    hasSpecimenImage = false,
                    hasCatalogImage = true,
                )

            database.collectiblesQueries.updateImageRightsStatus("THIRD_PARTY_RESTRICTED", "cat_hash_ref_restricted_img")

            val plan = useCase.preparePlan(listOf(item), BulkPublishChannelMode.CountryDefault)

            assertEquals(1, plan.eligibleItems.size)
            assertEquals(1, plan.catalogOnlyImageCount)
            assertEquals(1, plan.copyrightRestrictedImageCount)
            assertTrue(plan.eligibleItems.first().hasCopyrightRestrictedImages)
        }

    @Test
    fun testPreparePlan_withNoPhotosAtAll_isSkipped() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val item =
                createMockItemDetails(
                    invId = "inv_no_img",
                    refId = "ref_no_img",
                    title = "Coin without any image",
                    countryId = ukCountryId,
                    countryName = "Great Britain",
                    hasSpecimenImage = false,
                    hasCatalogImage = false,
                )

            val plan = useCase.preparePlan(listOf(item), BulkPublishChannelMode.CountryDefault)

            assertEquals(0, plan.eligibleItems.size)
            assertEquals(1, plan.skippedItems.size)
            assertEquals(
                "No photos attached (neither specimen nor catalog)",
                plan.skippedItems.first().skipReason,
            )
        }

    @Test
    fun testPreparePlan_withSpecimenImages_prioritizesSpecimenImages() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val item =
                createMockItemDetails(
                    invId = "inv_both_img",
                    refId = "ref_both_img",
                    title = "Coin with both specimen and catalog images",
                    countryId = ukCountryId,
                    countryName = "Great Britain",
                    hasSpecimenImage = true,
                    hasCatalogImage = true,
                )

            val plan = useCase.preparePlan(listOf(item), BulkPublishChannelMode.CountryDefault)

            assertEquals(1, plan.eligibleItems.size)
            val candidate = plan.eligibleItems.first()
            assertFalse(candidate.hasOnlyCatalogImages)
            assertEquals(listOf("hash_inv_both_img"), candidate.photoHashes)
            assertEquals(0, plan.catalogOnlyImageCount)
        }

    @Test
    fun testExecutePublish_withCatalogOnlyImages_successfullyPublishes() =
        runTest(testDispatcher) {
            val ukCountryId = countriesRepository.addCountry("Great Britain", "GB", "Great Britain", "EBAY")
            val item =
                createMockItemDetails(
                    invId = "inv_pub_cat",
                    refId = "ref_pub_cat",
                    title = "1935 Crown Published via Catalog Image",
                    countryId = ukCountryId,
                    countryName = "Great Britain",
                    hasSpecimenImage = false,
                    hasCatalogImage = true,
                )

            val plan = useCase.preparePlan(listOf(item), BulkPublishChannelMode.CountryDefault)
            assertEquals(1, plan.eligibleItems.size)
            assertTrue(plan.eligibleItems.first().hasOnlyCatalogImages)

            val result = useCase.executePublish(plan.eligibleItems) {}
            assertEquals(1, result.successCount)
            assertEquals(0, result.failedCount)

            val storefrontRecord = storefrontRepository.getStorefrontListingSync("inv_pub_cat")
            assertEquals(StorefrontListingStatus.ACTIVE, storefrontRecord?.listingStatus)
        }

    @Test
    fun testIsCoinOnABudget_detectsSourcesAccurately() {
        assertTrue(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(sourceName = "Coins on a Budget Drupal 7 (Sample)"))
        assertTrue(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(sourceCode = "coinonabudget"))
        assertTrue(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(details = mapOf("source" to "Coins on a Budget")))
        assertTrue(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(dataSourceId = "src_drupal"))
        assertTrue(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(details = mapOf("Drupal NID" to "58599")))
        assertFalse(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(sourceName = "Colnect"))
        assertFalse(org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(sourceCode = "KRAUSE"))
    }

    private suspend fun createMockItemDetails(
        invId: String,
        refId: String,
        title: String,
        countryId: String,
        countryName: String,
        status: InventoryStatus = InventoryStatus.FOR_SALE,
        price: Double = 15.0,
        hasSpecimenImage: Boolean = true,
        hasCatalogImage: Boolean = false,
        sourceCode: String? = null,
    ): InventoryItemDetailsModel {
        database.collectiblesQueries.insertReferenceItem(
            id = refId,
            category_id = null,
            country_id = countryId,
            title = title,
            issue_year = 1900L,
            issue_date = null,
            issue_date_num = null,
            face_value = "1",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )

        val ref =
            ReferenceItemModel(
                id = refId,
                categoryId = CategoryId("cat_coins"),
                countryId = CountryId(countryId),
                countryName = countryName,
                title = title,
                dataSourceCode = sourceCode,
            )
        val inv =
            InventoryItemModel(
                id = invId,
                referenceItemId = refId,
                conditionId = null,
                status = status,
                customAttributes = "{}",
                financialDetails =
                    FinancialDetails(
                        purchasePrice = price,
                        currentValue = price,
                        currency = "GBP",
                    ),
            )
        inventoryRepository.insertInventoryItem(inv)

        if (hasSpecimenImage) {
            val imgHash = "hash_$invId"
            database.collectiblesQueries.insertImageBlob(imgHash, ByteArray(16) { 0x42 })
            database.collectiblesQueries.insertInventoryItemImage(
                id = "img_$invId",
                inventory_item_id = invId,
                image_hash = imgHash,
                original_filename = "$title.jpg",
                caption = null,
                is_primary = 1L,
                sort_order = 0L,
            )
        }

        if (hasCatalogImage) {
            val catImgHash = "cat_hash_$refId"
            database.collectiblesQueries.insertImageBlob(catImgHash, ByteArray(16) { 0x77 })
            database.collectiblesQueries.insertReferenceItemImage(
                id = "ref_img_$refId",
                reference_item_id = refId,
                image_hash = catImgHash,
                original_filename = "catalog_$title.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
        }

        return InventoryItemDetailsModel(
            inventoryItem = inv,
            referenceItem = ref,
        )
    }
}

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
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.importer.ColnectVariantNormalizer
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EZEntrySubmitUseCaseTest {
    private data class TestHarness(
        val driver: JdbcSqliteDriver,
        val db: OmnixDatabase,
        val refRepo: ReferenceItemsRepository,
        val imgRepo: ImageRepository,
        val invRepo: InventoryRepository,
        val storefrontRepo: StorefrontRepositoryImpl,
        val settingsRepo: SettingsRepository,
        val useCase: EZEntrySubmitUseCase,
    )

    private fun createHarness(): TestHarness {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val db = OmnixDatabase(driver)
        db.collectiblesQueries.insertCategory("cat_coins", "COINS", "Coins", "[]", "[]", null)

        val variantsRepo = VariantsRepository(database = db, normalizer = ColnectVariantNormalizer())
        val pubRepo = PublishersRepository(db)
        val refRepo =
            ReferenceItemsRepository(
                database = db,
                driver = driver,
                variantsRepository = variantsRepo,
                publishersRepository = pubRepo,
            )
        val imgRepo = ImageRepository(db)
        val invRepo = InventoryRepository(db, driver = driver)
        val storefrontRepo = StorefrontRepositoryImpl(db)
        val settingsRepo = SettingsRepository(MapSettings())
        val useCase =
            EZEntrySubmitUseCase(
                database = db,
                referenceItemsRepository = refRepo,
                publishersRepository = pubRepo,
                imageRepository = imgRepo,
                inventoryRepository = invRepo,
                storefrontRepository = storefrontRepo,
                storefrontApiClient = StorefrontApiClient(),
                settingsRepository = settingsRepo,
            )
        return TestHarness(driver, db, refRepo, imgRepo, invRepo, storefrontRepo, settingsRepo, useCase)
    }

    private fun createSampleJpeg(): ByteArray {
        val img = BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = Color.GRAY
        g.fillRect(0, 0, 40, 40)
        g.dispose()
        val baos = ByteArrayOutputStream()
        ImageIO.write(img, "jpg", baos)
        return baos.toByteArray()
    }

    @Test
    fun `deduplicates NULL title reference items and separates distinct additional_text varieties`() =
        runTest {
            val h = createHarness()
            try {
                val baseSubmission =
                    EZEntrySubmission(
                        categoryId = "cat_coins",
                        categoryCode = "COINS",
                        categoryName = "Coins",
                        newLocationName = "Tray A",
                        countryName = "United Kingdom",
                        countryCode = "GB",
                        issueYear = 1942L,
                        faceValue = "Half Crown",
                        faceValueNum = 2.5,
                        title = null,
                        additionalText = null,
                        specimenPhotos = listOf(SpecimenPhotoDraft("p1", createSampleJpeg(), "obv.jpg")),
                    )

                val first = h.useCase.execute(baseSubmission).getOrThrow()
                val second =
                    h.useCase.execute(
                        baseSubmission.copy(
                            specimenPhotos = listOf(SpecimenPhotoDraft("p2", createSampleJpeg(), "obv2.jpg")),
                        ),
                    ).getOrThrow()

                // Identical NULL title & NULL variety must reuse the exact same reference_item row
                assertEquals(first.referenceItemId, second.referenceItemId)
                assertNotEquals(first.inventoryItemId, second.inventoryItemId)

                // A Proof variety must create a distinct reference_item row
                val proof =
                    h.useCase.execute(
                        baseSubmission.copy(additionalText = "Proof"),
                    ).getOrThrow()
                assertNotEquals(first.referenceItemId, proof.referenceItemId)
            } finally {
                h.driver.close()
            }
        }

    @Test
    fun `copyright gate blocks Storefront publish when zero specimen photos exist even with restricted catalog photo`() =
        runTest {
            val h = createHarness()
            try {
                h.db.collectiblesQueries.insertCountry("c_gb", "United Kingdom", "GB", "UK")
                h.db.collectiblesQueries.insertReferenceItemWithSection(
                    id = "ref_numista_1",
                    category_id = "cat_coins",
                    country_id = "c_gb",
                    section_id = null,
                    title = "1/2 Crown",
                    subject = null,
                    issue_year = 1942L,
                    issue_date = "1942",
                    issue_date_num = 19420101L,
                    face_value = "Half Crown",
                    face_value_num = 2.5,
                    face_value_inscription = null,
                    additional_text = null,
                    denomination_id = null,
                    data_source_id = null,
                    data_source_item_id = null,
                    details = "{}",
                )
                h.imgRepo.insertImage(
                    itemId = "ref_numista_1",
                    imageData = createSampleJpeg(),
                    originalFilename = "numista_restricted.jpg",
                    rightsStatus = ImageRightsStatus.THIRD_PARTY_RESTRICTED,
                )

                val candidate =
                    IntakeMatchCandidate(
                        id = "ref_numista_1",
                        source = CatalogSource.LOCAL,
                        existingReferenceItemId = "ref_numista_1",
                        countryCode = "GB",
                        countryName = "United Kingdom",
                        issueYear = 1942L,
                        faceValue = "Half Crown",
                    )

                val blocked =
                    h.useCase.execute(
                        EZEntrySubmission(
                            categoryId = "cat_coins",
                            categoryCode = "COINS",
                            categoryName = "Coins",
                            selectedCandidate = candidate,
                            askingPrice = 25.0,
                            currency = "GBP",
                            specimenPhotos = emptyList(),
                            publishToStorefront = true,
                        ),
                    )
                assertTrue(blocked.isFailure)
            } finally {
                h.driver.close()
            }
        }

    @Test
    fun `publishes DIRECT listing with OWNED specimen photo and assigns COIN-10001 SKU`() =
        runTest {
            val h = createHarness()
            var publishedBody = ""
            val uploadedHashes = mutableListOf<String>()

            val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            server.createContext("/api/v1/images/check") { exchange ->
                val body = exchange.requestBody.bufferedReader().use { it.readText() }
                // Respond that all checked hashes are missing by forwarding requested hashes back
                val hashes = Regex(""""([a-f0-9]{16,})"""").findAll(body).map { it.groupValues[1] }.toList()
                val resp = """{"missing":[${hashes.joinToString(",") { "\"$it\"" }}]}"""
                val bytes = resp.toByteArray()
                exchange.responseHeaders.set("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            server.createContext("/api/v1/images") { exchange ->
                exchange.requestHeaders.getFirst("X-Image-Hash")?.let { uploadedHashes.add(it) }
                exchange.requestBody.readAllBytes()
                exchange.sendResponseHeaders(201, -1)
                exchange.close()
            }
            server.createContext("/api/v1/listings") { exchange ->
                publishedBody = exchange.requestBody.bufferedReader().use { it.readText() }
                val resp =
                    """
                    {
                      "storefrontListingId": "sf_101",
                      "inventoryItemId": "inv_test",
                      "status": "ACTIVE",
                      "showcaseUrl": "https://shop.example/items/coin-10001"
                    }
                    """.trimIndent()
                val bytes = resp.toByteArray()
                exchange.responseHeaders.set("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            server.start()

            try {
                h.settingsRepo.updateStorefrontUrl("http://127.0.0.1:${server.address.port}")
                h.settingsRepo.updateStorefrontApiToken("secret-token")

                val res =
                    h.useCase.execute(
                        EZEntrySubmission(
                            categoryId = "cat_coins",
                            categoryCode = "COINS",
                            categoryName = "Coins",
                            newLocationName = "Cabinet 1",
                            countryName = "United Kingdom",
                            countryCode = "GB",
                            issueYear = 1942L,
                            faceValue = "Half Crown",
                            faceValueNum = 2.5,
                            conditionCode = "VF",
                            askingPrice = 18.50,
                            currency = "GBP",
                            specimenPhotos = listOf(SpecimenPhotoDraft("p1", createSampleJpeg(), "obv.jpg")),
                            publishToStorefront = true,
                        ),
                    ).getOrThrow()

                assertTrue(res.published)
                assertEquals("COIN-10001", res.sku)
                assertEquals("https://shop.example/items/coin-10001", res.showcaseUrl)
                assertEquals(1, uploadedHashes.size)
                assertTrue(publishedBody.contains(""""targetChannel":"direct""""))

                val listing = h.storefrontRepo.getStorefrontListingSync(res.inventoryItemId)
                assertNotNull(listing)
                assertEquals(StorefrontListingStatus.ACTIVE, listing.listingStatus)

                val invItem = h.invRepo.getInventoryItemById(res.inventoryItemId).first()
                assertEquals(InventoryStatus.FOR_SALE, invItem?.status)
            } finally {
                server.stop(0)
                h.driver.close()
            }
        }
}

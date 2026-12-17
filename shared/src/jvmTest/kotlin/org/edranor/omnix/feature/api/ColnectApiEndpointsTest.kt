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

package org.edranor.omnix.feature.api

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.edranor.omnix.core.eventbus.DefaultAppEventBus
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.importer.ColnectQuickJsImporter
import org.edranor.omnix.importer.OmnixJsonImporter
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URLEncoder
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ColnectApiEndpointsTest {
    private val json = AppJson

    private data class TestHarness(
        val server: JvmEmbeddedApiServer,
        val port: Int,
        val referenceItemsRepository: ReferenceItemsRepository,
        val imageRepository: ImageRepository,
        val bringToFrontCalls: MutableList<Unit>,
    )

    private fun createHarness(): TestHarness {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        val database = OmnixDatabase(driver)

        val categoriesRepo = CategoriesRepository(database, CategoryGradingDefaultsManager(null))
        val countriesRepo = CountriesRepository(database)
        val publishersRepo = PublishersRepository(database)
        val referenceItemsRepo = ReferenceItemsRepository(database, driver)
        val dataSourcesRepo = DataSourcesRepository(database)
        val imageRepo = ImageRepository(database)
        val inventoryRepo = InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)

        val jsonImporter =
            OmnixJsonImporter(
                categoriesRepository = categoriesRepo,
                countriesRepository = countriesRepo,
                publishersRepository = publishersRepo,
                referenceItemsRepository = referenceItemsRepo,
                dataSourcesRepository = dataSourcesRepo,
                inventoryRepository = inventoryRepo,
                imageRepository = imageRepo,
            )
        val colnectImporter = ColnectQuickJsImporter(jsonImporter)
        val bringToFrontCalls = mutableListOf<Unit>()
        val port = ServerSocket(0).use { it.localPort }

        val server =
            JvmEmbeddedApiServer(
                activeItemTracker = DefaultActiveItemTracker(),
                imageRepository = imageRepo,
                appEventBus = DefaultAppEventBus(),
                referenceItemsRepository = referenceItemsRepo,
                onBringToFront = { bringToFrontCalls.add(Unit) },
                colnectImporter = colnectImporter,
                publishersRepository = publishersRepo,
            )
        assertTrue(server.start(port), "API server should start on ephemeral port $port")

        return TestHarness(
            server = server,
            port = port,
            referenceItemsRepository = referenceItemsRepo,
            imageRepository = imageRepo,
            bringToFrontCalls = bringToFrontCalls,
        )
    }

    private fun httpGet(
        port: Int,
        pathAndQuery: String,
        origin: String? = null,
    ): Pair<Int, String> {
        val conn = URI("http://127.0.0.1:$port$pathAndQuery").toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        if (origin != null) conn.setRequestProperty("Origin", origin)
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()
        return code to body
    }

    private fun httpPost(
        port: Int,
        path: String,
        jsonBody: String,
        origin: String? = null,
    ): Pair<Int, String> {
        val conn = URI("http://127.0.0.1:$port$path").toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        if (origin != null) conn.setRequestProperty("Origin", origin)
        conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()
        return code to body
    }

    @Test
    fun testLookupReturnsNotFoundWhenItemAbsent() {
        val harness = createHarness()
        try {
            val encodedUrl =
                URLEncoder.encode(
                    "https://colnect.com/en/stamps/stamp/99999-Test_Stamp-Great_Britain",
                    Charsets.UTF_8.name(),
                )
            val (code, body) = httpGet(harness.port, "/api/colnect/lookup?url=$encodedUrl")
            assertEquals(200, code)
            val response = json.decodeFromString(ColnectLookupResponse.serializer(), body)
            assertTrue(response.success)
            assertEquals("99999", response.colnectId)
            assertFalse(response.exists)
            assertTrue(response.matches.isEmpty())
        } finally {
            harness.server.stop()
        }
    }

    @Test
    fun testClipItemCreatesStampWithImageAndLookupFindsIt() {
        val harness = createHarness()
        try {
            val fakeImageBase64 = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3, 4))
            val request =
                ColnectClipItemRequest(
                    pageUrl = "https://colnect.com/en/stamps/stamp/12345-Penny_Black-Great_Britain",
                    title = "Penny Black",
                    fields =
                        mapOf(
                            "Country:" to "Great Britain",
                            "Series:" to "Queen Victoria",
                            "Catalog codes:" to "SG:GB 1",
                            "Issued on:" to "1840-05-06",
                            "Face value:" to "1 d - British penny",
                            "Perforation:" to "Imperforate",
                            "Watermark:" to "Small Crown",
                        ),
                    images =
                        listOf(
                            ColnectClipImageInput(
                                imageBase64 = fakeImageBase64,
                                filename = "colnect_12345_front.jpg",
                                caption = "Front",
                            ),
                        ),
                    mode = ColnectClipItemRequest.MODE_CREATE,
                    openInOmnix = true,
                )

            val (code, body) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), request),
                )
            assertEquals(200, code, "Response body: $body")
            val response = json.decodeFromString(ColnectClipItemResponse.serializer(), body)
            assertTrue(response.success)
            assertEquals("created", response.action)
            assertNotNull(response.referenceItemId)
            assertEquals(1, response.imagesAdded)
            assertEquals(1, harness.bringToFrontCalls.size)

            val encodedUrl =
                URLEncoder.encode(
                    "https://colnect.com/en/stamps/stamp/12345-Penny_Black-Great_Britain",
                    Charsets.UTF_8.name(),
                )
            val (lookupCode, lookupBody) = httpGet(harness.port, "/api/colnect/lookup?url=$encodedUrl")
            assertEquals(200, lookupCode)
            val lookupResp = json.decodeFromString(ColnectLookupResponse.serializer(), lookupBody)
            assertTrue(lookupResp.success)
            assertTrue(lookupResp.exists)
            assertEquals(1, lookupResp.matches.size)
            assertEquals(response.referenceItemId, lookupResp.matches.first().referenceItemId)
            assertTrue(lookupResp.matches.first().hasImages)
        } finally {
            harness.server.stop()
        }
    }

    @Test
    fun testClipItemUpdateMissingPreservesManualEditsAndFillsBlankFields() {
        val harness = createHarness()
        try {
            val initialRequest =
                ColnectClipItemRequest(
                    pageUrl = "https://colnect.com/en/stamps/stamp/22222-Penny_Red-Great_Britain",
                    title = "Penny Red",
                    fields =
                        mapOf(
                            "Country" to "Great Britain",
                            "Issued on" to "1841-02-10",
                            "Catalog codes" to "SG:GB 8",
                        ),
                    mode = ColnectClipItemRequest.MODE_CREATE,
                    openInOmnix = false,
                )
            val (createCode, createBody) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), initialRequest),
                )
            assertEquals(200, createCode, "Create failed: $createBody")
            val created = json.decodeFromString(ColnectClipItemResponse.serializer(), createBody)
            val itemId = created.referenceItemId!!

            // Simulate user manually editing the item's subject and adding a custom detail note
            val existing = harness.referenceItemsRepository.getReferenceItemByIdSync(itemId)!!
            val editedDetails = existing.details.toMutableMap().apply { put("Watermark", "Custom User Watermark") }
            runBlocking {
                harness.referenceItemsRepository.updateReferenceItem(
                    id = itemId,
                    title = existing.title,
                    subject = "My Custom Penny Red Subject",
                    issueYear = existing.issueYear,
                    issueDate = existing.issueDate,
                    issueDateNum = existing.issueDateNum,
                    faceValue = existing.faceValue,
                    denominationId = existing.denominationId?.value,
                    detailsJson = json.encodeToString(editedDetails),
                    catalogs = existing.allCatalogs,
                    countryId = existing.countryId?.value,
                    updateVariants = false,
                )
            }

            // Now run update_missing with richer Colnect data
            val updateRequest =
                ColnectClipItemRequest(
                    pageUrl = "https://colnect.com/en/stamps/stamp/22222-Penny_Red-Great_Britain",
                    title = "Penny Red",
                    fields =
                        mapOf(
                            "Country" to "Great Britain",
                            "Issued on" to "1841-02-10",
                            "Catalog codes" to "SG:GB 8, Mi:GB 3",
                            "Watermark" to "Small Crown",
                            "Perforation" to "Imperforate",
                            "Colors" to "Red-brown",
                        ),
                    mode = ColnectClipItemRequest.MODE_UPDATE_MISSING,
                    openInOmnix = false,
                )
            val (updateCode, updateBody) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), updateRequest),
                )
            assertEquals(200, updateCode, "Update failed: $updateBody")
            val updatedResp = json.decodeFromString(ColnectClipItemResponse.serializer(), updateBody)
            assertTrue(updatedResp.success)
            assertEquals("updated", updatedResp.action)

            val refreshed = harness.referenceItemsRepository.getReferenceItemByIdSync(itemId)!!
            // Manual edits must be preserved
            assertEquals("My Custom Penny Red Subject", refreshed.subject)
            assertEquals("Custom User Watermark", refreshed.details["Watermark"])
            // Missing fields must be filled
            assertEquals("Imperforate", refreshed.details["Perforation"])
            assertEquals("Red-brown", refreshed.details["Colors"])
            assertTrue(refreshed.allCatalogs.any { it.value.contains("GB 3") })
        } finally {
            harness.server.stop()
        }
    }

    private fun rawHttpStatusWithOrigin(
        port: Int,
        method: String,
        pathAndQuery: String,
        origin: String,
        body: String = "",
    ): Int {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        Socket("127.0.0.1", port).use { socket ->
            val out = socket.getOutputStream().bufferedWriter(Charsets.UTF_8)
            out.write("$method $pathAndQuery HTTP/1.1\r\n")
            out.write("Host: 127.0.0.1:$port\r\n")
            out.write("Origin: $origin\r\n")
            if (bodyBytes.isNotEmpty()) {
                out.write("Content-Type: application/json\r\n")
                out.write("Content-Length: ${bodyBytes.size}\r\n")
            }
            out.write("Connection: close\r\n\r\n")
            out.write(body)
            out.flush()
            val statusLine = socket.getInputStream().bufferedReader(Charsets.UTF_8).readLine().orEmpty()
            return statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: -1
        }
    }

    @Test
    fun testLookupAndClipRejectWebOriginHeaders() {
        val harness = createHarness()
        try {
            val getCode =
                rawHttpStatusWithOrigin(
                    port = harness.port,
                    method = "GET",
                    pathAndQuery = "/api/colnect/lookup?colnectId=12345",
                    origin = "https://evil.example.com",
                )
            assertEquals(403, getCode)

            val postCode =
                rawHttpStatusWithOrigin(
                    port = harness.port,
                    method = "POST",
                    pathAndQuery = "/api/colnect/clip-item",
                    origin = "https://evil.example.com",
                    body = """{"pageUrl":"https://colnect.com/en/stamps/stamp/12345"}""",
                )
            assertEquals(403, postCode)
        } finally {
            harness.server.stop()
        }
    }

    @Test
    fun testLookupFindsMultipleVariantCoinsAndUpdateMissingRequiresTargetId() {
        val harness = createHarness()
        try {
            val coin1902 =
                ColnectClipItemRequest(
                    pageUrl = "https://colnect.com/en/coins/coin/5555-1_Penny-United_Kingdom",
                    title = "1 Penny",
                    fields =
                        mapOf(
                            "Country" to "United Kingdom",
                            "Issued on" to "1902",
                            "Face value" to "1 d - British penny",
                            "Composition" to "Bronze",
                        ),
                    mode = ColnectClipItemRequest.MODE_CREATE,
                    openInOmnix = false,
                )
            val coin1903 =
                coin1902.copy(
                    fields = coin1902.fields + ("Issued on" to "1903"),
                )

            val (c1, b1) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), coin1902),
                )
            val (c2, b2) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), coin1903),
                )
            assertEquals(200, c1, "Coin 1902 failed: $b1")
            assertEquals(200, c2, "Coin 1903 failed: $b2")

            val (lookupCode, lookupBody) = httpGet(harness.port, "/api/colnect/lookup?colnectId=5555")
            assertEquals(200, lookupCode)
            val lookupResp = json.decodeFromString(ColnectLookupResponse.serializer(), lookupBody)
            assertTrue(lookupResp.exists)
            assertEquals(2, lookupResp.matches.size)

            val ambiguousUpdate =
                coin1902.copy(
                    fields = coin1902.fields + ("Weight" to "9.45 g"),
                    mode = ColnectClipItemRequest.MODE_UPDATE_MISSING,
                )
            val (conflictCode, _) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), ambiguousUpdate),
                )
            assertEquals(409, conflictCode)

            val targetId = lookupResp.matches.first().referenceItemId
            val targetedUpdate = ambiguousUpdate.copy(targetReferenceItemId = targetId)
            val (okCode, okBody) =
                httpPost(
                    harness.port,
                    "/api/colnect/clip-item",
                    json.encodeToString(ColnectClipItemRequest.serializer(), targetedUpdate),
                )
            assertEquals(200, okCode, "Targeted update failed: $okBody")
            val updated = harness.referenceItemsRepository.getReferenceItemByIdSync(targetId)!!
            assertEquals("9.45 g", updated.details["Weight"])
        } finally {
            harness.server.stop()
        }
    }
}

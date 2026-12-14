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

package org.edranor.omnix.feature.api

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JvmEmbeddedApiServerTest {
    private lateinit var database: OmnixDatabase
    private lateinit var imageRepository: ImageRepository
    private lateinit var referenceItemsRepository: org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
    private lateinit var activeItemTracker: ActiveItemTracker
    private lateinit var appEventBus: org.edranor.omnix.core.eventbus.DefaultAppEventBus
    private lateinit var apiServer: JvmEmbeddedApiServer
    private var clippedItemId: String? = null
    private val client = HttpClient.newHttpClient()
    private var port: Int = 0

    private val fakeGeminiAiService =
        object : org.edranor.omnix.feature.ai.domain.GeminiAiService {
            override suspend fun identifyStamp(
                imageBytes: ByteArray,
                apiKey: String,
                itemContext: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel?,
            ): Result<org.edranor.omnix.core.domain.tools.AiIdentificationData> {
                if (apiKey.isBlank()) return Result.failure(IllegalArgumentException("Gemini API key is required"))
                return Result.success(
                    org.edranor.omnix.core.domain.tools.AiIdentificationData(
                        country = "United Kingdom",
                        year = "1840",
                        denomination = "1d",
                        series = "Penny Black",
                        catalogNumber = "SG 1",
                        confidence = "high",
                    ),
                )
            }

            override suspend fun identifyStampFromBase64(
                base64Data: String,
                apiKey: String,
                itemContext: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel?,
            ): Result<org.edranor.omnix.core.domain.tools.AiIdentificationData> {
                return identifyStamp(byteArrayOf(1, 2, 3), apiKey, itemContext)
            }
        }

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        imageRepository = ImageRepository(database)
        referenceItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver)

        database.collectiblesQueries.insertCategory("CAT-1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertDataSource("DS-COLNECT", "Colnect", "CN")
        database.collectiblesQueries.insertReferenceItem(
            id = "item-colnect-1234",
            category_id = "CAT-1",
            country_id = null,
            title = "Colnect Stamp 1234",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = "DS-COLNECT",
            data_source_item_id = "1234",
            details = "{}",
        )

        activeItemTracker = DefaultActiveItemTracker()
        appEventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
        clippedItemId = null
        val fakeHashCalculator =
            object : org.edranor.omnix.feature.catalog.domain.PerceptualHashCalculator {
                override fun extractFeatures(imageBytes: ByteArray): org.edranor.omnix.feature.catalog.domain.PerceptualFeatures? {
                    if (imageBytes.isEmpty()) return null
                    return org.edranor.omnix.feature.catalog.domain.PerceptualFeatures(
                        phash = 222L,
                        dhash = 111L,
                        rotationPhashes = listOf(222L, 0L, 0L, 0L),
                        rotationDhashes = listOf(111L, 0L, 0L, 0L),
                        aspectRatio = 1.0,
                        thumbnailBase64 = "data:image/jpeg;base64,thumb",
                    )
                }
            }
        val searchEngine = org.edranor.omnix.feature.catalog.domain.ImageSimilaritySearchEngine(database)
        val visualSearchUseCase =
            org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase(
                fakeHashCalculator,
                searchEngine,
            )

        apiServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                onImageClipped = { id -> clippedItemId = id },
                geminiAiService = fakeGeminiAiService,
                appEventBus = appEventBus,
                visualSearchUseCase = visualSearchUseCase,
                referenceItemsRepository = referenceItemsRepository,
            )
        // Bind to port 0 for ephemeral port in tests
        val started = apiServer.start(0)
        assertTrue(started, "API server should start successfully on port 0")
        port = apiServer.boundPort.value
        assertTrue(port > 0, "Bound port should be a valid dynamic port > 0")
    }

    @After
    fun teardown() {
        apiServer.stop()
    }

    @Test
    fun testGetStatusWhenNoActiveItem() {
        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/status"))
                .GET()
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, response.statusCode())
        assertEquals("*", response.headers().firstValue("Access-Control-Allow-Origin").orElse(null))
        assertTrue(response.body().contains("\"status\":\"ok\""))
        assertTrue(response.body().contains("\"activeItem\":null"))
    }

    @Test
    fun testGetStatusWithActiveItem() {
        activeItemTracker.setActiveItem(
            ActiveItemInfo(
                id = "item-42",
                title = "1840 Penny Black",
                catalogCode = "SG-1",
                categoryId = "stamps",
            ),
        )

        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/status"))
                .GET()
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, response.statusCode())
        assertTrue(response.body().contains("item-42"))
        assertTrue(response.body().contains("1840 Penny Black"))
        assertTrue(response.body().contains("SG-1"))
    }

    @Test
    fun testOptionsCorsPreflight() {
        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(204, response.statusCode())
        assertEquals("*", response.headers().firstValue("Access-Control-Allow-Origin").orElse(null))
        assertTrue(response.headers().firstValue("Access-Control-Allow-Methods").orElse("").contains("POST"))
    }

    @Test
    fun testClipImageWithTargetItemId() =
        runBlocking {
            val dummyBytes = byteArrayOf(1, 2, 3, 4, 5)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "data:image/png;base64,$base64Data",
                    "filename": "penny_black.png",
                    "caption": "Front view",
                    "targetItemId": "stamp-999"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertTrue(response.body().contains("\"success\":true"))
            assertTrue(response.body().contains("stamp-999"))
            assertEquals("stamp-999", clippedItemId)

            val images = imageRepository.getImagesForReferenceItem("stamp-999").first()
            assertEquals(1, images.size)
            assertEquals("penny_black.png", images[0].originalFilename)
            assertEquals("Front view", images[0].caption)
        }

    @Test
    fun testClipImageUsingActiveItemFallback() =
        runBlocking {
            activeItemTracker.setActiveItem(
                ActiveItemInfo(
                    id = "stamp-active-1",
                    title = "Active Stamp",
                    catalogCode = "AC-1",
                    categoryId = "stamps",
                ),
            )

            val dummyBytes = byteArrayOf(9, 8, 7)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "$base64Data",
                    "filename": "active_clip.jpg"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertTrue(response.body().contains("\"success\":true"))
            assertTrue(response.body().contains("stamp-active-1"))
            assertEquals("stamp-active-1", clippedItemId)

            val images = imageRepository.getImagesForReferenceItem("stamp-active-1").first()
            assertEquals(1, images.size)
            assertEquals("active_clip.jpg", images[0].originalFilename)
        }

    @Test
    fun testClipImageFailsWhenNoTargetOrActiveItem() {
        activeItemTracker.clearActiveItem()
        val jsonPayload =
            """
            {
                "imageBase64": "SGVsbG8gV29ybGQ=",
                "filename": "orphan.jpg"
            }
            """.trimIndent()

        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(400, response.statusCode())
        assertTrue(response.body().contains("\"success\":false"))
        assertTrue(response.body().contains("No item is currently active in Omnix"))
    }

    @Test
    fun testGetCameraPageHtml() {
        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/camera?itemId=stamp-test-123"))
                .GET()
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, response.statusCode())
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("text/html"))
        val body = response.body()
        assertTrue(body.contains("Omnix Mobile Camera"))
        assertTrue(body.contains("stamp-test-123"))
        assertTrue(body.contains("capture=\"environment\""))
        assertTrue(body.contains("/api/upload-photo"))
    }

    @Test
    fun testUploadPhotoAliasEndpoint() =
        runBlocking {
            val dummyBytes = byteArrayOf(10, 20, 30, 40)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "data:image/jpeg;base64,$base64Data",
                    "filename": "camera_snap.jpg",
                    "caption": "Reverse / Back",
                    "targetItemId": "stamp-camera-456"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/upload-photo"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertTrue(response.body().contains("\"success\":true"))
            assertTrue(response.body().contains("stamp-camera-456"))
            assertEquals("stamp-camera-456", clippedItemId)

            val images = imageRepository.getImagesForReferenceItem("stamp-camera-456").first()
            assertEquals(1, images.size)
            assertEquals("camera_snap.jpg", images[0].originalFilename)
            assertEquals("Reverse / Back", images[0].caption)
        }

    @Test
    fun testCameraWebPageIdentifyMode() {
        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/camera?mode=identify"))
                .GET()
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, response.statusCode())
        val body = response.body()
        assertTrue(body.contains("Google Gemini Vision AI"))
        assertTrue(body.contains("/api/identify-stamp"))
        assertTrue(body.contains("Identify Stamp"))
    }

    @Test
    fun testIdentifyStampWithBinaryImage() =
        runBlocking {
            val dummyBytes = byteArrayOf(10, 20, 30, 40)
            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/identify-stamp?apiKey=test_key_123"))
                    .header("Content-Type", "image/jpeg")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(dummyBytes))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            val body = response.body()
            assertTrue(body.contains("\"success\":true"))
            assertTrue(body.contains("\"country\":\"United Kingdom\""))
            assertTrue(body.contains("\"series\":\"Penny Black\""))
            assertTrue(body.contains("\"catalogNumber\":\"SG 1\""))
        }

    @Test
    fun testIdentifyStampWithJsonPayload() =
        runBlocking {
            val dummyBytes = byteArrayOf(5, 15, 25)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "data:image/jpeg;base64,$base64Data",
                    "apiKey": "test_key_abc"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/identify-stamp"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            val body = response.body()
            assertTrue(body.contains("\"success\":true"))
            assertTrue(body.contains("\"country\":\"United Kingdom\""))
            assertTrue(body.contains("\"denomination\":\"1d\""))
        }

    @Test
    fun testIdentifyStampMissingApiKeyFails() =
        runBlocking {
            val dummyBytes = byteArrayOf(1, 2, 3)
            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/identify-stamp"))
                    .header("Content-Type", "image/jpeg")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(dummyBytes))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(400, response.statusCode())
            val body = response.body()
            assertTrue(body.contains("\"success\":false"))
            assertTrue(body.contains("Google Gemini API key is missing"))
        }

    @Test
    fun testIdentifyStampFailureEscapesControlCharsInJson() =
        runBlocking {
            val failingService =
                object : org.edranor.omnix.feature.ai.domain.GeminiAiService {
                    override suspend fun identifyStamp(
                        imageBytes: ByteArray,
                        apiKey: String,
                        itemContext: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel?,
                    ): Result<org.edranor.omnix.core.domain.tools.AiIdentificationData> {
                        return Result.failure(
                            IllegalStateException("HTTP 400: {\n  \"error\": {\n    \"message\": \"Bad key\"\t}\r\n}"),
                        )
                    }

                    override suspend fun identifyStampFromBase64(
                        base64Data: String,
                        apiKey: String,
                        itemContext: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel?,
                    ): Result<org.edranor.omnix.core.domain.tools.AiIdentificationData> {
                        return identifyStamp(byteArrayOf(1, 2, 3), apiKey, itemContext)
                    }
                }

            val testServer =
                JvmEmbeddedApiServer(
                    activeItemTracker = activeItemTracker,
                    imageRepository = imageRepository,
                    geminiAiService = failingService,
                )
            testServer.start(0)
            val testPort = testServer.boundPort.value

            try {
                val dummyBytes = byteArrayOf(1, 2, 3)
                val request =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$testPort/api/identify-stamp?apiKey=test_key"))
                        .header("Content-Type", "image/jpeg")
                        .POST(HttpRequest.BodyPublishers.ofByteArray(dummyBytes))
                        .build()
                val response = client.send(request, HttpResponse.BodyHandlers.ofString())
                assertEquals(500, response.statusCode())

                // Parse with standard JSON parser without crashing on control chars
                val jsonSerializer = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                val parsed = jsonSerializer.decodeFromString(IdentifyStampResponse.serializer(), response.body())
                assertEquals(false, parsed.success)
                assertTrue(parsed.error?.contains("Bad key") == true)
                assertTrue(parsed.error.contains("\n"))
            } finally {
                testServer.stop()
            }
        }

    @Test
    fun testVisualSearchSuccess() =
        runBlocking {
            val dummyBytes = byteArrayOf(10, 20, 30, 40)
            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/visual-search"))
                    .header("Content-Type", "image/jpeg")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(dummyBytes))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertEquals("*", response.headers().firstValue("Access-Control-Allow-Origin").orElse(null))

            val jsonSerializer = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            val parsed = jsonSerializer.decodeFromString(VisualSearchResponse.serializer(), response.body())
            assertTrue(parsed.success)
            assertEquals(0, parsed.matchCount)

            // Verify event bus notification via replayCache
            val emittedPayload = appEventBus.visualSearchEvents.replayCache.firstOrNull()
            assertNotNull(emittedPayload)
            assertEquals(222L, emittedPayload.queryPhash)
            assertEquals(111L, emittedPayload.queryDhash)
        }

    @Test
    fun testVisualSearchEmptyBodyReturns400() {
        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/visual-search"))
                .header("Content-Type", "image/jpeg")
                .POST(HttpRequest.BodyPublishers.ofByteArray(byteArrayOf()))
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        assertEquals(400, response.statusCode())
        assertTrue(response.body().contains("No image data provided"))
    }

    @Test
    fun testClipImageResolvesItemByFilenameWithoutActiveItem() =
        runBlocking {
            activeItemTracker.clearActiveItem()
            val dummyBytes = byteArrayOf(11, 22, 33)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "$base64Data",
                    "filename": "colnect-1234.jpg"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertTrue(response.body().contains("\"success\":true"))
            assertTrue(response.body().contains("item-colnect-1234"))
            assertTrue(response.body().contains("Colnect Stamp 1234"))
            assertEquals("item-colnect-1234", clippedItemId)

            val images = imageRepository.getImagesForReferenceItem("item-colnect-1234").first()
            assertEquals(1, images.size)
            assertEquals("colnect-1234.jpg", images[0].originalFilename)
            assertEquals(1L, images[0].isPrimary)
        }

    @Test
    fun testClipImageResolvesItemByFilenameEvenWhenDifferentItemIsActive() =
        runBlocking {
            activeItemTracker.setActiveItem(
                ActiveItemInfo(
                    id = "active-other-item",
                    title = "Some Other Active Item",
                    catalogCode = "OTH-1",
                    categoryId = "stamps",
                ),
            )

            val dummyBytes = byteArrayOf(44, 55, 66)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "$base64Data",
                    "filename": "colnect-1234-front.jpg"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertTrue(response.body().contains("\"success\":true"))
            assertTrue(response.body().contains("item-colnect-1234"))
            assertEquals("item-colnect-1234", clippedItemId)

            // Make sure the image was NOT attached to the active-other-item
            val otherImages = imageRepository.getImagesForReferenceItem("active-other-item").first()
            assertTrue(otherImages.isEmpty())

            // Make sure the image WAS attached to item-colnect-1234
            val targetImages = imageRepository.getImagesForReferenceItem("item-colnect-1234").first()
            assertEquals(1, targetImages.size)
            assertEquals("colnect-1234-front.jpg", targetImages[0].originalFilename)
        }

    @Test
    fun testClipImageReplacesExistingImage() =
        runBlocking {
            activeItemTracker.clearActiveItem()
            val initialBytes = byteArrayOf(1, 2, 3)
            val b64First = Base64.getEncoder().encodeToString(initialBytes)

            // 1. Initial image upload
            val firstPayload =
                """
                {
                    "imageBase64": "$b64First",
                    "filename": "colnect-1234.jpg"
                }
                """.trimIndent()
            val req1 =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(firstPayload))
                    .build()
            val resp1 = client.send(req1, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp1.statusCode())
            val images1 = imageRepository.getImagesForReferenceItem("item-colnect-1234").first()
            assertEquals(1, images1.size)
            val firstImageId = images1[0].id

            // 2. Second upload with replacement bytes
            val replacementBytes = byteArrayOf(9, 9, 9, 9)
            val b64Second = Base64.getEncoder().encodeToString(replacementBytes)
            val secondPayload =
                """
                {
                    "imageBase64": "$b64Second",
                    "filename": "colnect-1234.jpg"
                }
                """.trimIndent()
            val req2 =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(secondPayload))
                    .build()
            val resp2 = client.send(req2, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp2.statusCode())
            assertTrue(resp2.body().contains("Image replaced successfully"))

            // Verify the image was updated in place, not duplicated
            val images2 = imageRepository.getImagesForReferenceItem("item-colnect-1234").first()
            assertEquals(1, images2.size)
            assertEquals(firstImageId, images2[0].id)

            val updatedBlob = imageRepository.getImageBlob(firstImageId)
            assertNotNull(updatedBlob)
            assertEquals(4, updatedBlob.size)
            assertEquals(9.toByte(), updatedBlob[0])
        }

    @Test
    fun testClipImageAddsBackVariantImageAlongsideFront() =
        runBlocking {
            activeItemTracker.clearActiveItem()
            val frontBytes = byteArrayOf(1, 1, 1)
            val b64Front = Base64.getEncoder().encodeToString(frontBytes)

            // Upload Front
            val frontPayload =
                """
                {
                    "imageBase64": "$b64Front",
                    "filename": "colnect-1234-front.jpg"
                }
                """.trimIndent()
            val req1 =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(frontPayload))
                    .build()
            assertEquals(200, client.send(req1, HttpResponse.BodyHandlers.ofString()).statusCode())

            // Upload Back
            val backBytes = byteArrayOf(2, 2, 2)
            val b64Back = Base64.getEncoder().encodeToString(backBytes)
            val backPayload =
                """
                {
                    "imageBase64": "$b64Back",
                    "filename": "colnect-1234-back.jpg"
                }
                """.trimIndent()
            val req2 =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(backPayload))
                    .build()
            assertEquals(200, client.send(req2, HttpResponse.BodyHandlers.ofString()).statusCode())

            val images = imageRepository.getImagesForReferenceItem("item-colnect-1234").first()
            assertEquals(2, images.size)

            val frontImg = images.find { it.originalFilename?.contains("front") == true }
            val backImg = images.find { it.originalFilename?.contains("back") == true }
            assertNotNull(frontImg)
            assertNotNull(backImg)
            assertEquals(1L, frontImg.isPrimary)
            assertEquals(0L, frontImg.isAltImage)
            assertEquals(0L, backImg.isPrimary)
            assertEquals(1L, backImg.isAltImage)
        }

    @Test
    fun testClipImageResolvesItemWhenTargetItemIdIsSourceRef() =
        runBlocking {
            activeItemTracker.clearActiveItem()
            val dummyBytes = byteArrayOf(7, 7, 7)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)
            val jsonPayload =
                """
                {
                    "imageBase64": "$base64Data",
                    "filename": "custom_photo.jpg",
                    "targetItemId": "colnect-1234"
                }
                """.trimIndent()

            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, response.statusCode())
            assertTrue(response.body().contains("\"success\":true"))
            assertTrue(response.body().contains("item-colnect-1234"))
            assertEquals("item-colnect-1234", clippedItemId)
        }

    @Test
    fun testClipImageSanitizesGenericCaption() =
        runBlocking {
            activeItemTracker.setActiveItem(
                ActiveItemInfo(
                    id = "stamp-caption-test",
                    title = "GB214 Penny Black",
                    categoryId = "stamps",
                ),
            )
            val dummyBytes = byteArrayOf(1, 2, 3)
            val base64Data = Base64.getEncoder().encodeToString(dummyBytes)

            // 1. Ingest with generic Colnect caption
            val colnectPayload =
                """
                {
                    "imageBase64": "$base64Data",
                    "filename": "colnect-1548.jpg",
                    "caption": "Colnect item 1548"
                }
                """.trimIndent()

            val req1 =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(colnectPayload))
                    .build()
            val resp1 = client.send(req1, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp1.statusCode())

            val images1 = imageRepository.getImagesForReferenceItem("stamp-caption-test").first()
            assertEquals(1, images1.size)
            assertNull(images1[0].caption, "Colnect item caption should be sanitized to null")

            // 2. Ingest with meaningful custom caption (replace: false to append)
            val customPayload =
                """
                {
                    "imageBase64": "$base64Data",
                    "filename": "detail.jpg",
                    "caption": "Plate 1b Specimen",
                    "replace": false
                }
                """.trimIndent()

            val req2 =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(customPayload))
                    .build()
            val resp2 = client.send(req2, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp2.statusCode())

            val images2 = imageRepository.getImagesForReferenceItem("stamp-caption-test").first()
            assertEquals(2, images2.size)
            val customImg = images2.find { it.originalFilename == "detail.jpg" }
            assertNotNull(customImg)
            assertEquals("Plate 1b Specimen", customImg.caption)
        }

    @Test
    fun testSyncInfoReturnsServerMetadata() {
        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "test_collection.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = 1048576L

                override fun createSnapshot(databaseName: String?): java.io.File? = null
            }

        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider = fakeSyncProvider,
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/info"))
                    .GET()
                    .build()
            val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp.statusCode())
            assertTrue(resp.body().contains("\"status\":\"READY\""))
            assertTrue(resp.body().contains("\"activeDatabase\":\"test_collection.db\""))
            assertTrue(resp.body().contains("\"databaseSizeBytes\":1048576"))
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncInfoValidatesPairingTokenWhenActive() {
        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "stamps.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = 2048L

                override fun createSnapshot(databaseName: String?): java.io.File? = null
            }

        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider = fakeSyncProvider,
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            val token = testServer.generateSyncToken(300)

            // 1. Missing token when tokens exist should fail with 401
            val reqMissing =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/info"))
                    .GET()
                    .build()
            val respMissing = client.send(reqMissing, HttpResponse.BodyHandlers.ofString())
            assertEquals(401, respMissing.statusCode())

            // 2. Invalid token should fail with 401
            val reqInvalid =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/info?token=bogus_token"))
                    .GET()
                    .build()
            val respInvalid = client.send(reqInvalid, HttpResponse.BodyHandlers.ofString())
            assertEquals(401, respInvalid.statusCode())

            // 3. Valid token should succeed
            val reqValid =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/info?token=$token"))
                    .GET()
                    .build()
            val respValid = client.send(reqValid, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, respValid.statusCode())
            assertTrue(respValid.body().contains("\"activeDatabase\":\"stamps.db\""))
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncDownloadStreamsSnapshotAndSha256Header() {
        val payloadBytes = "SQLite format 3\u0000binary-test-database-content".toByteArray(Charsets.UTF_8)
        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "snapshot.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = payloadBytes.size.toLong()

                override fun createSnapshot(databaseName: String?): java.io.File {
                    val f = java.io.File.createTempFile("test_snapshot_", ".db")
                    f.writeBytes(payloadBytes)
                    return f
                }
            }

        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider = fakeSyncProvider,
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            val token = testServer.generateSyncToken(300)

            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/download?token=$token"))
                    .GET()
                    .build()
            val resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray())
            assertEquals(200, resp.statusCode())
            assertEquals("application/x-sqlite3", resp.headers().firstValue("Content-Type").orElse(""))

            val shaHeader = resp.headers().firstValue("X-Omnix-Database-Hash").orElse("")
            assertTrue(shaHeader.isNotEmpty(), "X-Omnix-Database-Hash header must be present")

            val downloadedBytes = resp.body()
            assertEquals(payloadBytes.size, downloadedBytes.size)

            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val computedHash = digest.digest(downloadedBytes).joinToString("") { "%02x".format(it) }
            assertEquals(computedHash, shaHeader)
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncPersistentKeyAuthentication() {
        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "persistent.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = 100L

                override fun createSnapshot(databaseName: String?): java.io.File {
                    val f = java.io.File.createTempFile("test_snapshot_", ".db")
                    f.writeBytes("SQLite format 3\u0000dummy".toByteArray())
                    return f
                }
            }

        val inMemorySettings = com.russhwolf.settings.MapSettings()
        val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(inMemorySettings)
        settingsRepo.updateSyncMobileKey("SAVED-KEY-123")

        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider = fakeSyncProvider,
                settingsRepository = settingsRepo,
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            // Persistent key should authenticate successfully without generating a dynamic token
            val reqValid =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/info?token=SAVED-KEY-123"))
                    .GET()
                    .build()
            val respValid = client.send(reqValid, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, respValid.statusCode())
            assertTrue(respValid.body().contains("\"activeDatabase\":\"persistent.db\""))

            // Wrong key should fail with 401
            val reqWrong =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/info?token=WRONG-KEY"))
                    .GET()
                    .build()
            val respWrong = client.send(reqWrong, HttpResponse.BodyHandlers.ofString())
            assertEquals(401, respWrong.statusCode())
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncMergeDeltasSuccess() {
        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "test.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = 100L

                override fun createSnapshot(databaseName: String?): java.io.File? = null

                override fun mergeDeltas(
                    payload: org.edranor.omnix.feature.sync.domain.SyncDeltaPayload,
                ): org.edranor.omnix.feature.sync.domain.SyncDeltaResponse {
                    return org.edranor.omnix.feature.sync.domain.SyncDeltaResponse(
                        success = true,
                        mergedRecords = payload.inventoryAdditions.size,
                        message = "Merged successfully",
                    )
                }
            }

        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider = fakeSyncProvider,
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            val token = testServer.generateSyncToken(300)
            val jsonBody =
                """
                {
                    "token": "$token",
                    "deviceId": "iPad-Pro",
                    "inventoryAdditions": [
                        {
                            "id": "inv_1",
                            "status": "OWNED",
                            "acquiredFrom": "Fair"
                        }
                    ]
                }
                """.trimIndent()

            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/merge-deltas"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build()

            val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp.statusCode())
            assertTrue(resp.body().contains("\"success\":true"))
            assertTrue(resp.body().contains("\"mergedRecords\":1"))
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncMergeDeltasUnauthorizedWhenTokenInvalid() {
        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider =
                    object : DatabaseSyncProvider {
                        override fun getActiveDatabaseName(): String = "test.db"

                        override fun getDatabaseSizeBytes(databaseName: String?): Long = 100L

                        override fun createSnapshot(databaseName: String?): java.io.File? = null
                    },
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            // Activate token auth
            testServer.generateSyncToken(300)

            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/merge-deltas"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("""{"token":"INVALID_TOKEN"}"""))
                    .build()

            val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
            assertEquals(401, resp.statusCode())
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncMergeDeltasMethodNotAllowedOnGet() {
        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/merge-deltas"))
                    .GET()
                    .build()

            val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
            assertEquals(405, resp.statusCode())
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testSyncMergeDeltasInvalidJsonReturns400() {
        val testServer =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepository,
                databaseSyncProvider =
                    object : DatabaseSyncProvider {
                        override fun getActiveDatabaseName(): String = "test.db"

                        override fun getDatabaseSizeBytes(databaseName: String?): Long = 100L

                        override fun createSnapshot(databaseName: String?): java.io.File? = null
                    },
            )
        assertTrue(testServer.start(0))
        val testPort = testServer.boundPort.value

        try {
            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$testPort/api/sync/merge-deltas"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{malformed json!!}"))
                    .build()

            val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
            assertEquals(400, resp.statusCode())
        } finally {
            testServer.stop()
        }
    }

    @Test
    fun testStatusEndpointPrioritizesEzEntrySpecimenReceiverOverActiveItem() {
        activeItemTracker.setActiveItem(ActiveItemInfo(id = "cat-item-1", title = "Old Item"))
        activeItemTracker.setSpecimenPhotoReceiver { _, _ -> }

        val req =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/status"))
                .GET()
                .build()

        val respWhileBound = client.send(req, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, respWhileBound.statusCode())
        assertTrue(respWhileBound.body().contains("__ezentry__"))
        assertTrue(respWhileBound.body().contains("Omnix EZEntry Specimen"))

        activeItemTracker.setSpecimenPhotoReceiver(null)
        val respAfterUnbind = client.send(req, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, respAfterUnbind.statusCode())
        assertTrue(respAfterUnbind.body().contains("cat-item-1"))
    }

    @Test
    fun testClipImageToCatalogPageTargetDeliversToSpecimenReceiver() {
        var deliveredBytes: ByteArray? = null
        var deliveredFilename: String? = null
        activeItemTracker.setSpecimenPhotoReceiver { bytes, filename ->
            deliveredBytes = bytes
            deliveredFilename = filename
        }

        // Minimal 1x1 PNG encoded as base64
        val pngBase64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
        val payload =
            """{"targetItemId":"__catalog_page__","imageBase64":"$pngBase64","filename":"sg-page-12.png"}"""

        val req =
            HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build()

        val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
        assertEquals(200, resp.statusCode())
        assertTrue(resp.body().contains("__catalog_page__"))
        assertTrue(resp.body().contains("Catalog Page Scan"))
        assertEquals("sg-page-12.png", deliveredFilename)
        assertTrue((deliveredBytes?.size ?: 0) > 0)

        // When no receiver is bound, special target returns 409 instead of saving to a bogus itemId
        activeItemTracker.setSpecimenPhotoReceiver(null)
        val respUnbound = client.send(req, HttpResponse.BodyHandlers.ofString())
        assertEquals(409, respUnbound.statusCode())
    }

    @Test
    fun testOpenItemByInventoryIdAndSkuEmitsEventAndFocusesWindow() =
        runBlocking {
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database)
            inventoryRepo.insertInventoryItem(
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv-storefront-42",
                    referenceItemId = "item-colnect-1234",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                ),
            )

            var focusedCount = 0
            val receivedEvents = mutableListOf<org.edranor.omnix.core.eventbus.OpenItemEvent>()
            val collectorJob =
                launch(kotlinx.coroutines.Dispatchers.Unconfined) {
                    appEventBus.openItemEvents.collect { receivedEvents.add(it) }
                }

            val openServer =
                JvmEmbeddedApiServer(
                    activeItemTracker = activeItemTracker,
                    imageRepository = imageRepository,
                    appEventBus = appEventBus,
                    referenceItemsRepository = referenceItemsRepository,
                    inventoryRepository = inventoryRepo,
                    storefrontSkuResolver = { sku -> if (sku == "COIN-10042") "inv-storefront-42" else null },
                    onBringToFront = { focusedCount++ },
                )
            assertTrue(openServer.start(0))
            val openPort = openServer.boundPort.value

            try {
                // 1. Open by inventoryItemId
                val reqById =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$openPort/api/open-item"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""{"inventoryItemId":"inv-storefront-42","edit":true}"""))
                        .build()
                val respById = client.send(reqById, HttpResponse.BodyHandlers.ofString())
                assertEquals(200, respById.statusCode())
                assertTrue(respById.body().contains("inv-storefront-42"))
                assertTrue(respById.body().contains("item-colnect-1234"))
                assertEquals(1, focusedCount)
                assertEquals(1, receivedEvents.size)
                assertEquals("inv-storefront-42", receivedEvents[0].inventoryItemId)
                assertEquals("item-colnect-1234", receivedEvents[0].referenceItemId)
                assertTrue(receivedEvents[0].openEditDialog)

                // 2. Open by SKU fallback
                val reqBySku =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$openPort/api/open-item"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""{"sku":"COIN-10042","edit":false}"""))
                        .build()
                val respBySku = client.send(reqBySku, HttpResponse.BodyHandlers.ofString())
                assertEquals(200, respBySku.statusCode())
                assertEquals(2, focusedCount)
                assertEquals(2, receivedEvents.size)
                assertEquals("inv-storefront-42", receivedEvents[1].inventoryItemId)
                assertEquals(false, receivedEvents[1].openEditDialog)

                // 3. Open by referenceItemId directly
                val reqByRef =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$openPort/api/open-item"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""{"referenceItemId":"item-colnect-1234"}"""))
                        .build()
                val respByRef = client.send(reqByRef, HttpResponse.BodyHandlers.ofString())
                assertEquals(200, respByRef.statusCode())
                assertEquals(3, focusedCount)
                assertEquals(3, receivedEvents.size)
                assertNull(receivedEvents[2].inventoryItemId)
                assertEquals("item-colnect-1234", receivedEvents[2].referenceItemId)

                // 4. Not found returns 404
                val reqMissing =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$openPort/api/open-item"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""{"inventoryItemId":"does-not-exist"}"""))
                        .build()
                val respMissing = client.send(reqMissing, HttpResponse.BodyHandlers.ofString())
                assertEquals(404, respMissing.statusCode())
                assertEquals(3, focusedCount)

                // 5. Missing identifiers returns 400
                val reqEmpty =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$openPort/api/open-item"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""{}"""))
                        .build()
                val respEmpty = client.send(reqEmpty, HttpResponse.BodyHandlers.ofString())
                assertEquals(400, respEmpty.statusCode())

                // 6. Arbitrary web Origin header is rejected with 403
                val reqWebOrigin =
                    HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:$openPort/api/open-item"))
                        .header("Content-Type", "application/json")
                        .header("Origin", "https://untrusted.example")
                        .POST(HttpRequest.BodyPublishers.ofString("""{"inventoryItemId":"inv-storefront-42"}"""))
                        .build()
                val respWebOrigin = client.send(reqWebOrigin, HttpResponse.BodyHandlers.ofString())
                assertEquals(403, respWebOrigin.statusCode())
                assertEquals(3, focusedCount)
            } finally {
                collectorJob.cancel()
                openServer.stop()
            }
        }

    @Test
    fun testClipImageAppliesToAllHashSuffixedVariantsAndPrioritizesActiveVariant() =
        runBlocking {
            database.collectiblesQueries.insertCategory("CAT-COINS", "coins", "Coins", "[]", "[]", null)
            val variants =
                listOf(
                    Triple("item-sovereign-1957", "1 Sovereign (Elizabeth II) 1957", "21245_1111aaaa"),
                    Triple("item-sovereign-1957-proof", "1 Sovereign (Elizabeth II) 1957 Proof", "21245_85732013"),
                    Triple("item-sovereign-1958", "1 Sovereign (Elizabeth II) 1958", "21245_deadbeef"),
                )
            variants.forEach { (id, title, sourceRef) ->
                database.collectiblesQueries.insertReferenceItem(
                    id = id,
                    category_id = "CAT-COINS",
                    country_id = null,
                    title = title,
                    issue_year = null,
                    issue_date = null,
                    issue_date_num = null,
                    face_value = null,
                    face_value_num = null,
                    denomination_id = null,
                    data_source_id = "DS-COLNECT",
                    data_source_item_id = sourceRef,
                    details = "{}",
                )
            }

            // Simulate viewing the second variant (not the first row in DB order)
            activeItemTracker.setActiveItem(
                ActiveItemInfo(
                    id = "item-sovereign-1957-proof",
                    title = "1 Sovereign (Elizabeth II) 1957 Proof",
                    catalogCode = "GB-000286",
                    categoryId = "CAT-COINS",
                ),
            )

            val frontB64 = Base64.getEncoder().encodeToString(byteArrayOf(10, 20, 30))
            val frontPayload =
                """
                {
                    "imageBase64": "$frontB64",
                    "filename": "colnect-21245-front.jpg"
                }
                """.trimIndent()
            val frontReq =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(frontPayload))
                    .build()
            val frontResp = client.send(frontReq, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, frontResp.statusCode())
            assertTrue(frontResp.body().contains("\"success\":true"))
            assertTrue(frontResp.body().contains("\"itemId\":\"item-sovereign-1957-proof\""))
            assertTrue(frontResp.body().contains("3 matching items"))

            // Also clip the back image
            val backB64 = Base64.getEncoder().encodeToString(byteArrayOf(40, 50, 60))
            val backPayload =
                """
                {
                    "imageBase64": "$backB64",
                    "filename": "colnect-21245-back.jpg"
                }
                """.trimIndent()
            val backReq =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(backPayload))
                    .build()
            val backResp = client.send(backReq, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, backResp.statusCode())

            // Verify EVERY variant received both front (primary) and back (alt) images
            variants.forEach { (id, _, _) ->
                val imgs = imageRepository.getImagesForReferenceItem(id).first()
                assertEquals(2, imgs.size, "Variant $id should have both front and back images")
                val frontImg = imgs.find { it.originalFilename == "colnect-21245-front.jpg" }
                val backImg = imgs.find { it.originalFilename == "colnect-21245-back.jpg" }
                assertNotNull(frontImg, "Variant $id missing front image")
                assertNotNull(backImg, "Variant $id missing back image")
                assertEquals(1L, frontImg.isPrimary)
                assertEquals(0L, frontImg.isAltImage)
                assertEquals(0L, backImg.isPrimary)
                assertEquals(1L, backImg.isAltImage)
            }
        }

    @Test
    fun testClipImageWithTargetItemIdSourceRefAppliesToAllHashSuffixedVariants() =
        runBlocking {
            database.collectiblesQueries.insertCategory("CAT-COINS-2", "coins", "Coins", "[]", "[]", null)
            val variantIds = listOf("coin-v1", "coin-v2")
            database.collectiblesQueries.insertReferenceItem(
                id = "coin-v1",
                category_id = "CAT-COINS-2",
                country_id = null,
                title = "Coin Variant 1",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = "DS-COLNECT",
                data_source_item_id = "99887_a1b2c3d4",
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "coin-v2",
                category_id = "CAT-COINS-2",
                country_id = null,
                title = "Coin Variant 2",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = "DS-COLNECT",
                data_source_item_id = "99887_e5f60718",
                details = "{}",
            )

            activeItemTracker.clearActiveItem()
            val b64 = Base64.getEncoder().encodeToString(byteArrayOf(7, 8, 9))
            val payload =
                """
                {
                    "imageBase64": "$b64",
                    "filename": "clipped.jpg",
                    "targetItemId": "colnect-99887"
                }
                """.trimIndent()
            val req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build()
            val resp = client.send(req, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, resp.statusCode())
            assertTrue(resp.body().contains("2 matching items"))

            variantIds.forEach { id ->
                val imgs = imageRepository.getImagesForReferenceItem(id).first()
                assertEquals(1, imgs.size, "Variant $id should receive clipped image")
                assertEquals("clipped.jpg", imgs[0].originalFilename)
            }
        }

    @Test
    fun testActiveItemQueueStepNextPrevAndSkipWithImages() =
        runBlocking {
            database.collectiblesQueries.insertCategory("CAT-STAMPS-Q", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "q-1",
                category_id = "CAT-STAMPS-Q",
                country_id = null,
                title = "Stamp 1",
                issue_year = 1950,
                issue_date = null,
                issue_date_num = null,
                face_value = "1d",
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Link":"https://colnect.com/en/stamps/stamp/1001"}""",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "q-2",
                category_id = "CAT-STAMPS-Q",
                country_id = null,
                title = "Stamp 2 With Image",
                issue_year = 1951,
                issue_date = null,
                issue_date_num = null,
                face_value = "2d",
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Link":"https://colnect.com/en/stamps/stamp/1002"}""",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "q-3",
                category_id = "CAT-STAMPS-Q",
                country_id = null,
                title = "Stamp 3 No Link",
                issue_year = 1952,
                issue_date = null,
                issue_date_num = null,
                face_value = "3d",
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "q-4",
                category_id = "CAT-STAMPS-Q",
                country_id = null,
                title = "Stamp 4 Missing Image",
                issue_year = 1953,
                issue_date = null,
                issue_date_num = null,
                face_value = "4d",
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Link":"https://colnect.com/en/stamps/stamp/1004"}""",
            )

            // Attach an image to q-2 via /api/clip-image so skipWithImages=true skips it
            val b64 = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3))
            val clipQ2Req =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/clip-image"))
                    .header("Content-Type", "application/json")
                    .POST(
                        HttpRequest.BodyPublishers.ofString(
                            """{"imageBase64":"$b64","filename":"q2.jpg","targetItemId":"q-2"}""",
                        ),
                    )
                    .build()
            assertEquals(200, client.send(clipQ2Req, HttpResponse.BodyHandlers.ofString()).statusCode())

            activeItemTracker.setClipQueue(listOf("q-1", "q-2", "q-3", "q-4"), "q-1")
            activeItemTracker.setActiveItem(
                ActiveItemInfo(
                    id = "q-1",
                    title = "Stamp 1",
                    externalUrl = "https://colnect.com/en/stamps/stamp/1001",
                    hasImage = false,
                ),
            )

            // 1. /api/status reports queue metadata
            val statusReq = HttpRequest.newBuilder().uri(URI.create("http://127.0.0.1:$port/api/status")).GET().build()
            val statusResp = client.send(statusReq, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, statusResp.statusCode())
            assertTrue(statusResp.body().contains("\"queuePosition\":1"))
            assertTrue(statusResp.body().contains("\"queueTotal\":4"))
            assertTrue(statusResp.body().contains("\"hasNext\":true"))

            // 2. /api/active-item/next with skipWithImages=true skips q-2 (has image) and q-3 (no link) -> lands on q-4
            val nextReq =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/active-item/next"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("""{"skipWithImages":true}"""))
                    .build()
            val nextResp = client.send(nextReq, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, nextResp.statusCode())
            assertTrue(nextResp.body().contains("\"id\":\"q-4\""))
            assertTrue(nextResp.body().contains("https://colnect.com/en/stamps/stamp/1004"))
            assertTrue(nextResp.body().contains("\"skippedCount\":2"))
            assertEquals("q-4", activeItemTracker.activeItem.value?.id)

            // 3. Stepping next again reports endOfQueue=true
            val endResp = client.send(nextReq, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, endResp.statusCode())
            assertTrue(endResp.body().contains("\"endOfQueue\":true"))

            // 4. Stepping prev with skipWithImages=false skips q-3 (no link) -> lands on q-2
            val prevReq =
                HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:$port/api/active-item/prev"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("""{"skipWithImages":false}"""))
                    .build()
            val prevResp = client.send(prevReq, HttpResponse.BodyHandlers.ofString())
            assertEquals(200, prevResp.statusCode())
            assertTrue(prevResp.body().contains("\"id\":\"q-2\""))
            assertEquals("q-2", activeItemTracker.activeItem.value?.id)
        }
}

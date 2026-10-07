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
import kotlin.test.assertTrue

class JvmEmbeddedApiServerTest {
    private lateinit var database: OmnixDatabase
    private lateinit var imageRepository: ImageRepository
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
}

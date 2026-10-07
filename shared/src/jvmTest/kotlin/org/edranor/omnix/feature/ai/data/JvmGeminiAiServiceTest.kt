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

package org.edranor.omnix.feature.ai.data

import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class JvmGeminiAiServiceTest {
    private val service = JvmGeminiAiService()

    private fun createTestImageBytes(
        width: Int,
        height: Int,
    ): ByteArray {
        val img = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = Color.RED
        g.fillRect(0, 0, width, height)
        g.dispose()

        val baos = ByteArrayOutputStream()
        ImageIO.write(img, "jpg", baos)
        return baos.toByteArray()
    }

    @Test
    fun testPreScaleImageNormalizesOversizedImages() {
        // Create 1600x1200 image
        val largeImageBytes = createTestImageBytes(1600, 1200)
        val scaledBytes = service.preScaleImage(largeImageBytes)

        val scaledImg = ImageIO.read(scaledBytes.inputStream())
        assertNotNull(scaledImg)
        assertTrue(scaledImg.width <= 800)
        assertTrue(scaledImg.height <= 800)
        assertEquals(800, scaledImg.width)
        assertEquals(600, scaledImg.height)
    }

    @Test
    fun testPreScaleImagePreservesSmallImages() {
        // Create 400x300 image
        val smallImageBytes = createTestImageBytes(400, 300)
        val scaledBytes = service.preScaleImage(smallImageBytes)

        val scaledImg = ImageIO.read(scaledBytes.inputStream())
        assertNotNull(scaledImg)
        assertEquals(400, scaledImg.width)
        assertEquals(300, scaledImg.height)
    }

    @Test
    fun testParseGeminiApiResponseValidJson() {
        val geminiResponse =
            """
            {
                "candidates": [
                    {
                        "content": {
                            "parts": [
                                {
                                    "text": "{\n  \"country\": \"United Kingdom\",\n  \"year\": \"1840\",\n  \"denomination\": \"1d\",\n  \"color\": \"Black\",\n  \"series\": \"Penny Black\",\n  \"catalog_number\": \"SG 1\",\n  \"confidence\": \"high\",\n  \"notes\": \"First adhesive postage stamp\"\n}"
                                }
                            ]
                        }
                    }
                ]
            }
            """.trimIndent()

        val parsed = service.parseGeminiApiResponse(geminiResponse)
        assertNotNull(parsed)
        assertEquals("United Kingdom", parsed.country)
        assertEquals("1840", parsed.year)
        assertEquals("1d", parsed.denomination)
        assertEquals("Black", parsed.color)
        assertEquals("Penny Black", parsed.series)
        assertEquals("SG 1", parsed.catalogNumber)
        assertEquals("high", parsed.confidence)
        assertEquals("First adhesive postage stamp", parsed.notes)
    }

    @Test
    fun testParseGeminiApiResponseWithMarkdownFences() {
        val geminiResponse =
            """
            {
                "candidates": [
                    {
                        "content": {
                            "parts": [
                                {
                                    "text": "```json\n{\n  \"country\": \"Germany\",\n  \"year\": \"1923\",\n  \"denomination\": \"50 Mrd\",\n  \"catalog_number\": \"Mi 330\"\n}\n```"
                                }
                            ]
                        }
                    }
                ]
            }
            """.trimIndent()

        val parsed = service.parseGeminiApiResponse(geminiResponse)
        assertNotNull(parsed)
        assertEquals("Germany", parsed.country)
        assertEquals("1923", parsed.year)
        assertEquals("50 Mrd", parsed.denomination)
        assertEquals("Mi 330", parsed.catalogNumber)
    }

    @Test
    fun testParseGeminiApiResponseWithAlternateFieldNames() {
        val geminiResponse =
            """
            {
                "candidates": [
                    {
                        "content": {
                            "parts": [
                                {
                                    "text": "{\n  \"country_name\": \"France\",\n  \"issue_year\": \"1849\",\n  \"face_value\": \"20c\",\n  \"sg_number\": \"SG 3\"\n}"
                                }
                            ]
                        }
                    }
                ]
            }
            """.trimIndent()

        val parsed = service.parseGeminiApiResponse(geminiResponse)
        assertNotNull(parsed)
        assertEquals("France", parsed.country)
        assertEquals("1849", parsed.year)
        assertEquals("20c", parsed.denomination)
        assertEquals("SG 3", parsed.catalogNumber)
    }

    @Test
    fun testIdentifyStampEmptyApiKeyFails() =
        runBlocking {
            val bytes = createTestImageBytes(100, 100)
            val result = service.identifyStamp(bytes, "")
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("API key is required") == true)
        }

    @Test
    fun testIdentifyStampFromBase64DecodesCorrectly() =
        runBlocking {
            val rawBytes = createTestImageBytes(200, 200)
            val base64DataUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(rawBytes)

            // Will fail due to invalid API key against mock/empty, but tests decoding pipeline
            val result = service.identifyStampFromBase64(base64DataUri, "")
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("API key is required") == true)
        }

    @Test
    fun testExtractErrorMessageFromGeminiErrorJson() {
        val geminiErrorJson =
            """
            {
              "error": {
                "code": 400,
                "message": "API key not valid. Please pass a valid API key.",
                "status": "INVALID_ARGUMENT"
              }
            }
            """.trimIndent()
        val extracted = service.extractErrorMessage(geminiErrorJson)
        assertEquals("API key not valid. Please pass a valid API key.", extracted)
    }

    @Test
    fun testExtractErrorMessageFromRawMultiLineText() {
        val rawError = "Error header:\nLine 1\r\nLine 2\twith tabs"
        val extracted = service.extractErrorMessage(rawError)
        assertEquals("Error header: Line 1 Line 2 with tabs", extracted)
    }

    @Test
    fun testExtractErrorMessageEmpty() {
        val extracted = service.extractErrorMessage("")
        assertEquals("Unknown error", extracted)
    }
}

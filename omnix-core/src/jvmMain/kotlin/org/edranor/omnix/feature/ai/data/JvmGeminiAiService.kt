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

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.domain.tools.AiIdentificationData
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.feature.ai.domain.GeminiAiService
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Base64
import javax.imageio.ImageIO

/**
 * JVM implementation of [GeminiAiService] using the standard Java 11+ HTTP client.
 *
 * @property httpClient HTTP client used to execute requests against Google's Gemini Vision API.
 * @property json JSON serializer configured for lenient decoding.
 * @property dispatcher Coroutine dispatcher for background network and image processing.
 */
class JvmGeminiAiService(
    private val httpClient: HttpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build(),
    private val json: Json = AppJson,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : GeminiAiService {
    override suspend fun identifyStamp(
        imageBytes: ByteArray,
        apiKey: String,
        itemContext: ReferenceItemModel?,
    ): Result<AiIdentificationData> = identifyWithPrompt(imageBytes, apiKey, itemContext, promptOverride = null)

    /**
     * Identifies a collectible using Gemini Vision with an optional pre-built category-aware [promptOverride].
     */
    internal suspend fun identifyWithPrompt(
        imageBytes: ByteArray,
        apiKey: String,
        itemContext: ReferenceItemModel? = null,
        promptOverride: String? = null,
    ): Result<AiIdentificationData> =
        withContext(dispatcher) {
            val key = apiKey.trim()
            if (key.isBlank()) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "Google Gemini API key is required. Please configure it in Settings -> APIs.",
                    ),
                )
            }
            if (imageBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Empty image provided."))
            }

            try {
                val normalizedBytes = preScaleImageIfLarge(imageBytes)
                val base64Data = Base64.getEncoder().encodeToString(normalizedBytes)
                executeGeminiRequest(base64Data, key, itemContext, promptOverride)
            } catch (e: Exception) {
                OmnixLogger.e("JvmGeminiAiService", "Stamp identification failed: ${e.message}", e)
                Result.failure(e)
            }
        }

    override suspend fun identifyStampFromBase64(
        base64Data: String,
        apiKey: String,
        itemContext: ReferenceItemModel?,
    ): Result<AiIdentificationData> =
        withContext(dispatcher) {
            val cleanBase64 =
                if (base64Data.startsWith("data:image")) {
                    base64Data.substringAfter(",")
                } else {
                    base64Data
                }.trim()

            val rawBytes =
                try {
                    Base64.getDecoder().decode(cleanBase64)
                } catch (e: Exception) {
                    return@withContext Result.failure(IllegalArgumentException("Invalid base64 image data: ${e.message}"))
                }

            identifyStamp(rawBytes, apiKey, itemContext)
        }

    private fun executeGeminiRequest(
        base64Jpeg: String,
        apiKey: String,
        itemContext: ReferenceItemModel?,
        promptOverride: String? = null,
    ): Result<AiIdentificationData> {
        val promptText = promptOverride?.takeIf { it.isNotBlank() } ?: buildPromptText(itemContext)
        val payload =
            GeminiRequestPayload(
                contents =
                    listOf(
                        GeminiContent(
                            parts =
                                listOf(
                                    GeminiPart(text = promptText),
                                    GeminiPart(
                                        inline_data =
                                            GeminiInlineData(
                                                mime_type = "image/jpeg",
                                                data = base64Jpeg,
                                            ),
                                    ),
                                ),
                        ),
                    ),
                generationConfig = GeminiGenerationConfig(temperature = 0.1f, maxOutputTokens = 1000),
            )
        val requestJson = json.encodeToString(GeminiRequestPayload.serializer(), payload)

        val models =
            listOf(
                "gemini-3.5-flash-lite",
                "gemini-flash-lite-latest",
                "gemini-3.1-flash-lite",
                "gemini-flash-latest",
                "gemini-3.5-flash",
                "gemini-3.8-flash",
            )
        var lastError = "No candidate models responded."

        for (model in models) {
            val endpoint =
                URI.create("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
            val request =
                HttpRequest.newBuilder(endpoint)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build()

            val response =
                try {
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString())
                } catch (e: Exception) {
                    lastError = "Network error connecting to Gemini API ($model): ${e.message}"
                    continue
                }

            if (response.statusCode() != 200) {
                val errorBody = response.body() ?: ""
                val cleanErrorMsg = extractErrorMessage(errorBody)
                lastError = "HTTP ${response.statusCode()}: $cleanErrorMsg"
                continue
            }

            val body = response.body()
            return try {
                Result.success(parseGeminiApiResponse(body))
            } catch (e: Exception) {
                lastError = "Failed to parse response: ${e.message}"
                continue
            }
        }

        return Result.failure(IllegalStateException(lastError))
    }

    /** Scales down large images before sending them to the Gemini API. */
    internal fun preScaleImage(imageBytes: ByteArray): ByteArray = preScaleImageIfLarge(imageBytes)

    /** Extracts a concise error message from a raw Gemini HTTP error body. */
    internal fun extractErrorMessage(body: String): String {
        if (body.isBlank()) return "Unknown error"
        return try {
            val messageMatch = Regex(""""message"\s*:\s*"([^"\\]*(?:\\.[^"\\]*)*)"""").find(body)
            if (messageMatch != null) {
                messageMatch.groupValues[1]
                    .replace("\\\"", "\"")
                    .replace("\\n", " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            } else {
                body.replace(Regex("[\\r\\n\\t]+"), " ").trim().take(300)
            }
        } catch (_: Exception) {
            body.replace(Regex("[\\r\\n\\t]+"), " ").trim().take(300)
        }
    }

    /** Parses a raw Gemini API JSON response into [AiIdentificationData]. */
    @Suppress("ThrowsCount")
    internal fun parseGeminiApiResponse(body: String): AiIdentificationData {
        val parsedResponse = json.decodeFromString(GeminiResponsePayload.serializer(), body)
        val rawText =
            parsedResponse.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.firstOrNull { it.text != null }
                ?.text
                ?.trim()
                ?: throw IllegalStateException("Empty response content received from Gemini.")

        val cleanJson = cleanMarkdownFences(rawText)
        val jsonElement =
            try {
                json.parseToJsonElement(cleanJson)
            } catch (e: Exception) {
                throw IllegalStateException("Invalid JSON in Gemini text part: ${e.message}\n$rawText")
            }

        val jsonObject =
            jsonElement as? kotlinx.serialization.json.JsonObject
                ?: throw IllegalStateException("Gemini response is not a JSON object: $cleanJson")

        fun findString(vararg keys: String): String? {
            for (k in keys) {
                val elem = jsonObject[k] ?: continue
                val str = (elem as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim()
                if (!str.isNullOrBlank()) return str
            }
            return null
        }

        return AiIdentificationData(
            country = findString("country", "country_name", "territory", "origin"),
            year = findString("year", "issue_year", "date", "issued"),
            denomination = findString("denomination", "face_value", "value"),
            series = findString("series", "issue", "set"),
            catalogNumber = findString("catalog_number", "catalog_code", "sg_number", "scott_number", "michel_number", "yvert_number"),
            color = findString("color", "colour", "shade"),
            description = findString("description", "subject", "motif"),
            notes = findString("notes", "remarks", "varieties", "watermark", "perforation"),
            confidence = findString("confidence", "certainty"),
            rawResponse = rawText,
        )
    }

    private fun buildPromptText(itemContext: ReferenceItemModel?): String {
        return buildString {
            append("You are an expert philatelist and postage stamp identification specialist. ")
            append("Analyze this stamp image thoroughly. ")
            append("Return ONLY a valid, raw JSON object (no markdown, no backticks, no code block) with exactly these fields:\n")
            append("{\n")
            append("  \"country\": \"Country or postal territory of issue (e.g. Great Britain, France)\",\n")
            append("  \"year\": \"Year of issue (e.g. 1940, 1840)\",\n")
            append("  \"denomination\": \"Face value and currency symbol/unit (e.g. 3d, 1/2d, 5c, 1s)\",\n")
            append("  \"series\": \"Name of the issue or stamp series (e.g. Stamp Centenary Issue, Wilding Issue, Machin)\",\n")
            append("  \"catalog_number\": \"Standard catalog designation(s) if known (e.g. SG 484, Scott 257, Michel 224)\",\n")
            append("  \"color\": \"Color description of the stamp (e.g. Deep violet, Pale green, Carmine)\",\n")
            append("  \"description\": \"Concise visual description of the artwork, portraits, vignettes, inscriptions, and symbols\",\n")
            append(
                "  \"notes\": \"Key philatelic notes such as watermark, perforation, designer/engraver, historical context, or varieties\",\n",
            )
            append("  \"confidence\": \"HIGH, MEDIUM, or LOW\"\n")
            append("}")

            if (itemContext != null) {
                append("\n\nContext about this catalog item from user collection/catalog:\n")
                itemContext.displayTitle.takeIf { it.isNotBlank() }?.let { append("Title: $it\n") }
                itemContext.countryName?.takeIf { it.isNotBlank() }?.let { append("Country: $it\n") }
                itemContext.catalogCode?.takeIf { it.isNotBlank() }?.let { append("Catalog Code: $it\n") }
                itemContext.issueYear?.let { append("Year: $it\n") }
                itemContext.faceValue?.takeIf { it.isNotBlank() }?.let { append("Face Value: $it\n") }
                append("Verify and enrich this identification, identifying varieties, full catalog numbers, and philatelic details.")
            }
        }
    }

    private fun preScaleImageIfLarge(imageBytes: ByteArray): ByteArray {
        val original =
            try {
                ImageIO.read(ByteArrayInputStream(imageBytes))
            } catch (_: Exception) {
                null
            } ?: return imageBytes

        val width = original.width
        val height = original.height
        val maxDim = maxOf(width, height)
        if (maxDim <= 800) {
            val baos = ByteArrayOutputStream()
            ImageIO.write(original, "jpg", baos)
            return baos.toByteArray().takeIf { it.isNotEmpty() } ?: imageBytes
        }

        val scale = 800.0 / maxDim.toDouble()
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)

        val scaledImage = original.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH)
        val bufferedScaled = BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB)
        val g = bufferedScaled.createGraphics()
        g.drawImage(scaledImage, 0, 0, null)
        g.dispose()

        val out = ByteArrayOutputStream()
        ImageIO.write(bufferedScaled, "jpg", out)
        return out.toByteArray().takeIf { it.isNotEmpty() } ?: imageBytes
    }

    companion object {
        fun cleanMarkdownFences(raw: String): String {
            var text = raw.trim()
            if (text.startsWith("```")) {
                val lines = text.lines()
                val startIdx = if (lines.first().startsWith("```")) 1 else 0
                val endIdx = if (lines.last().startsWith("```")) lines.size - 1 else lines.size
                text = lines.subList(startIdx, endIdx).joinToString("\n").trim()
            }
            return text
        }
    }
}

@Serializable
private data class GeminiRequestPayload(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart>,
)

@Serializable
private data class GeminiPart(
    val text: String? = null,
    val inline_data: GeminiInlineData? = null,
)

@Serializable
private data class GeminiInlineData(
    val mime_type: String,
    val data: String,
)

@Serializable
private data class GeminiGenerationConfig(
    val temperature: Float = 0.1f,
    val maxOutputTokens: Int = 1000,
)

@Serializable
private data class GeminiResponsePayload(
    val candidates: List<GeminiCandidate>? = null,
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null,
)

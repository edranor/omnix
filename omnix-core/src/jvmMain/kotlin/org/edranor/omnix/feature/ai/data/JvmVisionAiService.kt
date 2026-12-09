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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import org.edranor.omnix.core.domain.tools.AiIdentificationData
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.feature.ai.domain.VisionAiConfig
import org.edranor.omnix.feature.ai.domain.VisionAiProvider
import org.edranor.omnix.feature.ai.domain.VisionAiService
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Base64
import java.util.UUID

/**
 * JVM multi-provider implementation of [VisionAiService] supporting:
 * - **Google Gemini** (`generateContent`)
 * - **Local Ollama** (`POST <ollamaUrl>/api/chat`)
 * - **OpenCode Go / OpenAI-Compatible** (`POST <opencodeUrl>/chat/completions` with `x-opencode-session`)
 */
class JvmVisionAiService(
    private val httpClient: HttpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build(),
    private val json: Json = AppJson,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : VisionAiService {
    private val geminiDelegate = JvmGeminiAiService(httpClient = httpClient, json = json, dispatcher = dispatcher)

    override suspend fun identifyStamp(
        imageBytes: ByteArray,
        apiKey: String,
        itemContext: ReferenceItemModel?,
    ): Result<AiIdentificationData> = geminiDelegate.identifyStamp(imageBytes, apiKey, itemContext)

    override suspend fun identifyStampFromBase64(
        base64Data: String,
        apiKey: String,
        itemContext: ReferenceItemModel?,
    ): Result<AiIdentificationData> = geminiDelegate.identifyStampFromBase64(base64Data, apiKey, itemContext)

    override suspend fun identifyItem(
        imageBytes: ByteArray,
        config: VisionAiConfig,
        itemContext: ReferenceItemModel?,
    ): Result<AiIdentificationData> =
        withContext(dispatcher) {
            if (imageBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Empty image provided."))
            }
            val promptText = buildIdentificationPrompt(itemContext, config.categoryName)
            if (config.provider == VisionAiProvider.GEMINI) {
                return@withContext geminiDelegate.identifyWithPrompt(
                    imageBytes = imageBytes,
                    apiKey = config.apiKey.orEmpty(),
                    itemContext = itemContext,
                    promptOverride = promptText,
                )
            }
            try {
                val normalizedBytes = geminiDelegate.preScaleImage(imageBytes)
                val base64Jpeg = Base64.getEncoder().encodeToString(normalizedBytes)
                when (config.provider) {
                    VisionAiProvider.OLLAMA -> executeOllamaRequest(base64Jpeg, promptText, config)
                    VisionAiProvider.OPENCODE -> executeOpenCodeRequest(base64Jpeg, promptText, config)
                    VisionAiProvider.GEMINI ->
                        geminiDelegate.identifyWithPrompt(
                            imageBytes = imageBytes,
                            apiKey = config.apiKey.orEmpty(),
                            itemContext = itemContext,
                            promptOverride = promptText,
                        )
                }
            } catch (e: Exception) {
                OmnixLogger.e("JvmVisionAiService", "Vision identification failed (${config.provider.id}): ${e.message}", e)
                Result.failure(e)
            }
        }

    override suspend fun identifyItemFromBase64(
        base64Data: String,
        config: VisionAiConfig,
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
            identifyItem(rawBytes, config, itemContext)
        }

    private fun executeOllamaRequest(
        base64Jpeg: String,
        promptText: String,
        config: VisionAiConfig,
    ): Result<AiIdentificationData> {
        val base = config.baseUrl?.trim().orEmpty().ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }.trimEnd('/')
        val endpoint = URI.create("$base/api/chat")
        val model = config.model.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_MODEL }
        val payload =
            buildJsonObject {
                put("model", model)
                put("stream", false)
                put("format", "json")
                put("options", buildJsonObject { put("temperature", 0.1) })
                put(
                    "messages",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("role", "user")
                                put("content", promptText)
                                put("images", buildJsonArray { add(JsonPrimitive(base64Jpeg)) })
                            },
                        )
                    },
                )
            }
        val request =
            HttpRequest.newBuilder(endpoint)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in HTTP_OK_RANGE) {
            val msg = geminiDelegate.extractErrorMessage(response.body().orEmpty())
            return Result.failure(IllegalStateException("Ollama (HTTP ${response.statusCode()}): $msg"))
        }
        val rawContent = extractOllamaContent(response.body().orEmpty())
        return Result.success(parseIdentificationJson(rawContent))
    }

    private fun executeOpenCodeRequest(
        base64Jpeg: String,
        promptText: String,
        config: VisionAiConfig,
    ): Result<AiIdentificationData> {
        val apiKey = config.apiKey?.trim().orEmpty()
        if (apiKey.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("OpenCode API key is required. Please configure it in Settings -> APIs."),
            )
        }
        val base = config.baseUrl?.trim().orEmpty().ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_URL }.trimEnd('/')
        val endpointStr = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val model = config.model.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_MODEL }
        val payload =
            buildJsonObject {
                put("model", model)
                put("temperature", 0.1)
                put(
                    "messages",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("role", "user")
                                put(
                                    "content",
                                    buildJsonArray {
                                        add(
                                            buildJsonObject {
                                                put("type", "text")
                                                put("text", promptText)
                                            },
                                        )
                                        add(
                                            buildJsonObject {
                                                put("type", "image_url")
                                                put(
                                                    "image_url",
                                                    buildJsonObject {
                                                        put("url", "data:image/jpeg;base64,$base64Jpeg")
                                                    },
                                                )
                                            },
                                        )
                                    },
                                )
                            },
                        )
                    },
                )
            }
        val request =
            HttpRequest.newBuilder(URI.create(endpointStr))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer $apiKey")
                .header("x-opencode-session", "omnix-${UUID.randomUUID()}")
                .header("x-opencode-request", UUID.randomUUID().toString())
                .header("User-Agent", "Omnix/1.0")
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in HTTP_OK_RANGE) {
            val msg = geminiDelegate.extractErrorMessage(response.body().orEmpty())
            return Result.failure(IllegalStateException("OpenCode API (HTTP ${response.statusCode()}): $msg"))
        }
        val rawContent = extractOpenAiCompatibleContent(response.body().orEmpty())
        return Result.success(parseIdentificationJson(rawContent))
    }

    internal fun extractOllamaContent(responseBody: String): String {
        val root = json.parseToJsonElement(responseBody) as? JsonObject ?: error("Invalid Ollama JSON response.")
        val messageObj = root["message"] as? JsonObject
        val content =
            (messageObj?.get("content") as? JsonPrimitive)?.contentOrNull
                ?: (root["response"] as? JsonPrimitive)?.contentOrNull
        return content?.trim()?.takeIf { it.isNotEmpty() } ?: error("Ollama returned an empty response.")
    }

    internal fun extractOpenAiCompatibleContent(responseBody: String): String {
        val root = json.parseToJsonElement(responseBody) as? JsonObject ?: error("Invalid OpenCode JSON response.")
        val choices = root["choices"] as? JsonArray ?: error("OpenCode returned no choices.")
        val firstChoice = choices.firstOrNull() as? JsonObject ?: error("OpenCode returned empty choices.")
        val message = firstChoice["message"] as? JsonObject ?: error("OpenCode returned no message.")
        val contentElem = message["content"]
        val text =
            when (contentElem) {
                is JsonPrimitive -> contentElem.contentOrNull
                is JsonArray ->
                    contentElem.mapNotNull { part ->
                        ((part as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull
                    }.joinToString("\n")
                else -> null
            }
        return text?.trim()?.takeIf { it.isNotEmpty() } ?: error("OpenCode returned an empty response.")
    }

    internal fun parseIdentificationJson(rawText: String): AiIdentificationData {
        val cleanJson = JvmGeminiAiService.cleanMarkdownFences(rawText)
        val jsonObject =
            json.parseToJsonElement(cleanJson) as? JsonObject
                ?: error("AI vision response is not a JSON object: $cleanJson")

        fun findString(vararg keys: String): String? {
            for (k in keys) {
                val elem = jsonObject[k] ?: continue
                val str = (elem as? JsonPrimitive)?.contentOrNull?.trim()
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

    internal fun buildIdentificationPrompt(
        itemContext: ReferenceItemModel? = null,
        categoryName: String? = null,
    ): String {
        val effectiveCategory =
            categoryName?.trim()?.ifEmpty { null }
                ?: itemContext?.categoryName?.trim()?.ifEmpty { null }
        val lower = effectiveCategory?.lowercase().orEmpty()
        val profile =
            when {
                lower.contains("stamp") || lower.contains("cover") || lower.contains("philatel") ->
                    PromptProfile(
                        specialist = "expert philatelist and postage stamp identification specialist",
                        subject = "postage stamp or postal cover image",
                        denomExample = "3d, 1/2d, 5c, 1s",
                        catalogExample = "SG 484, Scott 257, Michel 224",
                        notesHint = "watermark, perforation, gum, overprint, designer/engraver, or varieties",
                    )
                lower.contains("coin") || lower.contains("medal") || lower.contains("token") ->
                    PromptProfile(
                        specialist = "expert numismatist and coin/medal identification specialist",
                        subject = "coin, medal, or token image",
                        denomExample = "1 Penny, 50 Cents, 1 Crown, 5 Francs",
                        catalogExample = "KM 911, Spink S.4100, Y 45",
                        notesHint = "mint mark, metal/composition, edge lettering, obverse/reverse legends, or die varieties",
                    )
                lower.contains("banknote") || lower.contains("paper money") || lower.contains("currency") ->
                    PromptProfile(
                        specialist = "expert notaphilist and banknote identification specialist",
                        subject = "banknote or paper currency image",
                        denomExample = "£5, $10, 50 Euro",
                        catalogExample = "Pick P-374, B201",
                        notesHint = "prefix/serial number, watermark, signatures, security thread, or printing date",
                    )
                !effectiveCategory.isNullOrBlank() ->
                    PromptProfile(
                        specialist = "expert collectibles identification specialist for $effectiveCategory",
                        subject = "$effectiveCategory collectible image",
                        denomExample = "face value, scale, edition number, or card number if applicable",
                        catalogExample = "standard catalog or manufacturer reference code if known",
                        notesHint = "edition, maker/publisher, markings, materials, or notable varieties",
                    )
                else ->
                    PromptProfile(
                        specialist = "expert collectibles identification specialist",
                        subject = "collectible item image (e.g. stamp, coin, banknote, card, or model)",
                        denomExample = "face value, denomination, or edition number if applicable",
                        catalogExample = "SG 484, KM 911, Pick P-374, or manufacturer reference if known",
                        notesHint = "identifying marks, mint mark, watermark, perforation, maker, or varieties",
                    )
            }

        return buildString {
            append("You are an ${profile.specialist}. ")
            append("Analyze this ${profile.subject} thoroughly. ")
            append("Return ONLY a valid, raw JSON object (no markdown, no backticks) with these fields:\n")
            append("{\n")
            append("  \"country\": \"Country, territory, or origin of issue (e.g. Great Britain, France, USA)\",\n")
            append("  \"year\": \"Year of issue or release (e.g. 1940, 1971)\",\n")
            append("  \"denomination\": \"Denomination or value (${profile.denomExample})\",\n")
            append("  \"series\": \"Name of the issue, series, or set\",\n")
            append("  \"catalog_number\": \"Standard catalog designation(s) if known (${profile.catalogExample})\",\n")
            append("  \"color\": \"Primary color or finish description\",\n")
            append("  \"description\": \"Concise visual description of artwork, portraits, legends, and inscriptions\",\n")
            append("  \"notes\": \"Key specialist notes such as ${profile.notesHint}\",\n")
            append("  \"confidence\": \"HIGH, MEDIUM, or LOW\"\n")
            append("}")
            if (itemContext != null) {
                append("\n\nCatalog context:\n")
                effectiveCategory?.let { append("Category: $it\n") }
                itemContext.displayTitle.takeIf { it.isNotBlank() }?.let { append("Title: $it\n") }
                itemContext.countryName?.takeIf { it.isNotBlank() }?.let { append("Country: $it\n") }
                itemContext.catalogCode?.takeIf { it.isNotBlank() }?.let { append("Catalog Code: $it\n") }
                itemContext.issueYear?.let { append("Year: $it\n") }
                itemContext.faceValue?.takeIf { it.isNotBlank() }?.let { append("Face Value: $it\n") }
            }
        }
    }

    private data class PromptProfile(
        val specialist: String,
        val subject: String,
        val denomExample: String,
        val catalogExample: String,
        val notesHint: String,
    )

    companion object {
        private val HTTP_OK_RANGE = 200..299
    }
}

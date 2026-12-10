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

package org.edranor.omnix.feature.valuation.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest

/**
 * Installed Ollama model metadata returned by `GET /api/tags`.
 */
data class OllamaModelInfo(
    val name: String,
    val supportsVision: Boolean,
)

/**
 * Lightweight client for querying locally installed Ollama models via `GET /api/tags`.
 */
object OllamaModelsClient {
    private const val CONNECT_TIMEOUT_MS = 2_500L
    private const val REQUEST_TIMEOUT_MS = 5_000L

    private val visionFamilyKeywords =
        setOf(
            "clip",
            "mllama",
            "llava",
            "gemma3",
            "gemma4",
            "llama4",
            "mistral3",
            "pixtral",
            "moondream",
            "minicpm",
            "internvl",
            "bakllava",
        )

    private val visionNameTokens =
        listOf(
            "llava",
            "gemma3",
            "gemma4",
            "llama4",
            "pixtral",
            "moondream",
            "minicpm-v",
            "bakllava",
            "internvl",
            "mistral-small3",
            "vision",
        )

    private val visionVlRegex = Regex("""(?:^|[^a-z])vl(?:[^a-z]|$)|[0-9]vl(?:[^a-z]|$)""")

    private val json = Json { ignoreUnknownKeys = true }

    private val client: HttpClient by lazy {
        HttpClient {
            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
                requestTimeoutMillis = REQUEST_TIMEOUT_MS
                socketTimeoutMillis = REQUEST_TIMEOUT_MS
            }
        }
    }

    /**
     * Fetches the sorted list of installed model names from `<ollamaUrl>/api/tags`.
     */
    suspend fun fetchInstalledModels(ollamaUrl: String = BaselineExtractorRequest.DEFAULT_OLLAMA_URL): Result<List<String>> =
        fetchInstalledModelInfo(ollamaUrl).map { models -> models.map { it.name } }

    /**
     * Fetches installed Ollama models with heuristic vision-capability detection, sorted with
     * vision-capable models first and then alphabetically.
     */
    suspend fun fetchInstalledModelInfo(ollamaUrl: String = BaselineExtractorRequest.DEFAULT_OLLAMA_URL): Result<List<OllamaModelInfo>> =
        withContext(Dispatchers.IO) {
            try {
                val base = ollamaUrl.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }.trimEnd('/')
                val response = client.get("$base/api/tags")
                check(response.status.isSuccess()) {
                    "Ollama returned HTTP ${response.status.value}"
                }
                Result.success(parseTagsWithCapabilities(response.bodyAsText()))
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Parses Ollama's `/api/tags` JSON payload (`{"models": [{"name": "..."}]}`) into a sorted,
     * deduplicated list of model names (vision-capable models first).
     */
    fun parseTagsResponse(rawJson: String): List<String> = parseTagsWithCapabilities(rawJson).map { it.name }

    /**
     * Parses Ollama's `/api/tags` JSON payload into [OllamaModelInfo] entries, detecting vision
     * support from `details.family`, `details.families`, and the model name. Vision-capable
     * models are sorted first, then alphabetically.
     */
    fun parseTagsWithCapabilities(rawJson: String): List<OllamaModelInfo> {
        val root = json.parseToJsonElement(rawJson) as? JsonObject ?: return emptyList()
        val models = root["models"] as? JsonArray ?: return emptyList()
        return models
            .mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val name = (obj["name"] as? JsonPrimitive)?.contentOrNull?.trim()
                val model = (obj["model"] as? JsonPrimitive)?.contentOrNull?.trim()
                val resolvedName = name?.takeIf { it.isNotEmpty() } ?: model?.takeIf { it.isNotEmpty() }
                resolvedName?.let {
                    val families = extractFamilies(obj["details"] as? JsonObject)
                    OllamaModelInfo(
                        name = it,
                        supportsVision = isLikelyVisionModel(it, families),
                    )
                }
            }.distinctBy { it.name }
            .sortedWith(
                compareByDescending<OllamaModelInfo> { it.supportsVision }
                    .thenBy { it.name.lowercase() },
            )
    }

    /**
     * Returns true when an Ollama model name or its reported `details.families` indicates
     * multimodal/vision support.
     */
    fun isLikelyVisionModel(
        name: String,
        families: List<String> = emptyList(),
    ): Boolean {
        val hasVisionFamily =
            families.any { rawFamily ->
                val family = rawFamily.trim().lowercase()
                family.isNotEmpty() &&
                    (
                        family.contains("vl") ||
                            family.contains("vision") ||
                            visionFamilyKeywords.any { keyword -> family.contains(keyword) }
                    )
            }
        if (hasVisionFamily) return true

        val normalizedName = name.trim().lowercase()
        if (normalizedName.isEmpty()) return false
        return visionVlRegex.containsMatchIn(normalizedName) ||
            visionNameTokens.any { token -> normalizedName.contains(token) }
    }

    private fun extractFamilies(details: JsonObject?): List<String> {
        if (details == null) return emptyList()
        val result = mutableListOf<String>()
        (details["family"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let {
            result.add(it)
        }
        (details["families"] as? JsonArray)?.forEach { elem ->
            (elem as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let {
                result.add(it)
            }
        }
        return result
    }
}

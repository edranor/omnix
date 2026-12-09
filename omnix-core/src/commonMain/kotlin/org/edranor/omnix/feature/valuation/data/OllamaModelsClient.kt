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
 * Lightweight client for querying locally installed Ollama models via `GET /api/tags`.
 */
object OllamaModelsClient {
    private const val CONNECT_TIMEOUT_MS = 2_500L
    private const val REQUEST_TIMEOUT_MS = 5_000L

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
        withContext(Dispatchers.IO) {
            runCatching {
                val base = ollamaUrl.trim().ifEmpty { BaselineExtractorRequest.DEFAULT_OLLAMA_URL }.trimEnd('/')
                val response = client.get("$base/api/tags")
                check(response.status.isSuccess()) {
                    "Ollama returned HTTP ${response.status.value}"
                }
                parseTagsResponse(response.bodyAsText())
            }
        }

    /**
     * Parses Ollama's `/api/tags` JSON payload (`{"models": [{"name": "..."}]}`) into a sorted,
     * deduplicated list of model names.
     */
    fun parseTagsResponse(rawJson: String): List<String> {
        val root = json.parseToJsonElement(rawJson) as? JsonObject ?: return emptyList()
        val models = root["models"] as? JsonArray ?: return emptyList()
        return models
            .mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val name = (obj["name"] as? JsonPrimitive)?.contentOrNull?.trim()
                val model = (obj["model"] as? JsonPrimitive)?.contentOrNull?.trim()
                (name?.takeIf { it.isNotEmpty() } ?: model?.takeIf { it.isNotEmpty() })
            }.distinct()
            .sortedBy { it.lowercase() }
    }
}

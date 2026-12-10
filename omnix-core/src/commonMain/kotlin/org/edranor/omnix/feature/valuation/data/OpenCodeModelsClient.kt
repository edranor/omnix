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
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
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
 * Lightweight client for querying available OpenCode Go / Zen (OpenAI-compatible) models
 * via `GET <opencodeUrl>/models`.
 */
object OpenCodeModelsClient {
    private const val CONNECT_TIMEOUT_MS = 3_500L
    private const val REQUEST_TIMEOUT_MS = 8_000L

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
     * Normalizes a user-configured OpenCode base URL (including accidental `/chat/completions`
     * suffixes or blank strings) into the `/models` discovery endpoint.
     */
    fun resolveModelsEndpoint(opencodeUrl: String): String {
        val base =
            opencodeUrl
                .trim()
                .ifEmpty { BaselineExtractorRequest.DEFAULT_OPENCODE_URL }
                .trimEnd('/')
                .removeSuffix("/chat/completions")
                .trimEnd('/')
        return if (base.endsWith("/models")) base else "$base/models"
    }

    /**
     * Fetches the sorted list of model IDs from `<opencodeUrl>/models`.
     */
    suspend fun fetchAvailableModels(
        opencodeUrl: String = BaselineExtractorRequest.DEFAULT_OPENCODE_URL,
        apiKey: String? = null,
    ): Result<List<String>> =
        withContext(Dispatchers.IO) {
            try {
                val endpoint = resolveModelsEndpoint(opencodeUrl)
                val response =
                    client.get(endpoint) {
                        header("x-opencode-session", "omnix-models-discovery")
                        apiKey?.trim()?.takeIf { it.isNotEmpty() }?.let { key ->
                            header(HttpHeaders.Authorization, "Bearer $key")
                        }
                    }
                check(response.status.isSuccess()) {
                    "OpenCode returned HTTP ${response.status.value}"
                }
                Result.success(parseModelsResponse(response.bodyAsText()))
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Parses an OpenAI-compatible `/models` JSON payload (`{"data": [{"id": "..."}]}`) into
     * a sorted, deduplicated list of model IDs.
     */
    fun parseModelsResponse(rawJson: String): List<String> {
        val root = json.parseToJsonElement(rawJson) as? JsonObject ?: return emptyList()
        val data = root["data"] as? JsonArray ?: return emptyList()
        return data
            .mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                (obj["id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }.distinct()
            .sortedBy { it.lowercase() }
    }
}

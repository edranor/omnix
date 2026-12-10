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

import kotlin.test.Test
import kotlin.test.assertEquals

class OpenCodeModelsClientTest {
    @Test
    fun parseModelsResponse_sortsAndDeduplicatesIds() {
        val payload =
            """
            {
              "object": "list",
              "data": [
                {"id": "qwen3.8-flash", "object": "model"},
                {"id": "kimi-k2.5", "object": "model"},
                {"id": "glm-5", "object": "model"},
                {"id": "kimi-k2.5", "object": "model"},
                {"id": "   "}
              ]
            }
            """.trimIndent()

        assertEquals(
            listOf("glm-5", "kimi-k2.5", "qwen3.8-flash"),
            OpenCodeModelsClient.parseModelsResponse(payload),
        )
    }

    @Test
    fun parseModelsResponse_handlesEmptyOrMissingData() {
        assertEquals(emptyList(), OpenCodeModelsClient.parseModelsResponse("{}"))
        assertEquals(emptyList(), OpenCodeModelsClient.parseModelsResponse("""{"data": []}"""))
    }

    @Test
    fun resolveModelsEndpoint_normalizesBaseAndCompletionsUrls() {
        assertEquals(
            "https://opencode.ai/zen/go/v1/models",
            OpenCodeModelsClient.resolveModelsEndpoint(""),
        )
        assertEquals(
            "https://opencode.ai/zen/go/v1/models",
            OpenCodeModelsClient.resolveModelsEndpoint("https://opencode.ai/zen/go/v1/"),
        )
        assertEquals(
            "https://opencode.ai/zen/go/v1/models",
            OpenCodeModelsClient.resolveModelsEndpoint("https://opencode.ai/zen/go/v1/chat/completions"),
        )
        assertEquals(
            "https://opencode.ai/zen/v1/models",
            OpenCodeModelsClient.resolveModelsEndpoint("https://opencode.ai/zen/v1/models"),
        )
    }

    @Test
    fun fetchAvailableModels_rethrowsCancellationException() =
        kotlinx.coroutines.runBlocking {
            val cancelledJob = kotlinx.coroutines.Job().apply { cancel() }
            var caughtCancellation = false
            try {
                kotlinx.coroutines.withContext(cancelledJob) {
                    OpenCodeModelsClient.fetchAvailableModels("http://127.0.0.1:1")
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                caughtCancellation = true
            }
            kotlin.test.assertTrue(caughtCancellation, "CancellationException should propagate instead of returning Result.failure")
        }
}

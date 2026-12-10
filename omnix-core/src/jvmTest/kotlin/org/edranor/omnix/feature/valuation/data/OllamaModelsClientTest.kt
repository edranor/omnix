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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OllamaModelsClientTest {
    @Test
    fun testParseTagsResponseExtractsSortedUniqueModelNames() {
        val sample =
            """
            {
              "models": [
                {"name": "qwen3-vl:8b-instruct", "size": 5000000000},
                {"name": "qwen2.5vl:7b", "size": 4500000000},
                {"name": "qwen3-vl:8b-instruct", "size": 5000000000},
                {"model": "llava:latest"}
              ]
            }
            """.trimIndent()

        val parsed = OllamaModelsClient.parseTagsResponse(sample)
        assertEquals(listOf("llava:latest", "qwen2.5vl:7b", "qwen3-vl:8b-instruct"), parsed)
    }

    @Test
    fun testParseTagsWithCapabilitiesDetectsVisionAndSortsVisionFirst() {
        val sample =
            """
            {
              "models": [
                {"name": "qwen2.5:32b", "details": {"family": "qwen2", "families": ["qwen2"]}},
                {"name": "llama3.2:3b", "details": {"family": "llama", "families": ["llama"]}},
                {"name": "qwen2.5vl:32b", "details": {"family": "qwen25vl", "families": ["qwen25vl"]}},
                {"name": "gemma3:27b", "details": {"family": "gemma3", "families": ["gemma3"]}},
                {"name": "custom-vision:latest", "details": {"family": "llama", "families": ["llama", "clip"]}}
              ]
            }
            """.trimIndent()

        val parsed = OllamaModelsClient.parseTagsWithCapabilities(sample)
        assertEquals(
            listOf(
                OllamaModelInfo(name = "custom-vision:latest", supportsVision = true),
                OllamaModelInfo(name = "gemma3:27b", supportsVision = true),
                OllamaModelInfo(name = "qwen2.5vl:32b", supportsVision = true),
                OllamaModelInfo(name = "llama3.2:3b", supportsVision = false),
                OllamaModelInfo(name = "qwen2.5:32b", supportsVision = false),
            ),
            parsed,
        )
    }

    @Test
    fun testIsLikelyVisionModelDistinguishesVisionFromTextOnlyModels() {
        assertTrue(OllamaModelsClient.isLikelyVisionModel("qwen2.5vl:32b"))
        assertTrue(OllamaModelsClient.isLikelyVisionModel("qwen3-vl:8b-instruct"))
        assertTrue(OllamaModelsClient.isLikelyVisionModel("llama3.2-vision:11b"))
        assertTrue(OllamaModelsClient.isLikelyVisionModel("gemma3:12b"))
        assertTrue(OllamaModelsClient.isLikelyVisionModel("llava:latest"))
        assertTrue(OllamaModelsClient.isLikelyVisionModel("my-model:latest", listOf("mllama")))

        assertFalse(OllamaModelsClient.isLikelyVisionModel("qwen2.5:32b", listOf("qwen2")))
        assertFalse(OllamaModelsClient.isLikelyVisionModel("llama3.2:3b", listOf("llama")))
        assertFalse(OllamaModelsClient.isLikelyVisionModel("deepseek-r1:14b", listOf("qwen2")))
        assertFalse(OllamaModelsClient.isLikelyVisionModel("eval-model:latest"))
    }

    @Test
    fun testParseTagsResponseHandlesEmptyAndMissingModelsArray() {
        assertEquals(emptyList(), OllamaModelsClient.parseTagsResponse("""{"models":[]}"""))
        assertEquals(emptyList(), OllamaModelsClient.parseTagsResponse("""{}"""))
    }

    @Test
    fun testFetchInstalledModelInfoRethrowsCancellationException() =
        kotlinx.coroutines.runBlocking {
            val cancelledJob = kotlinx.coroutines.Job().apply { cancel() }
            var caughtCancellation = false
            try {
                kotlinx.coroutines.withContext(cancelledJob) {
                    OllamaModelsClient.fetchInstalledModelInfo("http://127.0.0.1:1")
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                caughtCancellation = true
            }
            assertTrue(caughtCancellation, "CancellationException should propagate instead of returning Result.failure")
        }
}

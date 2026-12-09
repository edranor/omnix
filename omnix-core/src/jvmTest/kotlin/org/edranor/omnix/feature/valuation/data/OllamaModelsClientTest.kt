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
    fun testParseTagsResponseHandlesEmptyAndMissingModelsArray() {
        assertEquals(emptyList(), OllamaModelsClient.parseTagsResponse("""{"models":[]}"""))
        assertEquals(emptyList(), OllamaModelsClient.parseTagsResponse("""{}"""))
    }
}

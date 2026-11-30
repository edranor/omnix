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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JsonPathResolverTest {
    private val sampleJson =
        """
        {
            "title": "Penny Black",
            "year": 1840,
            "rare": true,
            "publisher": {
                "name": "Stanley Gibbons",
                "details": {
                    "code": "SG",
                    "volume": 1
                }
            },
            "tags": ["stamps", "classic"]
        }
        """.trimIndent()
    private val rootElement = Json.parseToJsonElement(sampleJson)

    @Test
    fun testResolve_topLevelProperties() {
        assertEquals("Penny Black", JsonPathResolver.resolve(rootElement, "title"))
        assertEquals("1840", JsonPathResolver.resolve(rootElement, "year"))
        assertEquals("true", JsonPathResolver.resolve(rootElement, "rare"))
    }

    @Test
    fun testResolve_caseInsensitive() {
        assertEquals("Penny Black", JsonPathResolver.resolve(rootElement, "TITLE"))
        assertEquals("Penny Black", JsonPathResolver.resolve(rootElement, "Title"))
        assertEquals("Stanley Gibbons", JsonPathResolver.resolve(rootElement, "PUBLISHER.NAME"))
    }

    @Test
    fun testResolve_nestedProperties() {
        assertEquals("Stanley Gibbons", JsonPathResolver.resolve(rootElement, "publisher.name"))
        assertEquals("SG", JsonPathResolver.resolve(rootElement, "publisher.details.code"))
        assertEquals("1", JsonPathResolver.resolve(rootElement, "publisher.details.volume"))
    }

    @Test
    fun testResolve_complexElementsReturnedAsString() {
        val tags = JsonPathResolver.resolve(rootElement, "tags")
        assertEquals("[\"stamps\",\"classic\"]", tags)
    }

    @Test
    fun testResolve_missingKeyReturnsNull() {
        assertNull(JsonPathResolver.resolve(rootElement, "non_existent"))
        assertNull(JsonPathResolver.resolve(rootElement, "publisher.non_existent"))
        assertNull(JsonPathResolver.resolve(rootElement, "publisher.details.non_existent"))
    }

    @Test
    fun testResolve_nonObjectHandling() {
        assertNull(JsonPathResolver.resolve(rootElement, "title.subfield"))
        val arrayElement = Json.parseToJsonElement("[1, 2, 3]")
        assertNull(JsonPathResolver.resolve(arrayElement, "0"))
        val primitiveElement = Json.parseToJsonElement("\"hello\"")
        assertNull(JsonPathResolver.resolve(primitiveElement, "length"))
    }
}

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

package org.edranor.omnix.core.serialization

import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Serializable
private data class SampleModel(
    val id: String,
    val name: String = "default_name",
    val count: Int = 0,
)

class AppJsonTest {
    @Test
    fun appJsonIgnoresUnknownKeysAndLenientSyntax() {
        val payload = """{ "id": "123", "unknown_field": "disregarded", name: "Custom" }"""
        val decoded = AppJson.decodeFromString<SampleModel>(payload)
        assertEquals("123", decoded.id)
        assertEquals("Custom", decoded.name)
        assertEquals(0, decoded.count)
    }

    @Test
    fun appJsonEncodesDefaults() {
        val model = SampleModel(id = "item_1")
        val jsonString = AppJson.encodeToString(SampleModel.serializer(), model)
        assertTrue(jsonString.contains("default_name"))
        assertTrue(jsonString.contains(""""count":0"""))
    }

    @Test
    fun appPrettyJsonFormatsWithIndent() {
        val model = SampleModel(id = "pretty_1", name = "Test Item")
        val jsonString = AppPrettyJson.encodeToString(SampleModel.serializer(), model)
        assertTrue(jsonString.contains("\n  \"id\": \"pretty_1\""))
    }
}

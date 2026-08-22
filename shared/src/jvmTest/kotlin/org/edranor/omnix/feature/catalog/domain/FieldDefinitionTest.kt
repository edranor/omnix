@file:Suppress("ktlint:standard:max-line-length")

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

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FieldDefinitionTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }

    @Test
    fun testFieldDefinitionSerializationAndDeserialization() {
        val originalField =
            FieldDefinition(
                name = "TestField",
                type = "text",
                template = "{Themes}",
                regex = "^[A-Z]+$",
                allowed_values = listOf("A", "B", "C"),
                autocomplete = true,
                import_aliases = listOf("Alias1", "Alias2"),
                read_only = true,
                required = true,
                wrap = true,
                visibility =
                    FieldVisibility(
                        ignored = true,
                        in_lists = false,
                        in_details = false,
                        in_editor = false,
                        editor_width = "small",
                    ),
                section = "CustomSection",
            )

        val jsonString = json.encodeToString(originalField)

        val deserializedField = json.decodeFromString<FieldDefinition>(jsonString)

        assertEquals(originalField.name, deserializedField.name)
        assertEquals(originalField.type, deserializedField.type)
        assertEquals(originalField.template, deserializedField.template)
        assertEquals(originalField.regex, deserializedField.regex)
        assertEquals(originalField.allowed_values, deserializedField.allowed_values)
        assertEquals(originalField.autocomplete, deserializedField.autocomplete)
        assertEquals(originalField.import_aliases, deserializedField.import_aliases)
        assertEquals(originalField.read_only, deserializedField.read_only)
        assertEquals(originalField.required, deserializedField.required)
        assertEquals(originalField.wrap, deserializedField.wrap)
        assertEquals(originalField.visibility.ignored, deserializedField.visibility.ignored)
        assertEquals(originalField.visibility.in_lists, deserializedField.visibility.in_lists)
        assertEquals(originalField.visibility.in_details, deserializedField.visibility.in_details)
        assertEquals(originalField.visibility.in_editor, deserializedField.visibility.in_editor)
        assertEquals(originalField.visibility.editor_width, deserializedField.visibility.editor_width)
        assertEquals(originalField.section, deserializedField.section)

        // Ensure "section" is actually present in the JSON output
        assertTrue(jsonString.contains("\"section\": \"CustomSection\""))
        assertTrue(jsonString.contains("\"autocomplete\": true"))
        assertTrue(jsonString.contains("\"required\": true"))
        assertTrue(jsonString.contains("\"wrap\": true"))
    }
}

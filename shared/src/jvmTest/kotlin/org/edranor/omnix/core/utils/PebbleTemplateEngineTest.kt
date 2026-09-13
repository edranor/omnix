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

package org.edranor.omnix.core.utils

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PebbleTemplateEngineTest {
    private val engine = PebbleTemplateEngine()

    @Test
    fun testRender_basicVariableInterpolation() {
        val template = "Hello, {{ name }}!"
        val context = mapOf("name" to "World")
        assertEquals("Hello, World!", engine.render(template, context))
    }

    @Test
    fun testRender_multipleVariablesAndTypes() {
        val template = "Item: {{ title }}, Year: {{ year }}, Rare: {{ isRare }}"
        val context =
            mapOf(
                "title" to "Penny Black",
                "year" to 1840,
                "isRare" to true,
            )
        assertEquals("Item: Penny Black, Year: 1840, Rare: true", engine.render(template, context))
    }

    @Test
    fun testRender_missingVariableRendersEmpty() {
        val template = "Value: '{{ missing }}'"
        val context = emptyMap<String, Any?>()
        assertEquals("Value: ''", engine.render(template, context))
    }

    @Test
    fun testRender_syntaxErrorHandledGracefully() {
        val template = "Unclosed {{ tag"
        val result = engine.render(template, emptyMap())
        assertTrue(result.startsWith("Error rendering template:"))
        assertTrue(result.contains("Unclosed {{ tag"))
    }
}

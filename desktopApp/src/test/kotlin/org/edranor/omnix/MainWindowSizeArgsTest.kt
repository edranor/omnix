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

package org.edranor.omnix

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MainWindowSizeArgsTest {
    @Test
    fun `returns null without warnings when no size flag is present`() {
        val warnings = mutableListOf<String>()

        assertNull(parseWindowSizeArg(emptyArray(), warnings::add))
        assertNull(parseWindowSizeArg(arrayOf("--other", "value"), warnings::add))
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `parses equals-delimited size flag`() {
        val warnings = mutableListOf<String>()

        val result = parseWindowSizeArg(arrayOf("--size=1920x1080"), warnings::add)

        assertEquals(DpSize(1920.dp, 1080.dp), result)
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `parses space-separated size flag and uppercase X`() {
        val warnings = mutableListOf<String>()

        val result = parseWindowSizeArg(arrayOf("--foo", "--size", "1280X720"), warnings::add)

        assertEquals(DpSize(1280.dp, 720.dp), result)
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `returns null and warns on missing or invalid values`() {
        val invalidCases =
            listOf(
                arrayOf("--size"),
                arrayOf("--size="),
                arrayOf("--size=1920"),
                arrayOf("--size=abcxdef"),
                arrayOf("--size=0x1080"),
                arrayOf("--size=1920x-100"),
                arrayOf("--size=1920x1080x60"),
            )

        for (args in invalidCases) {
            val warnings = mutableListOf<String>()
            assertNull(parseWindowSizeArg(args, warnings::add), "Expected null for args=${args.joinToString()}")
            assertTrue(warnings.isNotEmpty(), "Expected warning for args=${args.joinToString()}")
        }
    }
}

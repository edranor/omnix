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

package org.edranor.timbrix.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class UuidUtilTest {
    @Test
    fun testGenerateUuidString_returnsValidUuidFormat() {
        val uuid = generateUuidString()

        // Basic length check for standard UUID string (8-4-4-4-12)
        assertEquals(36, uuid.length)

        // Regex pattern to match UUID v4 format loosely
        val uuidPattern = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\$")
        assertTrue(uuidPattern.matches(uuid), "Generated UUID should match standard format")
    }

    @Test
    fun testGenerateUuidString_returnsUniqueValues() {
        val uuid1 = generateUuidString()
        val uuid2 = generateUuidString()

        assertNotEquals(uuid1, uuid2, "Consecutive UUIDs should be unique")
    }
}

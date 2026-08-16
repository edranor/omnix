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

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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VariantTypeTest {
    @Test
    fun testVariantTypeProperties() {
        assertEquals("major", VariantType.MAJOR.key)
        assertEquals("Major", VariantType.MAJOR.displayName)

        assertEquals("minor", VariantType.MINOR.key)
        assertEquals("Minor", VariantType.MINOR.displayName)

        assertEquals("overprint", VariantType.OVERPRINT.key)
        assertEquals("Overprint", VariantType.OVERPRINT.displayName)
    }

    @Test
    fun testCacheKeyGeneration() {
        assertEquals("major_src1_ref100", VariantType.MAJOR.cacheKey("src1", "ref100"))
        assertEquals("minor_src2_ref200", VariantType.MINOR.cacheKey("src2", "ref200"))
        assertEquals("overprint_src3_ref300", VariantType.OVERPRINT.cacheKey("src3", "ref300"))
    }

    @Test
    fun testLegacyCacheKeyGeneration() {
        assertEquals("major_ref100", VariantType.MAJOR.legacyCacheKey("ref100"))
        assertEquals("minor_ref200", VariantType.MINOR.legacyCacheKey("ref200"))
        assertEquals("overprint_ref300", VariantType.OVERPRINT.legacyCacheKey("ref300"))
    }

    @Test
    fun testFromKeyLookup() {
        assertEquals(VariantType.MAJOR, VariantType.fromKey("major"))
        assertEquals(VariantType.MAJOR, VariantType.fromKey("MAJOR"))
        assertEquals(VariantType.MINOR, VariantType.fromKey("minor"))
        assertEquals(VariantType.MINOR, VariantType.fromKey("Minor"))
        assertEquals(VariantType.OVERPRINT, VariantType.fromKey("overprint"))
        assertEquals(VariantType.OVERPRINT, VariantType.fromKey("OverPrint"))
        assertNull(VariantType.fromKey("invalid"))
        assertNull(VariantType.fromKey(""))
    }
}

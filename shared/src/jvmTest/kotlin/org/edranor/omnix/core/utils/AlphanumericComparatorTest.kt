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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlphanumericComparatorTest {
    @Test
    fun testNumericOrdering() {
        val list = listOf("100", "2", "10", "1")
        val sorted = list.sortedWith(AlphanumericComparator)
        assertEquals(listOf("1", "2", "10", "100"), sorted)
    }

    @Test
    fun testCatalogCodesWithPrefix() {
        val list = listOf("SG 100", "SG 2", "SG 1", "SG 10")
        val sorted = list.sortedWith(AlphanumericComparator)
        assertEquals(listOf("SG 1", "SG 2", "SG 10", "SG 100"), sorted)
    }

    @Test
    fun testCatalogCodesWithLetterSuffixes() {
        val list = listOf("SG 10b", "SG 10", "SG 10a", "SG 9", "SG 11")
        val sorted = list.sortedWith(AlphanumericComparator)
        assertEquals(listOf("SG 9", "SG 10", "SG 10a", "SG 10b", "SG 11"), sorted)
    }

    @Test
    fun testDifferentCatalogPrefixes() {
        val list = listOf("Scott 10", "Michel 2", "SG 1", "Michel 10")
        val sorted = list.sortedWith(AlphanumericComparator)
        assertEquals(listOf("Michel 2", "Michel 10", "Scott 10", "SG 1"), sorted)
    }

    @Test
    fun testNullAndBlankHandling() {
        val list = listOf(null, "SG 2", "", "   ", "SG 1", null)
        val sorted = list.sortedWith(AlphanumericComparator)
        assertEquals("SG 1", sorted[0])
        assertEquals("SG 2", sorted[1])
        // The remaining elements should be blanks or nulls
        assertTrue(sorted[2].isNullOrBlank())
        assertTrue(sorted[3].isNullOrBlank())
        assertTrue(sorted[4].isNullOrBlank())
        assertTrue(sorted[5].isNullOrBlank())
    }

    @Test
    fun testCaseInsensitive() {
        val cmp = AlphanumericComparator.compare("sg 1", "SG 1")
        assertEquals(0, cmp)
    }
}

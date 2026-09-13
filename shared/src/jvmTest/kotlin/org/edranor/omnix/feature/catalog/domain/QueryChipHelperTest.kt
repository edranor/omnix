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

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QueryChipHelperTest {
    @Test
    fun testParseSortChips_valid() {
        val chips = QueryChipHelper.parseSortChips("title ASC, issueYear DESC")
        assertEquals(2, chips.size)
        assertEquals("title", chips[0].field)
        assertTrue(chips[0].isAscending)
        assertEquals("issueYear", chips[1].field)
        assertEquals(false, chips[1].isAscending)
    }

    @Test
    fun testParseSortChips_empty() {
        val chips = QueryChipHelper.parseSortChips("")
        assertTrue(chips.isEmpty())
    }

    @Test
    fun testParseSearchChips_andExpression() {
        val chips = QueryChipHelper.parseSearchChips("title = \"test\" AND issueYear = 2020")
        assertEquals(2, chips.size)
    }

    @Test
    fun testParseSearchChips_orExpression() {
        val chips = QueryChipHelper.parseSearchChips("title = \"A\" OR title = \"B\"")
        assertEquals(3, chips.size)
        assertEquals("OR", chips[1])
    }

    @Test
    fun testParseSearchChips_empty() {
        val chips = QueryChipHelper.parseSearchChips("")
        assertTrue(chips.isEmpty())
    }

    @Test
    fun testParseSearchChips_emptyAst() {
        val chips = QueryChipHelper.parseSearchChips("()")
        assertTrue(chips.isEmpty())
    }
}

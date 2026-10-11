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

package org.edranor.omnix.feature.referencedata.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReferenceDataTableTest {
    @Test
    fun testAllTablesHaveUniqueNonBlankTitles() {
        val titles = ReferenceDataTable.entries.map { it.title }
        assertEquals(12, titles.size)
        assertEquals(titles.size, titles.distinct().size)
        assertTrue(titles.all { it.isNotBlank() })
    }

    @Test
    fun testSortedTablesIsSortedAlphabeticallyByTitle() {
        val sorted = ReferenceDataTable.sortedTables
        assertEquals(12, sorted.size)
        val titles = sorted.map { it.title }
        assertEquals(titles.sorted(), titles)
    }

    @Test
    fun testAllTablesHaveIcons() {
        ReferenceDataTable.entries.forEach { table ->
            assertTrue(table.icon.name.isNotBlank())
        }
    }
}

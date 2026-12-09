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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImportProgressStateTest {
    @Test
    fun `multi-file import stays determinate and monotonic across file transitions`() {
        val states =
            listOf(
                ImportProgressState(
                    currentFileIndex = 1,
                    totalFiles = 4,
                    currentFileName = "a.json",
                    itemsProcessed = 0,
                    itemsTotal = 0,
                ),
                ImportProgressState(
                    currentFileIndex = 1,
                    totalFiles = 4,
                    currentFileName = "a.json",
                    itemsProcessed = 50,
                    itemsTotal = 100,
                ),
                ImportProgressState(
                    currentFileIndex = 1,
                    totalFiles = 4,
                    currentFileName = "a.json",
                    itemsProcessed = 100,
                    itemsTotal = 100,
                ),
                // File 2 starts with itemsTotal = 0 while reading file: must NOT drop to null or reset to 0f
                ImportProgressState(
                    currentFileIndex = 2,
                    totalFiles = 4,
                    currentFileName = "b.json",
                    itemsProcessed = 0,
                    itemsTotal = 0,
                ),
                ImportProgressState(
                    currentFileIndex = 2,
                    totalFiles = 4,
                    currentFileName = "b.json",
                    itemsProcessed = 50,
                    itemsTotal = 100,
                ),
                ImportProgressState(
                    currentFileIndex = 4,
                    totalFiles = 4,
                    currentFileName = "d.json",
                    itemsProcessed = 100,
                    itemsTotal = 100,
                ),
            )

        val fractions =
            states.map { state ->
                val f = state.overallProgressFraction()
                assertNotNull(f, "Multi-file progress should always be determinate")
                f
            }

        assertEquals(0.0f, fractions[0], 0.0001f)
        assertEquals(0.125f, fractions[1], 0.0001f)
        assertEquals(0.25f, fractions[2], 0.0001f)
        assertEquals(0.25f, fractions[3], 0.0001f)
        assertEquals(0.375f, fractions[4], 0.0001f)
        assertEquals(1.0f, fractions[5], 0.0001f)

        for (i in 1 until fractions.size) {
            assertTrue(fractions[i] >= fractions[i - 1], "Progress should never go backwards")
        }
    }

    @Test
    fun `single-file import is indeterminate until total items are known`() {
        val unknownTotal = ImportProgressState(currentFileIndex = 1, totalFiles = 1, currentFileName = "single.json")
        assertNull(unknownTotal.overallProgressFraction())

        val halfway =
            ImportProgressState(
                currentFileIndex = 1,
                totalFiles = 1,
                currentFileName = "single.json",
                itemsProcessed = 25,
                itemsTotal = 50,
            )
        assertEquals(0.5f, halfway.overallProgressFraction()!!, 0.0001f)
    }
}

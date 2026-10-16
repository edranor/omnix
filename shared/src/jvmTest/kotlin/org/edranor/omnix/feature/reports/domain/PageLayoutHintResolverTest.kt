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

package org.edranor.omnix.feature.reports.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PageLayoutHintResolverTest {
    @Test
    fun testEmptyOrZeroItems_returnsEmptyList() {
        assertEquals(emptyList(), PageLayoutHintResolver.resolveRowCounts(0, "3, 4, 3"))
        assertEquals(emptyList(), PageLayoutHintResolver.resolveRowCounts(-1, null))
    }

    @Test
    fun testBlankHint_returnsGreedyRowCounts() {
        // 7 items with maxFit 4 -> 4, 3
        assertEquals(listOf(4, 3), PageLayoutHintResolver.resolveRowCounts(7, null, maxFitPerRow = 4))
        assertEquals(listOf(5, 2), PageLayoutHintResolver.resolveRowCounts(7, "", maxFitPerRow = 5))
        assertEquals(listOf(4, 4, 2), PageLayoutHintResolver.resolveRowCounts(10, "   ", maxFitPerRow = 4))
    }

    @Test
    fun testExplicitPattern_exactMatch() {
        // 10 items with "3, 4, 3"
        assertEquals(listOf(3, 4, 3), PageLayoutHintResolver.resolveRowCounts(10, "3, 4, 3", maxFitPerRow = 5))
        // 7 items with "2, 3, 2"
        assertEquals(listOf(2, 3, 2), PageLayoutHintResolver.resolveRowCounts(7, "2, 3, 2", maxFitPerRow = 5))
        // 6 items with "3 3"
        assertEquals(listOf(3, 3), PageLayoutHintResolver.resolveRowCounts(6, "3 3", maxFitPerRow = 5))
    }

    @Test
    fun testExplicitPattern_fewerItemsThanPattern_stopsEarly() {
        // 5 items with "3, 4, 3" -> 3 on row 1, 2 on row 2
        assertEquals(listOf(3, 2), PageLayoutHintResolver.resolveRowCounts(5, "3, 4, 3", maxFitPerRow = 5))
    }

    @Test
    fun testExplicitPattern_moreItemsThanPattern_repeatsLastCount() {
        // 12 items with "3, 4, 3" -> 3, 4, 3, then 2 remaining with cap 3
        assertEquals(listOf(3, 4, 3, 2), PageLayoutHintResolver.resolveRowCounts(12, "3, 4, 3", maxFitPerRow = 5))
    }

    @Test
    fun testExplicitPattern_cappedByPhysicalMaxFit() {
        // User asked for 6 items on row 1, but page width physically fits only 4
        assertEquals(listOf(4, 2), PageLayoutHintResolver.resolveRowCounts(6, "6, 6", maxFitPerRow = 4))
    }

    @Test
    fun testMaxConstraint_fillsUpToMaxItemsPerRow() {
        // 7 items with max 4 -> 4, 3
        assertEquals(listOf(4, 3), PageLayoutHintResolver.resolveRowCounts(7, "4", maxFitPerRow = 5))
        // 7 items with max 3 -> 3, 3, 1
        assertEquals(listOf(3, 3, 1), PageLayoutHintResolver.resolveRowCounts(7, "3", maxFitPerRow = 5))
        // 8 items with "max:3" -> 3, 3, 2
        assertEquals(listOf(3, 3, 2), PageLayoutHintResolver.resolveRowCounts(8, "max:3", maxFitPerRow = 5))
        // 5 items with max 3 -> 3, 2
        assertEquals(listOf(3, 2), PageLayoutHintResolver.resolveRowCounts(5, "3", maxFitPerRow = 5))
    }

    @Test
    fun testBalancedKeyword() {
        // 7 items with maxFit 4 -> 4, 3
        assertEquals(listOf(4, 3), PageLayoutHintResolver.resolveRowCounts(7, "balanced", maxFitPerRow = 4))
        // 9 items with maxFit 4 -> 3, 3, 3
        assertEquals(listOf(3, 3, 3), PageLayoutHintResolver.resolveRowCounts(9, "balanced", maxFitPerRow = 4))
        // 8 items with maxFit 5 -> 4, 4
        assertEquals(listOf(4, 4), PageLayoutHintResolver.resolveRowCounts(8, "balanced", maxFitPerRow = 5))
    }

    @Test
    fun testPyramidPreset() {
        // 7 items pyramid -> 2, 3, 2
        assertEquals(listOf(2, 3, 2), PageLayoutHintResolver.resolveRowCounts(7, "pyramid", maxFitPerRow = 4))
        // 5 items pyramid -> 1, 3, 1
        assertEquals(listOf(1, 3, 1), PageLayoutHintResolver.resolveRowCounts(5, "diamond", maxFitPerRow = 4))
        // 10 items pyramid -> 3, 4, 3
        assertEquals(listOf(3, 4, 3), PageLayoutHintResolver.resolveRowCounts(10, "pyramid", maxFitPerRow = 4))
    }

    @Test
    fun testInvertedPyramidPreset() {
        // 5 items inverted pyramid -> 3, 2
        assertEquals(listOf(3, 2), PageLayoutHintResolver.resolveRowCounts(5, "inverted-pyramid", maxFitPerRow = 4))
        // 7 items inverted pyramid -> 4, 3
        assertEquals(listOf(4, 3), PageLayoutHintResolver.resolveRowCounts(7, "inverted-pyramid", maxFitPerRow = 4))
    }

    @Test
    fun testPresetLabels() {
        assertEquals("Default / Flow", PageLayoutHintResolver.getLayoutPresetLabel(null))
        assertEquals("Default / Flow", PageLayoutHintResolver.getLayoutPresetLabel(""))
        assertEquals("Balanced", PageLayoutHintResolver.getLayoutPresetLabel("balanced"))
        assertEquals("Max 3 per row", PageLayoutHintResolver.getLayoutPresetLabel("3"))
        assertEquals("Pyramid / Diamond", PageLayoutHintResolver.getLayoutPresetLabel("pyramid"))
        assertEquals("Diamond (3, 4, 3)", PageLayoutHintResolver.getLayoutPresetLabel("3, 4, 3"))
        assertEquals("Group by Size", PageLayoutHintResolver.getLayoutPresetLabel("size"))
        assertEquals("Group by Size", PageLayoutHintResolver.getLayoutPresetLabel("group-by-size"))
        assertEquals("Group by Size (Max 4 per row)", PageLayoutHintResolver.getLayoutPresetLabel("size, 4"))
        assertEquals("Group by Size (Max 3 per row)", PageLayoutHintResolver.getLayoutPresetLabel("size:3"))
        assertEquals("Custom: 1, 2, 3", PageLayoutHintResolver.getLayoutPresetLabel("1, 2, 3"))
    }

    @Test
    fun testGroupBySizeRecognitionAndParsing() {
        assertEquals(true, PageLayoutHintResolver.isGroupBySize("size"))
        assertEquals(true, PageLayoutHintResolver.isGroupBySize("group-by-size"))
        assertEquals(true, PageLayoutHintResolver.isGroupBySize("size, 4"))
        assertEquals(true, PageLayoutHintResolver.isGroupBySize("size:3"))
        assertEquals(true, PageLayoutHintResolver.isGroupBySize("group-by-size, 5"))
        assertEquals(false, PageLayoutHintResolver.isGroupBySize("balanced"))
        assertEquals(false, PageLayoutHintResolver.isGroupBySize(null))

        assertEquals(null, PageLayoutHintResolver.parseGroupBySizeMax("size"))
        assertEquals(null, PageLayoutHintResolver.parseGroupBySizeMax("group-by-size"))
        assertEquals(4, PageLayoutHintResolver.parseGroupBySizeMax("size, 4"))
        assertEquals(3, PageLayoutHintResolver.parseGroupBySizeMax("size:3"))
        assertEquals(5, PageLayoutHintResolver.parseGroupBySizeMax("group-by-size, 5"))
        assertEquals(null, PageLayoutHintResolver.parseGroupBySizeMax("balanced"))
    }

    @Test
    fun testGroupBySizeRowCountsFallback() {
        // 7 items with "size" and maxFit 4 -> balanced to 4, 3
        assertEquals(listOf(4, 3), PageLayoutHintResolver.resolveRowCounts(7, "size", maxFitPerRow = 4))
        // 7 items with "size, 3" -> balanced with cap 3 -> 3, 2, 2
        assertEquals(listOf(3, 2, 2), PageLayoutHintResolver.resolveRowCounts(7, "size, 3", maxFitPerRow = 5))
    }
}

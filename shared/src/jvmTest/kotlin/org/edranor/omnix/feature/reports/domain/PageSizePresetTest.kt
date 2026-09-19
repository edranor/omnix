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

class PageSizePresetTest {
    @Test
    fun testStandardPresetsDimensions() {
        assertEquals(210.0, PageSizePreset.A4.widthMm)
        assertEquals(297.0, PageSizePreset.A4.heightMm)

        assertEquals(215.9, PageSizePreset.US_LETTER.widthMm)
        assertEquals(279.4, PageSizePreset.US_LETTER.heightMm)

        assertEquals(215.9, PageSizePreset.US_LEGAL.widthMm)
        assertEquals(355.6, PageSizePreset.US_LEGAL.heightMm)

        assertEquals(254.0, PageSizePreset.SCOTT_SPECIALTY.widthMm)
        assertEquals(292.0, PageSizePreset.SCOTT_SPECIALTY.heightMm)

        assertEquals(270.0, PageSizePreset.LIGHTHOUSE.widthMm)
        assertEquals(297.0, PageSizePreset.LIGHTHOUSE.heightMm)
    }

    @Test
    fun testFromDimensionsMatching() {
        assertEquals(PageSizePreset.A4, PageSizePreset.fromDimensions(210.0, 297.0))
        assertEquals(PageSizePreset.US_LETTER, PageSizePreset.fromDimensions(215.9, 279.4))
        assertEquals(PageSizePreset.US_LEGAL, PageSizePreset.fromDimensions(215.9, 355.6))
        assertEquals(PageSizePreset.SCOTT_SPECIALTY, PageSizePreset.fromDimensions(254.0, 292.0))
        assertEquals(PageSizePreset.LIGHTHOUSE, PageSizePreset.fromDimensions(270.0, 297.0))
    }

    @Test
    fun testFromDimensionsCustomFallback() {
        assertEquals(PageSizePreset.CUSTOM, PageSizePreset.fromDimensions(150.0, 200.0))
        assertEquals(PageSizePreset.CUSTOM, PageSizePreset.fromDimensions(210.0, 250.0))
    }

    @Test
    fun testFromDimensionsNullDefaultsToUsLetter() {
        assertEquals(PageSizePreset.US_LETTER, PageSizePreset.fromDimensions(null, null))
        assertEquals(PageSizePreset.US_LETTER, PageSizePreset.fromDimensions(210.0, null))
    }
}

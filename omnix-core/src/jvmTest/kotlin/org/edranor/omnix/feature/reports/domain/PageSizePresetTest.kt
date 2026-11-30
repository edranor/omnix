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

        assertEquals(240.0, PageSizePreset.DAVO.widthMm)
        assertEquals(285.0, PageSizePreset.DAVO.heightMm)

        assertEquals(276.0, PageSizePreset.SCHAUBEK.widthMm)
        assertEquals(292.0, PageSizePreset.SCHAUBEK.heightMm)
    }

    @Test
    fun testStandardPresetsMargins() {
        assertEquals(20.0, PageSizePreset.A4.leftMarginMm)
        assertEquals(12.0, PageSizePreset.A4.rightMarginMm)
        assertEquals(12.5, PageSizePreset.A4.topMarginMm)
        assertEquals(12.5, PageSizePreset.A4.bottomMarginMm)

        assertEquals(22.0, PageSizePreset.US_LETTER.leftMarginMm)
        assertEquals(13.0, PageSizePreset.US_LETTER.rightMarginMm)
        assertEquals(13.0, PageSizePreset.US_LETTER.topMarginMm)
        assertEquals(13.0, PageSizePreset.US_LETTER.bottomMarginMm)

        assertEquals(25.0, PageSizePreset.LIGHTHOUSE.leftMarginMm)
        assertEquals(15.0, PageSizePreset.LIGHTHOUSE.rightMarginMm)
        assertEquals(13.5, PageSizePreset.LIGHTHOUSE.topMarginMm)
        assertEquals(13.5, PageSizePreset.LIGHTHOUSE.bottomMarginMm)

        assertEquals(25.0, PageSizePreset.DAVO.leftMarginMm)
        assertEquals(10.0, PageSizePreset.DAVO.rightMarginMm)
        assertEquals(13.5, PageSizePreset.DAVO.topMarginMm)
        assertEquals(13.5, PageSizePreset.DAVO.bottomMarginMm)

        assertEquals(28.0, PageSizePreset.SCHAUBEK.leftMarginMm)
        assertEquals(15.0, PageSizePreset.SCHAUBEK.rightMarginMm)
        assertEquals(13.5, PageSizePreset.SCHAUBEK.topMarginMm)
        assertEquals(13.5, PageSizePreset.SCHAUBEK.bottomMarginMm)
    }

    @Test
    fun testUsablePrintAreaMatchesGuide() {
        // Lighthouse: ~230 × 270 mm
        assertEquals(230.0, PageSizePreset.LIGHTHOUSE.usableWidthMm)
        assertEquals(270.0, PageSizePreset.LIGHTHOUSE.usableHeightMm)

        // A4: ~178 × 272 mm
        assertEquals(178.0, PageSizePreset.A4.usableWidthMm)
        assertEquals(272.0, PageSizePreset.A4.usableHeightMm)

        // US Letter: ~181 × 253 mm
        assertEquals(180.9, PageSizePreset.US_LETTER.usableWidthMm, 0.2)
        assertEquals(253.4, PageSizePreset.US_LETTER.usableHeightMm, 0.2)

        // Davo: ~205 × 258 mm
        assertEquals(205.0, PageSizePreset.DAVO.usableWidthMm)
        assertEquals(258.0, PageSizePreset.DAVO.usableHeightMm)

        // Schaubek: ~233 × 265 mm
        assertEquals(233.0, PageSizePreset.SCHAUBEK.usableWidthMm)
        assertEquals(265.0, PageSizePreset.SCHAUBEK.usableHeightMm)
    }

    @Test
    fun testFromDimensionsMatching() {
        assertEquals(PageSizePreset.A4, PageSizePreset.fromDimensions(210.0, 297.0))
        assertEquals(PageSizePreset.US_LETTER, PageSizePreset.fromDimensions(215.9, 279.4))
        assertEquals(PageSizePreset.US_LEGAL, PageSizePreset.fromDimensions(215.9, 355.6))
        assertEquals(PageSizePreset.SCOTT_SPECIALTY, PageSizePreset.fromDimensions(254.0, 292.0))
        assertEquals(PageSizePreset.LIGHTHOUSE, PageSizePreset.fromDimensions(270.0, 297.0))
        assertEquals(PageSizePreset.DAVO, PageSizePreset.fromDimensions(240.0, 285.0))
        assertEquals(PageSizePreset.SCHAUBEK, PageSizePreset.fromDimensions(276.0, 292.0))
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

    @Test
    fun testSysPagePresetDefaultsLoadsFromComposeResources() {
        val rawJson = SysPagePresetDefaults.loadPresetsJson()
        kotlin.test.assertTrue(rawJson.isNotBlank())
        kotlin.test.assertTrue(rawJson.contains("LIGHTHOUSE"))
        kotlin.test.assertTrue(rawJson.contains("DAVO"))
        kotlin.test.assertTrue(rawJson.contains("SCHAUBEK"))

        val presets = SysPagePresetDefaults.FACTORY_PRESETS
        assertEquals(7, presets.size)
        assertEquals("A4", presets[0].id)
        assertEquals("US_LETTER", presets[1].id)
        assertEquals("US_LEGAL", presets[2].id)
        assertEquals("SCOTT_SPECIALTY", presets[3].id)
        assertEquals("LIGHTHOUSE", presets[4].id)
        assertEquals("DAVO", presets[5].id)
        assertEquals("SCHAUBEK", presets[6].id)

        // PageSizePreset.entries includes FACTORY_PRESETS + CUSTOM
        assertEquals(8, PageSizePreset.entries.size)
        assertEquals(PageSizePreset.CUSTOM, PageSizePreset.entries.last())
    }
}

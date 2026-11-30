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

import kotlinx.coroutines.runBlocking
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson

/**
 * Built-in standard page presets providing dimensions and margins for album page sets.
 *
 * Preset definitions are stored in composeResources/files/presets/page_presets.json
 * and loaded dynamically at runtime.
 */
object SysPagePresetDefaults {
    private val json = AppJson

    /**
     * Reads the raw JSON content of the built-in presets resource.
     */
    fun loadPresetsJson(): String =
        runBlocking {
            BundledResources.readBytes("files/presets/page_presets.json").decodeToString()
        }

    /**
     * Factory presets loaded dynamically from composeResources, falling back to static definitions on error.
     */
    val FACTORY_PRESETS: List<PageSizePreset> by lazy {
        try {
            json.decodeFromString<List<PageSizePreset>>(loadPresetsJson())
        } catch (_: Exception) {
            FALLBACK_PRESETS
        }
    }

    private val FALLBACK_PRESETS: List<PageSizePreset> =
        listOf(
            PageSizePreset(
                id = "A4",
                displayName = "A4 (210 × 297 mm)",
                widthMm = 210.0,
                heightMm = 297.0,
                leftMarginMm = 20.0,
                rightMarginMm = 12.0,
                topMarginMm = 12.5,
                bottomMarginMm = 12.5,
            ),
            PageSizePreset(
                id = "US_LETTER",
                displayName = "US Letter (8.5\" × 11\" / 215.9 × 279.4 mm)",
                widthMm = 215.9,
                heightMm = 279.4,
                leftMarginMm = 22.0,
                rightMarginMm = 13.0,
                topMarginMm = 13.0,
                bottomMarginMm = 13.0,
            ),
            PageSizePreset(
                id = "US_LEGAL",
                displayName = "US Legal (8.5\" × 14\" / 215.9 × 355.6 mm)",
                widthMm = 215.9,
                heightMm = 355.6,
                leftMarginMm = 22.0,
                rightMarginMm = 13.0,
                topMarginMm = 13.0,
                bottomMarginMm = 13.0,
            ),
            PageSizePreset(
                id = "SCOTT_SPECIALTY",
                displayName = "Scott Specialty (10\" × 11.5\" / 254 × 292 mm)",
                widthMm = 254.0,
                heightMm = 292.0,
                leftMarginMm = 25.0,
                rightMarginMm = 13.0,
                topMarginMm = 13.5,
                bottomMarginMm = 13.5,
            ),
            PageSizePreset(
                id = "LIGHTHOUSE",
                displayName = "Lighthouse / Leuchtturm (270 × 297 mm)",
                widthMm = 270.0,
                heightMm = 297.0,
                leftMarginMm = 25.0,
                rightMarginMm = 15.0,
                topMarginMm = 13.5,
                bottomMarginMm = 13.5,
            ),
            PageSizePreset(
                id = "DAVO",
                displayName = "Davo (240 × 285 mm)",
                widthMm = 240.0,
                heightMm = 285.0,
                leftMarginMm = 25.0,
                rightMarginMm = 10.0,
                topMarginMm = 13.5,
                bottomMarginMm = 13.5,
            ),
            PageSizePreset(
                id = "SCHAUBEK",
                displayName = "Schaubek (276 × 292 mm)",
                widthMm = 276.0,
                heightMm = 292.0,
                leftMarginMm = 28.0,
                rightMarginMm = 15.0,
                topMarginMm = 13.5,
                bottomMarginMm = 13.5,
            ),
        )
}

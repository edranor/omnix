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

/**
 * Android implementation returning common system font families.
 */
actual object SystemFontProvider {
    /**
     * Queries available common font families on Android platforms.
     *
     * @return List of standard Android system font names.
     */
    actual fun getAvailableFontFamilies(): List<String> {
        return listOf("Roboto", "Noto Sans", "Noto Serif", "Monospace", "Sans-Serif", "Serif")
    }
}

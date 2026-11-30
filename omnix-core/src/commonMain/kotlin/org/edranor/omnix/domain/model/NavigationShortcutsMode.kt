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

package org.edranor.omnix.domain.model

/**
 * Configurable modes for global navigation keyboard shortcuts across top-level screens.
 *
 * @property displayName User-facing description for preferences and dropdowns.
 */
enum class NavigationShortcutsMode(val displayName: String) {
    BOTH("Both (Ctrl/Cmd+1–5 & Function Keys)"),
    STANDARD("Standard (Ctrl/Cmd+1–5)"),
    FUNCTION_KEYS("Function Keys (F1, F2, F4, F5, F6)"),
    DISABLED("Disabled"),
}

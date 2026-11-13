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

package org.edranor.omnix.ui.navigation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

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

/**
 * Top-level application destinations that can be reached via global keyboard shortcuts.
 */
enum class NavigationShortcutTarget {
    CATALOG,
    INVENTORY,
    SETS,
    PAGE_SETS,
    REPORTS,
}

/**
 * Formats the user-facing shortcut badge text for a destination based on the active shortcut mode.
 *
 * @param target Destination target.
 * @param mode Active navigation shortcut mode.
 * @return Formatted badge string, or null if shortcuts are disabled.
 */
fun getNavigationShortcutBadge(
    target: NavigationShortcutTarget,
    mode: NavigationShortcutsMode,
): String? =
    when (mode) {
        NavigationShortcutsMode.DISABLED -> null
        NavigationShortcutsMode.BOTH ->
            when (target) {
                NavigationShortcutTarget.CATALOG -> "Ctrl+1 · F1"
                NavigationShortcutTarget.INVENTORY -> "Ctrl+2 · F2"
                NavigationShortcutTarget.SETS -> "Ctrl+3 · F4"
                NavigationShortcutTarget.PAGE_SETS -> "Ctrl+4 · F5"
                NavigationShortcutTarget.REPORTS -> "Ctrl+5 · F6"
            }
        NavigationShortcutsMode.STANDARD ->
            when (target) {
                NavigationShortcutTarget.CATALOG -> "Ctrl+1"
                NavigationShortcutTarget.INVENTORY -> "Ctrl+2"
                NavigationShortcutTarget.SETS -> "Ctrl+3"
                NavigationShortcutTarget.PAGE_SETS -> "Ctrl+4"
                NavigationShortcutTarget.REPORTS -> "Ctrl+5"
            }
        NavigationShortcutsMode.FUNCTION_KEYS ->
            when (target) {
                NavigationShortcutTarget.CATALOG -> "F1"
                NavigationShortcutTarget.INVENTORY -> "F2"
                NavigationShortcutTarget.SETS -> "F4"
                NavigationShortcutTarget.PAGE_SETS -> "F5"
                NavigationShortcutTarget.REPORTS -> "F6"
            }
    }

/**
 * Processes navigation key events using individual key properties.
 *
 * @param key Key that was pressed/released.
 * @param type KeyEventType (KeyDown, KeyUp, Unknown).
 * @param isCtrlPressed Whether the Ctrl modifier key is active.
 * @param isMetaPressed Whether the Meta (Cmd/Super) modifier key is active.
 * @param isAltPressed Whether the Alt modifier key is active.
 * @param mode Active navigation shortcut mode.
 * @param onOpenEZEntry Optional callback invoked when Ctrl/Cmd+E is pressed.
 * @param onNavigate Callback invoked when a navigation shortcut is matched.
 * @return True if consumed, false otherwise.
 */
fun handleNavigationKey(
    key: Key,
    type: KeyEventType,
    isCtrlPressed: Boolean,
    isMetaPressed: Boolean,
    isAltPressed: Boolean,
    mode: NavigationShortcutsMode,
    onOpenEZEntry: (() -> Unit)? = null,
    onNavigate: (AppDestination) -> Unit,
): Boolean {
    if (mode == NavigationShortcutsMode.DISABLED) return false
    if (type != KeyEventType.KeyUp) return false

    val isCtrlOrMeta = isCtrlPressed || isMetaPressed
    val allowStandard = mode == NavigationShortcutsMode.BOTH || mode == NavigationShortcutsMode.STANDARD
    val allowFunctionKeys = mode == NavigationShortcutsMode.BOTH || mode == NavigationShortcutsMode.FUNCTION_KEYS

    if (allowStandard && isCtrlOrMeta && !isAltPressed) {
        when (key) {
            Key.E -> {
                if (onOpenEZEntry != null) {
                    onOpenEZEntry()
                    return true
                }
            }
            Key.One -> {
                onNavigate(AppDestination.Catalog)
                return true
            }
            Key.Two -> {
                onNavigate(AppDestination.Inventory())
                return true
            }
            Key.Three -> {
                onNavigate(AppDestination.Sets())
                return true
            }
            Key.Four -> {
                onNavigate(AppDestination.PageSets())
                return true
            }
            Key.Five -> {
                onNavigate(AppDestination.Reports())
                return true
            }
        }
    }

    if (allowFunctionKeys && !isCtrlOrMeta && !isAltPressed) {
        when (key) {
            Key.F1 -> {
                onNavigate(AppDestination.Catalog)
                return true
            }
            Key.F2 -> {
                onNavigate(AppDestination.Inventory())
                return true
            }
            Key.F4 -> {
                onNavigate(AppDestination.Sets())
                return true
            }
            Key.F5 -> {
                onNavigate(AppDestination.PageSets())
                return true
            }
            Key.F6 -> {
                onNavigate(AppDestination.Reports())
                return true
            }
        }
    }

    return false
}

/**
 * Intercepts key events to navigate between primary top-level application screens.
 *
 * Supported shortcut combinations:
 * - Standard: `Ctrl+1` / `Cmd+1` (Catalog), `Ctrl+2` / `Cmd+2` (Inventory), `Ctrl+3` / `Cmd+3` (Sets),
 *   `Ctrl+4` / `Cmd+4` (Page Sets), `Ctrl+5` / `Cmd+5` (Reports).
 * - Function Keys: `F1` (Catalog), `F2` (Inventory), `F4` (Sets), `F5` (Page Sets), `F6` (Reports).
 *   `Alt+F4` is explicitly preserved to allow native window closing.
 *
 * @param keyEvent Key event to inspect.
 * @param mode Active navigation shortcut configuration.
 * @param onOpenEZEntry Optional callback invoked when Ctrl/Cmd+E is pressed.
 * @param onNavigate Callback invoked with destination when a shortcut matches.
 * @return True if the key event was consumed by a navigation shortcut, false otherwise.
 */
fun handleNavigationKeyEvent(
    keyEvent: KeyEvent,
    mode: NavigationShortcutsMode,
    onOpenEZEntry: (() -> Unit)? = null,
    onNavigate: (AppDestination) -> Unit,
): Boolean =
    handleNavigationKey(
        key = keyEvent.key,
        type = keyEvent.type,
        isCtrlPressed = keyEvent.isCtrlPressed,
        isMetaPressed = keyEvent.isMetaPressed,
        isAltPressed = keyEvent.isAltPressed,
        mode = mode,
        onOpenEZEntry = onOpenEZEntry,
        onNavigate = onNavigate,
    )

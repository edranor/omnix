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
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/**
 * Parsed keyboard shortcut combination for built-in actions (such as "Open in Browser")
 * and user-configurable [org.edranor.omnix.core.domain.tools.CustomTool] entries.
 */
data class ParsedShortcut(
    val key: Key,
    val ctrlOrMeta: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
    val displayLabel: String,
) {
    /**
     * Returns true if the given key properties match this shortcut combination.
     */
    fun matches(
        key: Key,
        type: KeyEventType,
        isCtrlPressed: Boolean,
        isMetaPressed: Boolean,
        isAltPressed: Boolean,
        isShiftPressed: Boolean,
    ): Boolean {
        if (type != KeyEventType.KeyDown) return false
        if (this.key != key) return false
        val hasCtrlOrMeta = isCtrlPressed || isMetaPressed
        return hasCtrlOrMeta == ctrlOrMeta && isAltPressed == alt && isShiftPressed == shift
    }

    /**
     * Returns true if the given Compose [KeyEvent] matches this shortcut combination.
     */
    fun matches(event: KeyEvent): Boolean =
        matches(
            key = event.key,
            type = event.type,
            isCtrlPressed = event.isCtrlPressed,
            isMetaPressed = event.isMetaPressed,
            isAltPressed = event.isAltPressed,
            isShiftPressed = event.isShiftPressed,
        )
}

/**
 * Parses, normalizes, and matches keyboard shortcut strings such as `"Alt+O"`,
 * `"Ctrl+Shift+B"`, or `"F8"`.
 */
object ToolShortcutParser {
    /** Built-in shortcut for the "Open in Browser" action. */
    const val OPEN_IN_BROWSER_SHORTCUT: String = "Alt+O"

    private val letterKeys: Map<String, Key> =
        mapOf(
            "A" to Key.A,
            "B" to Key.B,
            "C" to Key.C,
            "D" to Key.D,
            "E" to Key.E,
            "F" to Key.F,
            "G" to Key.G,
            "H" to Key.H,
            "I" to Key.I,
            "J" to Key.J,
            "K" to Key.K,
            "L" to Key.L,
            "M" to Key.M,
            "N" to Key.N,
            "O" to Key.O,
            "P" to Key.P,
            "Q" to Key.Q,
            "R" to Key.R,
            "S" to Key.S,
            "T" to Key.T,
            "U" to Key.U,
            "V" to Key.V,
            "W" to Key.W,
            "X" to Key.X,
            "Y" to Key.Y,
            "Z" to Key.Z,
        )

    private val digitKeys: Map<String, Key> =
        mapOf(
            "0" to Key.Zero,
            "1" to Key.One,
            "2" to Key.Two,
            "3" to Key.Three,
            "4" to Key.Four,
            "5" to Key.Five,
            "6" to Key.Six,
            "7" to Key.Seven,
            "8" to Key.Eight,
            "9" to Key.Nine,
        )

    private val functionKeys: Map<String, Key> =
        mapOf(
            "F1" to Key.F1,
            "F2" to Key.F2,
            "F3" to Key.F3,
            "F4" to Key.F4,
            "F5" to Key.F5,
            "F6" to Key.F6,
            "F7" to Key.F7,
            "F8" to Key.F8,
            "F9" to Key.F9,
            "F10" to Key.F10,
            "F11" to Key.F11,
            "F12" to Key.F12,
        )

    private val allNamedKeys: Map<String, Key> = letterKeys + digitKeys + functionKeys

    val openInBrowserShortcut: ParsedShortcut by lazy {
        parse(OPEN_IN_BROWSER_SHORTCUT)
            ?: error("Invalid built-in OPEN_IN_BROWSER_SHORTCUT")
    }

    /**
     * Parses a shortcut string into a [ParsedShortcut], or returns `null` if invalid.
     *
     * Requires at least one modifier (`Ctrl`, `Cmd`/`Meta`, `Alt`) for non-function keys
     * so single letters/digits never hijack typing. Function keys (`F1`..`F12`) may be used
     * with or without modifiers.
     */
    fun parse(raw: String?): ParsedShortcut? {
        if (raw.isNullOrBlank()) return null
        val tokens =
            raw.split('+', '-')
                .map { it.trim().uppercase() }
                .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null

        var ctrl = false
        var alt = false
        var shift = false
        var keyToken: String? = null

        for (token in tokens) {
            when (token) {
                "CTRL", "CONTROL", "CMD", "COMMAND", "META", "SUPER" -> ctrl = true
                "ALT", "OPTION" -> alt = true
                "SHIFT" -> shift = true
                else -> {
                    if (keyToken != null) return null
                    keyToken = token
                }
            }
        }

        val resolvedToken = keyToken ?: return null
        val key = allNamedKeys[resolvedToken] ?: return null
        val isFunctionKey = resolvedToken in functionKeys
        if (!isFunctionKey && !ctrl && !alt) {
            return null
        }

        val label =
            buildList {
                if (ctrl) add("Ctrl")
                if (alt) add("Alt")
                if (shift) add("Shift")
                add(resolvedToken)
            }.joinToString("+")

        return ParsedShortcut(
            key = key,
            ctrlOrMeta = ctrl,
            alt = alt,
            shift = shift,
            displayLabel = label,
        )
    }

    /**
     * Normalizes a valid shortcut string to canonical display form (e.g. `"alt+o"` -> `"Alt+O"`),
     * or returns `null` if blank or invalid.
     */
    fun normalize(raw: String?): String? = parse(raw)?.displayLabel

    private val reservedShortcuts: Map<String, String> =
        mapOf(
            OPEN_IN_BROWSER_SHORTCUT to "Open in Browser",
            "Ctrl+F" to "Catalog Search",
            "Ctrl+E" to "EZEntry",
            "Ctrl+1" to "Catalog Navigation",
            "Ctrl+2" to "Inventory Navigation",
            "Ctrl+3" to "Sets Navigation",
            "Ctrl+4" to "Page Sets Navigation",
            "Ctrl+5" to "Reports Navigation",
            "F1" to "Catalog Navigation",
            "F2" to "Inventory Navigation",
            "F4" to "Sets Navigation",
            "F5" to "Page Sets Navigation",
            "F6" to "Reports Navigation",
        )

    /**
     * Returns a human-readable warning if [normalizedShortcut] collides with a built-in app shortcut,
     * or `null` if there is no known conflict.
     */
    fun conflictWarning(normalizedShortcut: String?): String? {
        val label = normalizedShortcut ?: return null
        val owner = reservedShortcuts[label] ?: return null
        return "$label is reserved by built-in \"$owner\" and may not fire."
    }

    /**
     * Finds the first tool in [tools] whose configured shortcut matches [event].
     */
    fun findMatchingTool(
        event: KeyEvent,
        tools: List<org.edranor.omnix.core.domain.tools.CustomTool>,
    ): org.edranor.omnix.core.domain.tools.CustomTool? {
        if (event.type != KeyEventType.KeyDown) return null
        return tools.firstOrNull { tool ->
            val parsed = parse(tool.shortcut) ?: return@firstOrNull false
            parsed.matches(event)
        }
    }
}

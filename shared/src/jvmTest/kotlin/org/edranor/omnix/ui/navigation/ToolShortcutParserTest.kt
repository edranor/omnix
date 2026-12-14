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
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToolShortcutParserTest {
    @Test
    fun parseNormalizesValidShortcuts() {
        assertEquals("Alt+O", ToolShortcutParser.normalize("alt+o"))
        assertEquals("Ctrl+Shift+G", ToolShortcutParser.normalize("cmd + shift + g"))
        assertEquals("Ctrl+Alt+1", ToolShortcutParser.normalize("control-option-1"))
        assertEquals("F8", ToolShortcutParser.normalize("f8"))
        assertEquals("Ctrl+F9", ToolShortcutParser.normalize("ctrl+f9"))
    }

    @Test
    fun parseRejectsUnmodifiedNonFunctionKeysAndInvalidStrings() {
        assertNull(ToolShortcutParser.parse(""))
        assertNull(ToolShortcutParser.parse("   "))
        assertNull(ToolShortcutParser.parse("O"))
        assertNull(ToolShortcutParser.parse("Shift+O"))
        assertNull(ToolShortcutParser.parse("Alt+Ctrl"))
        assertNull(ToolShortcutParser.parse("Alt+O+P"))
        assertNull(ToolShortcutParser.parse("Alt+UnknownKey"))
    }

    @Test
    fun matchesHonorsModifiersAndKeyDownOnly() {
        val shortcut = ToolShortcutParser.openInBrowserShortcut
        assertNotNull(shortcut)
        assertEquals("Alt+O", shortcut.displayLabel)

        assertTrue(
            shortcut.matches(
                key = Key.O,
                type = KeyEventType.KeyDown,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = true,
                isShiftPressed = false,
            ),
        )
        // KeyUp must not match
        assertFalse(
            shortcut.matches(
                key = Key.O,
                type = KeyEventType.KeyUp,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = true,
                isShiftPressed = false,
            ),
        )
        // Extra modifier must not match
        assertFalse(
            shortcut.matches(
                key = Key.O,
                type = KeyEventType.KeyDown,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = true,
                isShiftPressed = false,
            ),
        )
    }

    @Test
    fun conflictWarningFlagsReservedShortcutsOnly() {
        assertNotNull(ToolShortcutParser.conflictWarning("Alt+O"))
        assertNotNull(ToolShortcutParser.conflictWarning("Ctrl+F"))
        assertNotNull(ToolShortcutParser.conflictWarning("F1"))
        assertNull(ToolShortcutParser.conflictWarning("Alt+B"))
        assertNull(ToolShortcutParser.conflictWarning("F8"))
        assertNull(ToolShortcutParser.conflictWarning(null))
    }
}

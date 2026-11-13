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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationKeyHandlerTest {
    @Test
    fun testGetNavigationShortcutBadge_disabledModeReturnsNull() {
        NavigationShortcutTarget.entries.forEach { target ->
            assertNull(getNavigationShortcutBadge(target, NavigationShortcutsMode.DISABLED))
        }
    }

    @Test
    fun testGetNavigationShortcutBadge_bothMode() {
        assertEquals("Ctrl+1 · F1", getNavigationShortcutBadge(NavigationShortcutTarget.CATALOG, NavigationShortcutsMode.BOTH))
        assertEquals("Ctrl+2 · F2", getNavigationShortcutBadge(NavigationShortcutTarget.INVENTORY, NavigationShortcutsMode.BOTH))
        assertEquals("Ctrl+3 · F4", getNavigationShortcutBadge(NavigationShortcutTarget.SETS, NavigationShortcutsMode.BOTH))
        assertEquals("Ctrl+4 · F5", getNavigationShortcutBadge(NavigationShortcutTarget.PAGE_SETS, NavigationShortcutsMode.BOTH))
        assertEquals("Ctrl+5 · F6", getNavigationShortcutBadge(NavigationShortcutTarget.REPORTS, NavigationShortcutsMode.BOTH))
    }

    @Test
    fun testGetNavigationShortcutBadge_standardMode() {
        assertEquals("Ctrl+1", getNavigationShortcutBadge(NavigationShortcutTarget.CATALOG, NavigationShortcutsMode.STANDARD))
        assertEquals("Ctrl+2", getNavigationShortcutBadge(NavigationShortcutTarget.INVENTORY, NavigationShortcutsMode.STANDARD))
        assertEquals("Ctrl+3", getNavigationShortcutBadge(NavigationShortcutTarget.SETS, NavigationShortcutsMode.STANDARD))
        assertEquals("Ctrl+4", getNavigationShortcutBadge(NavigationShortcutTarget.PAGE_SETS, NavigationShortcutsMode.STANDARD))
        assertEquals("Ctrl+5", getNavigationShortcutBadge(NavigationShortcutTarget.REPORTS, NavigationShortcutsMode.STANDARD))
    }

    @Test
    fun testGetNavigationShortcutBadge_functionKeysMode() {
        assertEquals("F1", getNavigationShortcutBadge(NavigationShortcutTarget.CATALOG, NavigationShortcutsMode.FUNCTION_KEYS))
        assertEquals("F2", getNavigationShortcutBadge(NavigationShortcutTarget.INVENTORY, NavigationShortcutsMode.FUNCTION_KEYS))
        assertEquals("F4", getNavigationShortcutBadge(NavigationShortcutTarget.SETS, NavigationShortcutsMode.FUNCTION_KEYS))
        assertEquals("F5", getNavigationShortcutBadge(NavigationShortcutTarget.PAGE_SETS, NavigationShortcutsMode.FUNCTION_KEYS))
        assertEquals("F6", getNavigationShortcutBadge(NavigationShortcutTarget.REPORTS, NavigationShortcutsMode.FUNCTION_KEYS))
    }

    @Test
    fun testHandleNavigationKey_disabledModeIgnoresAll() {
        var navigatedTo: AppDestination? = null

        val handled =
            handleNavigationKey(
                key = Key.One,
                type = KeyEventType.KeyUp,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.DISABLED,
            ) { navigatedTo = it }

        assertFalse(handled)
        assertNull(navigatedTo)
    }

    @Test
    fun testHandleNavigationKey_ignoresKeyDownEvents() {
        var navigatedTo: AppDestination? = null

        val handled =
            handleNavigationKey(
                key = Key.F1,
                type = KeyEventType.KeyDown,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.BOTH,
            ) { navigatedTo = it }

        assertFalse(handled)
        assertNull(navigatedTo)
    }

    @Test
    fun testHandleNavigationKey_standardCtrlShortcuts() {
        val targets =
            listOf(
                Key.One to AppDestination.Catalog::class,
                Key.Two to AppDestination.Inventory::class,
                Key.Three to AppDestination.Sets::class,
                Key.Four to AppDestination.PageSets::class,
                Key.Five to AppDestination.Reports::class,
            )

        for ((key, expectedClass) in targets) {
            var navigatedTo: AppDestination? = null

            val handled =
                handleNavigationKey(
                    key = key,
                    type = KeyEventType.KeyUp,
                    isCtrlPressed = true,
                    isMetaPressed = false,
                    isAltPressed = false,
                    mode = NavigationShortcutsMode.STANDARD,
                ) { navigatedTo = it }

            assertTrue(handled, "Expected shortcut for key $key to be handled")
            assertTrue(expectedClass.isInstance(navigatedTo), "Expected $expectedClass but was $navigatedTo")
        }
    }

    @Test
    fun testHandleNavigationKey_standardMetaShortcuts() {
        var navigatedTo: AppDestination? = null

        val handled =
            handleNavigationKey(
                key = Key.One,
                type = KeyEventType.KeyUp,
                isCtrlPressed = false,
                isMetaPressed = true,
                isAltPressed = false,
                mode = NavigationShortcutsMode.STANDARD,
            ) { navigatedTo = it }

        assertTrue(handled)
        assertTrue(navigatedTo is AppDestination.Catalog)
    }

    @Test
    fun testHandleNavigationKey_plainDigitsDoNotNavigate() {
        var navigatedTo: AppDestination? = null

        val handled =
            handleNavigationKey(
                key = Key.One,
                type = KeyEventType.KeyUp,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.STANDARD,
            ) { navigatedTo = it }

        assertFalse(handled)
        assertNull(navigatedTo)
    }

    @Test
    fun testHandleNavigationKey_functionKeys() {
        val targets =
            listOf(
                Key.F1 to AppDestination.Catalog::class,
                Key.F2 to AppDestination.Inventory::class,
                Key.F4 to AppDestination.Sets::class,
                Key.F5 to AppDestination.PageSets::class,
                Key.F6 to AppDestination.Reports::class,
            )

        for ((key, expectedClass) in targets) {
            var navigatedTo: AppDestination? = null

            val handled =
                handleNavigationKey(
                    key = key,
                    type = KeyEventType.KeyUp,
                    isCtrlPressed = false,
                    isMetaPressed = false,
                    isAltPressed = false,
                    mode = NavigationShortcutsMode.FUNCTION_KEYS,
                ) { navigatedTo = it }

            assertTrue(handled, "Expected function key $key to be handled")
            assertTrue(expectedClass.isInstance(navigatedTo), "Expected $expectedClass but was $navigatedTo")
        }
    }

    @Test
    fun testHandleNavigationKey_altF4PreservedForWindowClose() {
        var navigatedTo: AppDestination? = null

        val handled =
            handleNavigationKey(
                key = Key.F4,
                type = KeyEventType.KeyUp,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = true,
                mode = NavigationShortcutsMode.BOTH,
            ) { navigatedTo = it }

        assertFalse(handled, "Alt+F4 must not be consumed by navigation")
        assertNull(navigatedTo)
    }

    @Test
    fun testHandleNavigationKey_modeEnforcement() {
        // Standard mode ignores function keys
        var navigatedTo: AppDestination? = null
        val f1Handled =
            handleNavigationKey(
                key = Key.F1,
                type = KeyEventType.KeyUp,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.STANDARD,
            ) { navigatedTo = it }
        assertFalse(f1Handled)
        assertNull(navigatedTo)

        // Function keys mode ignores Ctrl+digits
        val ctrl1Handled =
            handleNavigationKey(
                key = Key.One,
                type = KeyEventType.KeyUp,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.FUNCTION_KEYS,
            ) { navigatedTo = it }
        assertFalse(ctrl1Handled)
        assertNull(navigatedTo)
    }

    @Test
    fun testHandleNavigationKey_ctrlAndCmdEOpenEZEntry() {
        var openCount = 0
        val ctrlE =
            handleNavigationKey(
                key = Key.E,
                type = KeyEventType.KeyUp,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.STANDARD,
                onOpenEZEntry = { openCount++ },
                onNavigate = {},
            )
        assertTrue(ctrlE)
        assertEquals(1, openCount)

        val cmdE =
            handleNavigationKey(
                key = Key.E,
                type = KeyEventType.KeyUp,
                isCtrlPressed = false,
                isMetaPressed = true,
                isAltPressed = false,
                mode = NavigationShortcutsMode.BOTH,
                onOpenEZEntry = { openCount++ },
                onNavigate = {},
            )
        assertTrue(cmdE)
        assertEquals(2, openCount)

        // Ignored when Alt held or callback is null or disabled
        assertFalse(
            handleNavigationKey(
                key = Key.E,
                type = KeyEventType.KeyUp,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = true,
                mode = NavigationShortcutsMode.BOTH,
                onOpenEZEntry = { openCount++ },
                onNavigate = {},
            ),
        )
        assertFalse(
            handleNavigationKey(
                key = Key.E,
                type = KeyEventType.KeyUp,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.BOTH,
                onOpenEZEntry = null,
                onNavigate = {},
            ),
        )
        assertFalse(
            handleNavigationKey(
                key = Key.E,
                type = KeyEventType.KeyUp,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                mode = NavigationShortcutsMode.DISABLED,
                onOpenEZEntry = { openCount++ },
                onNavigate = {},
            ),
        )
        assertEquals(2, openCount)
    }
}

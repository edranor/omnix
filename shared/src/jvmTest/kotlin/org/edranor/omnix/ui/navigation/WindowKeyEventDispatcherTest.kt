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

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(InternalComposeUiApi::class)
class WindowKeyEventDispatcherTest {
    @AfterTest
    fun tearDown() {
        WindowKeyEventDispatcher.clear()
    }

    private fun ctrlFEvent(): KeyEvent =
        KeyEvent(
            key = Key.F,
            type = KeyEventType.KeyDown,
            isCtrlPressed = true,
        )

    @Test
    fun testDispatch_invokesHandlersInLifoOrderAndStopsWhenConsumed() {
        val callOrder = mutableListOf<String>()

        val unregisterFirst =
            WindowKeyEventDispatcher.register {
                callOrder.add("first")
                true
            }
        val unregisterSecond =
            WindowKeyEventDispatcher.register {
                callOrder.add("second")
                true
            }

        assertTrue(WindowKeyEventDispatcher.dispatch(ctrlFEvent()))
        assertEquals(listOf("second"), callOrder)

        // After unregistering second, first should receive the event
        unregisterSecond()
        callOrder.clear()

        assertTrue(WindowKeyEventDispatcher.dispatch(ctrlFEvent()))
        assertEquals(listOf("first"), callOrder)

        unregisterFirst()
        callOrder.clear()

        assertFalse(WindowKeyEventDispatcher.dispatch(ctrlFEvent()))
        assertEquals(emptyList(), callOrder)
    }

    @Test
    fun testDispatch_fallsThroughWhenHandlerReturnsFalse() {
        val callOrder = mutableListOf<String>()

        WindowKeyEventDispatcher.register {
            callOrder.add("outer")
            true
        }
        WindowKeyEventDispatcher.register {
            callOrder.add("inner")
            false
        }

        assertTrue(WindowKeyEventDispatcher.dispatch(ctrlFEvent()))
        assertEquals(listOf("inner", "outer"), callOrder)
    }
}

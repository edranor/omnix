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

import androidx.compose.ui.input.key.KeyEvent

/**
 * Lightweight window-level key shortcut dispatcher for Desktop `Window(onPreviewKeyEvent = ...)`.
 *
 * In Compose Desktop, `.onPreviewKeyEvent` attached to an inner composable only fires when a
 * descendant of that composable currently holds keyboard focus. Registering screen-level shortcuts
 * here ensures shortcuts such as `Ctrl+F` / `Cmd+F` work reliably even when no inner control is
 * focused (for example, right after closing the Search Bar or clicking an unfocusable area).
 */
object WindowKeyEventDispatcher {
    private val handlers = mutableListOf<(KeyEvent) -> Boolean>()

    /**
     * Registers a key event [handler] and returns an unregister callback for `DisposableEffect`.
     */
    fun register(handler: (KeyEvent) -> Boolean): () -> Unit {
        handlers.add(handler)
        return { handlers.remove(handler) }
    }

    /**
     * Dispatches [event] to registered handlers in LIFO order, stopping at the first handler that
     * consumes it.
     */
    fun dispatch(event: KeyEvent): Boolean {
        val snapshot = handlers.toList()
        for (i in snapshot.indices.reversed()) {
            if (snapshot[i](event)) return true
        }
        return false
    }

    /** Clears all registered handlers (intended for unit tests). */
    internal fun clear() {
        handlers.clear()
    }
}

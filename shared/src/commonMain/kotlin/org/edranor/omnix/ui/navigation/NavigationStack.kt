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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Manages back-stack navigation state across [AppDestination] destinations.
 *
 * @property initialDestination The initial destination at the root of the stack.
 */
class NavigationStack(
    val initialDestination: AppDestination = AppDestination.Catalog,
) {
    private val _stack = mutableStateListOf<AppDestination>(initialDestination)

    /**
     * Read-only view of the current navigation back-stack.
     */
    val stack: List<AppDestination> get() = _stack

    /**
     * The number of destinations currently in the back-stack.
     */
    val size: Int get() = _stack.size

    /**
     * Whether the navigation stack contains more than one destination and can be popped.
     */
    val canPopBack: Boolean get() = _stack.size > 1

    /**
     * The currently active navigation destination at the top of the stack.
     */
    var currentDestination: AppDestination by mutableStateOf(initialDestination)
        private set

    /**
     * Navigates to the specified [destination], pushing it onto the back-stack.
     * If the destination is already at the top of the stack, this is a no-op.
     *
     * @param destination The target destination to navigate to.
     */
    fun navigateTo(destination: AppDestination) {
        if (_stack.lastOrNull() == destination) return
        _stack.add(destination)
        currentDestination = destination
    }

    /**
     * Pops the current destination from the back-stack.
     *
     * If more than one destination is on the stack, the top destination is removed
     * and navigation transitions to the previous destination. If only one destination
     * remains and a [fallback] is provided (and different from current), the stack is
     * replaced with the fallback destination.
     *
     * @param fallback Optional destination to navigate to if the stack cannot be popped further.
     * @return `true` if navigation occurred, `false` otherwise.
     */
    fun popBack(fallback: AppDestination? = null): Boolean {
        if (_stack.size > 1) {
            _stack.removeAt(_stack.lastIndex)
            currentDestination = _stack.last()
            return true
        } else if (fallback != null && currentDestination != fallback) {
            _stack.clear()
            _stack.add(fallback)
            currentDestination = fallback
            return true
        }
        return false
    }

    /**
     * Replaces the entire back-stack with a single [destination].
     *
     * @param destination The destination to reset the stack to.
     */
    fun resetTo(destination: AppDestination) {
        _stack.clear()
        _stack.add(destination)
        currentDestination = destination
    }

    /**
     * Replaces the current top destination on the stack with [destination].
     *
     * @param destination The new top destination.
     */
    fun replaceCurrent(destination: AppDestination) {
        if (_stack.isNotEmpty()) {
            _stack.removeAt(_stack.lastIndex)
        }
        _stack.add(destination)
        currentDestination = destination
    }
}

/**
 * Remembers a [NavigationStack] initialized with [initialDestination].
 *
 * @param initialDestination The initial root destination for the stack.
 * @return Remembered [NavigationStack] instance.
 */
@Composable
fun rememberNavigationStack(initialDestination: AppDestination = AppDestination.Catalog): NavigationStack =
    remember { NavigationStack(initialDestination) }

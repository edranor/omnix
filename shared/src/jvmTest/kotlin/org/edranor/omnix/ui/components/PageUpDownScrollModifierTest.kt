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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PageUpDownScrollModifierTest {
    private class TestScrollableState(
        private val consumeRatio: Float = 1.0f,
    ) : ScrollableState {
        var lastScrolledAmount: Float = 0f
        var totalScrolledAmount: Float = 0f
        override val isScrollInProgress: Boolean = false

        override fun dispatchRawDelta(delta: Float): Float = delta

        override suspend fun scroll(
            scrollPriority: MutatePriority,
            block: suspend ScrollScope.() -> Unit,
        ) {
            val scope =
                object : ScrollScope {
                    override fun scrollBy(pixels: Float): Float {
                        val consumed = pixels * consumeRatio
                        lastScrolledAmount = consumed
                        totalScrolledAmount += consumed
                        return consumed
                    }
                }
            scope.block()
        }
    }

    @Test
    fun calculatePageScrollDelta_returnsNinetyPercentForPositiveViewport() {
        assertEquals(720f, calculatePageScrollDelta(800))
        assertEquals(900f, calculatePageScrollDelta(1000))
        assertEquals(90f, calculatePageScrollDelta(100))
    }

    @Test
    fun calculatePageScrollDelta_clampsToMinimumForSmallViewport() {
        assertEquals(50f, calculatePageScrollDelta(30))
        assertEquals(50f, calculatePageScrollDelta(10))
    }

    @Test
    fun calculatePageScrollDelta_returnsDefaultWhenViewportIsZeroOrNegative() {
        assertEquals(500f, calculatePageScrollDelta(0))
        assertEquals(500f, calculatePageScrollDelta(-100))
    }

    @Test
    fun handlePageUpDown_ignoresUnrelatedKeys() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            val consumed =
                handlePageUpDown(
                    key = Key.Enter,
                    keyEventType = KeyEventType.KeyDown,
                    viewportHeight = 800,
                    scrollableState = scrollState,
                    coroutineScope = scope,
                )

            assertFalse(consumed)
            advanceUntilIdle()
            assertEquals(0f, scrollState.totalScrolledAmount)
        }

    @Test
    fun handlePageUpDown_scrollsDownOnPageDown() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            val consumed =
                handlePageUpDown(
                    key = Key.PageDown,
                    keyEventType = KeyEventType.KeyDown,
                    viewportHeight = 800,
                    scrollableState = scrollState,
                    coroutineScope = scope,
                )

            assertTrue(consumed)
            advanceUntilIdle()
            assertEquals(720f, scrollState.totalScrolledAmount)
        }

    @Test
    fun handlePageUpDown_scrollsUpOnPageUp() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            val consumed =
                handlePageUpDown(
                    key = Key.PageUp,
                    keyEventType = KeyEventType.KeyDown,
                    viewportHeight = 800,
                    scrollableState = scrollState,
                    coroutineScope = scope,
                )

            assertTrue(consumed)
            advanceUntilIdle()
            assertEquals(-720f, scrollState.totalScrolledAmount)
        }

    @Test
    fun handlePageUpDown_consumesKeyUpWithoutScrolling() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            val consumed =
                handlePageUpDown(
                    key = Key.PageDown,
                    keyEventType = KeyEventType.KeyUp,
                    viewportHeight = 800,
                    scrollableState = scrollState,
                    coroutineScope = scope,
                )

            assertTrue(consumed)
            advanceUntilIdle()
            assertEquals(0f, scrollState.totalScrolledAmount)
        }

    @Test
    fun handlePageUpDown_scrollsMultipleTimesRepeatedlyWithoutRunaway() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            repeat(5) {
                val consumed =
                    handlePageUpDown(
                        key = Key.PageDown,
                        keyEventType = KeyEventType.KeyDown,
                        viewportHeight = 800,
                        scrollableState = scrollState,
                        coroutineScope = scope,
                    )
                assertTrue(consumed)
            }
            advanceUntilIdle()
            assertEquals(720f * 5, scrollState.totalScrolledAmount)
        }

    @Test
    fun handlePageUpDown_ignoresPageDownWhenModifierPressed() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            val consumed =
                handlePageUpDown(
                    key = Key.PageDown,
                    keyEventType = KeyEventType.KeyDown,
                    viewportHeight = 800,
                    scrollableState = scrollState,
                    coroutineScope = scope,
                    isModifierPressed = true,
                )

            assertFalse(consumed)
            advanceUntilIdle()
            assertEquals(0f, scrollState.totalScrolledAmount)
        }

    @Test
    fun handlePageUpDown_ignoresPageUpWhenModifierPressed() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val scope = TestScope(testDispatcher)
            val scrollState = TestScrollableState()

            val consumed =
                handlePageUpDown(
                    key = Key.PageUp,
                    keyEventType = KeyEventType.KeyDown,
                    viewportHeight = 800,
                    scrollableState = scrollState,
                    coroutineScope = scope,
                    isModifierPressed = true,
                )

            assertFalse(consumed)
            advanceUntilIdle()
            assertEquals(0f, scrollState.totalScrolledAmount)
        }
}

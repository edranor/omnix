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

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val DEFAULT_SCROLL_DELTA = 500f
private const val MIN_SCROLL_DELTA = 50f
private const val VIEWPORT_SCROLL_RATIO = 0.9f

/**
 * Calculates the scroll delta in pixels for a Page Down / Page Up action.
 *
 * Scrolls approximately 90% of the viewport height to provide visual continuity
 * so that the user retains context of their previous position.
 */
fun calculatePageScrollDelta(viewportHeight: Int): Float {
    return if (viewportHeight > 0) {
        (viewportHeight * VIEWPORT_SCROLL_RATIO).coerceAtLeast(MIN_SCROLL_DELTA)
    } else {
        DEFAULT_SCROLL_DELTA
    }
}

/**
 * Handles PageUp and PageDown key navigation for a scrollable container.
 *
 * @param key The key being pressed/released.
 * @param keyEventType Whether this is a KeyDown or KeyUp event.
 * @param viewportHeight The visible height of the scroll container in pixels.
 * @param scrollableState The scrollable state to scroll.
 * @param coroutineScope The coroutine scope to launch the scroll coroutine in.
 * @return True if the key was PageDown/PageUp and was handled, false otherwise.
 */
fun handlePageUpDown(
    key: Key,
    keyEventType: KeyEventType,
    viewportHeight: Int,
    scrollableState: ScrollableState,
    coroutineScope: CoroutineScope,
    isModifierPressed: Boolean = false,
): Boolean {
    if (isModifierPressed) return false
    if (key == Key.PageDown || key == Key.PageUp) {
        if (keyEventType == KeyEventType.KeyDown) {
            val delta = calculatePageScrollDelta(viewportHeight)
            val scrollAmount = if (key == Key.PageDown) delta else -delta
            coroutineScope.launch {
                scrollableState.scrollBy(scrollAmount)
            }
        }
        return true
    }
    return false
}

/**
 * Handles PageUp and PageDown key navigation for a scrollable container,
 * with optional backward-compatible onNextPage parameter.
 */
fun handlePageUpDown(
    key: Key,
    keyEventType: KeyEventType,
    viewportHeight: Int,
    scrollableState: ScrollableState,
    coroutineScope: CoroutineScope,
    onNextPage: (() -> Unit)?,
): Boolean =
    handlePageUpDown(
        key = key,
        keyEventType = keyEventType,
        viewportHeight = viewportHeight,
        scrollableState = scrollableState,
        coroutineScope = coroutineScope,
        isModifierPressed = false,
    )

/**
 * Handles PageUp and PageDown key events for a scrollable container.
 *
 * Ignores key events if Ctrl, Alt, or Meta are pressed to avoid conflicting
 * with standard shortcuts (e.g. Ctrl+PageDown tab navigation).
 *
 * @param keyEvent The key event being intercepted.
 * @param viewportHeight The visible height of the scroll container in pixels.
 * @param scrollableState The scrollable state to scroll.
 * @param coroutineScope The coroutine scope to launch the scroll coroutine in.
 * @return True if the key event was consumed, false otherwise.
 */
fun handlePageUpDownKeyEvent(
    keyEvent: KeyEvent,
    viewportHeight: Int,
    scrollableState: ScrollableState,
    coroutineScope: CoroutineScope,
): Boolean {
    val isModifier = keyEvent.isCtrlPressed || keyEvent.isAltPressed || keyEvent.isMetaPressed
    return handlePageUpDown(
        key = keyEvent.key,
        keyEventType = keyEvent.type,
        viewportHeight = viewportHeight,
        scrollableState = scrollableState,
        coroutineScope = coroutineScope,
        isModifierPressed = isModifier,
    )
}

/**
 * Handles PageUp and PageDown key events with optional backward-compatible onNextPage parameter.
 */
fun handlePageUpDownKeyEvent(
    keyEvent: KeyEvent,
    viewportHeight: Int,
    scrollableState: ScrollableState,
    coroutineScope: CoroutineScope,
    onNextPage: (() -> Unit)?,
): Boolean =
    handlePageUpDownKeyEvent(
        keyEvent = keyEvent,
        viewportHeight = viewportHeight,
        scrollableState = scrollableState,
        coroutineScope = coroutineScope,
    )

/**
 * Shared modifier builder that attaches focus requester, focusable, pointer interception,
 * and key preview listener for PageUp/PageDown.
 */
@Composable
private fun Modifier.pageUpDownScrollInternal(
    viewportHeight: () -> Int,
    scrollableState: ScrollableState,
    autoFocus: Boolean,
    focusRequester: FocusRequester = remember { FocusRequester() },
): Modifier {
    val coroutineScope = rememberCoroutineScope()

    if (autoFocus) {
        LaunchedEffect(Unit) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignored if focus requester is not attached
            }
            try {
                kotlinx.coroutines.yield()
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    return this
        .focusRequester(focusRequester)
        .focusable()
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press || event.type == PointerEventType.Scroll) {
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
        .onPreviewKeyEvent { keyEvent ->
            handlePageUpDownKeyEvent(
                keyEvent = keyEvent,
                viewportHeight = viewportHeight(),
                scrollableState = scrollableState,
                coroutineScope = coroutineScope,
            )
        }
}

/**
 * Enables Page Down and Page Up key scrolling on a [LazyListState].
 *
 * Automatically requests keyboard focus when [autoFocus] is true, or upon pointer
 * press/scroll over the container, allowing the user to navigate the list page-by-page.
 */
@Composable
fun Modifier.pageUpDownScroll(
    state: LazyListState,
    autoFocus: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
): Modifier =
    pageUpDownScrollInternal(
        viewportHeight = { state.layoutInfo.viewportSize.height },
        scrollableState = state,
        autoFocus = autoFocus,
        focusRequester = focusRequester,
    )

/**
 * Backward-compatible overload with onNextPage parameter.
 */
@Composable
fun Modifier.pageUpDownScroll(
    state: LazyListState,
    onNextPage: (() -> Unit)?,
): Modifier = pageUpDownScroll(state = state, autoFocus = true)

/**
 * Enables Page Down and Page Up key scrolling on a [LazyGridState].
 *
 * Automatically requests keyboard focus when [autoFocus] is true, or upon pointer
 * press/scroll over the container, allowing the user to navigate the grid page-by-page.
 */
@Composable
fun Modifier.pageUpDownScroll(
    state: LazyGridState,
    autoFocus: Boolean = true,
    focusRequester: FocusRequester = remember { FocusRequester() },
): Modifier =
    pageUpDownScrollInternal(
        viewportHeight = { state.layoutInfo.viewportSize.height },
        scrollableState = state,
        autoFocus = autoFocus,
        focusRequester = focusRequester,
    )

/**
 * Backward-compatible overload with onNextPage parameter.
 */
@Composable
fun Modifier.pageUpDownScroll(
    state: LazyGridState,
    onNextPage: (() -> Unit)?,
): Modifier = pageUpDownScroll(state = state, autoFocus = true)

/**
 * Enables Page Down and Page Up key scrolling on a [ScrollState].
 *
 * Automatically requests keyboard focus when [autoFocus] is true, or upon pointer
 * press/scroll over the container, allowing the user to navigate the scrollable container page-by-page.
 */
@Composable
fun Modifier.pageUpDownScroll(
    state: ScrollState,
    autoFocus: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
): Modifier =
    pageUpDownScrollInternal(
        viewportHeight = { state.viewportSize },
        scrollableState = state,
        autoFocus = autoFocus,
        focusRequester = focusRequester,
    )

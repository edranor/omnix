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

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.MutatePriority
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

/**
 * Creates and remembers a [TooltipState] that delays displaying the tooltip by [delayMillis]
 * during hover interactions, preventing unwanted flashing when skimming the cursor over items.
 *
 * @param delayMillis Delay before displaying the tooltip in milliseconds. Default is 500ms.
 * @param initialIsVisible Whether the tooltip is initially visible.
 * @param isPersistent Whether the tooltip should remain visible until dismissed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberDelayedTooltipState(
    delayMillis: Long = 500L,
    initialIsVisible: Boolean = false,
    isPersistent: Boolean = false,
): TooltipState {
    val baseState =
        rememberTooltipState(
            initialIsVisible = initialIsVisible,
            isPersistent = isPersistent,
        )
    return remember(baseState, delayMillis) {
        DelayedTooltipState(baseState, delayMillis)
    }
}

/**
 * A [TooltipState] wrapper that introduces a configurable delay before showing the tooltip.
 * If dismissed before the delay finishes, the tooltip will not be shown.
 *
 * @param delegate Underlying [TooltipState] implementation.
 * @param delayMillis Delay in milliseconds before delegating [show].
 */
@OptIn(ExperimentalMaterial3Api::class)
class DelayedTooltipState(
    private val delegate: TooltipState,
    private val delayMillis: Long = 500L,
) : TooltipState {
    private var currentShowId = 0L

    override val transition: MutableTransitionState<Boolean>
        get() = delegate.transition

    override val isVisible: Boolean
        get() = delegate.isVisible

    override val isPersistent: Boolean
        get() = delegate.isPersistent

    override suspend fun show(mutatePriority: MutatePriority) {
        val showId = ++currentShowId
        if (!delegate.isVisible && delayMillis > 0L) {
            delay(delayMillis)
        }
        if (showId == currentShowId) {
            delegate.show(mutatePriority)
        }
    }

    override fun dismiss() {
        currentShowId++
        delegate.dismiss()
    }

    override fun onDispose() {
        currentShowId++
        delegate.onDispose()
    }
}

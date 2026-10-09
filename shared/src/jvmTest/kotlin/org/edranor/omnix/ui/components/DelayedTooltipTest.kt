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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalMaterial3Api::class, ExperimentalCoroutinesApi::class)
class DelayedTooltipTest {
    private class FakeTooltipState(
        override var isVisible: Boolean = false,
        override val isPersistent: Boolean = false,
    ) : TooltipState {
        override val transition: MutableTransitionState<Boolean> = MutableTransitionState(isVisible)
        var showCount = 0
        var dismissCount = 0

        override suspend fun show(mutatePriority: MutatePriority) {
            showCount++
            isVisible = true
            transition.targetState = true
        }

        override fun dismiss() {
            dismissCount++
            isVisible = false
            transition.targetState = false
        }

        override fun onDispose() {
            // No-op for test fake
        }
    }

    @Test
    fun testDelayedTooltipState_showsOnlyAfterConfiguredDelay() =
        runTest {
            val fake = FakeTooltipState()
            val delayedState = DelayedTooltipState(fake, delayMillis = 500L)

            val job = launch { delayedState.show() }
            runCurrent()

            // At 0ms, not shown
            assertEquals(0, fake.showCount)
            assertFalse(delayedState.isVisible)

            // At 250ms, still not shown
            advanceTimeBy(250)
            runCurrent()
            assertEquals(0, fake.showCount)
            assertFalse(delayedState.isVisible)

            // At 500ms, delay expires and show() is invoked
            advanceTimeBy(250)
            runCurrent()
            assertEquals(1, fake.showCount)
            assertTrue(delayedState.isVisible)

            job.cancel()
        }

    @Test
    fun testDelayedTooltipState_dismissBeforeDelay_preventsShowingTooltip() =
        runTest {
            val fake = FakeTooltipState()
            val delayedState = DelayedTooltipState(fake, delayMillis = 500L)

            val job = launch { delayedState.show() }
            runCurrent()

            // Cursor moves over element for 200ms then leaves
            advanceTimeBy(200)
            runCurrent()
            assertEquals(0, fake.showCount)

            // User moves cursor away before delay finishes
            delayedState.dismiss()
            runCurrent()

            // Wait past the original 500ms delay
            advanceTimeBy(500)
            runCurrent()

            // Tooltip should never have been shown
            assertEquals(0, fake.showCount)
            assertFalse(delayedState.isVisible)

            job.cancel()
        }

    @Test
    fun testDelayedTooltipState_dismissWhenVisible_delegatesDismiss() =
        runTest {
            val fake = FakeTooltipState()
            val delayedState = DelayedTooltipState(fake, delayMillis = 400L)

            val job = launch { delayedState.show() }
            advanceTimeBy(400)
            runCurrent()

            assertEquals(1, fake.showCount)
            assertTrue(delayedState.isVisible)

            delayedState.dismiss()
            assertEquals(1, fake.dismissCount)
            assertFalse(delayedState.isVisible)

            job.cancel()
        }

    @Test
    fun testDelayedTooltipState_reEnterResetsDelay() =
        runTest {
            val fake = FakeTooltipState()
            val delayedState = DelayedTooltipState(fake, delayMillis = 500L)

            // First enter
            val job1 = launch { delayedState.show() }
            advanceTimeBy(300)
            runCurrent()
            assertEquals(0, fake.showCount)

            // Quick exit then re-enter
            delayedState.dismiss()
            job1.cancel()
            val job2 = launch { delayedState.show() }
            runCurrent()

            // 300ms into the second enter (total 600ms elapsed), still shouldn't be shown
            advanceTimeBy(300)
            runCurrent()
            assertEquals(0, fake.showCount)

            // At 500ms into the second enter, it should show
            advanceTimeBy(200)
            runCurrent()
            assertEquals(1, fake.showCount)

            job2.cancel()
        }
}

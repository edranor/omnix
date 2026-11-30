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

package org.edranor.omnix.core.events

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/**
 * Central event bus interface for broadcasting and subscribing to [OmnixEvent] lifecycle events.
 */
interface OmnixEventBus {
    /** Shared flow of all application lifecycle events. */
    val events: SharedFlow<OmnixEvent>

    /** Emits a new [OmnixEvent] asynchronously. */
    fun emit(event: OmnixEvent)
}

/**
 * Default in-memory implementation of [OmnixEventBus] using a buffered [MutableSharedFlow].
 */
class DefaultOmnixEventBus(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
) : OmnixEventBus {
    private val _events =
        MutableSharedFlow<OmnixEvent>(
            extraBufferCapacity = 64,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val events: SharedFlow<OmnixEvent> = _events.asSharedFlow()

    override fun emit(event: OmnixEvent) {
        if (!_events.tryEmit(event)) {
            scope.launch {
                _events.emit(event)
            }
        }
    }
}

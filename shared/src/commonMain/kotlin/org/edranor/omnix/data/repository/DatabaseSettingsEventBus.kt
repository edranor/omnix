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

package org.edranor.omnix.data.repository

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * A simple event bus to notify ViewModels when global system settings have been bulk-imported,
 * so they can refresh their in-memory state without restarting the application.
 */
@Deprecated("Prefer injecting repository reactive flows or an injected event bus.")
object DatabaseSettingsEventBus {
    private val _importEvents =
        MutableSharedFlow<Unit>(
            extraBufferCapacity = 10,
            onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
        )

    /**
     * Shared flow emitting notifications whenever database settings are imported.
     */
    val importEvents: SharedFlow<Unit> = _importEvents

    /**
     * Emits an event indicating database settings have been imported.
     */
    fun notifySettingsImported() {
        try {
            _importEvents.tryEmit(Unit)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _categoryEvents =
        MutableSharedFlow<String>(
            extraBufferCapacity = 10,
            onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
        )

    /**
     * Shared flow emitting the ID of a category that has been updated or reconfigured.
     */
    val categoryEvents: SharedFlow<String> = _categoryEvents

    /**
     * Emits an update event for the given category ID.
     *
     * @param categoryId Unique identifier of the updated category.
     */
    fun notifyCategoryUpdated(categoryId: String) {
        try {
            _categoryEvents.tryEmit(categoryId)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _referenceItemEvents =
        MutableSharedFlow<String>(
            extraBufferCapacity = 10,
            onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
        )

    /**
     * Shared flow emitting the ID of a reference item that has been updated or deleted.
     */
    val referenceItemEvents: SharedFlow<String> = _referenceItemEvents

    /**
     * Emits an update event for the given reference item ID.
     *
     * @param itemId Unique identifier of the updated reference item.
     */
    fun notifyReferenceItemUpdated(itemId: String = "") {
        try {
            _referenceItemEvents.tryEmit(itemId)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }
}

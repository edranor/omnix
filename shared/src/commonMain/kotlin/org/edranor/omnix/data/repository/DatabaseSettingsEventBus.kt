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
object DatabaseSettingsEventBus {
    private val _importEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val importEvents: SharedFlow<Unit> = _importEvents

    fun notifySettingsImported() {
        _importEvents.tryEmit(Unit)
    }

    private val _categoryEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val categoryEvents: SharedFlow<String> = _categoryEvents

    fun notifyCategoryUpdated(categoryId: String) {
        _categoryEvents.tryEmit(categoryId)
    }
}

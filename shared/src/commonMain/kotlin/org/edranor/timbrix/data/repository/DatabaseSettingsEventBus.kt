package org.edranor.timbrix.data.repository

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
}

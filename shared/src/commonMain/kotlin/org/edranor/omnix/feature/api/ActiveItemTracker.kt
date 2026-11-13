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

package org.edranor.omnix.feature.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/**
 * Metadata snapshot of the reference item currently open on the user's screen.
 *
 * @property id The unique identifier of the active reference item.
 * @property title The title or headline of the item.
 * @property catalogCode Primary catalog identification code if available.
 * @property categoryId Category ID the item belongs to.
 */
@Serializable
data class ActiveItemInfo(
    val id: String,
    val title: String,
    val catalogCode: String? = null,
    val categoryId: String? = null,
)

/**
 * Tracks the reference item currently active in the user interface.
 * Used by external integrations (such as the Chrome Clipper or mobile camera bridge)
 * to associate incoming photos and data with the item currently viewed on screen.
 */
interface ActiveItemTracker {
    /** Observable state of the currently active item, or null if no item is open. */
    val activeItem: StateFlow<ActiveItemInfo?>

    /** Sets or updates the active item information. */
    fun setActiveItem(info: ActiveItemInfo?)

    /** Clears the active item when navigating away from an item details screen. */
    fun clearActiveItem()

    /**
     * Registers or clears a transient specimen-photo receiver (used by Omnix EZEntry) so
     * `/api/upload-photo` and `/camera` can route captured photos into the open intake buffer.
     */
    fun setSpecimenPhotoReceiver(handler: ((bytes: ByteArray, filename: String) -> Unit)?) {}

    /**
     * Returns true when a transient specimen-photo receiver is currently registered.
     */
    fun hasSpecimenPhotoReceiver(): Boolean = false

    /**
     * Delivers an incoming photo payload to the transient specimen-photo receiver if registered.
     *
     * @return true if the receiver accepted the photo, false if none is registered.
     */
    fun deliverSpecimenPhoto(
        bytes: ByteArray,
        filename: String,
    ): Boolean = false
}

/**
 * Thread-safe default implementation of [ActiveItemTracker].
 */
class DefaultActiveItemTracker : ActiveItemTracker {
    private val _activeItem = MutableStateFlow<ActiveItemInfo?>(null)
    override val activeItem: StateFlow<ActiveItemInfo?> = _activeItem.asStateFlow()

    private val specimenPhotoReceiver = MutableStateFlow<((bytes: ByteArray, filename: String) -> Unit)?>(null)

    override fun setActiveItem(info: ActiveItemInfo?) {
        _activeItem.value = info
    }

    override fun clearActiveItem() {
        _activeItem.value = null
    }

    override fun setSpecimenPhotoReceiver(handler: ((bytes: ByteArray, filename: String) -> Unit)?) {
        specimenPhotoReceiver.value = handler
    }

    override fun hasSpecimenPhotoReceiver(): Boolean = specimenPhotoReceiver.value != null

    override fun deliverSpecimenPhoto(
        bytes: ByteArray,
        filename: String,
    ): Boolean {
        val receiver = specimenPhotoReceiver.value ?: return false
        receiver(bytes, filename)
        return true
    }
}

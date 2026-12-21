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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Metadata snapshot of the reference item currently open on the user's screen.
 *
 * @property id The unique identifier of the active reference item.
 * @property title The title or headline of the item.
 * @property catalogCode Primary catalog identification code if available.
 * @property categoryId Category ID the item belongs to.
 * @property externalUrl External catalog URL (e.g. Colnect link) if available.
 * @property hasImage Whether the item currently has a primary image attached.
 */
@Serializable
data class ActiveItemInfo(
    val id: String,
    val title: String,
    val catalogCode: String? = null,
    val categoryId: String? = null,
    val externalUrl: String? = null,
    val hasImage: Boolean? = null,
) {
    companion object {
        /** Builds an [ActiveItemInfo] snapshot from a [ReferenceItemModel]. */
        fun from(item: ReferenceItemModel): ActiveItemInfo =
            ActiveItemInfo(
                id = item.id,
                title = item.displayTitle,
                catalogCode = item.catalogCode,
                categoryId = item.categoryId?.value,
                externalUrl = item.getExternalUrl(),
                hasImage = !item.primaryImage.isNullOrBlank(),
            )
    }
}

/**
 * Snapshot of the ordered browser-clipping queue seeded from the current catalog/list view.
 *
 * @property itemIds Ordered list of reference item IDs in the queue.
 * @property currentIndex Zero-based index of the currently active item in [itemIds], or `-1`.
 */
@Serializable
data class ClipQueueState(
    val itemIds: List<String> = emptyList(),
    val currentIndex: Int = -1,
) {
    /** Total number of items in the queue. */
    val total: Int get() = itemIds.size

    /** One-based position of the active item in the queue, or null when unset. */
    val position: Int? get() = if (currentIndex in itemIds.indices) currentIndex + 1 else null

    /** True when there is at least one item after [currentIndex]. */
    val hasNext: Boolean get() = currentIndex in 0 until itemIds.lastIndex

    /** True when there is at least one item before [currentIndex]. */
    val hasPrev: Boolean get() = currentIndex > 0 && itemIds.isNotEmpty()
}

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

    /** Observable state of the current browser-clipping item queue. */
    val clipQueue: StateFlow<ClipQueueState>
        get() = MutableStateFlow(ClipQueueState())

    /**
     * Emits the target reference item ID whenever an external caller (such as the browser
     * clipper's Next/Prev controls) steps the queue position via [updateQueuePosition].
     */
    val queueStepEvents: Flow<String>
        get() = emptyFlow()

    /**
     * Seeds or replaces the ordered clip queue and positions it at [currentItemId].
     */
    fun setClipQueue(
        itemIds: List<String>,
        currentItemId: String,
    ) {}

    /**
     * Updates both the queue cursor to [newIndex] and the active item metadata to [activeInfo].
     */
    fun updateQueuePosition(
        newIndex: Int,
        activeInfo: ActiveItemInfo,
    ) {
        setActiveItem(activeInfo)
    }

    /** Clears the browser-clipping queue. */
    fun clearClipQueue() {}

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

    private val _clipQueue = MutableStateFlow(ClipQueueState())
    override val clipQueue: StateFlow<ClipQueueState> = _clipQueue.asStateFlow()

    private val _queueStepEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val queueStepEvents: SharedFlow<String> = _queueStepEvents.asSharedFlow()

    private val specimenPhotoReceiver = MutableStateFlow<((bytes: ByteArray, filename: String) -> Unit)?>(null)

    override fun setActiveItem(info: ActiveItemInfo?) {
        _activeItem.value = info
        if (info != null) {
            _clipQueue.update { current ->
                val idx = current.itemIds.indexOf(info.id)
                if (idx >= 0 && idx != current.currentIndex) {
                    current.copy(currentIndex = idx)
                } else {
                    current
                }
            }
        }
    }

    override fun clearActiveItem() {
        _activeItem.value = null
    }

    override fun setClipQueue(
        itemIds: List<String>,
        currentItemId: String,
    ) {
        val deduped = itemIds.distinct()
        val index = deduped.indexOf(currentItemId)
        _clipQueue.value =
            if (deduped.isEmpty()) {
                ClipQueueState()
            } else {
                ClipQueueState(itemIds = deduped, currentIndex = index)
            }
    }

    override fun updateQueuePosition(
        newIndex: Int,
        activeInfo: ActiveItemInfo,
    ) {
        _clipQueue.update { current ->
            if (newIndex in current.itemIds.indices) {
                current.copy(currentIndex = newIndex)
            } else {
                current
            }
        }
        _activeItem.value = activeInfo
        _queueStepEvents.tryEmit(activeInfo.id)
    }

    override fun clearClipQueue() {
        _clipQueue.value = ClipQueueState()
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

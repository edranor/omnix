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

package org.edranor.omnix.core.eventbus

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Event bus interface to notify ViewModels and components when global system settings,
 * categories, or reference items are imported or updated.
 */
interface AppEventBus {
    /**
     * Shared flow emitting notifications whenever database settings are imported.
     */
    val importEvents: SharedFlow<Unit>

    /**
     * Shared flow emitting the ID of a category that has been updated or reconfigured.
     */
    val categoryEvents: SharedFlow<String>

    /**
     * Shared flow emitting the ID of a reference item that has been updated or deleted.
     */
    val referenceItemEvents: SharedFlow<String>

    /**
     * Emits an event indicating database settings have been imported.
     */
    fun notifySettingsImported()

    /**
     * Emits an update event for the given category ID.
     *
     * @param categoryId Unique identifier of the updated category.
     */
    fun notifyCategoryUpdated(categoryId: String)

    /**
     * Emits an update event for the given reference item ID.
     *
     * @param itemId Unique identifier of the updated reference item.
     */
    fun notifyReferenceItemUpdated(itemId: String = "")

    /**
     * Shared flow emitting AI stamp identification results.
     */
    val aiIdentificationEvents: SharedFlow<AiIdentificationEvent>

    /**
     * Emits an AI stamp identification event.
     */
    fun notifyAiIdentified(
        data: org.edranor.omnix.core.domain.tools.AiIdentificationData,
        queryImageBase64: String? = null,
    )

    /**
     * Shared flow emitting visual similarity search results payloads.
     */
    val visualSearchEvents: SharedFlow<org.edranor.omnix.feature.catalog.domain.VisualSearchPayload>

    /**
     * Emits a visual similarity search results event.
     */
    fun notifyVisualSearchResults(payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload)

    /**
     * Shared flow emitting mobile sync merge events.
     */
    val syncMergeEvents: SharedFlow<SyncMergeEvent>

    /**
     * Emits a mobile sync merge completion event.
     */
    fun notifySyncMerge(event: SyncMergeEvent)

    /**
     * Shared flow emitting requests to open (and optionally edit) a specific item from external tools
     * such as the Storefront browser extension.
     */
    val openItemEvents: SharedFlow<OpenItemEvent>

    /**
     * Emits a request to navigate to and optionally edit a specific item.
     */
    fun notifyOpenItem(event: OpenItemEvent)
}

/**
 * Event requesting Omnix to open a specific reference or inventory item in the UI.
 */
data class OpenItemEvent(
    val referenceItemId: String? = null,
    val inventoryItemId: String? = null,
    val openEditDialog: Boolean = true,
    val requestId: Long = 0L,
)

/**
 * Event notifying UI components that mobile field acquisitions have been merged into the master database.
 */
data class SyncMergeEvent(
    val deviceId: String,
    val mergedCount: Int,
    val message: String,
    val timestamp: String = "",
)

/**
 * Event containing structured AI stamp identification results and an optional preview image.
 */
data class AiIdentificationEvent(
    val data: org.edranor.omnix.core.domain.tools.AiIdentificationData,
    val queryImageBase64: String? = null,
)

/**
 * Default in-memory implementation of [AppEventBus] using buffered [MutableSharedFlow]s.
 */
class DefaultAppEventBus : AppEventBus {
    private val _importEvents =
        MutableSharedFlow<Unit>(
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val importEvents: SharedFlow<Unit> = _importEvents

    override fun notifySettingsImported() {
        try {
            _importEvents.tryEmit(Unit)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _categoryEvents =
        MutableSharedFlow<String>(
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val categoryEvents: SharedFlow<String> = _categoryEvents

    override fun notifyCategoryUpdated(categoryId: String) {
        try {
            _categoryEvents.tryEmit(categoryId)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _referenceItemEvents =
        MutableSharedFlow<String>(
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val referenceItemEvents: SharedFlow<String> = _referenceItemEvents

    override fun notifyReferenceItemUpdated(itemId: String) {
        try {
            _referenceItemEvents.tryEmit(itemId)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _aiIdentificationEvents =
        MutableSharedFlow<AiIdentificationEvent>(
            replay = 1,
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val aiIdentificationEvents: SharedFlow<AiIdentificationEvent> = _aiIdentificationEvents

    override fun notifyAiIdentified(
        data: org.edranor.omnix.core.domain.tools.AiIdentificationData,
        queryImageBase64: String?,
    ) {
        try {
            _aiIdentificationEvents.tryEmit(AiIdentificationEvent(data, queryImageBase64))
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _visualSearchEvents =
        MutableSharedFlow<org.edranor.omnix.feature.catalog.domain.VisualSearchPayload>(
            replay = 1,
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val visualSearchEvents: SharedFlow<org.edranor.omnix.feature.catalog.domain.VisualSearchPayload> = _visualSearchEvents

    override fun notifyVisualSearchResults(payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload) {
        try {
            _visualSearchEvents.tryEmit(payload)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _syncMergeEvents =
        MutableSharedFlow<SyncMergeEvent>(
            replay = 1,
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val syncMergeEvents: SharedFlow<SyncMergeEvent> = _syncMergeEvents

    override fun notifySyncMerge(event: SyncMergeEvent) {
        try {
            _syncMergeEvents.tryEmit(event)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }

    private val _openItemEvents =
        MutableSharedFlow<OpenItemEvent>(
            extraBufferCapacity = 10,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    override val openItemEvents: SharedFlow<OpenItemEvent> = _openItemEvents

    override fun notifyOpenItem(event: OpenItemEvent) {
        try {
            _openItemEvents.tryEmit(event)
        } catch (_: Throwable) {
            // Ignore subscriber dispatch failures in unit test environments
        }
    }
}

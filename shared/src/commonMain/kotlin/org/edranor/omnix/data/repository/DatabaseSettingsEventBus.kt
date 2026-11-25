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

import kotlinx.coroutines.flow.SharedFlow
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.eventbus.DefaultAppEventBus

/**
 * A simple event bus to notify ViewModels when global system settings have been bulk-imported,
 * so they can refresh their in-memory state without restarting the application.
 */
@Deprecated("Prefer injecting AppEventBus instead of accessing DatabaseSettingsEventBus singleton directly.")
object DatabaseSettingsEventBus : AppEventBus {
    internal var defaultInstance: AppEventBus = DefaultAppEventBus()

    /**
     * Shared flow emitting notifications whenever database settings are imported.
     */
    override val importEvents: SharedFlow<Unit>
        get() = defaultInstance.importEvents

    /**
     * Emits an event indicating database settings have been imported.
     */
    override fun notifySettingsImported() {
        defaultInstance.notifySettingsImported()
    }

    /**
     * Shared flow emitting the ID of a category that has been updated or reconfigured.
     */
    override val categoryEvents: SharedFlow<String>
        get() = defaultInstance.categoryEvents

    /**
     * Emits an update event for the given category ID.
     *
     * @param categoryId Unique identifier of the updated category.
     */
    override fun notifyCategoryUpdated(categoryId: String) {
        defaultInstance.notifyCategoryUpdated(categoryId)
    }

    /**
     * Shared flow emitting the ID of a reference item that has been updated or deleted.
     */
    override val referenceItemEvents: SharedFlow<String>
        get() = defaultInstance.referenceItemEvents

    /**
     * Emits an update event for the given reference item ID.
     *
     * @param itemId Unique identifier of the updated reference item.
     */
    override fun notifyReferenceItemUpdated(itemId: String) {
        defaultInstance.notifyReferenceItemUpdated(itemId)
    }

    override val aiIdentificationEvents: SharedFlow<org.edranor.omnix.core.eventbus.AiIdentificationEvent>
        get() = defaultInstance.aiIdentificationEvents

    override fun notifyAiIdentified(
        data: org.edranor.omnix.core.domain.tools.AiIdentificationData,
        queryImageBase64: String?,
    ) {
        defaultInstance.notifyAiIdentified(data, queryImageBase64)
    }

    override val visualSearchEvents: SharedFlow<org.edranor.omnix.feature.catalog.domain.VisualSearchPayload>
        get() = defaultInstance.visualSearchEvents

    override fun notifyVisualSearchResults(payload: org.edranor.omnix.feature.catalog.domain.VisualSearchPayload) {
        defaultInstance.notifyVisualSearchResults(payload)
    }

    override val syncMergeEvents: SharedFlow<org.edranor.omnix.core.eventbus.SyncMergeEvent>
        get() = defaultInstance.syncMergeEvents

    override fun notifySyncMerge(event: org.edranor.omnix.core.eventbus.SyncMergeEvent) {
        defaultInstance.notifySyncMerge(event)
    }

    override val openItemEvents: SharedFlow<org.edranor.omnix.core.eventbus.OpenItemEvent>
        get() = defaultInstance.openItemEvents

    override fun notifyOpenItem(event: org.edranor.omnix.core.eventbus.OpenItemEvent) {
        defaultInstance.notifyOpenItem(event)
    }
}

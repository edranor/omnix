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

package org.edranor.omnix.feature.sync.domain

import org.edranor.omnix.feature.inventory.domain.InventoryItemModel

/**
 * Service tracking offline field modifications to be sent to desktop during two-way sync.
 */
interface SyncDeltaTracker {
    /**
     * Records an inventory item addition or update.
     *
     * @param item The inventory item modified or added.
     * @param isUpdate True if this modifies an existing item, false if newly acquired.
     */
    fun recordInventoryItem(
        item: InventoryItemModel,
        isUpdate: Boolean,
    )

    /**
     * Records multiple inventory item additions in bulk.
     *
     * @param items List of inventory items added.
     */
    fun recordInventoryItems(items: List<InventoryItemModel>)

    /**
     * Records an image capture attached to an inventory item.
     *
     * @param id The inventory item image ID.
     * @param inventoryItemId The associated inventory item ID.
     * @param imageHash SHA-256 hash of the image.
     * @param base64Data Optional base64-encoded image data.
     * @param originalFilename Optional source filename.
     * @param caption Optional user caption.
     * @param isPrimary Flag indicating if this is the primary specimen image.
     * @param sortOrder Display order index.
     */
    @Suppress("LongParameterList")
    fun recordInventoryItemImage(
        id: String,
        inventoryItemId: String,
        imageHash: String,
        base64Data: String? = null,
        originalFilename: String? = null,
        caption: String? = null,
        isPrimary: Long = 1L,
        sortOrder: Long = 0L,
    )

    /**
     * Records a note attached to a reference item or inventory item.
     *
     * @param id Note identifier.
     * @param noteDate ISO date string.
     * @param noteDateNum Numeric date representation.
     * @param title Optional title of the note.
     * @param content Body text of the note.
     * @param referenceItemId Optional reference item ID.
     * @param inventoryItemId Optional inventory item ID.
     */
    @Suppress("LongParameterList")
    fun recordNote(
        id: String,
        noteDate: String,
        noteDateNum: Long,
        title: String?,
        content: String,
        referenceItemId: String? = null,
        inventoryItemId: String? = null,
    )

    /**
     * Returns the count of pending deltas awaiting synchronization.
     *
     * @return Number of pending delta records.
     */
    fun getPendingCount(): Long

    /**
     * Compiles all pending delta records into a [SyncDeltaPayload].
     *
     * @param deviceId Identifier of this mobile client device.
     * @param token Ephemeral pairing token.
     * @return Prepared [SyncDeltaPayload] containing all pending changes.
     */
    fun buildPayload(
        deviceId: String = "",
        token: String? = null,
    ): SyncDeltaPayload

    /**
     * Removes the specified delta records after successful merge on desktop.
     *
     * @param ids Identifiers of the merged delta rows.
     */
    fun clearDeltas(ids: List<String>)

    /**
     * Clears all recorded deltas.
     */
    fun clearAllDeltas()
}

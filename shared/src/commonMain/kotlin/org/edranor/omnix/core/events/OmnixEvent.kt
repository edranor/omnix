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

/**
 * Base interface for all application domain lifecycle events fired across Omnix.
 */
sealed interface OmnixEvent {
    /**
     * Fired when an image has been added, replaced, or updated.
     *
     * @property hash The SHA-256 content hash of the image.
     * @property referenceItemId Optional ID of the reference item linked to this image.
     * @property inventoryItemId Optional ID of the inventory item linked to this image.
     */
    data class ImageChanged(
        val hash: String,
        val referenceItemId: String? = null,
        val inventoryItemId: String? = null,
    ) : OmnixEvent

    /**
     * Fired when a catalog item has been created or imported.
     *
     * @property itemId The ID of the imported or created reference item.
     * @property categoryId Optional category ID the item belongs to.
     */
    data class ItemImported(
        val itemId: String,
        val categoryId: String? = null,
    ) : OmnixEvent
}

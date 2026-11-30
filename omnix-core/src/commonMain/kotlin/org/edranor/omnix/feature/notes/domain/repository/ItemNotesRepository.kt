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

package org.edranor.omnix.feature.notes.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.notes.domain.ItemNoteModel

/**
 * Repository interface for managing dated notes on reference items and inventory items.
 */
interface ItemNotesRepository {
    /**
     * Observes the reverse-chronological list of dated notes for a catalog reference item.
     */
    fun getNotesForReferenceItem(referenceItemId: String): Flow<List<ItemNoteModel>>

    /**
     * Saves or updates a note on a reference item.
     */
    suspend fun saveReferenceItemNote(note: ItemNoteModel)

    /**
     * Deletes a note from a reference item.
     */
    suspend fun deleteReferenceItemNote(noteId: String)

    /**
     * Observes the reverse-chronological list of dated notes for an inventory item specimen.
     */
    fun getNotesForInventoryItem(inventoryItemId: String): Flow<List<ItemNoteModel>>

    /**
     * Saves or updates a note on an inventory item.
     */
    suspend fun saveInventoryItemNote(note: ItemNoteModel)

    /**
     * Deletes a note from an inventory item.
     */
    suspend fun deleteInventoryItemNote(noteId: String)

    /**
     * Deletes all system-generated publishing/validation notes for a single inventory item,
     * preserving user-created notes.
     */
    suspend fun deleteSystemNotesForInventoryItem(inventoryItemId: String) {}

    /**
     * Deletes all system-generated publishing/validation notes across all inventory items,
     * preserving user-created notes.
     */
    suspend fun deleteAllSystemNotes() {}
}

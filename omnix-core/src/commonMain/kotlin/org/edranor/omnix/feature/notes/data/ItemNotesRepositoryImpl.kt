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

package org.edranor.omnix.feature.notes.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.Inventory_item_note
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.database.Reference_item_note
import org.edranor.omnix.feature.notes.domain.ItemNoteModel
import org.edranor.omnix.feature.notes.domain.repository.ItemNotesRepository

/**
 * Implementation of [ItemNotesRepository] backed by SQLDelight database tables.
 */
class ItemNotesRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ItemNotesRepository {
    private val queries = database.itemNotesQueries

    override fun getNotesForReferenceItem(referenceItemId: String): Flow<List<ItemNoteModel>> =
        queries.getNotesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun saveReferenceItemNote(note: ItemNoteModel): Unit =
        withContext(dispatcher) {
            queries.insertReferenceItemNote(
                id = note.id,
                reference_item_id = note.itemId,
                note_date = note.date,
                note_date_num = note.dateNum,
                title = note.title?.takeIf { it.isNotBlank() },
                content = note.content,
                created_at = note.createdAt,
            )
        }

    override suspend fun deleteReferenceItemNote(noteId: String): Unit =
        withContext(dispatcher) {
            queries.deleteReferenceItemNote(noteId)
        }

    override fun getNotesForInventoryItem(inventoryItemId: String): Flow<List<ItemNoteModel>> =
        queries.getNotesForInventoryItem(inventoryItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun saveInventoryItemNote(note: ItemNoteModel): Unit =
        withContext(dispatcher) {
            queries.insertInventoryItemNote(
                id = note.id,
                inventory_item_id = note.itemId,
                note_date = note.date,
                note_date_num = note.dateNum,
                title = note.title?.takeIf { it.isNotBlank() },
                content = note.content,
                created_at = note.createdAt,
            )
        }

    override suspend fun deleteInventoryItemNote(noteId: String): Unit =
        withContext(dispatcher) {
            queries.deleteInventoryItemNote(noteId)
        }

    override suspend fun deleteSystemNotesForInventoryItem(inventoryItemId: String): Unit =
        withContext(dispatcher) {
            queries.deleteSystemNotesForInventoryItem(inventoryItemId)
        }

    override suspend fun deleteAllSystemNotes(): Unit =
        withContext(dispatcher) {
            queries.deleteAllSystemInventoryNotes()
        }

    private fun Reference_item_note.toDomainModel(): ItemNoteModel =
        ItemNoteModel(
            id = id,
            itemId = reference_item_id,
            date = note_date,
            dateNum = note_date_num,
            title = title,
            content = content,
            createdAt = created_at,
            updatedAt = updated_at,
        )

    private fun Inventory_item_note.toDomainModel(): ItemNoteModel =
        ItemNoteModel(
            id = id,
            itemId = inventory_item_id,
            date = note_date,
            dateNum = note_date_num,
            title = title,
            content = content,
            createdAt = created_at,
            updatedAt = updated_at,
        )
}

/**
 * Factory function for creating an [ItemNotesRepository] instance.
 */
fun ItemNotesRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): ItemNotesRepository = ItemNotesRepositoryImpl(database, dispatcher)

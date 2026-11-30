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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.notes.domain.ItemNoteModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemNotesRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ItemNotesRepositoryImpl

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ItemNotesRepositoryImpl(database, Dispatchers.Unconfined)

        // Seed a reference item and an inventory item
        database.collectiblesQueries.insertReferenceItem(
            id = "ref_test_item",
            data_source_id = "src1",
            data_source_item_id = "rti1",
            category_id = "stamps",
            country_id = null,
            title = "Test Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101L,
            face_value = "10p",
            face_value_num = 0.10,
            denomination_id = null,
            details = "{}",
        )

        database.collectiblesQueries.insertInventoryItem(
            id = "inv_test_item",
            reference_item_id = "ref_test_item",
            condition_id = null,
            status = "OWNED",
            acquisition_date = "2024-02-01",
            acquisition_date_num = 20240201L,
            acquired_from = "Dealer",
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
            custom_attributes = "{}",
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testReferenceItemNotesCRUD() =
        runBlocking {
            val initialNotes = repository.getNotesForReferenceItem("ref_test_item").first()
            assertTrue(initialNotes.isEmpty())

            val note1 =
                ItemNoteModel(
                    id = "note_1",
                    itemId = "ref_test_item",
                    date = "2024-01-10",
                    dateNum = 20240110L,
                    title = "Early research",
                    content = "Found references in 1937 catalogue.",
                )
            val note2 =
                ItemNoteModel(
                    id = "note_2",
                    itemId = "ref_test_item",
                    date = "2024-08-20",
                    dateNum = 20240820L,
                    title = null,
                    content = "Auction comparison done.",
                )

            repository.saveReferenceItemNote(note1)
            repository.saveReferenceItemNote(note2)

            val notes = repository.getNotesForReferenceItem("ref_test_item").first()
            assertEquals(2, notes.size)
            // Reverse-chronological order: note2 (August) then note1 (January)
            assertEquals("note_2", notes[0].id)
            assertNull(notes[0].title)
            assertEquals("Auction comparison done.", notes[0].content)

            assertEquals("note_1", notes[1].id)
            assertEquals("Early research", notes[1].title)

            // Update note1
            val updatedNote1 = note1.copy(title = "Updated research", content = "Found additional info.")
            repository.saveReferenceItemNote(updatedNote1)

            val updatedNotes = repository.getNotesForReferenceItem("ref_test_item").first()
            val fetchedUpdatedNote1 = updatedNotes.first { it.id == "note_1" }
            assertEquals("Updated research", fetchedUpdatedNote1.title)
            assertEquals("Found additional info.", fetchedUpdatedNote1.content)

            // Delete note2
            repository.deleteReferenceItemNote("note_2")
            val remainingNotes = repository.getNotesForReferenceItem("ref_test_item").first()
            assertEquals(1, remainingNotes.size)
            assertEquals("note_1", remainingNotes[0].id)
        }

    @Test
    fun testInventoryItemNotesCRUD() =
        runBlocking {
            val initialNotes = repository.getNotesForInventoryItem("inv_test_item").first()
            assertTrue(initialNotes.isEmpty())

            val noteA =
                ItemNoteModel(
                    id = "inv_note_a",
                    itemId = "inv_test_item",
                    date = "2024-03-01",
                    dateNum = 20240301L,
                    title = "Grading inspection",
                    content = "Very fine centering, original gum.",
                )
            val noteB =
                ItemNoteModel(
                    id = "inv_note_b",
                    itemId = "inv_test_item",
                    date = "2024-07-15",
                    dateNum = 20240715L,
                    title = "Storage update",
                    content = "Moved to safe deposit box.",
                )

            repository.saveInventoryItemNote(noteA)
            repository.saveInventoryItemNote(noteB)

            val notes = repository.getNotesForInventoryItem("inv_test_item").first()
            assertEquals(2, notes.size)
            // Reverse-chronological order: noteB (July) before noteA (March)
            assertEquals("inv_note_b", notes[0].id)
            assertEquals("Storage update", notes[0].title)

            assertEquals("inv_note_a", notes[1].id)
            assertEquals("Grading inspection", notes[1].title)

            // Delete noteA
            repository.deleteInventoryItemNote("inv_note_a")
            val remainingNotes = repository.getNotesForInventoryItem("inv_test_item").first()
            assertEquals(1, remainingNotes.size)
            assertEquals("inv_note_b", remainingNotes[0].id)
        }
}

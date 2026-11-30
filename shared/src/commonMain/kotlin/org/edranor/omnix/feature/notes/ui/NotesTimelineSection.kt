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

package org.edranor.omnix.feature.notes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.getCurrentIsoDate
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.notes.domain.ItemNoteModel
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * A reverse-chronological timeline UI section displaying dated notes for an item.
 *
 * @param notes The list of notes to display.
 * @param onSaveNote Invoked when a note is added or updated.
 * @param onDeleteNote Invoked when a note is deleted.
 * @param modifier The layout modifier.
 * @param title The title of the timeline section.
 * @param emptyMessage Message displayed when no notes exist.
 * @param targetItemId Identifier of the item these notes belong to.
 * @param onClearSystemNotes Optional callback invoked to clear system-generated notes.
 */
@Composable
fun NotesTimelineSection(
    notes: List<ItemNoteModel>,
    onSaveNote: (ItemNoteModel) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Notes",
    emptyMessage: String = "No dated notes recorded yet.",
    targetItemId: String = "",
    onClearSystemNotes: ((clearAllItems: Boolean) -> Unit)? = null,
) {
    var noteToEdit by remember { mutableStateOf<ItemNoteModel?>(null) }
    var isCreatingNewNote by remember { mutableStateOf(false) }
    var noteToDeleteId by remember { mutableStateOf<String?>(null) }
    var isConfirmingClearSystemNotes by remember { mutableStateOf(false) }
    val systemNoteCount = remember(notes) { notes.count { it.isSystemNote } }

    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (notes.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${notes.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onClearSystemNotes != null && systemNoteCount > 0) {
                    OutlinedButton(
                        onClick = { isConfirmingClearSystemNotes = true },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear System Notes ($systemNoteCount)")
                    }
                }

                FilledTonalButton(
                    onClick = { isCreatingNewNote = true },
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Note")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (notes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = { isCreatingNewNote = true },
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add First Note")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onEdit = { noteToEdit = note },
                        onDelete = { noteToDeleteId = note.id },
                    )
                }
            }
        }
    }

    if (isCreatingNewNote) {
        AddEditNoteDialog(
            initialNote = null,
            targetItemId = targetItemId,
            onDismiss = { isCreatingNewNote = false },
            onSave = { newNote ->
                onSaveNote(newNote)
                isCreatingNewNote = false
            },
        )
    }

    noteToEdit?.let { note ->
        AddEditNoteDialog(
            initialNote = note,
            targetItemId = note.itemId,
            onDismiss = { noteToEdit = null },
            onSave = { updatedNote ->
                onSaveNote(updatedNote)
                noteToEdit = null
            },
        )
    }

    noteToDeleteId?.let { noteId ->
        AlertDialog(
            onDismissRequest = { noteToDeleteId = null },
            title = { Text("Delete Note") },
            text = { Text("Are you sure you want to delete this note? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote(noteId)
                        noteToDeleteId = null
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDeleteId = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (isConfirmingClearSystemNotes && onClearSystemNotes != null) {
        AlertDialog(
            onDismissRequest = { isConfirmingClearSystemNotes = false },
            title = { Text("Clear System Notes") },
            text = {
                Text(
                    "Delete system-generated publishing and validation notes while preserving all user-created notes?\n\n" +
                        "You can clear the $systemNoteCount system note(s) on this item, or clear system notes across all items in the database.",
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onClearSystemNotes(true)
                            isConfirmingClearSystemNotes = false
                        },
                    ) {
                        Text("Clear All Items")
                    }
                    Button(
                        onClick = {
                            onClearSystemNotes(false)
                            isConfirmingClearSystemNotes = false
                        },
                    ) {
                        Text("Clear This Item ($systemNoteCount)")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingClearSystemNotes = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun NoteCard(
    note: ItemNoteModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = note.date,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TooltipIconButton(
                        text = "Edit Note",
                        onClick = onEdit,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TooltipIconButton(
                        text = "Delete Note",
                        onClick = onDelete,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete Note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val noteTitle = note.title
            if (!noteTitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = noteTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AddEditNoteDialog(
    initialNote: ItemNoteModel?,
    targetItemId: String,
    onDismiss: () -> Unit,
    onSave: (ItemNoteModel) -> Unit,
) {
    var noteDate by remember { mutableStateOf(initialNote?.date ?: getCurrentIsoDate()) }
    var noteTitle by remember { mutableStateOf(initialNote?.title ?: "") }
    var noteContent by remember { mutableStateOf(initialNote?.content ?: "") }

    val isEditing = initialNote != null
    val canSave = noteContent.isNotBlank() && noteDate.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Edit Note" else "Add Note")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = noteDate,
                    onValueChange = { noteDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    trailingIcon = {
                        TextButton(onClick = { noteDate = getCurrentIsoDate() }) {
                            Text("Today")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Title (Optional)") },
                    placeholder = { Text("e.g. Provenance, Condition check, Re-evaluation") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = noteContent,
                    onValueChange = { noteContent = it },
                    label = { Text("Note Content") },
                    placeholder = { Text("Enter details about this item...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        val dateNum = parseDateToNum(noteDate) ?: 0L
                        val note =
                            ItemNoteModel(
                                id = initialNote?.id ?: generateUuidString(),
                                itemId = initialNote?.itemId ?: targetItemId,
                                date = noteDate.trim(),
                                dateNum = dateNum,
                                title = noteTitle.trim().takeIf { it.isNotBlank() },
                                content = noteContent.trim(),
                                createdAt = initialNote?.createdAt,
                                updatedAt = null,
                            )
                        onSave(note)
                    }
                },
                enabled = canSave,
            ) {
                Text(if (isEditing) "Save" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

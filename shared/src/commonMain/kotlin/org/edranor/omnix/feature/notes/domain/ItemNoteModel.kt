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

package org.edranor.omnix.feature.notes.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing a dated note attached to a reference or inventory item.
 *
 * @property id Unique identifier for the note.
 * @property itemId Identifier of the parent reference or inventory item.
 * @property date ISO-8601 formatted date of the note/event (e.g. "YYYY-MM-DD").
 * @property dateNum Integer representation for sorting (e.g. YYYYMMDD).
 * @property title Optional headline or subject line for quick identification.
 * @property content Full body text of the note.
 * @property createdAt Timestamp when the note was created.
 * @property updatedAt Timestamp when the note was last modified.
 */
@Serializable
data class ItemNoteModel(
    val id: String,
    val itemId: String,
    val date: String,
    val dateNum: Long,
    val title: String? = null,
    val content: String,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

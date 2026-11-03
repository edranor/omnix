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

package org.edranor.omnix

/**
 * Encapsulates live progress information during single or batch data import routines.
 *
 * @property currentFileIndex 1-based index of the file currently being processed.
 * @property totalFiles Total number of files selected in the batch import queue.
 * @property currentFileName Display name of the active file being imported.
 * @property itemsProcessed Number of records processed / imported so far for this file.
 * @property itemsTotal Total number of items declared in the file header or discovered during parsing.
 * @property stageDescription User-facing label describing current stage (e.g. "Parsing JSON", "Importing records").
 */
data class ImportProgressState(
    val currentFileIndex: Int,
    val totalFiles: Int,
    val currentFileName: String,
    val itemsProcessed: Int = 0,
    val itemsTotal: Int = 0,
    val stageDescription: String? = null,
)

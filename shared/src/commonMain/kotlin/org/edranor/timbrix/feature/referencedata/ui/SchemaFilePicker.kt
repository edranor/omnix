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

package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.runtime.Composable

/**
 * Provides a platform-specific file picker launcher for exporting schema JSON files.
 *
 * @param onExportComplete Callback invoked with true if the export succeeded, false otherwise.
 * @return A function that takes a (fileName, jsonContent) to initiate the save dialog.
 */
@Composable
expect fun rememberSchemaExportLauncher(onExportComplete: (Boolean) -> Unit): (String, String) -> Unit

/**
 * Provides a platform-specific file picker launcher for importing schema JSON files.
 *
 * @param onFilePicked Callback invoked with the selected file's raw JSON content, or null if cancelled.
 * @return A function to initiate the file open dialog.
 */
@Composable
expect fun rememberSchemaImportLauncher(onFilePicked: (String?) -> Unit): () -> Unit

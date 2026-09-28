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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.runtime.Composable

/**
 * Provides a platform-specific file picker launcher for exporting page sets.
 *
 * @param onExportComplete Callback invoked with success flag and saved path (or null).
 * @return A function accepting (content, defaultFileName) to trigger native file save.
 */
@Composable
expect fun rememberPageSetExportLauncher(onExportComplete: (Boolean, String?) -> Unit = { _, _ -> }): (String, String) -> Unit

/**
 * Provides a platform-specific file picker launcher for importing page sets.
 *
 * @param onFileLoaded Callback invoked with the imported file content string (or null if cancelled).
 * @return A parameterless launcher function to trigger native file selection.
 */
@Composable
expect fun rememberPageSetImportLauncher(onFileLoaded: (String?) -> Unit): () -> Unit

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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.Composable

/**
 * Provides a platform-specific file export launcher for writing image byte arrays to the file system.
 *
 * @param onExportComplete Callback invoked with success flag and the absolute saved file path (or null).
 * @return A function that takes (bytes, defaultFileName) to open the native save dialog and write the file.
 */
@Composable
expect fun rememberImageExportLauncher(onExportComplete: (Boolean, String?) -> Unit = { _, _ -> }): (ByteArray, String) -> Unit

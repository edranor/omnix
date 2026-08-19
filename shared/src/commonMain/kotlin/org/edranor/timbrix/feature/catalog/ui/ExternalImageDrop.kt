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

package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.ui.Modifier

/**
 * Adds drag-and-drop capability to a composable to accept external images dropped from the file system.
 *
 * @param onDragStateChanged Callback invoked with `true` when a valid drag enters the component bounds,
 * and `false` when it exits or ends.
 * @param onDrop Callback invoked with the raw byte array of the image when successfully dropped.
 */
expect fun Modifier.onExternalImageDrop(
    onDragStateChanged: (Boolean) -> Unit = {},
    onDrop: (imageBytes: ByteArray) -> Unit,
): Modifier

/**
 * Indicates whether the current platform supports external image drag-and-drop.
 */
expect val supportsExternalImageDrop: Boolean

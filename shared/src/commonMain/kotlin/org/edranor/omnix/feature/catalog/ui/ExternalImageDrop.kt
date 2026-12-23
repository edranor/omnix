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

/**
 * Represents a dropped external image payload encoded at high resolution.
 *
 * @property bytes Encoded JPEG bytes ready for persistence.
 * @property filename Original source filename.
 */
data class DroppedImageFile(
    val bytes: ByteArray,
    val filename: String,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DroppedImageFile) return false
        return filename == other.filename && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = 31 * bytes.contentHashCode() + filename.hashCode()
}

/**
 * Adds multi-file external image drag-and-drop support, scaling images only if larger than [maxDimensionPx].
 */
expect fun Modifier.onExternalMultiImageDrop(
    maxDimensionPx: Int = 2000,
    onDragStateChanged: (Boolean) -> Unit = {},
    onDrop: (List<DroppedImageFile>) -> Unit,
): Modifier

/**
 * Prevents external drag-and-drop events from leaking through a modal dialog to underlying
 * drop targets registered before the dialog opened.
 */
expect fun Modifier.externalDropModalBarrier(): Modifier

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

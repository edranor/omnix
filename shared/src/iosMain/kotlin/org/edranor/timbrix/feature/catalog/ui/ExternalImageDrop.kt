package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.ui.Modifier

actual fun Modifier.onExternalImageDrop(
    onDragStateChanged: (Boolean) -> Unit,
    onDrop: (imageBytes: ByteArray) -> Unit,
): Modifier = this

actual val supportsExternalImageDrop: Boolean = false

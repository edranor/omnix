package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.ui.Modifier

expect fun Modifier.onExternalImageDrop(
    onDragStateChanged: (Boolean) -> Unit = {},
    onDrop: (imageBytes: ByteArray) -> Unit,
): Modifier

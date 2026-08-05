package org.edranor.timbrix.core.utils

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Decodes a raw byte array into an [ImageBitmap] that can be rendered by Compose.
 *
 * @param bytes The raw image byte array.
 * @return The decoded [ImageBitmap], or null if the decoding failed.
 */
expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?

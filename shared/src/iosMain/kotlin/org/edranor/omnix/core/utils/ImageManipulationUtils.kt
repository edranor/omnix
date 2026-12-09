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

package org.edranor.omnix.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIPasteboard
import platform.posix.memcpy

actual val supportsClipboardImagePaste: Boolean = true

/** Reads image bytes from the iOS pasteboard as JPEG, or returns null if none is available. */
@OptIn(ExperimentalForeignApi::class)
actual fun readClipboardImageBytes(): ByteArray? {
    return try {
        val image = UIPasteboard.generalPasteboard.image ?: return null
        val nsData = UIImageJPEGRepresentation(image, 0.90) ?: return null
        val length = nsData.length.toInt()
        if (length <= 0) return null
        val result = ByteArray(length)
        result.usePinned { pinned ->
            memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
        }
        result
    } catch (_: Exception) {
        null
    }
}

/** Rotates encoded image bytes 90 degrees clockwise and returns JPEG bytes, or null on failure. */
actual fun rotateImage90Clockwise(bytes: ByteArray): ByteArray? {
    return try {
        val src = Image.makeFromEncoded(bytes)
        val surface = Surface.makeRasterN32Premul(src.height, src.width)
        val canvas = surface.canvas
        canvas.translate(src.height.toFloat(), 0f)
        canvas.rotate(90f)
        canvas.drawImage(src, 0f, 0f)
        surface.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG, 90)?.bytes
    } catch (_: Exception) {
        null
    }
}

/** Center-crops encoded image bytes into a square and returns JPEG bytes, or null on failure. */
actual fun cropImageCenterSquare(bytes: ByteArray): ByteArray? {
    return try {
        val src = Image.makeFromEncoded(bytes)
        val size = minOf(src.width, src.height)
        if (size <= 0) return null
        val xOffset = -((src.width - size) / 2f)
        val yOffset = -((src.height - size) / 2f)
        val surface = Surface.makeRasterN32Premul(size, size)
        surface.canvas.drawImage(src, xOffset, yOffset)
        surface.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG, 90)?.bytes
    } catch (_: Exception) {
        null
    }
}

/** Reads raw bytes from a local filesystem image [path], or returns null if the file cannot be read. */
@OptIn(ExperimentalForeignApi::class)
actual fun readLocalImageFileBytes(path: String): ByteArray? {
    return try {
        val nsData = NSData.dataWithContentsOfFile(path) ?: return null
        val length = nsData.length.toInt()
        if (length <= 0) return null
        val result = ByteArray(length)
        result.usePinned { pinned ->
            memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
        }
        result
    } catch (_: Exception) {
        null
    }
}

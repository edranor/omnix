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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import java.io.ByteArrayOutputStream
import java.io.File

actual val supportsClipboardImagePaste: Boolean = false

/** Reads clipboard image bytes on Android; returns null because clipboard image paste is unsupported. */
actual fun readClipboardImageBytes(): ByteArray? = null

/** Rotates encoded image bytes 90 degrees clockwise and returns the re-encoded image bytes, or null on failure. */
actual fun rotateImage90Clockwise(bytes: ByteArray): ByteArray? {
    return try {
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        val baos = ByteArrayOutputStream()
        rotated.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        if (rotated !== src) rotated.recycle()
        src.recycle()
        baos.toByteArray()
    } catch (_: Exception) {
        null
    }
}

/** Center-crops encoded image bytes into a square and returns the re-encoded image bytes, or null on failure. */
actual fun cropImageCenterSquare(bytes: ByteArray): ByteArray? {
    return try {
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val size = minOf(src.width, src.height)
        if (size <= 0) {
            src.recycle()
            return null
        }
        val x = (src.width - size) / 2
        val y = (src.height - size) / 2
        val cropped = Bitmap.createBitmap(src, x, y, size, size)
        val baos = ByteArrayOutputStream()
        cropped.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        if (cropped !== src) cropped.recycle()
        src.recycle()
        baos.toByteArray()
    } catch (_: Exception) {
        null
    }
}

/** Reads raw bytes from a local filesystem image [path], or returns null if the file cannot be read. */
actual fun readLocalImageFileBytes(path: String): ByteArray? =
    runCatching { File(path).takeIf { it.isFile && it.canRead() }?.readBytes() }.getOrNull()

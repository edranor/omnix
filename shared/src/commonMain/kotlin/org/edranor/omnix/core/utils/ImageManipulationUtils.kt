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

/**
 * Whether reading bitmap image data directly from the system clipboard is supported on this platform.
 */
expect val supportsClipboardImagePaste: Boolean

/**
 * Reads an image from the system clipboard as encoded JPEG/PNG bytes, or returns null if unavailable.
 */
expect fun readClipboardImageBytes(): ByteArray?

/**
 * Rotates an encoded image 90 degrees clockwise and returns re-encoded JPEG bytes, or null on failure.
 */
expect fun rotateImage90Clockwise(bytes: ByteArray): ByteArray?

/**
 * Center-crops an encoded image to a 1:1 square using `min(width, height)` and returns re-encoded JPEG bytes.
 */
expect fun cropImageCenterSquare(bytes: ByteArray): ByteArray?

/**
 * Reads raw bytes from a local filesystem image [path], or returns null if the file cannot be read.
 */
expect fun readLocalImageFileBytes(path: String): ByteArray?

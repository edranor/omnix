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

package org.edranor.timbrix.core.utils

/**
 * Retrieves the absolute path to the directory where application images are stored.
 *
 * @return The absolute path to the app's images directory as a string.
 */
expect fun getAppImagesDirectory(): String

/**
 * Writes the given byte array to an image file with the specified filename in the app's image directory.
 *
 * @param filename The name of the file to write (e.g., "image.jpg").
 * @param bytes The raw image data to write.
 */
expect fun writeImageFile(
    filename: String,
    bytes: ByteArray,
)

/**
 * Reads the raw byte array of an image file from the app's image directory.
 *
 * @param filename The name of the file to read.
 * @return The raw byte array if the file exists, or null if it does not.
 */
expect fun readImageFile(filename: String): ByteArray?

/**
 * Deletes an image file from the app's image directory.
 *
 * @param filename The name of the file to delete.
 */
expect fun deleteImageFile(filename: String)

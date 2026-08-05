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

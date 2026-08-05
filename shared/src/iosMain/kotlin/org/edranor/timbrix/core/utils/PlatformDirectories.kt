@file:OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package org.edranor.timbrix.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

actual fun getAppImagesDirectory(): String {
    val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
    val documentsDirectory = paths.first() as String
    return "$documentsDirectory/TimbrixImages"
}

@OptIn(ExperimentalForeignApi::class)
actual fun writeImageFile(
    filename: String,
    bytes: ByteArray,
) {
    val dir = getAppImagesDirectory()
    val fileManager = NSFileManager.defaultManager
    if (!fileManager.fileExistsAtPath(dir)) {
        fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    }
    val path = "$dir/$filename"
    val data =
        bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
    data.writeToFile(path, atomically = true)
}

@OptIn(ExperimentalForeignApi::class)
actual fun readImageFile(filename: String): ByteArray? {
    val path = "${getAppImagesDirectory()}/$filename"
    val data = NSData.dataWithContentsOfFile(path) ?: return null
    val bytes = ByteArray(data.length.toInt())
    bytes.usePinned { pinned ->
        memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    return bytes
}

actual fun deleteImageFile(filename: String) {
    val path = "${getAppImagesDirectory()}/$filename"
    NSFileManager.defaultManager.removeItemAtPath(path, null)
}

package org.edranor.timbrix.core.utils

import java.io.File

// Note: Android requires context, so a static function is tricky without Koin injection.
// For now, we will return a hardcoded path relative to standard Android storage or just a stub.
// A better long term solution is to inject Context or DataStore.
actual fun getAppImagesDirectory(): String {
    return "/storage/emulated/0/Documents/Timbrix/Images" // Simplified for now
}

actual fun writeImageFile(
    filename: String,
    bytes: ByteArray,
) {
    val dir = File(getAppImagesDirectory())
    if (!dir.exists()) dir.mkdirs()
    File(dir, filename).writeBytes(bytes)
}

actual fun readImageFile(filename: String): ByteArray? {
    val file = File(getAppImagesDirectory(), filename)
    return if (file.exists()) file.readBytes() else null
}

actual fun deleteImageFile(filename: String) {
    File(getAppImagesDirectory(), filename).delete()
}

package org.edranor.timbrix.core.utils

import java.io.File

actual fun getAppImagesDirectory(): String {
    val userHome = System.getProperty("user.home")
    val dir = File(userHome, ".timbrix/images")
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return dir.absolutePath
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

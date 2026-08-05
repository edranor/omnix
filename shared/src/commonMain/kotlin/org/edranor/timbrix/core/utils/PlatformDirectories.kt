package org.edranor.timbrix.core.utils

expect fun getAppImagesDirectory(): String

expect fun writeImageFile(
    filename: String,
    bytes: ByteArray,
)

expect fun readImageFile(filename: String): ByteArray?

expect fun deleteImageFile(filename: String)

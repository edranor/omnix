package org.edranor.omnix.util

actual fun ByteArray.sha256(): String {
    val md = java.security.MessageDigest.getInstance("SHA-256")
    return md.digest(this).joinToString("") { "%02x".format(it) }
}

package org.edranor.omnix.util

import java.security.MessageDigest

actual fun ByteArray.sha256(): String {
    val md = MessageDigest.getInstance("SHA-256")
    return md.digest(this).joinToString("") { "%02x".format(it) }
}

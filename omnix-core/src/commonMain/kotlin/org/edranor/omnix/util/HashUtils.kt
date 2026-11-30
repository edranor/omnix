package org.edranor.omnix.util

/**
 * Calculates the SHA-256 cryptographic hash of the byte array, formatted as a hexadecimal string.
 *
 * @return 64-character lowercase hex string representation of the SHA-256 hash.
 */
expect fun ByteArray.sha256(): String

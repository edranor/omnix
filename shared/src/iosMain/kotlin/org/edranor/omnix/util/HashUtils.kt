package org.edranor.omnix.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

/**
 * Computes the SHA-256 hash using Apple's native CoreCrypto CC_SHA256.
 */
@OptIn(ExperimentalForeignApi::class)
actual fun ByteArray.sha256(): String {
    if (isEmpty()) {
        return "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    }
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    usePinned { pinnedBytes ->
        digest.usePinned { pinnedDigest ->
            CC_SHA256(
                pinnedBytes.addressOf(0),
                this.size.toUInt(),
                pinnedDigest.addressOf(0),
            )
        }
    }
    return digest.joinToString("") { it.toString(16).padStart(2, '0') }
}

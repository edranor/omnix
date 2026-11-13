package org.edranor.omnix.core.utils

/**
 * Metadata describing an attached flatbed or document scanner.
 */
data class ScannerDeviceInfo(
    val id: String,
    val displayName: String,
    val backend: String,
)

/**
 * Contract for discovering and capturing specimen images from local hardware scanners.
 */
interface DocumentScannerProvider {
    /** Whether hardware document scanning is supported on the active platform. */
    val isSupported: Boolean

    /** Discovers connected hardware scanners available to the current host. */
    suspend fun listScanners(): Result<List<ScannerDeviceInfo>>

    /** Captures a color scan at the requested resolution and returns normalized JPEG bytes. */
    suspend fun scanImage(
        deviceId: String,
        dpi: Int = 300,
    ): Result<ByteArray>
}

/**
 * Platform-specific hardware document scanner bridge.
 */
expect object PlatformDocumentScannerProvider : DocumentScannerProvider {
    override val isSupported: Boolean

    override suspend fun listScanners(): Result<List<ScannerDeviceInfo>>

    override suspend fun scanImage(
        deviceId: String,
        dpi: Int,
    ): Result<ByteArray>
}

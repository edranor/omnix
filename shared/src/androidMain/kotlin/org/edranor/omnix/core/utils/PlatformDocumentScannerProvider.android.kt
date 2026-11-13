package org.edranor.omnix.core.utils

/**
 * Android stub for [DocumentScannerProvider]; local desktop SANE/WIA scanning is unsupported.
 */
actual object PlatformDocumentScannerProvider : DocumentScannerProvider {
    actual override val isSupported: Boolean = false

    actual override suspend fun listScanners(): Result<List<ScannerDeviceInfo>> = Result.success(emptyList())

    actual override suspend fun scanImage(
        deviceId: String,
        dpi: Int,
    ): Result<ByteArray> {
        return Result.failure(
            UnsupportedOperationException("Flatbed scanning is only available on Desktop."),
        )
    }
}

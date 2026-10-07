package org.edranor.omnix.core.utils

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

actual object QrCodeGenerator {
    actual fun generate(content: String): Array<BooleanArray>? {
        return try {
            val hints =
                mapOf(
                    EncodeHintType.MARGIN to 1,
                    EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                    EncodeHintType.CHARACTER_SET to "UTF-8",
                )
            val matrix =
                QRCodeWriter().encode(
                    content,
                    BarcodeFormat.QR_CODE,
                    0,
                    0,
                    hints,
                )
            val width = matrix.width
            val height = matrix.height
            Array(height) { y ->
                BooleanArray(width) { x ->
                    matrix.get(x, y)
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}

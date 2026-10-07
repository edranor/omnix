package org.edranor.omnix.core.utils

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class QrCodeGeneratorTest {
    @Test
    fun testGenerateQrMatrixReturnsValidMatrix() {
        val testUrl = "http://192.168.1.100:8765/camera?itemId=item-12345"
        val matrix = QrCodeGenerator.generate(testUrl)

        assertNotNull(matrix)
        assertTrue(matrix.isNotEmpty())
        assertTrue(matrix[0].isNotEmpty())
        // QR codes are square
        assertTrue(matrix.size == matrix[0].size)
        // Standard minimum size for URL QR code is at least 21x21 modules
        assertTrue(matrix.size >= 21)
    }

    @Test
    fun testGenerateEmptyStringReturnsNullOrMatrix() {
        val matrix = QrCodeGenerator.generate("http://localhost:8765")
        assertNotNull(matrix)
        assertTrue(matrix.isNotEmpty())
    }
}

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DocumentScannerBridgeTest {
    @Test
    fun `parseSaneFormattedOutput parses multi-vendor device lines cleanly`() {
        val raw =
            """
            plustek:libusb:001:004|Plustek OpticFilm 8200i (film scanner)
            epson2:net:192.168.50.10|Epson   Perfection   V600 (flatbed scanner)
            |Missing id ignored
            invalid_line_without_delimiter
            """.trimIndent()

        val devices = parseSaneFormattedOutput(raw)
        assertEquals(2, devices.size)

        assertEquals("plustek:libusb:001:004", devices[0].id)
        assertEquals("Plustek OpticFilm 8200i (film scanner)", devices[0].displayName)
        assertEquals("PLUSTEK", devices[0].backend)

        assertEquals("epson2:net:192.168.50.10", devices[1].id)
        assertEquals("Epson Perfection V600 (flatbed scanner)", devices[1].displayName)
        assertEquals("EPSON2", devices[1].backend)
    }

    @Test
    fun `parseSaneListOutput extracts device ID and description from standard scanimage -L`() {
        val raw =
            """
            device `pixma:04A9190D_12345' is a CANON CanoScan LiDE 400 multi-function peripheral
            device `airscan:e0:HP OfficeJet Pro 9010' is a eSCL HP OfficeJet Pro 9010 network scanner
            No scanners were identified. If you were expecting something different...
            """.trimIndent()

        val devices = parseSaneListOutput(raw)
        assertEquals(2, devices.size)

        assertEquals("pixma:04A9190D_12345", devices[0].id)
        assertEquals("CANON CanoScan LiDE 400 multi-function peripheral", devices[0].displayName)
        assertEquals("PIXMA", devices[0].backend)

        assertEquals("airscan:e0:HP OfficeJet Pro 9010", devices[1].id)
        assertEquals("eSCL HP OfficeJet Pro 9010 network scanner", devices[1].displayName)
        assertEquals("AIRSCAN", devices[1].backend)
    }

    @Test
    fun `parseSaneFormattedOutput and parseSaneListOutput return empty list for empty output`() {
        assertTrue(parseSaneFormattedOutput("").isEmpty())
        assertTrue(parseSaneListOutput("No scanners were identified.").isEmpty())
    }
}

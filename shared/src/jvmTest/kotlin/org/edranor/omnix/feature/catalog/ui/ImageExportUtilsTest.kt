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

package org.edranor.omnix.feature.catalog.ui

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImageExportUtilsTest {
    private val jpegHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
    private val pngHeader = byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte(), 0x0D.toByte(), 0x0A.toByte())
    private val gifHeader = byteArrayOf(0x47.toByte(), 0x49.toByte(), 0x46.toByte(), 0x38.toByte(), 0x39.toByte(), 0x61.toByte())
    private val webpHeader =
        byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            0x00, 0x00, 0x00, 0x00,
            'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte(),
        )

    @Test
    fun testDetectImageExtension_jpeg() {
        assertEquals("jpg", ImageExportUtils.detectImageExtension(jpegHeader))
    }

    @Test
    fun testDetectImageExtension_png() {
        assertEquals("png", ImageExportUtils.detectImageExtension(pngHeader))
    }

    @Test
    fun testDetectImageExtension_gif() {
        assertEquals("gif", ImageExportUtils.detectImageExtension(gifHeader))
    }

    @Test
    fun testDetectImageExtension_webp() {
        assertEquals("webp", ImageExportUtils.detectImageExtension(webpHeader))
    }

    @Test
    fun testDetectImageExtension_emptyAndUnknownFallbackToJpg() {
        assertEquals("jpg", ImageExportUtils.detectImageExtension(byteArrayOf()))
        assertEquals("jpg", ImageExportUtils.detectImageExtension(byteArrayOf(0x01, 0x02)))
        assertEquals("jpg", ImageExportUtils.detectImageExtension(byteArrayOf(0x00, 0x00, 0x00, 0x00)))
    }

    @Test
    fun testBuildDefaultExportFileName_withOriginalFilename() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB-123",
                caption = "Front",
                originalFilename = "custom_stamp.png",
                bytes = pngHeader,
            )
        assertEquals("custom_stamp.png", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withOriginalFilenamePathAndSpecialChars() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = null,
                caption = null,
                originalFilename = "C:\\Users\\Robert/Pictures/my stamp:copy*#1.jpg",
                bytes = jpegHeader,
            )
        assertEquals("my_stamp_copy_1.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withOriginalFilenameNoExtension() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = null,
                caption = null,
                originalFilename = "untyped_image",
                bytes = pngHeader,
            )
        assertEquals("untyped_image.png", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withGenericOriginalFilename_usesCatalogNumberAndCaption() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "SG 123",
                caption = "Back Cover",
                originalFilename = "image.jpg",
                bytes = jpegHeader,
            )
        assertEquals("SG_123_Back_Cover.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withGenericOriginalFilename_noCatalogNumber_keepsGeneric() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = null,
                caption = null,
                originalFilename = "image.jpg",
                bytes = jpegHeader,
            )
        assertEquals("image.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withCatalogNumberAndCaption() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "SG#405/2",
                caption = "Specimen",
                originalFilename = null,
                bytes = webpHeader,
            )
        assertEquals("SG_405_2_Specimen.webp", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withCatalogNumberOnly() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "Mi 100",
                caption = null,
                originalFilename = null,
                bytes = gifHeader,
            )
        assertEquals("Mi_100.gif", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withCaptionOnly() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = null,
                caption = "Reverse side",
                originalFilename = null,
                bytes = pngHeader,
            )
        assertEquals("Reverse_side.png", result)
    }

    @Test
    fun testBuildDefaultExportFileName_allNull_fallsBackToImageJpg() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = null,
                caption = null,
                originalFilename = null,
                bytes = byteArrayOf(),
            )
        assertEquals("image.jpg", result)
    }

    @Test
    fun testResolveImageBytes_withDbPrefix() =
        runBlocking {
            val testData = byteArrayOf(1, 2, 3)
            val result =
                ImageExportUtils.resolveImageBytes("db://image/abc-123") { id ->
                    if (id == "abc-123") testData else null
                }
            assertEquals(testData, result)
        }

    @Test
    fun testResolveImageBytes_withoutDbPrefix() =
        runBlocking {
            val testData = byteArrayOf(4, 5, 6)
            val result =
                ImageExportUtils.resolveImageBytes("xyz-789") { id ->
                    if (id == "xyz-789") testData else null
                }
            assertEquals(testData, result)
        }

    @Test
    fun testResolveImageBytes_nullLoader_returnsNull() =
        runBlocking {
            val result = ImageExportUtils.resolveImageBytes("db://image/abc", null)
            assertNull(result)
        }

    @Test
    fun testFormatFallbackCaption_colnectWithDescriptors() {
        assertEquals("Front", ImageExportUtils.formatFallbackCaption("colnect-12345-front.jpg"))
        assertEquals("Watermark", ImageExportUtils.formatFallbackCaption("colnect-54321-watermark.png"))
        assertEquals("Overprint Detail", ImageExportUtils.formatFallbackCaption("colnect-54321-overprint_detail.jpg"))
        assertEquals("Wmk Inverted", ImageExportUtils.formatFallbackCaption("colnect-999-wmk-inverted.png"))
    }

    @Test
    fun testFormatFallbackCaption_colnectWithoutDescriptors_suppressed() {
        assertNull(ImageExportUtils.formatFallbackCaption("colnect-12345.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("colnect-12345-root.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("colnect-root.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("scott-98765.png"))
    }

    @Test
    fun testFormatFallbackCaption_bulkImportShortKeywords() {
        assertEquals("Front", ImageExportUtils.formatFallbackCaption("front"))
        assertEquals("Back", ImageExportUtils.formatFallbackCaption("back"))
        assertEquals("Watermark", ImageExportUtils.formatFallbackCaption("watermark"))
        assertNull(ImageExportUtils.formatFallbackCaption("image"))
        assertNull(ImageExportUtils.formatFallbackCaption("root"))
    }

    @Test
    fun testFormatFallbackCaption_customUserFilenames() {
        assertEquals("Watermark Inverted", ImageExportUtils.formatFallbackCaption("watermark_inverted.png"))
        assertEquals("Specimen Scan", ImageExportUtils.formatFallbackCaption("specimen-scan.jpg"))
        assertEquals("Certificate Pfc Front", ImageExportUtils.formatFallbackCaption("certificate_pfc_front.jpg"))
    }

    @Test
    fun testFormatFallbackCaption_genericAndCameraNames_suppressed() {
        assertNull(ImageExportUtils.formatFallbackCaption("photo.png"))
        assertNull(ImageExportUtils.formatFallbackCaption("image.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("preview.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("thumbnail.png"))
        assertNull(ImageExportUtils.formatFallbackCaption("IMG_0042.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("DSC_1234.png"))
        assertNull(ImageExportUtils.formatFallbackCaption("12345.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("clipped-image.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption("clipped_image.png"))
        assertNull(ImageExportUtils.formatFallbackCaption("clipped.jpg"))
        assertNull(ImageExportUtils.formatFallbackCaption(null))
        assertNull(ImageExportUtils.formatFallbackCaption(""))
        assertNull(ImageExportUtils.formatFallbackCaption("   "))
    }

    @Test
    fun testCleanCaption_genericAndColnectCaptions_suppressed() {
        assertNull(ImageExportUtils.cleanCaption("Colnect item 1548"))
        assertNull(ImageExportUtils.cleanCaption("colnect item 1234"))
        assertNull(ImageExportUtils.cleanCaption("Colnect 1548"))
        assertNull(ImageExportUtils.cleanCaption("colnect-item-1548"))
        assertNull(ImageExportUtils.cleanCaption("item 1548"))
        assertNull(ImageExportUtils.cleanCaption("image"))
        assertNull(ImageExportUtils.cleanCaption("photo"))
        assertNull(ImageExportUtils.cleanCaption("pic"))
        assertNull(ImageExportUtils.cleanCaption("thumbnail"))
        assertNull(ImageExportUtils.cleanCaption("preview"))
        assertNull(ImageExportUtils.cleanCaption("clipped-image"))
        assertNull(ImageExportUtils.cleanCaption("clipped image"))
        assertNull(ImageExportUtils.cleanCaption("clipped"))
        assertNull(ImageExportUtils.cleanCaption(null))
        assertNull(ImageExportUtils.cleanCaption(""))
        assertNull(ImageExportUtils.cleanCaption("   "))

        assertEquals("Front", ImageExportUtils.cleanCaption("Front"))
        assertEquals("Reverse Specimen", ImageExportUtils.cleanCaption("  Reverse Specimen  "))
        assertEquals("GB214", ImageExportUtils.cleanCaption("GB214"))
    }

    @Test
    fun testResolveDisplayCaption() {
        assertNull(ImageExportUtils.resolveDisplayCaption("Colnect item 1548", "clipped-image.jpg"))
        assertNull(ImageExportUtils.resolveDisplayCaption("Colnect item 1548", null))
        assertNull(ImageExportUtils.resolveDisplayCaption(null, "clipped-image.jpg"))
        assertNull(ImageExportUtils.resolveDisplayCaption(null, null))
        assertEquals("Front", ImageExportUtils.resolveDisplayCaption("Front", "colnect-12345-front.jpg"))
        assertEquals("Front", ImageExportUtils.resolveDisplayCaption("Colnect item 1548", "colnect-12345-front.jpg"))
        assertEquals("Front", ImageExportUtils.resolveDisplayCaption(null, "colnect-12345-front.jpg"))
        assertEquals("Overprint Detail", ImageExportUtils.resolveDisplayCaption(null, "colnect-54321-overprint_detail.jpg"))
    }

    @Test
    fun testBuildDefaultExportFileName_suppressesGenericClippedNameAndColnectCaption() {
        val resultWithGenericClipped =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB214",
                caption = "Colnect item 1548",
                originalFilename = "clipped-image.jpg",
                bytes = jpegHeader,
            )
        assertEquals("GB214.jpg", resultWithGenericClipped)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_prefixesDescriptor() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB 569",
                caption = null,
                originalFilename = "Welsh-Dragon",
                bytes = jpegHeader,
                sourceCode = "colnect",
                sourceRef = "1792",
            )
        assertEquals("colnect-1792-Welsh-Dragon.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_secondImageBack() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB 569",
                caption = null,
                originalFilename = "Welsh-Dragon-back",
                bytes = jpegHeader,
                sourceCode = "colnect",
                sourceRef = "1792",
            )
        assertEquals("colnect-1792-Welsh-Dragon-back.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_cleansSrcPrefixAndQuotes() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB 569",
                caption = null,
                originalFilename = "Welsh-Dragon.jpg",
                bytes = jpegHeader,
                sourceCode = "src_colnect",
                sourceRef = "'1792'",
            )
        assertEquals("colnect-1792-Welsh-Dragon.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_alreadyPrefixed_avoidsDoublePrefix() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB 569",
                caption = null,
                originalFilename = "colnect-1792-Welsh-Dragon.jpg",
                bytes = jpegHeader,
                sourceCode = "colnect",
                sourceRef = "1792",
            )
        assertEquals("colnect-1792-Welsh-Dragon.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_normalizesCase() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB 569",
                caption = null,
                originalFilename = "Colnect-1792-Welsh-Dragon.jpg",
                bytes = jpegHeader,
                sourceCode = "colnect",
                sourceRef = "1792",
            )
        assertEquals("colnect-1792-Welsh-Dragon.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_genericFilenameFallsBackToSource() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = null,
                caption = null,
                originalFilename = "image.jpg",
                bytes = jpegHeader,
                sourceCode = "colnect",
                sourceRef = "1792",
            )
        assertEquals("colnect-1792.jpg", result)
    }

    @Test
    fun testBuildDefaultExportFileName_withSourceCodeAndSourceRef_nullOriginalFilename_usesCatalog() {
        val result =
            ImageExportUtils.buildDefaultExportFileName(
                itemCatalogNumber = "GB 569",
                caption = null,
                originalFilename = null,
                bytes = jpegHeader,
                sourceCode = "colnect",
                sourceRef = "1792",
            )
        assertEquals("colnect-1792-GB_569.jpg", result)
    }
}

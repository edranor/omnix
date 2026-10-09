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

private val ILLEGAL_CHARS_REGEX = Regex("[^a-zA-Z0-9._-]")
private val UNDERSCORES_REGEX = Regex("_+")
private val GENERIC_NAMES =
    setOf("image", "photo", "pic", "thumbnail", "preview", "clipped", "clipped-image", "clipped_image")
private val KNOWN_IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")

private val SOURCE_ROOT_PREFIX_REGEX =
    Regex("^[a-zA-Z]+-(?:root|[^\\d_-]*\\d[a-zA-Z0-9_]*)(?:-(.+))?$", RegexOption.IGNORE_CASE)
private val CAMERA_NAME_REGEX = Regex("^(?:IMG|DSC|SCAN|PHOTO|PIC)[_-]?\\d+$", RegexOption.IGNORE_CASE)
private val GENERIC_CAPTION_REGEX =
    Regex(
        "^(?:(?:colnect(?:[_\\s-]+item)?|item)[_\\s-]*\\d+|image|photo|pic|thumbnail|preview|clipped(?:[_\\s-]?image)?)$",
        RegexOption.IGNORE_CASE,
    )
private val EXTENDED_GENERIC_NAMES =
    setOf(
        "image", "photo", "pic", "thumbnail", "preview", "img", "scan", "root",
        "clipped", "clipped-image", "clipped_image", "clipped image",
    )
private val SEPARATOR_REGEX = Regex("[_\\-]+")
private val WHITESPACE_REGEX = Regex("\\s+")

private val JPEG_MAGIC = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
private val PNG_MAGIC = byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte())
private val GIF_MAGIC = byteArrayOf(0x47.toByte(), 0x49.toByte(), 0x46.toByte(), 0x38.toByte())
private val RIFF_MAGIC = byteArrayOf(0x52.toByte(), 0x49.toByte(), 0x46.toByte(), 0x46.toByte())
private val WEBP_MAGIC = byteArrayOf(0x57.toByte(), 0x45.toByte(), 0x42.toByte(), 0x50.toByte())

private fun startsWith(
    bytes: ByteArray,
    magic: ByteArray,
    offset: Int = 0,
): Boolean {
    if (bytes.size < offset + magic.size) return false
    for (i in magic.indices) {
        if (bytes[offset + i] != magic[i]) return false
    }
    return true
}

private fun sanitizeName(name: String): String =
    name
        .replace(ILLEGAL_CHARS_REGEX, "_")
        .replace(UNDERSCORES_REGEX, "_")
        .trim('_', '-', '.')

private fun capitalizeWords(text: String): String {
    return text.split(' ').joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

private fun extractCandidateDescriptor(baseName: String): String? {
    if (!baseName.contains('-')) return baseName
    val match = SOURCE_ROOT_PREFIX_REGEX.matchEntire(baseName) ?: return baseName
    val descriptor = match.groupValues.getOrNull(1)?.trim()
    if (descriptor.isNullOrEmpty() || descriptor.equals("root", ignoreCase = true)) {
        return null
    }
    return descriptor
}

private fun resolveOriginalFileName(
    rawOriginal: String,
    itemCatalogNumber: String?,
    bytes: ByteArray,
    sourcePrefix: String? = null,
): String? {
    val fileNameOnly = rawOriginal.substringAfterLast('/').substringAfterLast('\\').trim()
    val baseName = fileNameOnly.substringBeforeLast('.').trim()
    val isGeneric = GENERIC_NAMES.contains(baseName.lowercase())
    if (isGeneric && (!itemCatalogNumber.isNullOrBlank() || sourcePrefix != null)) {
        return null
    }
    val ext = fileNameOnly.substringAfterLast('.', "").lowercase().takeIf { it in KNOWN_IMAGE_EXTENSIONS }
    val effectiveBase =
        if (sourcePrefix != null) {
            when {
                baseName.equals(sourcePrefix, ignoreCase = true) -> sourcePrefix.lowercase()
                baseName.startsWith("$sourcePrefix-", ignoreCase = true) ->
                    sourcePrefix.lowercase() + baseName.substring(sourcePrefix.length)
                baseName.startsWith("${sourcePrefix}_", ignoreCase = true) ->
                    sourcePrefix.lowercase() + "-" + baseName.substring(sourcePrefix.length + 1)
                SOURCE_ROOT_PREFIX_REGEX.matches(baseName) -> baseName
                else -> "$sourcePrefix-$baseName"
            }
        } else {
            baseName
        }

    val sanitized = sanitizeName(effectiveBase).trimEnd('.')
    if (sanitized.isEmpty()) return null
    val targetExt = ext ?: ImageExportUtils.detectImageExtension(bytes)
    return "$sanitized.$targetExt"
}

/**
 * Utility functions for image export: file extension detection from magic bytes,
 * sanitization, and default filename construction.
 */
object ImageExportUtils {
    /**
     * Resolves the raw binary image data for an image path or database ID.
     *
     * @param imagePath The image path or URI (e.g. `db://image/123`).
     * @param onLoadImageBlob Suspend loader lambda returning raw bytes.
     * @return The raw byte array, or null if loading failed.
     */
    suspend fun resolveImageBytes(
        imagePath: String,
        onLoadImageBlob: (suspend (String) -> ByteArray?)?,
    ): ByteArray? {
        if (onLoadImageBlob == null) return null
        val id =
            if (imagePath.startsWith("db://image/")) {
                imagePath.removePrefix("db://image/")
            } else {
                imagePath
            }
        return onLoadImageBlob(id)
    }

    /**
     * Detects image file extension based on magic bytes.
     *
     * @param bytes Raw image binary data.
     * @return "jpg", "png", "webp", or "gif". Defaults to "jpg" if unrecognized.
     */
    fun detectImageExtension(bytes: ByteArray): String {
        return when {
            startsWith(bytes, JPEG_MAGIC) -> "jpg"
            startsWith(bytes, PNG_MAGIC) -> "png"
            startsWith(bytes, GIF_MAGIC) -> "gif"
            startsWith(bytes, RIFF_MAGIC) && startsWith(bytes, WEBP_MAGIC, offset = 8) -> "webp"
            else -> "jpg"
        }
    }

    /**
     * Builds a clean default export filename with extension.
     *
     * @param itemCatalogNumber Catalog code or title of the collectible.
     * @param caption Optional caption for the image.
     * @param originalFilename Original file name if known.
     * @param bytes Raw image binary data used for extension detection.
     * @param sourceCode External data source code (e.g. "colnect" or "src_colnect").
     * @param sourceRef External data source reference ID (e.g. "1792").
     * @return Formatted and sanitized file name with extension.
     */
    fun buildDefaultExportFileName(
        itemCatalogNumber: String? = null,
        caption: String? = null,
        originalFilename: String? = null,
        bytes: ByteArray = byteArrayOf(),
        sourceCode: String? = null,
        sourceRef: String? = null,
    ): String {
        val cleanSourceCode =
            sourceCode
                ?.trim()
                ?.removePrefix("src_")
                ?.takeIf { it.isNotEmpty() }
                ?.lowercase()
        val cleanSourceRef =
            sourceRef
                ?.trim('\'', '"', ' ')
                ?.takeIf { it.isNotEmpty() }
        val sourcePrefix =
            if (cleanSourceCode != null && cleanSourceRef != null) {
                "$cleanSourceCode-$cleanSourceRef"
            } else {
                null
            }

        val rawOriginal = originalFilename?.trim()?.takeIf { it.isNotEmpty() }
        if (rawOriginal != null) {
            val resolved = resolveOriginalFileName(rawOriginal, itemCatalogNumber, bytes, sourcePrefix)
            if (resolved != null) return resolved
        }

        val cleanedCaption = cleanCaption(caption)
        val rawBase =
            if (sourcePrefix != null) {
                listOfNotNull(
                    sourcePrefix,
                    itemCatalogNumber?.trim()?.takeIf { it.isNotEmpty() },
                    cleanedCaption,
                ).joinToString("-")
            } else {
                listOfNotNull(
                    itemCatalogNumber?.trim()?.takeIf { it.isNotEmpty() },
                    cleanedCaption,
                ).joinToString("_")
            }

        val sanitizedBase = sanitizeName(rawBase)
        val base = sanitizedBase.ifEmpty { sourcePrefix ?: "image" }
        val ext = detectImageExtension(bytes)
        return "$base.$ext"
    }

    /**
     * Cleans an explicit caption by stripping whitespace and suppressing uninformative
     * or generic captions (such as "Colnect item 1548", "image", "photo", "clipped-image").
     *
     * @param caption The raw caption string.
     * @return Trimmed caption, or null if empty, blank, or generic.
     */
    fun cleanCaption(caption: String?): String? {
        if (caption.isNullOrBlank()) return null
        val trimmed = caption.trim()
        if (GENERIC_CAPTION_REGEX.matches(trimmed)) return null
        return trimmed
    }

    /**
     * Resolves the user-facing display caption for an image.
     *
     * Prefers a cleaned explicit caption if provided. If absent or generic,
     * falls back to a formatted descriptor extracted from the original filename
     * (e.g. "Front", "Reverse", "Watermark"). Returns null if no informative
     * caption or filename descriptor exists.
     *
     * @param caption Explicit caption if any.
     * @param originalFilename The raw original filename or identifier if any.
     * @return Meaningful caption string, or null if it should remain blank.
     */
    fun resolveDisplayCaption(
        caption: String?,
        originalFilename: String?,
    ): String? {
        val cleaned = cleanCaption(caption)
        if (cleaned != null) return cleaned
        return formatFallbackCaption(originalFilename)
    }

    /**
     * Formats an image's original file name as a human-readable fallback caption,
     * stripping file extensions, data source prefixes (e.g. "colnect-12345-"),
     * and suppressing generic or technical filenames.
     *
     * @param originalFilename The raw original filename or identifier.
     * @return Cleaned, capitalized caption string, or null if uninformative.
     */
    fun formatFallbackCaption(originalFilename: String?): String? {
        if (originalFilename.isNullOrBlank()) return null
        val fileNameOnly = originalFilename.substringAfterLast('/').substringAfterLast('\\').trim()
        val baseName = fileNameOnly.substringBeforeLast('.').trim()
        if (baseName.isEmpty()) return null

        val candidate = extractCandidateDescriptor(baseName) ?: return null
        val lower = candidate.lowercase()
        if (lower in EXTENDED_GENERIC_NAMES || candidate.all { it.isDigit() } || CAMERA_NAME_REGEX.matches(candidate)) {
            return null
        }

        val cleaned =
            candidate
                .replace(SEPARATOR_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()

        if (cleaned.isEmpty() || cleaned.lowercase() in EXTENDED_GENERIC_NAMES) return null
        return capitalizeWords(cleaned)
    }
}

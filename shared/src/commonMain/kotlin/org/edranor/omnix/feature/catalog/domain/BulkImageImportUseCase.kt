package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

enum class ImportConflictResolution {
    REPLACE,
    IGNORE,
}

/**
 * Categorized outcome of processing an individual image file.
 */
enum class ImageImportOutcome {
    /** The image was successfully matched and imported as a new image. */
    IMPORTED,

    /** The image was successfully matched and updated an existing image. */
    UPDATED,

    /** The image already exists and was skipped (conflict resolution is IGNORE). */
    SKIPPED_DUPLICATE,

    /** No matching reference item was found for the image's source reference. */
    UNMATCHED_REF,

    /** An unexpected error occurred while parsing or saving the image. */
    FAILED,
}

/**
 * Detailed result of processing an individual image during bulk image import.
 *
 * @property outcome The categorized outcome of the import attempt.
 * @property message Optional diagnostic message or reason for the outcome.
 */
data class BulkImageResult(
    val outcome: ImageImportOutcome,
    val message: String? = null,
)

class BulkImageImportUseCase(
    private val referenceItemsRepository: ReferenceItemsRepository,
    imageRepository: ImageRepository? = null,
) {
    private val imageRepository: ImageRepository =
        imageRepository
            ?: throw IllegalArgumentException("ImageRepository must be provided")
    private val mutex = Mutex()
    private var cachedDataSources: List<DataSourceModel>? = null
    private val cachedSourceRefs = mutableMapOf<String, List<String>>()

    /**
     * Processes a single image file, linking it to the corresponding reference item(s) and returning a detailed [BulkImageResult].
     *
     * @param fileName The filename of the image being imported.
     * @param imageData Raw byte content of the image.
     * @param conflictResolution Policy when the image already exists (replace or ignore).
     * @return [BulkImageResult] with the outcome category and descriptive message.
     */
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun processImageWithResult(
        fileName: String,
        imageData: ByteArray,
        conflictResolution: ImportConflictResolution = ImportConflictResolution.IGNORE,
    ): BulkImageResult =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                val firstDash = fileName.indexOf('-')
                if (firstDash == -1) {
                    return@withContext BulkImageResult(
                        ImageImportOutcome.FAILED,
                        "Invalid filename format (no hyphens)",
                    )
                }

                val sourceStr = fileName.substring(0, firstDash)
                val restAndExt = fileName.substring(firstDash + 1)

                val lastDot = restAndExt.lastIndexOf('.')
                if (lastDot == -1) {
                    return@withContext BulkImageResult(
                        ImageImportOutcome.FAILED,
                        "Invalid filename format (no extension)",
                    )
                }
                val rest = restAndExt.substring(0, lastDot)

                // 1. Find Data Source ID by Name (Case Insensitive)
                if (cachedDataSources == null) {
                    cachedDataSources = referenceItemsRepository.getAllDataSources()
                }
                val sourceId =
                    cachedDataSources!!.find {
                        it.name.equals(sourceStr, ignoreCase = true)
                    }?.id ?: return@withContext BulkImageResult(
                        ImageImportOutcome.FAILED,
                        "Data source '$sourceStr' not found",
                    )

                // 2. Find matching source_refs (supporting base ref that matches multiple suffixed variants)
                val allSourceRefs =
                    cachedSourceRefs.getOrPut(sourceId) {
                        referenceItemsRepository.getAllDataSourceItemIdsForDataSource(sourceId)
                    }

                val segments = rest.split("-")
                var matchedRefs = emptyList<String>()
                var originalFilename = "image"

                // Try longest hyphen-separated prefixes first (e.g. if rest is "12345-front", try "12345-front", then "12345")
                for (i in segments.size downTo 1) {
                    val prefix = segments.take(i).joinToString("-")

                    // FIRST pass: find all DB refs that exactly match this prefix, OR start with "$prefix-" (variant suffixes)
                    val exactMatches = allSourceRefs.filter { it == prefix || it.startsWith("$prefix-") }

                    if (exactMatches.isNotEmpty()) {
                        matchedRefs = exactMatches
                        if (i < segments.size) {
                            originalFilename = segments.drop(i).joinToString("-")
                        }
                        break
                    }

                    // SECOND pass: if no exact matches, try to find hash suffixes (e.g., "${prefix}_hash")
                    // The hash is typically 8 hex characters from colnect_to_omnix.js, but we allow up to 32 chars
                    // to accommodate full MD5 hashes or tests using arbitrary hex lengths.
                    val hashRegex = Regex("^${Regex.escape(prefix)}_[a-f0-9]{8,32}(?:-.*)?$")
                    val hashMatches = allSourceRefs.filter { it.matches(hashRegex) }

                    if (hashMatches.isNotEmpty()) {
                        matchedRefs = hashMatches
                        if (i < segments.size) {
                            originalFilename = segments.drop(i).joinToString("-")
                        }
                        break
                    }
                }

                if (matchedRefs.isEmpty()) {
                    return@withContext BulkImageResult(
                        ImageImportOutcome.UNMATCHED_REF,
                        "Item with matching ref not found for '$rest'",
                    )
                }

                var insertedCount = 0
                var updatedCount = 0
                var duplicateCount = 0
                var notFoundCount = 0
                var lastError: String? = null

                // 3. Apply the image to ALL matched Reference Items (e.g. all variants sharing the base ref)
                for (matchedRef in matchedRefs) {
                    val itemId = referenceItemsRepository.getReferenceItemIdBySource(sourceId, matchedRef)

                    if (itemId == null) {
                        notFoundCount++
                        lastError = "Item with ref '$matchedRef' not found"
                        continue
                    }

                    val existingImage = imageRepository.getImageByOriginalFilename(itemId, originalFilename)

                    if (existingImage != null) {
                        when (conflictResolution) {
                            ImportConflictResolution.REPLACE -> {
                                imageRepository.updateReferenceItemImage(
                                    id = existingImage.id,
                                    originalFilename = originalFilename,
                                    imageData = imageData,
                                )
                                updatedCount++
                            }
                            ImportConflictResolution.IGNORE -> {
                                duplicateCount++
                                lastError = "Skipped (already exists)"
                            }
                        }
                    } else {
                        val lowerName = originalFilename.lowercase()
                        val isAltImage =
                            if (lowerName.contains("watermark") || lowerName.endsWith("back") ||
                                lowerName.contains("-back")
                            ) {
                                1L
                            } else {
                                0L
                            }
                        val existingImages = imageRepository.getImagesListForReferenceItem(itemId)
                        val maxSort = existingImages.maxOfOrNull { it.sortOrder } ?: -1L

                        var isPrimary = if (maxSort == -1L) 1L else 0L

                        if (maxSort != -1L) {
                            val incomingRank =
                                when {
                                    lowerName.contains("front") -> 1
                                    lowerName.contains("back") -> 3
                                    lowerName.contains("watermark") || lowerName.contains("wmk") -> 2
                                    else -> 1
                                }

                            val currentPrimary = existingImages.find { it.isPrimary == 1L }
                            if (currentPrimary != null) {
                                val currentName = currentPrimary.originalFilename?.lowercase() ?: ""
                                val currentRank =
                                    when {
                                        currentName.contains("front") -> 1
                                        currentName.contains("back") -> 3
                                        currentName.contains("watermark") || currentName.contains("wmk") -> 2
                                        else -> 1
                                    }

                                if (incomingRank < currentRank) {
                                    isPrimary = 1L
                                }
                            } else {
                                // If for some reason there is no primary image, make this one primary
                                isPrimary = 1L
                            }
                        }

                        imageRepository.insertImage(
                            itemId = itemId,
                            imageData = imageData,
                            originalFilename = originalFilename,
                            caption = null,
                            isPrimary = (isPrimary == 1L),
                            isAltImage = isAltImage,
                            sortOrder = maxSort + 1,
                        )
                        insertedCount++
                    }
                }

                if (insertedCount > 0) {
                    BulkImageResult(ImageImportOutcome.IMPORTED, "Imported successfully")
                } else if (updatedCount > 0) {
                    BulkImageResult(ImageImportOutcome.UPDATED, "Updated existing image")
                } else if (duplicateCount > 0) {
                    BulkImageResult(ImageImportOutcome.SKIPPED_DUPLICATE, "Skipped (already exists)")
                } else if (notFoundCount > 0) {
                    BulkImageResult(ImageImportOutcome.UNMATCHED_REF, lastError ?: "Item not found")
                } else {
                    BulkImageResult(ImageImportOutcome.FAILED, lastError ?: "Failed to apply image to any variants")
                }
            }
        }

    /**
     * Processes an image and returns `null` on success or an error/status explanation on failure.
     */
    suspend fun processImage(
        fileName: String,
        imageData: ByteArray,
        conflictResolution: ImportConflictResolution = ImportConflictResolution.IGNORE,
    ): String? {
        val result = processImageWithResult(fileName, imageData, conflictResolution)
        return when (result.outcome) {
            ImageImportOutcome.IMPORTED, ImageImportOutcome.UPDATED -> null
            ImageImportOutcome.SKIPPED_DUPLICATE -> "Skipped (already exists)"
            else -> result.message ?: "Failed"
        }
    }
}

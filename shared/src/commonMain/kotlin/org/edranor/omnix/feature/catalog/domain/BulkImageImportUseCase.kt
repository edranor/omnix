package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.util.sha256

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
     * @param rightsStatus Legal provenance and copyright rights status of the image.
     * @return [BulkImageResult] with the outcome category and descriptive message.
     */
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun processImageWithResult(
        fileName: String,
        imageData: ByteArray,
        conflictResolution: ImportConflictResolution = ImportConflictResolution.IGNORE,
        rightsStatus: ImageRightsStatus = ImageRightsStatus.OWNED,
    ): BulkImageResult =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                val lastDot = fileName.lastIndexOf('.')
                if (lastDot == -1) {
                    return@withContext BulkImageResult(
                        ImageImportOutcome.FAILED,
                        "Invalid filename format (no extension)",
                    )
                }
                val baseName = fileName.substring(0, lastDot)
                val ext = fileName.substring(lastDot)

                var matchedItemIds = emptyList<String>()
                var originalFilename = baseName

                // TIER 1: Catalog Filename Match (exact filename in details.Images, details, or reference_item_image)
                val catalogMatches = referenceItemsRepository.findReferenceItemIdsByImageFilename(fileName)
                if (catalogMatches.isNotEmpty()) {
                    matchedItemIds = catalogMatches
                    originalFilename = baseName
                } else {
                    // TIER 1b: Strip Drupal duplicate upload suffix (_0, _1, etc.) and match against catalog filename
                    val strippedBase = baseName.replace(Regex("(?:_\\d+)+$"), "").trim()
                    if (strippedBase.isNotEmpty() && strippedBase != baseName) {
                        val strippedFileName = "$strippedBase$ext"
                        val strippedCatalogMatches = referenceItemsRepository.findReferenceItemIdsByImageFilename(strippedFileName)
                        if (strippedCatalogMatches.isNotEmpty()) {
                            matchedItemIds = strippedCatalogMatches
                            originalFilename = strippedBase
                        }
                    }
                }

                // TIER 2: Direct SKU / SourceRef Match (e.g. "19.jpg", "19-front.jpg", "12345.jpg")
                if (matchedItemIds.isEmpty()) {
                    val directMatches = referenceItemsRepository.getReferenceItemIdsByDataSourceItemId(baseName)
                    if (directMatches.isNotEmpty()) {
                        matchedItemIds = directMatches
                        originalFilename = baseName
                    } else if (baseName.contains('-') || baseName.contains('_')) {
                        val delimiter = if (baseName.contains('-')) '-' else '_'
                        val prefix = baseName.substringBeforeLast(delimiter)
                        val suffix = baseName.substringAfterLast(delimiter)
                        val prefixMatches = referenceItemsRepository.getReferenceItemIdsByDataSourceItemId(prefix)
                        if (prefixMatches.isNotEmpty()) {
                            matchedItemIds = prefixMatches
                            originalFilename = suffix
                        }
                    }
                }

                // TIER 3: Legacy Hyphenated DataSource Prefix (e.g. "Colnect-12345-front.jpg")
                if (matchedItemIds.isEmpty()) {
                    val firstDash = fileName.indexOf('-')
                    if (firstDash != -1) {
                        val sourceStr = fileName.substring(0, firstDash)
                        val restAndExt = fileName.substring(firstDash + 1)
                        val rest = restAndExt.substring(0, restAndExt.lastIndexOf('.'))

                        if (cachedDataSources == null) {
                            cachedDataSources = referenceItemsRepository.getAllDataSources()
                        }
                        val matchedSource = cachedDataSources!!.find { it.name.equals(sourceStr, ignoreCase = true) }
                        if (matchedSource == null) {
                            return@withContext BulkImageResult(
                                ImageImportOutcome.FAILED,
                                "Data source '$sourceStr' not found",
                            )
                        }

                        val sourceId = matchedSource.id
                        val allSourceRefs =
                            cachedSourceRefs.getOrPut(sourceId) {
                                referenceItemsRepository.getAllDataSourceItemIdsForDataSource(sourceId)
                            }

                        val segments = rest.split("-")
                        var matchedRefs = emptyList<String>()
                        var extractedFilename = "image"

                        for (i in segments.size downTo 1) {
                            val prefix = segments.take(i).joinToString("-")
                            val exactMatches = allSourceRefs.filter { it == prefix || it.startsWith("$prefix-") }

                            if (exactMatches.isNotEmpty()) {
                                matchedRefs = exactMatches
                                if (i < segments.size) {
                                    extractedFilename = segments.drop(i).joinToString("-")
                                }
                                break
                            }

                            val hashRegex = Regex("^${Regex.escape(prefix)}_[a-f0-9]{8,32}(?:-.*)?$")
                            val hashMatches = allSourceRefs.filter { it.matches(hashRegex) }

                            if (hashMatches.isNotEmpty()) {
                                matchedRefs = hashMatches
                                if (i < segments.size) {
                                    extractedFilename = segments.drop(i).joinToString("-")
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

                        matchedItemIds =
                            matchedRefs.mapNotNull {
                                referenceItemsRepository.getReferenceItemIdBySource(sourceId, it)
                            }
                        originalFilename = extractedFilename
                    }
                }

                if (matchedItemIds.isEmpty()) {
                    return@withContext BulkImageResult(
                        ImageImportOutcome.UNMATCHED_REF,
                        "No matching item found for '$fileName'",
                    )
                }

                var insertedCount = 0
                var updatedCount = 0
                var duplicateCount = 0
                var notFoundCount = 0
                var lastError: String? = null

                // Apply the image to ALL matched Reference Items (e.g. variants sharing ref or duplicate stock photos)
                for (itemId in matchedItemIds) {
                    val existingImage = imageRepository.getImageByOriginalFilename(itemId, originalFilename)

                    if (existingImage != null) {
                        when (conflictResolution) {
                            ImportConflictResolution.REPLACE -> {
                                imageRepository.updateReferenceItemImage(
                                    id = existingImage.id,
                                    originalFilename = originalFilename,
                                    imageData = imageData,
                                )
                                imageRepository.updateImageRightsStatus(
                                    imageHash = imageData.sha256(),
                                    rightsStatus = rightsStatus,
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
                            rightsStatus = rightsStatus,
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
        rightsStatus: ImageRightsStatus = ImageRightsStatus.OWNED,
    ): String? {
        val result = processImageWithResult(fileName, imageData, conflictResolution, rightsStatus)
        return when (result.outcome) {
            ImageImportOutcome.IMPORTED, ImageImportOutcome.UPDATED -> null
            ImageImportOutcome.SKIPPED_DUPLICATE -> "Skipped (already exists)"
            else -> result.message ?: "Failed"
        }
    }
}

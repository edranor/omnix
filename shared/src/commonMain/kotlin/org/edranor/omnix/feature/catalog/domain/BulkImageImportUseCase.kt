package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.util.sha256

/**
 * Lightweight projection of a reference item used to build an O(1) in-memory bulk image matching index.
 */
data class BulkImageReferenceRow(
    val id: String,
    val dataSourceId: String?,
    val dataSourceItemId: String?,
    val details: String?,
)

/**
 * Lightweight projection of an existing reference item image used for in-memory duplicate/primary resolution.
 */
data class BulkExistingImageRow(
    val id: String,
    val referenceItemId: String,
    val originalFilename: String?,
    val isPrimary: Long,
    val sortOrder: Long,
)

/**
 * Batched image write operation committed together in a single SQLite transaction.
 */
sealed class BulkImageWriteOp {
    /** Inserts a new image record and its deduplicated binary blob for a reference item. */
    class Insert(
        val itemId: String,
        val imageId: String,
        val hash: String,
        val imageData: ByteArray,
        val originalFilename: String?,
        val isPrimary: Boolean,
        val isAltImage: Long,
        val sortOrder: Long,
        val rightsStatus: ImageRightsStatus,
    ) : BulkImageWriteOp()

    /** Updates an existing reference item image record with replacement binary data and rights status. */
    class Update(
        val existingImageId: String,
        val itemId: String,
        val hash: String,
        val imageData: ByteArray,
        val originalFilename: String?,
        val rightsStatus: ImageRightsStatus,
    ) : BulkImageWriteOp()
}

/**
 * Lazy input descriptor for a file in a bulk image import batch.
 * [readBytes] is only invoked if the filename matches an item and needs to be written (not an IGNORE duplicate).
 */
data class BulkImageInput(
    val index: Int,
    val fileName: String,
    val readBytes: suspend () -> ByteArray?,
)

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

    /**
     * High-throughput bulk image import pipeline:
     * 1. Preloads an O(1) in-memory index of reference item filenames, source refs, and existing images once.
     * 2. Matches filenames and skips unmatched / IGNORE duplicates in memory with zero disk I/O.
     * 3. Reads image bytes and computes SHA-256 hashes in parallel for matched items.
     * 4. Commits each chunk of writes in a single SQLite transaction.
     */
    @Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
    suspend fun processBatch(
        items: List<BulkImageInput>,
        conflictResolution: ImportConflictResolution = ImportConflictResolution.IGNORE,
        rightsStatus: ImageRightsStatus = ImageRightsStatus.OWNED,
        batchSize: Int = 150,
        ioConcurrency: Int = 8,
        onBatchCompleted: suspend (List<Pair<Int, BulkImageResult>>) -> Unit = {},
    ) {
        if (items.isEmpty()) return

        val refRows =
            withContext(Dispatchers.Default) {
                referenceItemsRepository.getReferenceItemsForBulkImageIndex()
            }
        val existingRows =
            withContext(Dispatchers.Default) {
                imageRepository.getExistingImagesForBulkIndex()
            }

        // Fallback to per-item path if repository implementation does not support bulk indexing
        if (refRows == null || existingRows == null) {
            for (chunk in items.chunked(batchSize)) {
                val results =
                    chunk.map { input ->
                        val bytes = input.readBytes()
                        val res =
                            if (bytes == null) {
                                BulkImageResult(ImageImportOutcome.FAILED, "Failed to read file")
                            } else {
                                processImageWithResult(input.fileName, bytes, conflictResolution, rightsStatus)
                            }
                        input.index to res
                    }
                onBatchCompleted(results)
            }
            return
        }

        val index =
            withContext(Dispatchers.Default) {
                buildInMemoryIndex(refRows, existingRows, referenceItemsRepository.getAllDataSources())
            }

        val ioSemaphore = Semaphore(ioConcurrency.coerceAtLeast(1))
        val supportedExts = setOf("jpg", "jpeg", "png", "webp")

        for (chunk in items.chunked(batchSize.coerceAtLeast(1))) {
            val batchResults = LinkedHashMap<Int, BulkImageResult>(chunk.size)

            data class PendingMatch(
                val input: BulkImageInput,
                val matchedItemIds: List<String>,
                val originalFilename: String,
            )

            val pendingMatches = mutableListOf<PendingMatch>()

            // Phase 1: Pure O(1) in-memory matching & IGNORE-duplicate short-circuiting (zero disk I/O)
            for (input in chunk) {
                val fileName = input.fileName
                val lastDot = fileName.lastIndexOf('.')
                if (lastDot == -1) {
                    batchResults[input.index] = BulkImageResult(ImageImportOutcome.FAILED, "Invalid filename format (no extension)")
                    continue
                }
                val extLower = fileName.substring(lastDot + 1).lowercase()
                if (extLower !in supportedExts) {
                    batchResults[input.index] = BulkImageResult(ImageImportOutcome.FAILED, "Unsupported file extension: $extLower")
                    continue
                }

                val resolution = resolveMatchInMemory(fileName, index)
                if (resolution.error != null) {
                    batchResults[input.index] = resolution.error
                    continue
                }
                if (resolution.matchedItemIds.isEmpty()) {
                    batchResults[input.index] = BulkImageResult(ImageImportOutcome.UNMATCHED_REF, "No matching item found for '$fileName'")
                    continue
                }

                // If IGNORE mode and ALL matched items already have this originalFilename, skip without reading disk
                if (conflictResolution == ImportConflictResolution.IGNORE) {
                    val allAlreadyExist =
                        resolution.matchedItemIds.all { itemId ->
                            index.existingByItemId[itemId]?.any { it.originalFilename == resolution.originalFilename } == true
                        }
                    if (allAlreadyExist) {
                        batchResults[input.index] = BulkImageResult(ImageImportOutcome.SKIPPED_DUPLICATE, "Skipped (already exists)")
                        continue
                    }
                }

                pendingMatches.add(PendingMatch(input, resolution.matchedItemIds, resolution.originalFilename))
            }

            // Phase 2: Parallel disk read + SHA-256 hashing only for files that actually need writing
            data class LoadedMatch(
                val match: PendingMatch,
                val bytes: ByteArray?,
                val hash: String?,
            )

            val loadedMatches =
                if (pendingMatches.isEmpty()) {
                    emptyList()
                } else {
                    coroutineScope {
                        pendingMatches.map { match ->
                            async(Dispatchers.Default) {
                                val bytes =
                                    ioSemaphore.withPermit {
                                        try {
                                            match.input.readBytes()
                                        } catch (_: Exception) {
                                            null
                                        }
                                    }
                                val hash = bytes?.sha256()
                                LoadedMatch(match, bytes, hash)
                            }
                        }.awaitAll()
                    }
                }

            // Phase 3: Prepare transactional write ops & update in-memory index sequentially
            val writeOps = mutableListOf<BulkImageWriteOp>()
            for (loaded in loadedMatches) {
                val input = loaded.match.input
                val bytes = loaded.bytes
                val hash = loaded.hash
                if (bytes == null || hash == null) {
                    batchResults[input.index] = BulkImageResult(ImageImportOutcome.FAILED, "Failed to read file")
                    continue
                }

                val originalFilename = loaded.match.originalFilename
                var insertedCount = 0
                var updatedCount = 0
                var duplicateCount = 0
                var lastError: String? = null

                for (itemId in loaded.match.matchedItemIds) {
                    val itemImages = index.existingByItemId.getOrPut(itemId) { mutableListOf() }
                    val existing = itemImages.find { it.originalFilename == originalFilename }

                    if (existing != null) {
                        when (conflictResolution) {
                            ImportConflictResolution.REPLACE -> {
                                writeOps.add(
                                    BulkImageWriteOp.Update(
                                        existingImageId = existing.id,
                                        itemId = itemId,
                                        hash = hash,
                                        imageData = bytes,
                                        originalFilename = originalFilename,
                                        rightsStatus = rightsStatus,
                                    ),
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
                            if (lowerName.contains("watermark") || lowerName.endsWith("back") || lowerName.contains("-back")) {
                                1L
                            } else {
                                0L
                            }
                        val maxSort = itemImages.maxOfOrNull { it.sortOrder } ?: -1L
                        var isPrimary = if (maxSort == -1L) 1L else 0L
                        if (maxSort != -1L) {
                            val incomingRank = imageFilenameRank(lowerName)
                            val currentPrimary = itemImages.find { it.isPrimary == 1L }
                            if (currentPrimary != null) {
                                val currentRank = imageFilenameRank(currentPrimary.originalFilename?.lowercase() ?: "")
                                if (incomingRank < currentRank) {
                                    isPrimary = 1L
                                }
                            } else {
                                isPrimary = 1L
                            }
                        }

                        val newImageId = generateUuidString()
                        val nextSort = maxSort + 1
                        writeOps.add(
                            BulkImageWriteOp.Insert(
                                itemId = itemId,
                                imageId = newImageId,
                                hash = hash,
                                imageData = bytes,
                                originalFilename = originalFilename,
                                isPrimary = (isPrimary == 1L),
                                isAltImage = isAltImage,
                                sortOrder = nextSort,
                                rightsStatus = rightsStatus,
                            ),
                        )

                        if (isPrimary == 1L) {
                            for (i in itemImages.indices) {
                                if (itemImages[i].isPrimary == 1L) {
                                    itemImages[i] = itemImages[i].copy(isPrimary = 0L)
                                }
                            }
                        }
                        itemImages.add(
                            BulkExistingImageRow(
                                id = newImageId,
                                referenceItemId = itemId,
                                originalFilename = originalFilename,
                                isPrimary = isPrimary,
                                sortOrder = nextSort,
                            ),
                        )
                        insertedCount++
                    }
                }

                batchResults[input.index] =
                    when {
                        insertedCount > 0 -> BulkImageResult(ImageImportOutcome.IMPORTED, "Imported successfully")
                        updatedCount > 0 -> BulkImageResult(ImageImportOutcome.UPDATED, "Updated existing image")
                        duplicateCount > 0 -> BulkImageResult(ImageImportOutcome.SKIPPED_DUPLICATE, "Skipped (already exists)")
                        else -> BulkImageResult(ImageImportOutcome.FAILED, lastError ?: "Failed to apply image to any variants")
                    }
            }

            // Phase 4: Commit the entire batch in a single SQLite transaction
            if (writeOps.isNotEmpty()) {
                imageRepository.applyBulkImageWrites(writeOps)
            }

            onBatchCompleted(
                chunk.map {
                    it.index to (batchResults[it.index] ?: BulkImageResult(ImageImportOutcome.FAILED, "Unknown error"))
                },
            )
        }
    }

    private class BulkImageMatchIndex(
        val byFilenameLower: Map<String, List<String>>,
        val bySourceItemId: Map<String, List<String>>,
        val dataSourcesByNameLower: Map<String, DataSourceModel>,
        val sourceRefsBySourceId: Map<String, List<String>>,
        val itemIdBySourceAndRef: Map<Pair<String, String>, String>,
        val existingByItemId: MutableMap<String, MutableList<BulkExistingImageRow>>,
    )

    private data class MatchResolution(
        val matchedItemIds: List<String> = emptyList(),
        val originalFilename: String = "",
        val error: BulkImageResult? = null,
    )

    @Suppress("NestedBlockDepth")
    private fun buildInMemoryIndex(
        refRows: List<BulkImageReferenceRow>,
        existingRows: List<BulkExistingImageRow>,
        dataSources: List<DataSourceModel>,
    ): BulkImageMatchIndex {
        val byFilename = HashMap<String, LinkedHashSet<String>>(refRows.size)
        val bySourceItemId = HashMap<String, MutableList<String>>(refRows.size)
        val sourceRefsBySourceId = HashMap<String, MutableList<String>>()
        val itemIdBySourceAndRef = HashMap<Pair<String, String>, String>(refRows.size)

        for (row in refRows) {
            val srcItemId = row.dataSourceItemId
            if (!srcItemId.isNullOrBlank()) {
                bySourceItemId.getOrPut(srcItemId) { mutableListOf() }.add(row.id)
                val srcId = row.dataSourceId
                if (!srcId.isNullOrBlank()) {
                    sourceRefsBySourceId.getOrPut(srcId) { mutableListOf() }.add(srcItemId)
                    val pairKey = srcId to srcItemId
                    if (pairKey !in itemIdBySourceAndRef) {
                        itemIdBySourceAndRef[pairKey] = row.id
                    }
                }
            }
            val details = row.details
            if (!details.isNullOrBlank() && details != "{}") {
                for (fn in extractImageFilenamesFromDetails(details)) {
                    byFilename.getOrPut(fn.lowercase()) { LinkedHashSet() }.add(row.id)
                }
            }
        }

        val existingByItemId = HashMap<String, MutableList<BulkExistingImageRow>>(existingRows.size)
        for (img in existingRows) {
            existingByItemId.getOrPut(img.referenceItemId) { mutableListOf() }.add(img)
            val origFn = img.originalFilename
            if (!origFn.isNullOrBlank()) {
                byFilename.getOrPut(origFn.lowercase()) { LinkedHashSet() }.add(img.referenceItemId)
            }
        }

        val dsByNameLower = dataSources.associateBy { it.name.lowercase() }
        return BulkImageMatchIndex(
            byFilenameLower = byFilename.mapValues { it.value.toList() },
            bySourceItemId = bySourceItemId,
            dataSourcesByNameLower = dsByNameLower,
            sourceRefsBySourceId = sourceRefsBySourceId,
            itemIdBySourceAndRef = itemIdBySourceAndRef,
            existingByItemId = existingByItemId,
        )
    }

    @Suppress("NestedBlockDepth")
    private fun extractImageFilenamesFromDetails(detailsJson: String): List<String> {
        val results = mutableListOf<String>()
        try {
            val element = Json.parseToJsonElement(detailsJson)
            if (element is JsonObject) {
                for ((_, v) in element) {
                    if (v is JsonPrimitive && v.isString) {
                        val raw = v.content
                        if (raw.contains('.')) {
                            for (part in raw.split(';')) {
                                val trimmed = part.trim()
                                if (trimmed.isNotEmpty() && IMAGE_EXT_REGEX.containsMatchIn(trimmed)) {
                                    results.add(trimmed)
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback: scan raw string for image filenames if details isn't strict JSON
            for (match in IMAGE_FILENAME_FALLBACK_REGEX.findAll(detailsJson)) {
                results.add(match.value.trim())
            }
        }
        return results
    }

    @Suppress("ReturnCount", "CyclomaticComplexMethod", "NestedBlockDepth")
    private fun resolveMatchInMemory(
        fileName: String,
        index: BulkImageMatchIndex,
    ): MatchResolution {
        val lastDot = fileName.lastIndexOf('.')
        val baseName = fileName.substring(0, lastDot)
        val ext = fileName.substring(lastDot)

        // TIER 1: Exact catalog filename match
        val tier1 = index.byFilenameLower[fileName.lowercase()]
        if (!tier1.isNullOrEmpty()) {
            return MatchResolution(matchedItemIds = tier1, originalFilename = baseName)
        }

        // TIER 1b: Strip Drupal duplicate suffix (_0, _1, etc.)
        val strippedBase = baseName.replace(DRUPAL_SUFFIX_REGEX, "").trim()
        if (strippedBase.isNotEmpty() && strippedBase != baseName) {
            val strippedMatches = index.byFilenameLower["$strippedBase$ext".lowercase()]
            if (!strippedMatches.isNullOrEmpty()) {
                return MatchResolution(matchedItemIds = strippedMatches, originalFilename = strippedBase)
            }
        }

        // TIER 2: Direct SKU / SourceRef match
        val directMatches = index.bySourceItemId[baseName]
        if (!directMatches.isNullOrEmpty()) {
            return MatchResolution(matchedItemIds = directMatches, originalFilename = baseName)
        }
        if (baseName.contains('-') || baseName.contains('_')) {
            val delimiter = if (baseName.contains('-')) '-' else '_'
            val prefix = baseName.substringBeforeLast(delimiter)
            val suffix = baseName.substringAfterLast(delimiter)
            val prefixMatches = index.bySourceItemId[prefix]
            if (!prefixMatches.isNullOrEmpty()) {
                return MatchResolution(matchedItemIds = prefixMatches, originalFilename = suffix)
            }
        }

        // TIER 3: Legacy hyphenated DataSource prefix (e.g. "Colnect-12345-front.jpg")
        val firstDash = fileName.indexOf('-')
        if (firstDash != -1) {
            val sourceStr = fileName.substring(0, firstDash)
            val restAndExt = fileName.substring(firstDash + 1)
            val rest = restAndExt.substring(0, restAndExt.lastIndexOf('.'))

            val matchedSource =
                index.dataSourcesByNameLower[sourceStr.lowercase()]
                    ?: return MatchResolution(
                        error = BulkImageResult(ImageImportOutcome.FAILED, "Data source '$sourceStr' not found"),
                    )

            val sourceId = matchedSource.id
            val allSourceRefs = index.sourceRefsBySourceId[sourceId].orEmpty()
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
                return MatchResolution(
                    error = BulkImageResult(ImageImportOutcome.UNMATCHED_REF, "Item with matching ref not found for '$rest'"),
                )
            }

            val ids = matchedRefs.mapNotNull { index.itemIdBySourceAndRef[sourceId to it] }
            return MatchResolution(matchedItemIds = ids, originalFilename = extractedFilename)
        }

        return MatchResolution()
    }

    private fun imageFilenameRank(lowerName: String): Int =
        when {
            lowerName.contains("front") -> 1
            lowerName.contains("back") -> 3
            lowerName.contains("watermark") || lowerName.contains("wmk") -> 2
            else -> 1
        }

    companion object {
        private val DRUPAL_SUFFIX_REGEX = Regex("(?:_\\d+)+$")
        private val IMAGE_EXT_REGEX = Regex("\\.(?:jpe?g|png|webp)$", RegexOption.IGNORE_CASE)
        private val IMAGE_FILENAME_FALLBACK_REGEX = Regex("[^\"';,]+\\.(?:jpe?g|png|webp)", RegexOption.IGNORE_CASE)
    }
}

package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.util.sha256

enum class ImportConflictResolution {
    REPLACE,
    IGNORE,
}

class BulkImageImportUseCase(private val database: OmnixDatabase) {
    private val mutex = Mutex()
    private var cachedDataSources: List<org.edranor.omnix.database.Data_source>? = null
    private val cachedSourceRefs = mutableMapOf<String, List<String>>()

    @Suppress("LongMethod", "CyclomaticComplexMethod")
    suspend fun processImage(
        fileName: String,
        imageData: ByteArray,
        conflictResolution: ImportConflictResolution = ImportConflictResolution.IGNORE,
    ): String? =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                val firstDash = fileName.indexOf('-')
                if (firstDash == -1) return@withContext "Invalid filename format (no hyphens)"

                val sourceStr = fileName.substring(0, firstDash)
                val restAndExt = fileName.substring(firstDash + 1)

                val lastDot = restAndExt.lastIndexOf('.')
                if (lastDot == -1) return@withContext "Invalid filename format (no extension)"
                val rest = restAndExt.substring(0, lastDot)

                // 1. Find Data Source ID by Name (Case Insensitive)
                if (cachedDataSources == null) {
                    cachedDataSources = database.collectiblesQueries.getAllDataSources().executeAsList()
                }
                val sourceId =
                    cachedDataSources!!.find {
                        it.name.equals(sourceStr, ignoreCase = true)
                    }?.id ?: return@withContext "Data source '$sourceStr' not found"

                // 2. Find matching source_refs (supporting base ref that matches multiple suffixed variants)
                val allSourceRefs =
                    cachedSourceRefs.getOrPut(sourceId) {
                        database.collectiblesQueries.getAllDataSourceItemIdsForDataSource(sourceId)
                            .executeAsList().mapNotNull { it.data_source_item_id }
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
                    return@withContext "Item with matching ref not found for '$rest'"
                }

                var hasSuccess = false
                var lastError: String? = null

                // 3. Apply the image to ALL matched Reference Items (e.g. all variants sharing the base ref)
                for (matchedRef in matchedRefs) {
                    val itemId =
                        database.collectiblesQueries.getReferenceItemIdBySource(sourceId, matchedRef)
                            .executeAsOneOrNull()

                    if (itemId == null) {
                        lastError = "Item with ref '$matchedRef' not found"
                        continue
                    }

                    database.collectiblesQueries.transaction {
                        val existingImage =
                            database.collectiblesQueries.getImageByOriginalFilename(
                                itemId,
                                originalFilename,
                            ).executeAsOneOrNull()

                        val hash = imageData.sha256()

                        if (existingImage != null) {
                            when (conflictResolution) {
                                ImportConflictResolution.REPLACE -> {
                                    database.collectiblesQueries.insertImageBlob(hash, imageData)
                                    database.collectiblesQueries.updateReferenceItemImage(
                                        image_hash = hash,
                                        original_filename = originalFilename,
                                        id = existingImage.id,
                                    )
                                    hasSuccess = true
                                }
                                ImportConflictResolution.IGNORE -> {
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
                            val existingImages = database.collectiblesQueries.getImagesForReferenceItem(itemId).executeAsList()
                            val maxSort = existingImages.maxOfOrNull { it.sort_order } ?: -1L

                            var isPrimary = if (maxSort == -1L) 1L else 0L

                            if (maxSort != -1L) {
                                val incomingRank =
                                    when {
                                        lowerName.contains("front") -> 1
                                        lowerName.contains("back") -> 3
                                        lowerName.contains("watermark") || lowerName.contains("wmk") -> 2
                                        else -> 1
                                    }

                                val currentPrimary = existingImages.find { it.is_primary == 1L }
                                if (currentPrimary != null) {
                                    val currentName = currentPrimary.original_filename?.lowercase() ?: ""
                                    val currentRank =
                                        when {
                                            currentName.contains("front") -> 1
                                            currentName.contains("back") -> 3
                                            currentName.contains("watermark") || currentName.contains("wmk") -> 2
                                            else -> 1
                                        }

                                    if (incomingRank < currentRank) {
                                        database.collectiblesQueries.clearReferenceItemPrimaryImages(itemId)
                                        isPrimary = 1L
                                    }
                                } else {
                                    // If for some reason there is no primary image, make this one primary
                                    isPrimary = 1L
                                }
                            }

                            database.collectiblesQueries.insertImageBlob(hash, imageData)
                            database.collectiblesQueries.insertReferenceItemImage(
                                id = generateUuidString(),
                                reference_item_id = itemId,
                                image_hash = hash,
                                original_filename = originalFilename,
                                caption = null,
                                is_primary = isPrimary,
                                is_alt_image = isAltImage,
                                sort_order = maxSort + 1,
                            )
                            hasSuccess = true
                        }
                    }
                }

                return@withLock if (hasSuccess) null else (lastError ?: "Failed to apply image to any variants")
            }
        }
}

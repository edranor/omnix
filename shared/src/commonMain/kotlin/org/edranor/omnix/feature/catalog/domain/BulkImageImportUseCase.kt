@file:Suppress("ktlint:standard:max-line-length")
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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase

enum class ImportConflictResolution {
    REPLACE,
    IGNORE,
}

/**
 * Use case responsible for processing and importing bulk images into the database.
 * Matches incoming image filenames against known Data Sources and Reference Items,
 * automatically updating existing images or creating new associations.
 *
 * @property database The Omnix database instance to operate on.
 */
class BulkImageImportUseCase(private val database: OmnixDatabase) {
    // Regular expression to parse: source-ref-original_filename.ext
    private val fileNameRegex = Regex("^([^-]+)-([^-]+)-(.*?)\\.([^.]+)$")

    /**
     * Processes a single image file for import.
     *
     * @param fileName The name of the file to parse (e.g., "Colnect-Ref123-image.jpg").
     * @param imageData The binary data of the image.
     * @param conflictResolution How to handle the image if it already exists.
     * @return null if successful, or an error message string if the import failed.
     */
    suspend fun processImage(
        fileName: String,
        imageData: ByteArray,
        conflictResolution: ImportConflictResolution = ImportConflictResolution.IGNORE,
    ): String? =
        withContext(Dispatchers.Default) {
            val matchResult = fileNameRegex.matchEntire(fileName) ?: return@withContext "Invalid filename format"

            val sourceStr = matchResult.groupValues[1]
            val sourceRef = matchResult.groupValues[2]
            val originalFilename = matchResult.groupValues[3]

            // 1. Find Data Source ID by Name (Case Insensitive)
            val dataSources = database.collectiblesQueries.getAllDataSources().executeAsList()
            val sourceId =
                dataSources.find {
                    it.name.equals(sourceStr, ignoreCase = true)
                }?.id ?: return@withContext "Data source '$sourceStr' not found"

            // 2. Find Reference Item ID by source_id and source_ref
            val itemId =
                database.collectiblesQueries.getReferenceItemIdBySource(sourceId, sourceRef)
                    .executeAsOneOrNull() ?: return@withContext "Item with ref '$sourceRef' not found"

            // 3. Check if image with this original_filename already exists for this item
            val existingImage = database.collectiblesQueries.getImageByOriginalFilename(itemId, originalFilename).executeAsOneOrNull()

            if (existingImage != null) {
                when (conflictResolution) {
                    ImportConflictResolution.REPLACE -> {
                        database.collectiblesQueries.updateReferenceItemImage(
                            image_data = imageData,
                            original_filename = originalFilename,
                            id = existingImage.id,
                        )
                    }
                    ImportConflictResolution.IGNORE -> {
                        return@withContext "Skipped (already exists)"
                    }
                }
            } else {
                val lowerName = originalFilename.lowercase()
                val isWatermark = if (lowerName.contains("watermark") || lowerName.endsWith("back") || lowerName.contains("-back")) 1L else 0L
                val maxSort = database.collectiblesQueries.getImagesForReferenceItem(itemId).executeAsList().maxOfOrNull { it.sort_order } ?: -1L

                database.collectiblesQueries.insertReferenceItemImage(
                    id = generateUuidString(),
                    reference_item_id = itemId,
                    original_filename = originalFilename,
                    image_data = imageData,
                    is_primary = if (maxSort == -1L) 1L else 0L,
                    is_watermark = isWatermark,
                    sort_order = maxSort + 1,
                )
            }
            return@withContext null
        }
}

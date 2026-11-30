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

package org.edranor.omnix.feature.catalog.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel

/**
 * Domain interface for managing reference item image records and binary blobs.
 */
interface ImageRepository {
    /**
     * Retrieves all reference item image records across the database.
     *
     * @return List of [ReferenceItemImageModel].
     */
    suspend fun getAllReferenceItemImages(): List<ReferenceItemImageModel>

    /**
     * Observes all images associated with a given reference item.
     *
     * @param referenceItemId The reference item ID.
     * @return Flow emitting list of [ReferenceItemImageModel].
     */
    fun getImagesForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemImageModel>>

    /**
     * Retrieves all image records associated with a given reference item.
     *
     * @param referenceItemId The reference item ID.
     * @return List of [ReferenceItemImageModel].
     */
    fun getImagesListForReferenceItem(referenceItemId: String): List<ReferenceItemImageModel>

    /**
     * Retrieves an image for a reference item matching the given original filename.
     *
     * @param itemId The reference item ID.
     * @param originalFilename The original filename to match.
     * @return Matching [ReferenceItemImageModel], or null if not found.
     */
    suspend fun getImageByOriginalFilename(
        itemId: String,
        originalFilename: String,
    ): ReferenceItemImageModel?

    /**
     * Retrieves binary image data for an image record ID.
     *
     * @param id The image record ID.
     * @return Raw image byte array, or null if not found.
     */
    suspend fun getImageBlob(id: String): ByteArray?

    /**
     * Retrieves binary image data by its content-addressed SHA-256 hash.
     *
     * @param hash The SHA-256 hash of the image.
     * @return Raw image byte array, or null if not found.
     */
    suspend fun getImageBlobByHash(hash: String): ByteArray? = null

    /**
     * Sets an image as the primary image for a reference item.
     *
     * @param itemId The reference item ID.
     * @param imageId The image record ID.
     */
    suspend fun setPrimaryImage(
        itemId: String,
        imageId: String,
    )

    /**
     * Promotes an image to primary for the specified reference item.
     *
     * @param referenceItemId The reference item ID.
     * @param imageId The image ID to make primary.
     */
    suspend fun setReferenceItemImagePrimary(
        referenceItemId: String,
        imageId: String,
    )

    /**
     * Inserts a new image record attached to a reference item.
     *
     * @param itemId The reference item ID.
     * @param imageData Raw image bytes.
     * @param originalFilename Optional source filename.
     * @param caption Optional descriptive caption.
     * @param imageId Optional explicit UUID for the image record.
     * @param isPrimary Whether this is the primary image.
     * @param isAltImage Flag indicating alternate image variant.
     * @param sortOrder Display order index.
     * @return Generated or provided image record ID.
     */
    @Suppress("LongParameterList")
    fun insertImage(
        itemId: String,
        imageData: ByteArray?,
        originalFilename: String? = null,
        caption: String? = null,
        imageId: String? = null,
        isPrimary: Boolean = true,
        isAltImage: Long = 0L,
        sortOrder: Long = 0,
        rightsStatus: ImageRightsStatus = ImageRightsStatus.OWNED,
    ): String

    /**
     * Updates the copyright provenance / rights status for an image by its SHA-256 hash.
     *
     * @param imageHash The SHA-256 hash of the image.
     * @param rightsStatus The new rights status.
     */
    suspend fun updateImageRightsStatus(
        imageHash: String,
        rightsStatus: ImageRightsStatus,
    )

    /**
     * Gets the copyright provenance / rights status for an image by its SHA-256 hash.
     *
     * @param imageHash The SHA-256 hash of the image.
     * @return The [ImageRightsStatus], defaulting to [ImageRightsStatus.OWNED] if not found.
     */
    suspend fun getImageRightsStatus(imageHash: String): ImageRightsStatus

    /**
     * Updates an existing reference item image's filename and binary content.
     *
     * @param id The image record ID.
     * @param originalFilename Optional original filename.
     * @param imageData Optional binary image byte array.
     */
    suspend fun updateReferenceItemImage(
        id: String,
        originalFilename: String?,
        imageData: ByteArray?,
    )

    /**
     * Updates the caption or note for a reference item image.
     *
     * @param id The image record ID.
     * @param caption The new caption string or null.
     */
    suspend fun updateImageCaption(
        id: String,
        caption: String?,
    )

    /**
     * Updates the sort display order of an image.
     *
     * @param imageId The image record ID.
     * @param sortOrder New sort order value.
     */
    suspend fun updateImageSortOrder(
        imageId: String,
        sortOrder: Long,
    )

    /**
     * Sets whether an image is considered an alternate image variant.
     *
     * @param imageId The image ID.
     * @param isAltImage True if alternate image, false otherwise.
     */
    suspend fun setAltImage(
        imageId: String,
        isAltImage: Boolean,
    )

    /**
     * Deletes a reference item image record.
     *
     * @param id Image record ID to delete.
     */
    suspend fun deleteReferenceItemImage(id: String)

    /**
     * Lightweight projection of existing reference item images for bulk import duplicate/primary checks.
     */
    suspend fun getExistingImagesForBulkIndex(): List<org.edranor.omnix.feature.catalog.domain.BulkExistingImageRow>? = null

    /**
     * Applies a batch of image inserts/updates in a single database transaction for high-throughput bulk import.
     */
    suspend fun applyBulkImageWrites(ops: List<org.edranor.omnix.feature.catalog.domain.BulkImageWriteOp>) {
        for (op in ops) {
            when (op) {
                is org.edranor.omnix.feature.catalog.domain.BulkImageWriteOp.Insert -> {
                    insertImage(
                        itemId = op.itemId,
                        imageData = op.imageData,
                        originalFilename = op.originalFilename,
                        caption = null,
                        imageId = op.imageId,
                        isPrimary = op.isPrimary,
                        isAltImage = op.isAltImage,
                        sortOrder = op.sortOrder,
                        rightsStatus = op.rightsStatus,
                    )
                }
                is org.edranor.omnix.feature.catalog.domain.BulkImageWriteOp.Update -> {
                    updateReferenceItemImage(
                        id = op.existingImageId,
                        originalFilename = op.originalFilename,
                        imageData = op.imageData,
                    )
                    updateImageRightsStatus(
                        imageHash = op.hash,
                        rightsStatus = op.rightsStatus,
                    )
                }
            }
        }
    }
}

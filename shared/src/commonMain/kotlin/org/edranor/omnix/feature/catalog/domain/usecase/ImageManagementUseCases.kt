package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Use case coordinator for attaching, modifying, reordering, and removing images on catalog items.
 *
 * @property repository Repository for managing catalog image records.
 */
class ImageManagementUseCases(
    private val repository: ReferenceItemsRepository,
) {
    /**
     * Adds an image to a reference item, automatically appending to the sort order and setting primary if first.
     *
     * @param itemId The target reference item ID.
     * @param imageData Raw image bytes.
     * @param isAltImage Whether this image is an alternate/sub-variant image.
     * @param caption Optional descriptive caption.
     */
    suspend fun addImage(
        itemId: String,
        imageData: ByteArray,
        isAltImage: Boolean,
        caption: String? = null,
    ) {
        val images = repository.getImagesForReferenceItem(itemId).firstOrNull() ?: emptyList()
        val maxSort = if (images.isNotEmpty()) images.maxOf { it.sortOrder } else 0L
        repository.insertImage(
            itemId = itemId,
            imageData = imageData,
            caption = caption,
            isPrimary = images.isEmpty(),
            isAltImage = if (isAltImage) 1L else 0L,
            sortOrder = maxSort + 1,
        )
    }

    /**
     * Updates the caption for an image record.
     *
     * @param imageId The image ID.
     * @param caption The new caption string or null.
     */
    suspend fun updateImageCaption(
        imageId: String,
        caption: String?,
    ) {
        repository.updateImageCaption(imageId, caption)
    }

    /**
     * Inserts an image with default settings.
     *
     * @param itemId The target reference item ID.
     * @param imageData Raw image bytes.
     */
    suspend fun saveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        repository.insertImage(
            itemId = itemId,
            imageData = imageData,
        )
    }

    /**
     * Toggles whether an image is marked as an alternate image variant.
     *
     * @param imageId The image ID.
     * @param isAltImage True if alternate image, false otherwise.
     */
    suspend fun toggleAltImage(
        imageId: String,
        isAltImage: Boolean,
    ) {
        repository.setAltImage(imageId, isAltImage)
    }

    /**
     * Deletes an image record.
     *
     * @param imageId The image ID to delete.
     */
    suspend fun deleteImage(imageId: String) {
        repository.deleteReferenceItemImage(imageId)
    }

    /**
     * Sets the specified image as the primary image for a reference item.
     *
     * @param itemId Reference item ID.
     * @param imageId Image ID to promote.
     */
    suspend fun setPrimaryImage(
        itemId: String,
        imageId: String,
    ) {
        repository.setPrimaryImage(itemId, imageId)
    }

    /**
     * Persists a new sequence order for images of an item.
     *
     * @param itemId Reference item ID.
     * @param imageIds Ordered list of image IDs.
     */
    suspend fun reorderImages(
        itemId: String,
        imageIds: List<String>,
    ) {
        imageIds.forEachIndexed { index, id ->
            repository.updateImageSortOrder(id, index.toLong())
        }
    }
}

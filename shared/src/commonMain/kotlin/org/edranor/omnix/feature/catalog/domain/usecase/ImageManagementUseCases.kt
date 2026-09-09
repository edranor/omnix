package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import org.edranor.omnix.feature.catalog.data.*
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository

class ImageManagementUseCases(
    private val repository: ReferenceItemsRepository,
) {
    suspend fun addImage(
        itemId: String,
        imageData: ByteArray,
        isAltImage: Boolean,
    ) {
        val images = repository.getImagesForReferenceItem(itemId).firstOrNull() ?: emptyList()
        val maxSort = if (images.isNotEmpty()) images.maxOf { it.sortOrder } else 0L
        repository.insertImage(
            itemId = itemId,
            imageData = imageData,
            isPrimary = images.isEmpty(),
            isAltImage = if (isAltImage) 1L else 0L,
            sortOrder = maxSort + 1,
        )
    }

    suspend fun saveImage(
        itemId: String,
        imageData: ByteArray,
    ) {
        repository.insertImage(
            itemId = itemId,
            imageData = imageData,
        )
    }

    suspend fun toggleAltImage(
        imageId: String,
        isAltImage: Boolean,
    ) {
        repository.setAltImage(imageId, isAltImage)
    }

    suspend fun deleteImage(imageId: String) {
        repository.deleteReferenceItemImage(imageId)
    }

    suspend fun setPrimaryImage(
        itemId: String,
        imageId: String,
    ) {
        val images = repository.getImagesForReferenceItem(itemId).firstOrNull() ?: emptyList()
        val selectedImage = images.find { it.id == imageId }
        if (selectedImage != null) {
            repository.updateImageSortOrder(imageId, 0)
            var currentSort = 1L
            for (img in images) {
                if (img.id != imageId) {
                    repository.updateImageSortOrder(img.id, currentSort)
                    currentSort++
                }
            }
        }
    }

    suspend fun reorderImages(
        itemId: String,
        imageIds: List<String>,
    ) {
        imageIds.forEachIndexed { index, id ->
            repository.updateImageSortOrder(id, index.toLong())
        }
    }
}

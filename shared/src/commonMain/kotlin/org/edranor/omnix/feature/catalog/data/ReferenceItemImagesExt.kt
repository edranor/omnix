package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel

fun org.edranor.omnix.database.Reference_item_image.toDomainModel(): ReferenceItemImageModel {
    return ReferenceItemImageModel(
        id = id,
        referenceItemId = reference_item_id,
        originalFilename = original_filename,
        imageData = image_data,
        isPrimary = is_primary,
        isAltImage = is_alt_image,
        sortOrder = sort_order,
        createdAt = created_at,
    )
}

suspend fun ReferenceItemsRepository.getImageBlob(id: String): ByteArray? {
    return withContext(dbDispatcher) {
        queries.getReferenceItemImageBlob(id).executeAsOneOrNull()?.image_data
    }
}

suspend fun ReferenceItemsRepository.getAllReferenceItemImages(): List<ReferenceItemImageModel> {
    return withContext(dbDispatcher) {
        queries.getAllReferenceItemImages().executeAsList().map { it.toDomainModel() }
    }
}

suspend fun ReferenceItemsRepository.updateReferenceItemImage(
    id: String,
    originalFilename: String?,
    imageData: ByteArray?,
) {
    withContext(dbDispatcher) {
        queries.updateReferenceItemImage(
            original_filename = originalFilename,
            image_data = imageData,
            id = id,
        )
    }
}

fun ReferenceItemsRepository.insertImage(
    itemId: String,
    imageData: ByteArray?,
    originalFilename: String? = null,
    imageId: String? = null,
    isPrimary: Boolean = true,
    isAltImage: Long = 0L,
    sortOrder: Long = 0,
): String {
    val newId = imageId ?: org.edranor.omnix.core.utils.generateUuidString()
    queries.insertReferenceItemImage(
        id = newId,
        reference_item_id = itemId,
        original_filename = originalFilename,
        image_data = imageData,
        is_primary = if (isPrimary) 1 else 0,
        is_alt_image = isAltImage,
        sort_order = sortOrder,
    )
    return newId
}

fun ReferenceItemsRepository.updateImageSortOrder(
    imageId: String,
    sortOrder: Long,
) {
    queries.updateImageSortOrder(sortOrder, imageId)
}

fun ReferenceItemsRepository.getImagesForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemImageModel>> {
    return queries.getImagesForReferenceItem(referenceItemId)
        .asFlow()
        .mapToList(dbDispatcher)
        .map { list -> list.map { it.toDomainModel() } }
}

suspend fun ReferenceItemsRepository.setAltImage(
    imageId: String,
    isAltImage: Boolean,
) = withContext(dbDispatcher) {
    queries.updateImageAltState(if (isAltImage) 1L else 0L, imageId)
}

suspend fun ReferenceItemsRepository.deleteReferenceItemImage(id: String) =
    withContext(dbDispatcher) {
        queries.deleteReferenceItemImage(id)
    }

suspend fun ReferenceItemsRepository.setReferenceItemImagePrimary(
    referenceItemId: String,
    imageId: String,
) = withContext(dbDispatcher) {
    queries.transaction {
        queries.clearReferenceItemPrimaryImages(referenceItemId)
        queries.setReferenceItemImagePrimary(imageId)
    }
}

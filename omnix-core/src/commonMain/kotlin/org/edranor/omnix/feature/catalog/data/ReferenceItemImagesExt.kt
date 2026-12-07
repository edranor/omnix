package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.database.GetAllReferenceItemImages
import org.edranor.omnix.database.GetImagesForReferenceItem
import org.edranor.omnix.database.Reference_item_image
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel

fun Reference_item_image.toDomainModel(): ReferenceItemImageModel {
    return ReferenceItemImageModel(
        id = id,
        referenceItemId = reference_item_id,
        originalFilename = original_filename,
        // image_data is now fetched separately
        imageData = null,
        isPrimary = is_primary,
        isAltImage = is_alt_image,
        sortOrder = sort_order,
        createdAt = created_at,
        caption = caption,
        imageHash = image_hash,
    )
}

fun GetImagesForReferenceItem.toDomainModel(): ReferenceItemImageModel {
    return ReferenceItemImageModel(
        id = id,
        referenceItemId = reference_item_id,
        originalFilename = original_filename,
        imageData = image_data,
        isPrimary = is_primary,
        isAltImage = is_alt_image,
        sortOrder = sort_order,
        createdAt = created_at,
        caption = caption,
        imageHash = image_hash,
    )
}

fun GetAllReferenceItemImages.toDomainModel(): ReferenceItemImageModel {
    return ReferenceItemImageModel(
        id = id,
        referenceItemId = reference_item_id,
        originalFilename = original_filename,
        imageData = image_data,
        isPrimary = is_primary,
        isAltImage = is_alt_image,
        sortOrder = sort_order,
        createdAt = created_at,
        caption = caption,
        imageHash = image_hash,
    )
}

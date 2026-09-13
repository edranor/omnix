package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel

fun org.edranor.omnix.database.Reference_item_image.toDomainModel(): ReferenceItemImageModel {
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
    )
}

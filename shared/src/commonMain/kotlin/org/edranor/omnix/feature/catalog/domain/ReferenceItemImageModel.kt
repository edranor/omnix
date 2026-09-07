package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable
import org.edranor.omnix.database.Reference_item_image

@Serializable
data class ReferenceItemImageModel(
    val id: String,
    val referenceItemId: String,
    val originalFilename: String?,
    val imageData: ByteArray?,
    val isPrimary: Long,
    val isAltImage: Long,
    val sortOrder: Long,
    val createdAt: String?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as ReferenceItemImageModel
        return id == other.id
    }
    
    override fun hashCode(): Int = id.hashCode()
}

fun Reference_item_image.toDomainModel(): ReferenceItemImageModel {
    return ReferenceItemImageModel(
        id = id,
        referenceItemId = reference_item_id,
        originalFilename = original_filename,
        imageData = image_data,
        isPrimary = is_primary,
        isAltImage = is_alt_image,
        sortOrder = sort_order,
        createdAt = created_at
    )
}

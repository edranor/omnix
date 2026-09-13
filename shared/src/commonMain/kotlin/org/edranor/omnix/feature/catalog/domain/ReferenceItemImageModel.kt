package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing an image attached to a catalog reference item.
 *
 * @property id Unique identifier for the image record.
 * @property referenceItemId ID of the parent reference item.
 * @property originalFilename Original filename of the imported image file, if known.
 * @property imageData Raw binary bytes of the image data.
 * @property isPrimary 1 if this is the primary display image; 0 otherwise.
 * @property isAltImage 1 if this is an alternate/secondary image; 0 otherwise.
 * @property sortOrder Sorting order among multiple images for the same item.
 * @property createdAt Timestamp string when the image was added.
 */
@Serializable
data class ReferenceItemImageModel(
    val id: String,
    val referenceItemId: String,
    val originalFilename: String?,
    val imageData: ByteArray?,
    val isPrimary: Long,
    val isAltImage: Long,
    val sortOrder: Long,
    val createdAt: String?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as ReferenceItemImageModel
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

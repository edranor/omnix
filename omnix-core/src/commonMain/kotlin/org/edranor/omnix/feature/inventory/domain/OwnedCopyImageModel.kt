package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable
import org.edranor.omnix.feature.catalog.domain.ItemImageModel

/**
 * Domain model representing an image attached to an owned physical inventory copy.
 *
 * @property id Unique identifier for the image record.
 * @property inventoryItemId ID of the parent inventory item.
 * @property imageHash SHA-256 hash of the image content.
 * @property originalFilename Original filename of the imported image file, if known.
 * @property caption Optional descriptive caption or note.
 * @property imageData Raw binary bytes of the image data.
 * @property isPrimary 1 if this is the primary display image; 0 otherwise.
 * @property isAltImage 1 if this is an alternate/secondary image; 0 otherwise.
 * @property sortOrder Sorting order among multiple images for the same item.
 * @property createdAt Timestamp string when the image was added.
 * @property conditionCode Short condition grade code (e.g. "VF", "UNC").
 * @property status Current inventory status string (e.g. "OWNED", "FOR_SALE").
 * @property locationName Storage location name where this item is kept.
 */
@Serializable
data class OwnedCopyImageModel(
    override val id: String,
    val inventoryItemId: String,
    override val imageHash: String,
    override val originalFilename: String?,
    override val caption: String? = null,
    override val imageData: ByteArray? = null,
    override val isPrimary: Long = 0L,
    override val isAltImage: Long = 0L,
    override val sortOrder: Long = 0L,
    override val createdAt: String? = null,
    val conditionCode: String? = null,
    val status: String? = null,
    val locationName: String? = null,
) : ItemImageModel {
    override fun withPrimary(isPrimary: Long): OwnedCopyImageModel = copy(isPrimary = isPrimary)

    override fun withCaption(caption: String?): OwnedCopyImageModel = copy(caption = caption)

    override fun withAltImage(isAltImage: Long): OwnedCopyImageModel = copy(isAltImage = isAltImage)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as OwnedCopyImageModel
        if (id != other.id) return false
        if (inventoryItemId != other.inventoryItemId) return false
        if (imageHash != other.imageHash) return false
        if (originalFilename != other.originalFilename) return false
        if (caption != other.caption) return false
        if (isPrimary != other.isPrimary) return false
        if (isAltImage != other.isAltImage) return false
        if (sortOrder != other.sortOrder) return false
        if (createdAt != other.createdAt) return false
        if (conditionCode != other.conditionCode) return false
        if (status != other.status) return false
        if (locationName != other.locationName) return false
        if (imageData != null) {
            if (other.imageData == null) return false
            if (!imageData.contentEquals(other.imageData)) return false
        } else if (other.imageData != null) {
            return false
        }
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + inventoryItemId.hashCode()
        result = 31 * result + imageHash.hashCode()
        result = 31 * result + (originalFilename?.hashCode() ?: 0)
        result = 31 * result + (caption?.hashCode() ?: 0)
        result = 31 * result + (imageData?.contentHashCode() ?: 0)
        result = 31 * result + isPrimary.hashCode()
        result = 31 * result + isAltImage.hashCode()
        result = 31 * result + sortOrder.hashCode()
        result = 31 * result + (createdAt?.hashCode() ?: 0)
        result = 31 * result + (conditionCode?.hashCode() ?: 0)
        result = 31 * result + (status?.hashCode() ?: 0)
        result = 31 * result + (locationName?.hashCode() ?: 0)
        return result
    }
}

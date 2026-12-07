package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable
import org.edranor.omnix.feature.catalog.domain.ItemImageModel

/**
 * Domain model representing an image attached to a physical inventory item.
 *
 * @property id Unique identifier for the image record.
 * @property inventoryItemId ID of the parent inventory item.
 * @property originalFilename Original filename of the imported image file, if known.
 * @property imageData Raw binary bytes of the image data.
 * @property isPrimary 1 if this is the primary display image; 0 otherwise.
 * @property sortOrder Sorting order among multiple images for the same item.
 * @property createdAt Timestamp string when the image was added.
 * @property caption Optional descriptive caption or note.
 * @property imageHash SHA-256 content hash of the image blob in `image_blob`.
 */
@Serializable
data class InventoryItemImageModel(
    override val id: String,
    val inventoryItemId: String,
    override val originalFilename: String?,
    override val imageData: ByteArray?,
    override val isPrimary: Long,
    override val sortOrder: Long,
    override val createdAt: String?,
    override val caption: String? = null,
    override val imageHash: String? = null,
) : ItemImageModel {
    override fun withPrimary(isPrimary: Long): InventoryItemImageModel = copy(isPrimary = isPrimary)

    override fun withCaption(caption: String?): InventoryItemImageModel = copy(caption = caption)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as InventoryItemImageModel
        if (id != other.id) return false
        if (inventoryItemId != other.inventoryItemId) return false
        if (originalFilename != other.originalFilename) return false
        if (caption != other.caption) return false
        if (imageHash != other.imageHash) return false
        if (isPrimary != other.isPrimary) return false
        if (sortOrder != other.sortOrder) return false
        if (createdAt != other.createdAt) return false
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
        result = 31 * result + (originalFilename?.hashCode() ?: 0)
        result = 31 * result + (caption?.hashCode() ?: 0)
        result = 31 * result + (imageHash?.hashCode() ?: 0)
        result = 31 * result + (imageData?.contentHashCode() ?: 0)
        result = 31 * result + isPrimary.hashCode()
        result = 31 * result + sortOrder.hashCode()
        result = 31 * result + (createdAt?.hashCode() ?: 0)
        return result
    }
}

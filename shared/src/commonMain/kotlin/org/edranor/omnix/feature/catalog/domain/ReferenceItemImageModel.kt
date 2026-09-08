package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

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

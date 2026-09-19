package org.edranor.omnix.feature.catalog.domain

/**
 * Common abstraction for collectible image records (catalog or inventory).
 */
interface ItemImageModel {
    val id: String
    val imageHash: String? get() = null
    val originalFilename: String?
    val imageData: ByteArray?
    val caption: String?
    val isPrimary: Long
    val sortOrder: Long
    val createdAt: String?
    val isAltImage: Long get() = 0L

    /** Returns a copy with the updated primary image flag. */
    fun withPrimary(isPrimary: Long): ItemImageModel = this

    /** Returns a copy with the updated caption. */
    fun withCaption(caption: String?): ItemImageModel = this

    /** Returns a copy with the updated alt image flag. */
    fun withAltImage(isAltImage: Long): ItemImageModel = this
}

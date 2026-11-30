/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.core.utils.BlobMemoryCache
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.util.sha256

typealias ImageRepository = org.edranor.omnix.feature.catalog.domain.repository.ImageRepository

/**
 * Repository implementation for managing collectible reference item images stored in SQLite as database blobs.
 */
class ImageRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val eventBus: OmnixEventBus? = null,
) : ImageRepository {
    private val queries = database.collectiblesQueries

    override suspend fun getAllReferenceItemImages(): List<ReferenceItemImageModel> {
        return withContext(dispatcher) {
            queries.getAllReferenceItemImages().executeAsList().map { it.toDomainModel() }
        }
    }

    override fun getImagesForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemImageModel>> {
        return queries.getImagesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getImagesListForReferenceItem(referenceItemId: String): List<ReferenceItemImageModel> {
        return queries.getImagesForReferenceItem(referenceItemId).executeAsList().map { it.toDomainModel() }
    }

    override suspend fun getImageByOriginalFilename(
        itemId: String,
        originalFilename: String,
    ): ReferenceItemImageModel? =
        withContext(dispatcher) {
            queries.getImageByOriginalFilename(itemId, originalFilename).executeAsOneOrNull()?.toDomainModel()
        }

    override suspend fun getImageBlob(id: String): ByteArray? {
        val cached = BlobMemoryCache.getBlob(id)
        if (cached != null) return cached

        return withContext(dispatcher) {
            val blob = queries.getImageBlobById(id).executeAsOneOrNull()
            val result = if (blob?.isEmpty() == true) null else blob
            if (result != null) {
                BlobMemoryCache.putBlob(id, result)
            }
            result
        }
    }

    override suspend fun getImageBlobByHash(hash: String): ByteArray? {
        val cacheKey = "hash:$hash"
        val cached = BlobMemoryCache.getBlob(cacheKey)
        if (cached != null) return cached

        return withContext(dispatcher) {
            val blob = queries.getImageBlobByHash(hash).executeAsOneOrNull()
            val result = if (blob?.isEmpty() == true) null else blob
            if (result != null) {
                BlobMemoryCache.putBlob(cacheKey, result)
            }
            result
        }
    }

    override suspend fun setPrimaryImage(
        itemId: String,
        imageId: String,
    ) {
        withContext(dispatcher) {
            queries.transaction {
                queries.setPrimaryImageForReferenceItem(
                    imageId = imageId,
                    referenceItemId = itemId,
                )
            }
        }
    }

    override suspend fun setReferenceItemImagePrimary(
        referenceItemId: String,
        imageId: String,
    ) = setPrimaryImage(referenceItemId, imageId)

    @Suppress("LongParameterList")
    override fun insertImage(
        itemId: String,
        imageData: ByteArray?,
        originalFilename: String?,
        caption: String?,
        imageId: String?,
        isPrimary: Boolean,
        isAltImage: Long,
        sortOrder: Long,
        rightsStatus: ImageRightsStatus,
    ): String {
        val newId = imageId ?: generateUuidString()
        val bytes = imageData ?: ByteArray(0)
        val hash = bytes.sha256()
        queries.transaction {
            queries.insertImageBlobWithRights(hash, bytes, rightsStatus.code)
            if (isPrimary) {
                queries.clearReferenceItemPrimaryImages(itemId)
            }
            queries.insertReferenceItemImage(
                id = newId,
                reference_item_id = itemId,
                image_hash = hash,
                original_filename = originalFilename,
                caption = caption,
                is_primary = if (isPrimary) 1 else 0,
                is_alt_image = isAltImage,
                sort_order = sortOrder,
            )
            if (bytes.isNotEmpty()) {
                queries.healForSaleValidationByReferenceItem(itemId)
            }
        }
        if (imageData != null && imageData.isNotEmpty()) {
            BlobMemoryCache.putBlob(newId, imageData)
            BlobMemoryCache.putBlob(hash, imageData)
        }
        eventBus?.emit(OmnixEvent.ImageChanged(hash = hash, referenceItemId = itemId))
        return newId
    }

    override suspend fun updateImageRightsStatus(
        imageHash: String,
        rightsStatus: ImageRightsStatus,
    ) {
        withContext(dispatcher) {
            queries.updateImageRightsStatus(rightsStatus = rightsStatus.code, hash = imageHash)
        }
    }

    override suspend fun getImageRightsStatus(imageHash: String): ImageRightsStatus {
        return withContext(dispatcher) {
            val code = queries.getImageRightsStatusByHash(imageHash).executeAsOneOrNull()
            ImageRightsStatus.fromCode(code)
        }
    }

    override suspend fun updateReferenceItemImage(
        id: String,
        originalFilename: String?,
        imageData: ByteArray?,
    ) {
        withContext(dispatcher) {
            val bytes = imageData ?: ByteArray(0)
            val hash = bytes.sha256()
            queries.insertImageBlob(hash, bytes)
            queries.updateReferenceItemImage(
                image_hash = hash,
                original_filename = originalFilename,
                id = id,
            )
            BlobMemoryCache.removeBlob(id)
            if (bytes.isNotEmpty()) {
                BlobMemoryCache.putBlob(id, bytes)
                BlobMemoryCache.putBlob(hash, bytes)
            }
            eventBus?.emit(OmnixEvent.ImageChanged(hash = hash, referenceItemId = id))
        }
    }

    override suspend fun updateImageCaption(
        id: String,
        caption: String?,
    ) {
        withContext(dispatcher) {
            queries.updateReferenceItemImageCaption(
                caption = caption,
                id = id,
            )
        }
    }

    override suspend fun updateImageSortOrder(
        imageId: String,
        sortOrder: Long,
    ) {
        withContext(dispatcher) {
            queries.updateImageSortOrder(sortOrder, imageId)
        }
    }

    override suspend fun setAltImage(
        imageId: String,
        isAltImage: Boolean,
    ) {
        withContext(dispatcher) {
            queries.updateImageAltState(if (isAltImage) 1L else 0L, imageId)
        }
    }

    override suspend fun deleteReferenceItemImage(id: String) =
        withContext(dispatcher) {
            val refItemId = queries.getReferenceItemImageReferenceId(id).executeAsOneOrNull()
            BlobMemoryCache.removeBlob(id)
            queries.deleteReferenceItemImage(id)
            if (refItemId != null) {
                queries.demoteForSaleValidationByReferenceItem(refItemId)
            }
        }

    override suspend fun getExistingImagesForBulkIndex(): List<org.edranor.omnix.feature.catalog.domain.BulkExistingImageRow> =
        withContext(dispatcher) {
            queries.getExistingReferenceItemImagesForBulkIndex().executeAsList().map { row ->
                org.edranor.omnix.feature.catalog.domain.BulkExistingImageRow(
                    id = row.id,
                    referenceItemId = row.reference_item_id,
                    originalFilename = row.original_filename,
                    isPrimary = row.is_primary,
                    sortOrder = row.sort_order,
                )
            }
        }

    override suspend fun applyBulkImageWrites(ops: List<org.edranor.omnix.feature.catalog.domain.BulkImageWriteOp>) {
        if (ops.isEmpty()) return
        withContext(dispatcher) {
            queries.transaction {
                val healedItemIds = mutableSetOf<String>()
                val insertedHashes = mutableSetOf<String>()
                for (op in ops) {
                    when (op) {
                        is org.edranor.omnix.feature.catalog.domain.BulkImageWriteOp.Insert -> {
                            if (insertedHashes.add(op.hash)) {
                                queries.insertImageBlobWithRights(op.hash, op.imageData, op.rightsStatus.code)
                            }
                            if (op.isPrimary) {
                                queries.clearReferenceItemPrimaryImages(op.itemId)
                            }
                            queries.insertReferenceItemImage(
                                id = op.imageId,
                                reference_item_id = op.itemId,
                                image_hash = op.hash,
                                original_filename = op.originalFilename,
                                caption = null,
                                is_primary = if (op.isPrimary) 1L else 0L,
                                is_alt_image = op.isAltImage,
                                sort_order = op.sortOrder,
                            )
                            if (op.imageData.isNotEmpty() && healedItemIds.add(op.itemId)) {
                                queries.healForSaleValidationByReferenceItem(op.itemId)
                            }
                        }
                        is org.edranor.omnix.feature.catalog.domain.BulkImageWriteOp.Update -> {
                            if (insertedHashes.add(op.hash)) {
                                queries.insertImageBlobWithRights(op.hash, op.imageData, op.rightsStatus.code)
                            }
                            queries.updateReferenceItemImage(
                                image_hash = op.hash,
                                original_filename = op.originalFilename,
                                id = op.existingImageId,
                            )
                            queries.updateImageRightsStatus(
                                rightsStatus = op.rightsStatus.code,
                                hash = op.hash,
                            )
                            if (op.imageData.isNotEmpty() && healedItemIds.add(op.itemId)) {
                                queries.healForSaleValidationByReferenceItem(op.itemId)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Factory function for creating an [ImageRepository] instance.
 */
fun ImageRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    eventBus: OmnixEventBus? = null,
): ImageRepository = ImageRepositoryImpl(database, dispatcher, eventBus)

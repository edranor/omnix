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

package org.edranor.omnix.core.utils

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Shared in-memory cache holding recently accessed image blobs (delegating to headless
 * [BlobMemoryCache]) and decoded Compose [ImageBitmap]s.
 */
object ImageMemoryCache {
    private val bitmapCache = SimpleLruCache<String, ImageBitmap>(maxEntries = 150)

    /**
     * Retrieves a cached image blob by [key].
     */
    fun getBlob(key: String): ByteArray? = BlobMemoryCache.getBlob(key)

    /**
     * Caches a raw image [bytes] blob for [key].
     */
    fun putBlob(
        key: String,
        bytes: ByteArray,
    ) = BlobMemoryCache.putBlob(key, bytes)

    /**
     * Removes an image blob entry by [key].
     */
    fun removeBlob(key: String): ByteArray? = BlobMemoryCache.removeBlob(key)

    /**
     * Total number of cached image blobs.
     */
    val blobCount: Int get() = BlobMemoryCache.blobCount

    /**
     * Retrieves a cached decoded [ImageBitmap] by [key].
     */
    fun getBitmap(key: String): ImageBitmap? = bitmapCache.get(key)

    /**
     * Caches a decoded [bitmap] for [key].
     */
    fun putBitmap(
        key: String,
        bitmap: ImageBitmap,
    ) = bitmapCache.put(key, bitmap)

    /**
     * Removes a cached [ImageBitmap] entry by [key].
     */
    fun removeBitmap(key: String): ImageBitmap? = bitmapCache.remove(key)

    /**
     * Total number of cached decoded bitmaps.
     */
    val bitmapCount: Int get() = bitmapCache.size

    /**
     * Clears all cached blobs and bitmaps.
     */
    fun clear() {
        BlobMemoryCache.clear()
        bitmapCache.clear()
    }
}

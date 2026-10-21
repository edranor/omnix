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
 * Platform-specific lock primitive for thread-safe memory caches.
 */
internal expect class ImageLock() {
    /**
     * Executes the given action within this lock.
     */
    inline fun <T> withLock(action: () -> T): T
}

/**
 * Thread-safe LRU in-memory cache for raw image blobs and decoded [ImageBitmap]s.
 */
internal class SimpleLruCache<K : Any, V : Any>(
    val maxEntries: Int,
    private val lock: ImageLock = ImageLock(),
) {
    private val map = LinkedHashMap<K, V>()

    /**
     * Retrieves an entry by [key] and marks it as most recently used.
     *
     * @param key The key to look up.
     * @return The cached value, or null if not found.
     */
    fun get(key: K): V? =
        lock.withLock {
            val value = map.remove(key)
            if (value != null) {
                map[key] = value
            }
            value
        }

    /**
     * Stores or updates a [value] for [key], evicting the oldest entry if [maxEntries] is exceeded.
     *
     * @param key The cache key.
     * @param value The value to store.
     */
    fun put(
        key: K,
        value: V,
    ): Unit =
        lock.withLock {
            map.remove(key)
            if (map.size >= maxEntries) {
                val oldestKey = map.keys.firstOrNull()
                if (oldestKey != null) {
                    map.remove(oldestKey)
                }
            }
            map[key] = value
        }

    /**
     * Removes an entry by [key].
     *
     * @param key The key to remove.
     * @return The removed value, or null if not found.
     */
    fun remove(key: K): V? =
        lock.withLock {
            map.remove(key)
        }

    /**
     * Clears all entries from the cache.
     */
    fun clear(): Unit =
        lock.withLock {
            map.clear()
        }

    /**
     * Current number of entries in the cache.
     */
    val size: Int
        get() = lock.withLock { map.size }
}

/**
 * Shared in-memory cache holding recently accessed image blobs and decoded [ImageBitmap]s.
 */
object ImageMemoryCache {
    private val blobCache = SimpleLruCache<String, ByteArray>(maxEntries = 100)
    private val bitmapCache = SimpleLruCache<String, ImageBitmap>(maxEntries = 150)

    /**
     * Retrieves a cached image blob by [key].
     *
     * @param key Image hash or record identifier.
     * @return The cached byte array or null.
     */
    fun getBlob(key: String): ByteArray? = blobCache.get(key)

    /**
     * Caches a raw image [bytes] blob for [key].
     *
     * @param key Image hash or record identifier.
     * @param bytes Raw image byte array.
     */
    fun putBlob(
        key: String,
        bytes: ByteArray,
    ) = blobCache.put(key, bytes)

    /**
     * Removes an image blob entry by [key].
     *
     * @param key Image hash or record identifier.
     * @return The removed byte array or null.
     */
    fun removeBlob(key: String): ByteArray? = blobCache.remove(key)

    /**
     * Total number of cached image blobs.
     */
    val blobCount: Int get() = blobCache.size

    /**
     * Retrieves a cached decoded [ImageBitmap] by [key].
     *
     * @param key Combined image identifier and target dimension.
     * @return The cached [ImageBitmap] or null.
     */
    fun getBitmap(key: String): ImageBitmap? = bitmapCache.get(key)

    /**
     * Caches a decoded [bitmap] for [key].
     *
     * @param key Combined image identifier and target dimension.
     * @param bitmap Decoded Compose [ImageBitmap].
     */
    fun putBitmap(
        key: String,
        bitmap: ImageBitmap,
    ) = bitmapCache.put(key, bitmap)

    /**
     * Removes a cached [ImageBitmap] entry by [key].
     *
     * @param key Combined image identifier and target dimension.
     * @return The removed [ImageBitmap] or null.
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
        blobCache.clear()
        bitmapCache.clear()
    }
}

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

/**
 * Platform-specific lock primitive for thread-safe memory caches.
 */
expect class ImageLock() {
    /**
     * Executes the given action within this lock.
     */
    inline fun <T> withLock(action: () -> T): T
}

/**
 * Thread-safe LRU in-memory cache usable by both headless core services and UI layers.
 */
class SimpleLruCache<K : Any, V : Any>(
    val maxEntries: Int,
    private val lock: ImageLock = ImageLock(),
) {
    private val map = LinkedHashMap<K, V>()

    /**
     * Retrieves an entry by [key] and marks it as most recently used.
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
 * Headless in-memory LRU cache for raw image byte arrays, shared by repositories in `:omnix-core`
 * and delegated to by Compose's `ImageMemoryCache` in `:shared`.
 */
object BlobMemoryCache {
    private val blobCache = SimpleLruCache<String, ByteArray>(maxEntries = 100)

    /** Retrieves a cached raw image blob by [key], or null if not present. */
    fun getBlob(key: String): ByteArray? = blobCache.get(key)

    /** Caches raw image [bytes] under [key]. */
    fun putBlob(
        key: String,
        bytes: ByteArray,
    ) = blobCache.put(key, bytes)

    /** Removes and returns the cached blob for [key], or null if absent. */
    fun removeBlob(key: String): ByteArray? = blobCache.remove(key)

    /** Current number of cached image blobs. */
    val blobCount: Int get() = blobCache.size

    /** Evicts all cached image blobs. */
    fun clear() {
        blobCache.clear()
    }
}

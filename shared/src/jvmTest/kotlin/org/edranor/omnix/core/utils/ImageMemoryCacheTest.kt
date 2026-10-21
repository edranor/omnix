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

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ImageMemoryCacheTest {
    @BeforeTest
    fun setUp() {
        ImageMemoryCache.clear()
    }

    @Test
    fun testSimpleLruCacheEvictsOldestWhenMaxCapacityReached() {
        val cache = SimpleLruCache<String, String>(maxEntries = 3)
        cache.put("k1", "v1")
        cache.put("k2", "v2")
        cache.put("k3", "v3")

        assertEquals(3, cache.size)
        assertEquals("v1", cache.get("k1"))
        assertEquals("v2", cache.get("k2"))
        assertEquals("v3", cache.get("k3"))

        // Accessing k1 marks it recently used, leaving k2 as the oldest
        cache.get("k1")

        // Adding 4th item should evict k2 (oldest)
        cache.put("k4", "v4")

        assertEquals(3, cache.size)
        assertEquals("v1", cache.get("k1"))
        assertNull(cache.get("k2"), "k2 should have been evicted")
        assertEquals("v3", cache.get("k3"))
        assertEquals("v4", cache.get("k4"))
    }

    @Test
    fun testSimpleLruCacheRemoveAndClear() {
        val cache = SimpleLruCache<String, Int>(maxEntries = 5)
        cache.put("a", 10)
        cache.put("b", 20)

        assertEquals(10, cache.remove("a"))
        assertNull(cache.get("a"))
        assertEquals(1, cache.size)

        cache.clear()
        assertEquals(0, cache.size)
        assertNull(cache.get("b"))
    }

    @Test
    fun testImageMemoryCacheBlobOperations() {
        val bytes = byteArrayOf(1, 2, 3, 4)
        ImageMemoryCache.putBlob("img_1", bytes)

        val retrieved = ImageMemoryCache.getBlob("img_1")
        assertNotNull(retrieved)
        assertEquals(bytes.toList(), retrieved.toList())

        ImageMemoryCache.removeBlob("img_1")
        assertNull(ImageMemoryCache.getBlob("img_1"))
    }
}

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

package org.edranor.omnix.core.resources

import kotlin.concurrent.Volatile

/**
 * Abstraction for loading bundled read-only asset files (e.g. `files/schema/item_attributes.json`)
 * without coupling headless core logic directly to Compose Multiplatform `Res`.
 */
fun interface BundledResourceLoader {
    /**
     * Reads raw bytes for the given resource [path] (relative to `composeResources/`, e.g. `files/...`).
     */
    suspend fun readBytes(path: String): ByteArray
}

internal expect suspend fun readPlatformBundledResource(path: String): ByteArray

/**
 * Central registry for loading bundled Omnix assets in both Compose UI and headless JVM/daemon contexts.
 *
 * Compose UI entrypoints register `Res.readBytes` via [register]. When no explicit loader is registered
 * (e.g. headless `:omnix-core` tests or a future `:omnix-daemon`), platform fallback loading is used.
 */
object BundledResources {
    @Volatile
    private var loader: BundledResourceLoader? = null

    /**
     * Registers the active [BundledResourceLoader] (typically Compose Multiplatform `Res::readBytes`).
     */
    fun register(resourceLoader: BundledResourceLoader) {
        loader = resourceLoader
    }

    /**
     * Clears any explicitly registered loader, reverting to platform fallback loading.
     */
    fun reset() {
        loader = null
    }

    /**
     * Reads raw bytes for the bundled resource at [path].
     */
    suspend fun readBytes(path: String): ByteArray {
        val registered = loader
        if (registered != null) {
            return registered.readBytes(path)
        }
        return readPlatformBundledResource(path)
    }

    /**
     * Reads UTF-8 text for the bundled resource at [path].
     */
    suspend fun readText(path: String): String = readBytes(path).decodeToString()
}

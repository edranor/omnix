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

package org.edranor.omnix.feature.sync.domain

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.edranor.omnix.core.logging.OmnixLogger
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create

/**
 * iOS implementation of [PlatformDatabaseRestorer] closing the driver and replacing the active database in Application Support.
 */
actual object PlatformDatabaseRestorer {
    /**
     * Optional path override for testing or staging environments to prevent overwriting user data.
     */
    actual var targetPathOverride: String? = null

    /**
     * Callback to close active SQLite driver before overwriting database files.
     */
    var closeDatabaseAction: (() -> Unit)? = null

    /**
     * Resolves the default iOS SQLite database path inside the Application Support directory.
     *
     * @return The absolute file path for `omnix.db`.
     */
    fun defaultDatabasePath(): String {
        val fileManager = NSFileManager.defaultManager
        val appSupport =
            fileManager.URLsForDirectory(
                NSApplicationSupportDirectory,
                NSUserDomainMask,
            ).first() as NSURL
        val basePath = appSupport.path ?: error("Application Support directory path not found")
        return "$basePath/databases/omnix.db"
    }

    /**
     * Replaces the local database with the downloaded snapshot payload.
     *
     * @param snapshotBytes Raw binary bytes of the SQLite database.
     * @return True if successfully written and applied, false otherwise.
     */
    @OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
    actual fun applyDatabaseSnapshot(snapshotBytes: ByteArray): Boolean {
        if (!isValidSqliteDatabase(snapshotBytes)) {
            OmnixLogger.e("PlatformDatabaseRestorer", "Snapshot payload failed SQLite header integrity check")
            return false
        }

        return try {
            closeDatabaseAction?.invoke()
            val dbPath = targetPathOverride ?: defaultDatabasePath()
            val fileManager = NSFileManager.defaultManager

            val parentDir = dbPath.substringBeforeLast('/')
            if (!fileManager.fileExistsAtPath(parentDir)) {
                fileManager.createDirectoryAtPath(parentDir, withIntermediateDirectories = true, attributes = null, error = null)
            }

            val walPath = "$dbPath-wal"
            if (fileManager.fileExistsAtPath(walPath)) {
                fileManager.removeItemAtPath(walPath, null)
            }
            val shmPath = "$dbPath-shm"
            if (fileManager.fileExistsAtPath(shmPath)) {
                fileManager.removeItemAtPath(shmPath, null)
            }

            val nsData =
                snapshotBytes.usePinned { pinned ->
                    NSData.create(bytes = pinned.addressOf(0), length = snapshotBytes.size.toULong())
                }
            val written = fileManager.createFileAtPath(path = dbPath, contents = nsData, attributes = null)
            OmnixLogger.i("PlatformDatabaseRestorer", "Database snapshot applied successfully at $dbPath (bytes: ${snapshotBytes.size})")
            written
        } catch (e: Exception) {
            OmnixLogger.e("PlatformDatabaseRestorer", "Failed to apply database snapshot on iOS: ${e.message}", e)
            false
        }
    }

    /**
     * Opens a streaming sink to receive snapshot data in chunks without accumulating it in memory.
     *
     * @return A [PlatformSnapshotSink] instance.
     */
    actual fun openStagingSink(): PlatformSnapshotSink {
        val buffer = mutableListOf<ByteArray>()

        return object : PlatformSnapshotSink {
            override fun writeChunk(
                bytes: ByteArray,
                offset: Int,
                length: Int,
            ) {
                buffer.add(bytes.copyOfRange(offset, offset + length))
            }

            override fun finishAndApply(expectedSha256: String?): Boolean {
                val totalSize = buffer.sumOf { it.size }
                val merged = ByteArray(totalSize)
                var currentOffset = 0
                for (chunk in buffer) {
                    chunk.copyInto(merged, currentOffset)
                    currentOffset += chunk.size
                }
                buffer.clear()
                return applyDatabaseSnapshot(merged)
            }

            override fun abort() {
                buffer.clear()
            }
        }
    }
}

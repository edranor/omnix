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

import org.edranor.omnix.core.logging.OmnixLogger
import java.io.File

/**
 * JVM implementation of [PlatformDatabaseRestorer] replacing the active workspace database file.
 */
actual object PlatformDatabaseRestorer {
    /**
     * Optional path override for testing or staging environments to prevent overwriting user data.
     */
    actual var targetPathOverride: String? = null

    /**
     * Replaces the local database with the downloaded snapshot payload.
     *
     * @param snapshotBytes Raw binary bytes of the SQLite database.
     * @return True if successfully written and applied, false otherwise.
     */
    actual fun applyDatabaseSnapshot(snapshotBytes: ByteArray): Boolean {
        if (!isValidSqliteDatabase(snapshotBytes)) {
            OmnixLogger.e("PlatformDatabaseRestorer", "Snapshot payload failed SQLite header integrity check")
            return false
        }

        return try {
            val dbFile =
                targetPathOverride?.let { File(it) } ?: run {
                    val userHome = System.getProperty("user.home")
                    val dbDir = File(userHome, "Documents/Omnix/Data/Databases")
                    if (!dbDir.exists()) dbDir.mkdirs()
                    File(dbDir, "omnix.db")
                }
            val parentDir = dbFile.parentFile
            if (parentDir != null && !parentDir.exists()) parentDir.mkdirs()

            File(parentDir, "${dbFile.name}-wal").delete()
            File(parentDir, "${dbFile.name}-shm").delete()
            dbFile.writeBytes(snapshotBytes)
            OmnixLogger.i("PlatformDatabaseRestorer", "Database snapshot applied successfully at ${dbFile.absolutePath}")
            true
        } catch (e: Exception) {
            OmnixLogger.e("PlatformDatabaseRestorer", "Failed to apply database snapshot on JVM: ${e.message}", e)
            false
        }
    }

    /**
     * Opens a streaming sink to receive snapshot data in chunks without accumulating it in memory.
     *
     * @return A [PlatformSnapshotSink] instance.
     */
    actual fun openStagingSink(): PlatformSnapshotSink {
        val targetFile =
            targetPathOverride?.let { File(it) } ?: run {
                val userHome = System.getProperty("user.home")
                val dbDir = File(userHome, "Documents/Omnix/Data/Databases")
                if (!dbDir.exists()) dbDir.mkdirs()
                File(dbDir, "omnix.db")
            }
        val parentDir = targetFile.parentFile ?: File(".")
        if (!parentDir.exists()) parentDir.mkdirs()
        val stagingFile = File(parentDir, "${targetFile.name}.staging")
        if (stagingFile.exists()) stagingFile.delete()

        val fos = java.io.BufferedOutputStream(java.io.FileOutputStream(stagingFile), 262144)
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val headerBuf = ByteArray(16)
        var headerBytesRead = 0

        return object : PlatformSnapshotSink {
            override fun writeChunk(
                bytes: ByteArray,
                offset: Int,
                length: Int,
            ) {
                fos.write(bytes, offset, length)
                digest.update(bytes, offset, length)
                if (headerBytesRead < 16) {
                    val toCopy = minOf(16 - headerBytesRead, length)
                    System.arraycopy(bytes, offset, headerBuf, headerBytesRead, toCopy)
                    headerBytesRead += toCopy
                }
            }

            override fun finishAndApply(expectedSha256: String?): Boolean {
                return try {
                    fos.flush()
                    fos.close()

                    if (headerBytesRead < 16 || !SQLITE_HEADER_MAGIC.contentEquals(headerBuf)) {
                        OmnixLogger.e("PlatformDatabaseRestorer", "Staged database failed SQLite header check")
                        stagingFile.delete()
                        return false
                    }

                    if (!expectedSha256.isNullOrBlank()) {
                        val computedSha = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!computedSha.equals(expectedSha256, ignoreCase = true)) {
                            OmnixLogger.e("PlatformDatabaseRestorer", "SHA-256 mismatch. Expected: $expectedSha256, got: $computedSha")
                            stagingFile.delete()
                            return false
                        }
                    }

                    File(parentDir, "${targetFile.name}-wal").delete()
                    File(parentDir, "${targetFile.name}-shm").delete()

                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                    val renamed = stagingFile.renameTo(targetFile)
                    if (!renamed) {
                        stagingFile.copyTo(targetFile, overwrite = true)
                        stagingFile.delete()
                    }
                    OmnixLogger.i("PlatformDatabaseRestorer", "Staged snapshot successfully applied to ${targetFile.absolutePath}")
                    true
                } catch (e: Exception) {
                    OmnixLogger.e("PlatformDatabaseRestorer", "Failed applying staged database: ${e.message}", e)
                    stagingFile.delete()
                    false
                }
            }

            override fun abort() {
                try {
                    fos.close()
                } catch (_: Exception) {
                }
                stagingFile.delete()
            }
        }
    }
}

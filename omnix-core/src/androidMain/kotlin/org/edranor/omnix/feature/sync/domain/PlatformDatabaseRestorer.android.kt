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

import android.content.Context
import org.edranor.omnix.core.logging.OmnixLogger
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Android implementation of [PlatformDatabaseRestorer].
 */
actual object PlatformDatabaseRestorer {
    /**
     * Optional path override for testing or staging environments to prevent overwriting user data.
     */
    actual var targetPathOverride: String? = null

    /**
     * Android application context used to resolve the internal database path.
     */
    var appContext: Context? = null

    /**
     * Callback to close active SQLite driver before overwriting database files.
     */
    var closeDatabaseAction: (() -> Unit)? = null

    private fun getTargetFile(): File {
        return targetPathOverride?.let { File(it) } ?: run {
            val context = appContext
            if (context != null) {
                context.getDatabasePath("omnix.db")
            } else {
                File("/data/data/org.edranor.omnix.companion/databases/omnix.db")
            }
        }
    }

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
            closeDatabaseAction?.invoke()
            val targetFile = getTargetFile()
            val parentDir = targetFile.parentFile ?: File(".")
            if (!parentDir.exists()) parentDir.mkdirs()

            File(parentDir, "${targetFile.name}-wal").delete()
            File(parentDir, "${targetFile.name}-shm").delete()
            targetFile.writeBytes(snapshotBytes)
            OmnixLogger.i("PlatformDatabaseRestorer", "Database snapshot applied successfully at ${targetFile.absolutePath}")
            true
        } catch (e: Exception) {
            OmnixLogger.e("PlatformDatabaseRestorer", "Failed to apply database snapshot on Android: ${e.message}", e)
            false
        }
    }

    /**
     * Opens a streaming sink to receive snapshot data in chunks without accumulating it in memory.
     *
     * @return A [PlatformSnapshotSink] instance.
     */
    actual fun openStagingSink(): PlatformSnapshotSink {
        val targetFile = getTargetFile()
        val parentDir = targetFile.parentFile ?: File(".")
        if (!parentDir.exists()) parentDir.mkdirs()
        val stagingFile = File(parentDir, "${targetFile.name}.staging")
        if (stagingFile.exists()) stagingFile.delete()

        // Acquire WakeLock and high-performance WifiLock to prevent OS sleeping or aborting connection
        val context = appContext
        val powerManager = context?.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        val wakeLock =
            try {
                powerManager?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "omnix:sync_download")?.apply {
                    setReferenceCounted(false)
                    acquire(10 * 60 * 1000L) // 10 minute timeout
                }
            } catch (e: Exception) {
                OmnixLogger.w("PlatformDatabaseRestorer", "Failed to acquire WakeLock: ${e.message}")
                null
            }

        val wifiManager = context?.applicationContext?.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
        val wifiLock =
            try {
                @Suppress("DEPRECATION")
                wifiManager?.createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "omnix:sync_wifi")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (e: Exception) {
                OmnixLogger.w("PlatformDatabaseRestorer", "Failed to acquire WifiLock: ${e.message}")
                null
            }

        fun releaseLocks() {
            try {
                if (wakeLock?.isHeld == true) wakeLock.release()
            } catch (_: Exception) {
            }
            try {
                if (wifiLock?.isHeld == true) wifiLock.release()
            } catch (_: Exception) {
            }
        }

        val fos = java.io.BufferedOutputStream(FileOutputStream(stagingFile), 262144)
        val digest = MessageDigest.getInstance("SHA-256")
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
                try {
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

                    closeDatabaseAction?.invoke()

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
                    OmnixLogger.i(
                        "PlatformDatabaseRestorer",
                        "Staged snapshot successfully applied to ${targetFile.absolutePath} (${targetFile.length()} bytes)",
                    )
                    return true
                } catch (e: Exception) {
                    OmnixLogger.e("PlatformDatabaseRestorer", "Failed applying staged database on Android: ${e.message}", e)
                    stagingFile.delete()
                    return false
                } finally {
                    releaseLocks()
                }
            }

            override fun abort() {
                try {
                    fos.close()
                } catch (_: Exception) {
                }
                stagingFile.delete()
                releaseLocks()
            }
        }
    }
}

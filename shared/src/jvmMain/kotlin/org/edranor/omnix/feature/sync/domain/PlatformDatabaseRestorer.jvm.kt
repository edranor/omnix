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
}

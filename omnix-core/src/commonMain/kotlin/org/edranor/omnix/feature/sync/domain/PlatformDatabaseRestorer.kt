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

/**
 * Expected SQLite 3 file header magic bytes (16 bytes including null terminator).
 */
val SQLITE_HEADER_MAGIC = "SQLite format 3\u0000".encodeToByteArray()

/**
 * Validates whether the given raw bytes represent a plausible SQLite 3 database file.
 *
 * @param bytes The raw bytes to inspect.
 * @return True if length is at least 512 bytes and starts with the SQLite 3 magic header.
 */
fun isValidSqliteDatabase(bytes: ByteArray): Boolean {
    if (bytes.size < 512) return false
    for (i in SQLITE_HEADER_MAGIC.indices) {
        if (bytes[i] != SQLITE_HEADER_MAGIC[i]) return false
    }
    return true
}

/**
 * Streaming sink receiving chunks of a database snapshot directly from network.
 */
interface PlatformSnapshotSink {
    /**
     * Writes a chunk of received bytes into the staging destination.
     */
    fun writeChunk(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    )

    /**
     * Finalizes writing, verifies SHA-256 and SQLite header, and replaces the active database.
     *
     * @param expectedSha256 Optional server-provided checksum to verify against.
     * @return `true` if snapshot was verified and successfully applied; `false` otherwise.
     */
    fun finishAndApply(expectedSha256: String?): Boolean

    /**
     * Aborts the staging write and cleans up temporary resources.
     */
    fun abort()
}

/**
 * Platform service responsible for replacing the active SQLite database with a downloaded snapshot.
 */
expect object PlatformDatabaseRestorer {
    /**
     * Optional path override for testing or staging environments to prevent overwriting user data.
     */
    var targetPathOverride: String?

    /**
     * Replaces the local active database file with the provided snapshot bytes.
     * Closes open SQLite handles, cleans up WAL and SHM journal files, and writes the new database.
     *
     * @param snapshotBytes Raw SQLite database binary data.
     * @return `true` if the database was written successfully; `false` otherwise.
     */
    fun applyDatabaseSnapshot(snapshotBytes: ByteArray): Boolean

    /**
     * Opens a streaming sink to receive snapshot data in chunks without accumulating it in memory.
     *
     * @return A [PlatformSnapshotSink] instance.
     */
    fun openStagingSink(): PlatformSnapshotSink
}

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

package org.edranor.omnix.feature.api

import java.io.File

/**
 * Service provider contract supplying database metadata and atomic snapshots for network synchronization.
 */
interface DatabaseSyncProvider {
    /**
     * Retrieves the name of the currently active database file (e.g. "omnix.db").
     *
     * @return Filename string of the active database.
     */
    fun getActiveDatabaseName(): String

    /**
     * Calculates the approximate file size in bytes of the specified database.
     *
     * @param databaseName Optional name of the database file; defaults to active database if null.
     * @return Size in bytes.
     */
    fun getDatabaseSizeBytes(databaseName: String? = null): Long

    /**
     * Generates an atomic SQLite snapshot file using `VACUUM INTO`.
     *
     * @param databaseName Optional name of the database file to snapshot; defaults to active database if null.
     * @return The temporary snapshot [File], or null if snapshotting failed.
     */
    fun createSnapshot(databaseName: String? = null): File?

    /**
     * Merges a mobile field delta payload into the database.
     *
     * @param payload Incoming field acquisition and delta records from mobile.
     * @return [org.edranor.omnix.feature.sync.domain.SyncDeltaResponse] summarizing the outcome.
     */
    fun mergeDeltas(
        payload: org.edranor.omnix.feature.sync.domain.SyncDeltaPayload,
    ): org.edranor.omnix.feature.sync.domain.SyncDeltaResponse =
        org.edranor.omnix.feature.sync.domain.SyncDeltaResponse(
            success = false,
            mergedRecords = 0,
            message = "Delta merge not implemented by this sync provider",
        )
}

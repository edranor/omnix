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
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit tests for iOS [PlatformDatabaseRestorer] path resolution and close callback handling.
 */
@OptIn(ExperimentalForeignApi::class)
class PlatformDatabaseRestorerIosTest {
    private var tempDir: String? = null

    @AfterTest
    fun tearDown() {
        PlatformDatabaseRestorer.targetPathOverride = null
        PlatformDatabaseRestorer.closeDatabaseAction = null
        tempDir?.let { dir ->
            NSFileManager.defaultManager.removeItemAtPath(dir, error = null)
        }
        tempDir = null
    }

    @Test
    fun defaultDatabasePathTargetsApplicationSupportDatabasesOmnixDb() {
        val path = PlatformDatabaseRestorer.defaultDatabasePath()
        assertTrue(path.endsWith("/databases/omnix.db"), "Expected path to end with /databases/omnix.db, got: $path")
    }

    @Test
    fun applyDatabaseSnapshotInvokesCloseDatabaseActionAndWritesFile() {
        val fileManager = NSFileManager.defaultManager
        val dir = "${NSTemporaryDirectory().trimEnd('/')}/omnix-restorer-test-${NSUUID().UUIDString}"
        tempDir = dir
        val targetPath = "$dir/omnix.db"
        PlatformDatabaseRestorer.targetPathOverride = targetPath

        var closeCount = 0
        PlatformDatabaseRestorer.closeDatabaseAction = { closeCount++ }

        val validSqliteBytes = ByteArray(1024)
        SQLITE_HEADER_MAGIC.copyInto(validSqliteBytes)

        val applied = PlatformDatabaseRestorer.applyDatabaseSnapshot(validSqliteBytes)

        assertTrue(applied, "Valid SQLite snapshot should be applied")
        assertEquals(1, closeCount, "closeDatabaseAction should be invoked once before writing the snapshot")
        assertTrue(fileManager.fileExistsAtPath(targetPath), "Target database file should exist after restore")
    }

    @Test
    fun applyDatabaseSnapshotRejectsInvalidPayloadWithoutClosingDatabase() {
        var closeCount = 0
        PlatformDatabaseRestorer.closeDatabaseAction = { closeCount++ }

        val invalidBytes = "not a sqlite database".encodeToByteArray()
        val applied = PlatformDatabaseRestorer.applyDatabaseSnapshot(invalidBytes)

        assertFalse(applied, "Invalid payload must be rejected")
        assertEquals(0, closeCount, "closeDatabaseAction should not be called when validation fails")
    }
}

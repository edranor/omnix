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

package org.edranor.omnix.database

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit tests for [IosDatabaseManager] covering name normalization, active DB persistence,
 * workspace listing, and safe deletion of inactive databases and journal files.
 */
@OptIn(ExperimentalForeignApi::class)
class IosDatabaseManagerTest {
    private var tempDir: String? = null
    private var suiteName: String? = null

    @AfterTest
    fun tearDown() {
        tempDir?.let { dir ->
            NSFileManager.defaultManager.removeItemAtPath(dir, error = null)
        }
        tempDir = null
        suiteName?.let { suite ->
            NSUserDefaults.standardUserDefaults.removePersistentDomainForName(suite)
        }
        suiteName = null
    }

    private fun createTempDir(): String {
        val dir = "${NSTemporaryDirectory().trimEnd('/')}/omnix-db-mgr-test-${NSUUID().UUIDString}"
        NSFileManager.defaultManager.createDirectoryAtPath(
            path = dir,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        tempDir = dir
        return dir
    }

    private fun createEmptyFile(path: String) {
        NSFileManager.defaultManager.createFileAtPath(path = path, contents = NSData(), attributes = null)
    }

    @Test
    fun normalizeDatabaseNameHandlesBlankTraversalAndExtension() {
        assertEquals("omnix.db", IosDatabaseManager.normalizeDatabaseName(null))
        assertEquals("omnix.db", IosDatabaseManager.normalizeDatabaseName("   "))
        assertEquals("omnix.db", IosDatabaseManager.normalizeDatabaseName(".."))
        assertEquals("stamps.db", IosDatabaseManager.normalizeDatabaseName("stamps"))
        assertEquals("stamps.db", IosDatabaseManager.normalizeDatabaseName("stamps.db"))
        assertEquals("Coins.DB", IosDatabaseManager.normalizeDatabaseName("Coins.DB"))
        assertEquals("evil.db", IosDatabaseManager.normalizeDatabaseName("../../evil"))
    }

    @Test
    fun activeDatabaseNamePersistsInUserDefaults() {
        val suite = "org.edranor.omnix.test.${NSUUID().UUIDString}"
        suiteName = suite
        val defaults = NSUserDefaults(suiteName = suite)

        assertEquals("omnix.db", IosDatabaseManager.getActiveDatabaseName(defaults))

        val saved = IosDatabaseManager.setActiveDatabaseName("world_stamps", defaults)
        assertEquals("world_stamps.db", saved)
        assertEquals("world_stamps.db", IosDatabaseManager.getActiveDatabaseName(defaults))
    }

    @Test
    fun listAvailableDatabasesFiltersNonDbFilesAndSortsCaseInsensitively() {
        val dir = createTempDir()
        createEmptyFile("$dir/stamps.db")
        createEmptyFile("$dir/stamps.db-wal")
        createEmptyFile("$dir/stamps.db-shm")
        createEmptyFile("$dir/Alpha.db")
        createEmptyFile("$dir/omnix.db")
        createEmptyFile("$dir/notes.txt")
        NSFileManager.defaultManager.createDirectoryAtPath(
            path = "$dir/nested.db",
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )

        val dbs = IosDatabaseManager.listAvailableDatabases(baseDirOverride = dir)
        assertEquals(listOf("Alpha.db", "omnix.db", "stamps.db"), dbs)
    }

    @Test
    fun deleteDatabaseRemovesInactiveDbAndJournalFiles() {
        val dir = createTempDir()
        val targetPath = "$dir/archive.db"
        val walPath = "$targetPath-wal"
        val shmPath = "$targetPath-shm"
        createEmptyFile("$dir/omnix.db")
        createEmptyFile(targetPath)
        createEmptyFile(walPath)
        createEmptyFile(shmPath)

        val deleted =
            IosDatabaseManager.deleteDatabase(
                name = "archive.db",
                activeDatabaseName = "omnix.db",
                baseDirOverride = dir,
            )

        assertTrue(deleted, "Inactive database should be deleted")
        val fm = NSFileManager.defaultManager
        assertFalse(fm.fileExistsAtPath(targetPath), "Database file should be removed")
        assertFalse(fm.fileExistsAtPath(walPath), "WAL journal file should be removed")
        assertFalse(fm.fileExistsAtPath(shmPath), "SHM journal file should be removed")
        assertTrue(fm.fileExistsAtPath("$dir/omnix.db"), "Active database must remain untouched")
    }

    @Test
    fun deleteDatabaseRefusesToDeleteActiveDatabaseOrMissingFile() {
        val dir = createTempDir()
        createEmptyFile("$dir/omnix.db")

        assertFalse(
            IosDatabaseManager.deleteDatabase(
                name = "OMNIX.DB",
                activeDatabaseName = "omnix.db",
                baseDirOverride = dir,
            ),
            "Must refuse to delete currently active database",
        )
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath("$dir/omnix.db"))

        assertFalse(
            IosDatabaseManager.deleteDatabase(
                name = "does_not_exist.db",
                activeDatabaseName = "omnix.db",
                baseDirOverride = dir,
            ),
            "Missing database should return false",
        )
    }
}

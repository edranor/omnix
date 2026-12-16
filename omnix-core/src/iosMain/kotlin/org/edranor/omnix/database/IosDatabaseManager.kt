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

import kotlinx.cinterop.BooleanVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask

/**
 * Manages active database selection, workspace listing, and safe deletion for iOS/iPadOS.
 */
object IosDatabaseManager {
    /**
     * Default SQLite database filename.
     */
    const val DEFAULT_DATABASE_NAME = "omnix.db"

    /**
     * Preference key shared with [org.edranor.omnix.data.repository.SettingsRepository] for the active DB name.
     */
    const val ACTIVE_DATABASE_PREF_KEY = "active_database_name"

    /**
     * Resolves the iOS Application Support `databases` directory where SQLDelight stores SQLite files.
     *
     * @param baseDirOverride Optional directory path override used in unit tests.
     * @return Absolute path to the databases directory.
     */
    fun getDatabasesDirectory(baseDirOverride: String? = null): String {
        if (!baseDirOverride.isNullOrBlank()) {
            return baseDirOverride.trimEnd('/')
        }
        val fileManager = NSFileManager.defaultManager
        val appSupport =
            fileManager.URLsForDirectory(
                NSApplicationSupportDirectory,
                NSUserDomainMask,
            ).first() as NSURL
        val basePath = appSupport.path ?: error("Application Support directory path not found")
        return "$basePath/databases"
    }

    /**
     * Normalizes a database filename by stripping path components, rejecting relative traversal,
     * and ensuring a `.db` suffix.
     *
     * @param name Candidate database filename.
     * @return Safe normalized filename ending with `.db`.
     */
    fun normalizeDatabaseName(name: String?): String {
        val cleaned =
            name
                ?.trim()
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.trim()
                .orEmpty()
        if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") {
            return DEFAULT_DATABASE_NAME
        }
        return if (cleaned.endsWith(".db", ignoreCase = true)) {
            cleaned
        } else {
            "$cleaned.db"
        }
    }

    /**
     * Returns the currently selected database filename from user defaults.
     *
     * @param userDefaults Optional [NSUserDefaults] store (defaults to standard user defaults).
     * @return Active database filename (defaults to [DEFAULT_DATABASE_NAME]).
     */
    fun getActiveDatabaseName(userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults): String {
        return normalizeDatabaseName(userDefaults.stringForKey(ACTIVE_DATABASE_PREF_KEY))
    }

    /**
     * Persists the active database filename in user defaults.
     *
     * @param name Desired database filename.
     * @param userDefaults Optional [NSUserDefaults] store (defaults to standard user defaults).
     * @return Normalized database filename that was saved.
     */
    fun setActiveDatabaseName(
        name: String,
        userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
    ): String {
        val normalized = normalizeDatabaseName(name)
        userDefaults.setObject(normalized, forKey = ACTIVE_DATABASE_PREF_KEY)
        userDefaults.synchronize()
        return normalized
    }

    /**
     * Resolves the absolute path for the specified (or currently active) database file.
     *
     * @param dbName Database filename to resolve.
     * @param baseDirOverride Optional directory path override used in unit tests.
     * @return Absolute path to the SQLite database file.
     */
    fun getDatabasePath(
        dbName: String = getActiveDatabaseName(),
        baseDirOverride: String? = null,
    ): String {
        val dir = getDatabasesDirectory(baseDirOverride)
        val normalized = normalizeDatabaseName(dbName)
        return "$dir/$normalized"
    }

    /**
     * Lists all `.db` files currently present in the iOS databases directory, sorted case-insensitively.
     *
     * @param baseDirOverride Optional directory path override used in unit tests.
     * @return Sorted list of `.db` filenames.
     */
    @OptIn(ExperimentalForeignApi::class)
    fun listAvailableDatabases(baseDirOverride: String? = null): List<String> {
        val dir = getDatabasesDirectory(baseDirOverride)
        val fileManager = NSFileManager.defaultManager
        val entries = fileManager.contentsOfDirectoryAtPath(dir, error = null) ?: return emptyList()
        return entries
            .mapNotNull { it as? String }
            .filter { entry ->
                if (!entry.endsWith(".db", ignoreCase = true)) {
                    return@filter false
                }
                val fullPath = "$dir/$entry"
                memScoped {
                    val isDir = alloc<BooleanVar>()
                    val exists = fileManager.fileExistsAtPath(fullPath, isDirectory = isDir.ptr)
                    exists && !isDir.value
                }
            }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    /**
     * Deletes a database file and its `-wal` / `-shm` journal files, refusing to delete the active database.
     *
     * @param name Filename of the database to delete.
     * @param activeDatabaseName Currently active database filename.
     * @param baseDirOverride Optional directory path override used in unit tests.
     * @return `true` if the database file was deleted; `false` otherwise.
     */
    @OptIn(ExperimentalForeignApi::class)
    fun deleteDatabase(
        name: String,
        activeDatabaseName: String = getActiveDatabaseName(),
        baseDirOverride: String? = null,
    ): Boolean {
        val normalizedTarget = normalizeDatabaseName(name)
        val normalizedActive = normalizeDatabaseName(activeDatabaseName)
        if (normalizedTarget.equals(normalizedActive, ignoreCase = true)) {
            return false
        }

        val dbPath = getDatabasePath(normalizedTarget, baseDirOverride)
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dbPath)) {
            return false
        }

        val deleted = fileManager.removeItemAtPath(dbPath, error = null)
        if (deleted) {
            val walPath = "$dbPath-wal"
            if (fileManager.fileExistsAtPath(walPath)) {
                fileManager.removeItemAtPath(walPath, error = null)
            }
            val shmPath = "$dbPath-shm"
            if (fileManager.fileExistsAtPath(shmPath)) {
                fileManager.removeItemAtPath(shmPath, error = null)
            }
        }
        return deleted
    }
}

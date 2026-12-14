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

package org.edranor.omnix

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppOrchestratorRestoreValidationTest {
    @Test
    fun isValidSqliteDatabaseFileAcceptsValidSqlite3HeaderAndRejectsOthers() {
        val tempDir = Files.createTempDirectory("omnix_restore_test").toFile()
        try {
            val validDb = File(tempDir, "backup.db")
            validDb.writeBytes("SQLite format 3\u0000extra-bytes".toByteArray(Charsets.US_ASCII))
            assertTrue(isValidSqliteDatabaseFile(validDb))

            val walFile = File(tempDir, "backup.db-wal")
            walFile.writeBytes(byteArrayOf(0x37, 0x7f, 0x06, 0x82.toByte()) + ByteArray(32))
            assertFalse(isValidSqliteDatabaseFile(walFile))

            val textFile = File(tempDir, "notes.txt")
            textFile.writeText("not a database at all")
            assertFalse(isValidSqliteDatabaseFile(textFile))

            val emptyFile = File(tempDir, "empty.db")
            emptyFile.writeBytes(ByteArray(0))
            assertFalse(isValidSqliteDatabaseFile(emptyFile))

            val missingFile = File(tempDir, "missing.db")
            assertFalse(isValidSqliteDatabaseFile(missingFile))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

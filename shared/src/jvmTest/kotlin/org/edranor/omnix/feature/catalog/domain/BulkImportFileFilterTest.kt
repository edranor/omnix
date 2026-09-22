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

package org.edranor.omnix.feature.catalog.domain

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BulkImportFileFilterTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testNullAndEmptyInput() {
        assertTrue(BulkImportFileFilter.resolveImagesToProcess(null).isEmpty())
        assertTrue(BulkImportFileFilter.resolveImagesToProcess(emptyArray()).isEmpty())
    }

    @Test
    fun testIsSupportedImageFile() {
        val imgJpg = tempFolder.newFile("test.jpg")
        val imgPng = tempFolder.newFile("test.PNG")
        val imgWebp = tempFolder.newFile("test.webp")
        val txtFile = tempFolder.newFile("test.txt")
        val subDir = tempFolder.newFolder("folder.jpg")

        assertTrue(BulkImportFileFilter.isSupportedImageFile(imgJpg))
        assertTrue(BulkImportFileFilter.isSupportedImageFile(imgPng))
        assertTrue(BulkImportFileFilter.isSupportedImageFile(imgWebp))
        assertFalse(BulkImportFileFilter.isSupportedImageFile(txtFile))
        assertFalse(BulkImportFileFilter.isSupportedImageFile(subDir))
    }

    @Test
    fun testSingleFileSelectionExpandsToParentFolder() {
        val folder = tempFolder.newFolder("images")
        val file1 = File(folder, "img1.jpg").apply { createNewFile() }
        val file2 = File(folder, "img2.PNG").apply { createNewFile() }
        val file3 = File(folder, "notes.txt").apply { createNewFile() }
        val nestedDir = File(folder, "subfolder").apply { mkdir() }

        val result = BulkImportFileFilter.resolveImagesToProcess(arrayOf(file1))

        assertEquals(2, result.size)
        assertTrue(result.contains(file1))
        assertTrue(result.contains(file2))
        assertFalse(result.contains(file3))
        assertFalse(result.contains(nestedDir))
    }

    @Test
    fun testMultipleFilesSelectionFiltersDirectly() {
        val file1 = tempFolder.newFile("stamp1.jpg")
        val file2 = tempFolder.newFile("doc.pdf")
        val file3 = tempFolder.newFile("stamp2.webp")

        val result = BulkImportFileFilter.resolveImagesToProcess(arrayOf(file1, file2, file3))

        assertEquals(2, result.size)
        assertTrue(result.contains(file1))
        assertTrue(result.contains(file3))
        assertFalse(result.contains(file2))
    }

    @Test
    fun testIsSupportedDataFile() {
        val csvFile = tempFolder.newFile("data.csv")
        val jsonFile = tempFolder.newFile("data.JSON")
        val txtFile = tempFolder.newFile("data.txt")
        val folder = tempFolder.newFolder("csv.csv")

        assertTrue(BulkImportFileFilter.isSupportedDataFile(csvFile))
        assertTrue(BulkImportFileFilter.isSupportedDataFile(jsonFile))
        assertFalse(BulkImportFileFilter.isSupportedDataFile(txtFile))
        assertFalse(BulkImportFileFilter.isSupportedDataFile(folder))
    }

    @Test
    fun testIsDatabaseFile() {
        val dbFile = tempFolder.newFile("omnix.db")
        val dbUpperFile = tempFolder.newFile("test.DB")
        val sqlFile = tempFolder.newFile("omnix.sql")
        val folder = tempFolder.newFolder("test.db")

        assertTrue(BulkImportFileFilter.isDatabaseFile(dbFile))
        assertTrue(BulkImportFileFilter.isDatabaseFile(dbUpperFile))
        assertFalse(BulkImportFileFilter.isDatabaseFile(sqlFile))
        assertFalse(BulkImportFileFilter.isDatabaseFile(folder))
    }

    @Test
    fun testResolveAvailableDataFiles() {
        val folder = tempFolder.newFolder("transfers")
        File(folder, "export1.csv").createNewFile()
        File(folder, "export2.json").createNewFile()
        File(folder, "readme.txt").createNewFile()

        val files = BulkImportFileFilter.resolveAvailableDataFiles(folder)
        assertEquals(2, files.size)
        assertTrue(files.contains("export1.csv"))
        assertTrue(files.contains("export2.json"))

        val nonExistent = File(folder, "does_not_exist")
        assertTrue(BulkImportFileFilter.resolveAvailableDataFiles(nonExistent).isEmpty())
    }

    @Test
    fun testResolveAvailableDatabaseFiles() {
        val folder = tempFolder.newFolder("databases")
        File(folder, "omnix.db").createNewFile()
        File(folder, "backup.db").createNewFile()
        File(folder, "backup.txt").createNewFile()

        val files = BulkImportFileFilter.resolveAvailableDatabaseFiles(folder)
        assertEquals(2, files.size)
        assertTrue(files.contains("omnix.db"))
        assertTrue(files.contains("backup.db"))

        val nonExistent = File(folder, "does_not_exist")
        assertTrue(BulkImportFileFilter.resolveAvailableDatabaseFiles(nonExistent).isEmpty())
    }

    @Test
    fun testResolveAvailableDataFilesSortedAlphabetically() {
        val folder = tempFolder.newFolder("transfers_sorted")
        File(folder, "zebra.csv").createNewFile()
        File(folder, "Alpha.csv").createNewFile()
        File(folder, "beta.json").createNewFile()
        File(folder, "apple.csv").createNewFile()
        File(folder, "2024_report.csv").createNewFile()
        File(folder, "10_summary.json").createNewFile()
        File(folder, "invalid.txt").createNewFile()
        File(folder, "subfolder.csv").mkdir()

        val files = BulkImportFileFilter.resolveAvailableDataFiles(folder)
        assertEquals(
            listOf(
                "10_summary.json",
                "2024_report.csv",
                "Alpha.csv",
                "apple.csv",
                "beta.json",
                "zebra.csv",
            ),
            files,
        )
    }

    @Test
    fun testResolveAvailableDataFilesCaseInsensitiveWithTieBreak() {
        val folder = tempFolder.newFolder("transfers_case_tiebreak")
        File(folder, "item.csv").createNewFile()
        File(folder, "Item.csv").createNewFile()
        File(folder, "ITEM.json").createNewFile()

        val files = BulkImportFileFilter.resolveAvailableDataFiles(folder)
        // "Item.csv" and "item.csv" come before "ITEM.json" because 'c' < 'j'.
        // "Item.csv" precedes "item.csv" because natural ASCII tie-breaker places uppercase before lowercase.
        assertEquals(listOf("Item.csv", "item.csv", "ITEM.json"), files)
    }

    @Test
    fun testResolveAvailableDatabaseFilesSortedAlphabetically() {
        val folder = tempFolder.newFolder("databases_sorted")
        File(folder, "zebra.db").createNewFile()
        File(folder, "Alpha.db").createNewFile()
        File(folder, "beta.db").createNewFile()
        File(folder, "db_dir.db").mkdir()

        val files = BulkImportFileFilter.resolveAvailableDatabaseFiles(folder)
        assertEquals(listOf("Alpha.db", "beta.db", "zebra.db"), files)
    }

    @Test
    fun testMigrateLegacyDataFiles() {
        val legacyDir1 = tempFolder.newFolder("legacy_transfers")
        val legacyDir2 = tempFolder.newFolder("legacy_root_transfers")
        val targetDir = tempFolder.newFolder("new_imports")

        File(legacyDir1, "stamps.csv").writeText("csv1")
        File(legacyDir1, "notes.json").writeText("json1")
        File(legacyDir1, "ignored.txt").writeText("txt")

        File(legacyDir2, "coins.csv").writeText("csv2")
        // File that already exists in legacyDir1 shouldn't overwrite or duplicate
        File(legacyDir2, "stamps.csv").writeText("csv1_conflict")

        // Pre-create existing file in targetDir to ensure it's not overwritten
        File(targetDir, "existing.csv").writeText("existing")

        val migratedCount =
            BulkImportFileFilter.migrateLegacyDataFiles(
                legacyDirs = listOf(legacyDir1, legacyDir2),
                targetDir = targetDir,
            )

        assertEquals(3, migratedCount) // stamps.csv, notes.json, coins.csv
        val targetFiles = BulkImportFileFilter.resolveAvailableDataFiles(targetDir)
        assertEquals(listOf("coins.csv", "existing.csv", "notes.json", "stamps.csv"), targetFiles)
        assertEquals("csv1", File(targetDir, "stamps.csv").readText())
    }
}

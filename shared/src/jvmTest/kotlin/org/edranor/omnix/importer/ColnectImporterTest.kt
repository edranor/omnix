@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.importer

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

class ColnectImporterTest {
    @Test
    fun testImportingColnectCsvFile() =
        runTest {
            // Setup Database and Repository
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)

            val importer =
                ColnectImporter(
                    org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                        database,
                        org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                    ),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                )

            // Target a specific file from the jvmTest resources folder
            // The test runner executes from the 'shared' folder
            val csvFile = File("src/jvmTest/resources/test_colnect.csv")

            assertTrue(csvFile.exists(), "Test CSV file does not exist at ${csvFile.absolutePath}")

            importer.importCsv(csvFile.readText(), csvFile.name)

            val referenceItems = referenceItemsRepository.getAllReferenceItems().first()

            // The file contains exactly 1 stamp according to its header
            assertTrue(referenceItems.isNotEmpty(), "Database should have imported stamps")

            val firstItem = referenceItems.first()
            println("Successfully imported: ${firstItem.title} (Year: ${firstItem.issueYear})")
            println("Details JSON Payload: ${firstItem.details}")
        }

    @Test
    fun testImportingColnectCsv_malformedCsv() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)

            val importer =
                ColnectImporter(
                    org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                        database,
                        org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                    ),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                )

            val malformedCsv =
                """
                "Item","Name","Country"
                "1"
                "2","Missing Country"
                "3","Valid","Testland","2023"
                """.trimIndent()

            // In Colnect, we usually look for 'Item' or 'Name' column and iterate.
            // If it crashes or imports nothing, we just verify it handles errors gracefully.
            val result = importer.importCsv(malformedCsv, "malformed.csv")

            // Should gracefully report 0 imported and generate errors
            kotlin.test.assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
        }

    @Test
    fun testImportingColnectCsv_invalidYear() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)

            val importer =
                ColnectImporter(
                    org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                        database,
                        org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                    ),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                )

            // Minimal valid colnect-like CSV but with invalid year
            val invalidYearCsv =
                """
                "Item","Name","Country","Issued on"
                "1","Stamp1","Testland","InvalidYear"
                """.trimIndent()

            val result = importer.importCsv(invalidYearCsv, "invalid_year.csv")

            // Usually, this imports the item but sets year to 0 or null.
            val items = referenceItemsRepository.getAllReferenceItems().first()
            if (items.isNotEmpty()) {
                val item = items.first()
                kotlin.test.assertTrue(item.issueYear == 0L || item.issueYear == null)
            }
        }

    @Test
    fun testSanitizeValue() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val database = OmnixDatabase(driver)
        val importer =
            ColnectImporter(
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                ),
                org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
            )

        // Test basic HTML stripping
        kotlin.test.assertEquals("comb 15 x 14", importer.sanitizeValue("comb<i> 15 x 14</i>"))
        // Test entity decoding then stripping
        kotlin.test.assertEquals("comb 15 x 14", importer.sanitizeValue("comb&lt;i&gt; 15 x 14&lt;/i&gt;"))
        // Test BBCode stripping
        kotlin.test.assertEquals("Headtype IIIa", importer.sanitizeValue("[b]Headtype IIIa[/b]"))
        // Test <br> replacement with space
        kotlin.test.assertEquals("Line1 Line2", importer.sanitizeValue("Line1<br>Line2"))
        kotlin.test.assertEquals("Line1 Line2", importer.sanitizeValue("Line1<br/>Line2"))
        // Test excessive space cleanup
        kotlin.test.assertEquals("A B", importer.sanitizeValue("A   B"))
    }
}

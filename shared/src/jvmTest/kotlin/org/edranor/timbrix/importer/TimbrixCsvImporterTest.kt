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

package org.edranor.timbrix.importer

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimbrixCsvImporterTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var importer: TimbrixCsvImporter

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        importer =
            TimbrixCsvImporter(
                CategoriesRepository(database),
                CountriesRepository(database),
                PublishersRepository(database),
                ReferenceItemsRepository(database, driver),
                DataSourcesRepository(database),
            )
    }

    @Test
    fun testImportCsv() =
        runTest {
            val csv =
                """
                Source:Timbrix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","timbrix_category","timbrix_country","timbrix_denomination","timbrix_source"
                "item_1","Test Stamp","Stamps","Testland","","Timbrix Native","2023","2023-01-01","10","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("Test Stamp", items[0].title)
            assertEquals(2023L, items[0].issueYear)
        }

    @Test
    fun testImportCsv_missingHeaders() =
        runTest {
            val csv =
                """
                Source:Timbrix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Title","Category","Country"
                "Test Stamp","Stamps","Testland"
                """.trimIndent()

            val result = importer.importCsv(csv)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
            assertTrue(result.errors[0].contains("missing CSV headers"))
        }

    @Test
    fun testImportCsv_invalidSource() =
        runTest {
            val csv =
                """
                Source:OtherCatalog
                Version:1.0
                Category:Stamps
                """.trimIndent()

            val result = importer.importCsv(csv)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
            assertTrue(result.errors[0].contains("missing Source header"))
        }

    @Test
    fun testImportCsv_malformedRows() =
        runTest {
            val csv =
                """
                Source:Timbrix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","timbrix_category","timbrix_country","timbrix_denomination","timbrix_source"
                "item_1"
                "item_2","Test Stamp","Stamps","Testland","","Timbrix Native","InvalidYear","2023-01-01","10","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)
            // item_1 is malformed due to column mismatch. item_2 has an invalid year but it might just be ignored or saved as null/0 depending on logic.
            // But we should expect some errors.
            assertTrue(result.errors.isNotEmpty())
        }
}

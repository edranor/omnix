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
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ColnectQuickJsImporterTest {
    private fun createJsonImporter(
        database: OmnixDatabase,
        driver: app.cash.sqldelight.db.SqlDriver,
    ): OmnixJsonImporter {
        val categoriesRepo =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            )
        val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)
        val referenceItemsRepository = ReferenceItemsRepository(database, driver)
        val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
        return OmnixJsonImporter(
            categoriesRepo,
            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
            referenceItemsRepository,
            dataSourcesRepo,
            inventoryRepository = inventoryRepo,
        )
    }

    @Test
    fun testColnectImporterAllowsItemWithErrorInDescription() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val baseContent = csvFile.readText()
            // Inject "color printing error: watermark inverted" into the Description
            val contentWithError =
                baseContent.replace(
                    "Containing SG nrs 485",
                    "Major printing error: inverted watermark, error in red frame. Containing SG nrs 485",
                )

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(contentWithError, "colnect_error_test.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Should not report errors for item containing 'error' in description")

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertTrue(items[0].details["Description"]?.contains("Major printing error: inverted watermark") == true)
        }

    @Test
    fun testColnectImporterRejectsInvalidCsv() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv("Invalid header, not colnect", "bad.csv")

            // Empty items array since header doesn't match
            assertEquals(0, result.importedCount)
        }

    @Test
    fun testColnectImporterSupportsQuotedHeadersAndCrlf() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            // Simulate exported CSV with quoted headers and CRLF line endings
            val rawContent = csvFile.readText()
            val quotedContent = rawContent.replace("Name,Country,Series", "\"Name\",\"Country\",\"Series\"").replace("\n", "\r\n")

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(quotedContent, "colnect_quoted.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testColnectImporterSupportsSemicolonDelimiter() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            // Minimal semicolon-delimited Colnect CSV
            val semicolonCsv =
                """"Stamps on Colnect";"List exported on 2025-04-25"
"Launched by collector: ";"Collector"
Name;Country;Series;Catalog Codes;Issued on;Expiry date;Width;Height;Watermark;Format;Emission;Perforation;Printing;Paper;Gum;Ord Mi;Ord Sn;Ord Yt;Ord Sg;Currency;FaceValue;Print run;Parent Item;Variant;Overprint Variant;Score;Accuracy;Colors;ZstStampDesigner;ZstStampPrinter;Themes;Description;Link;List;Quantity;Condition;Public Note;Private Note
"Penny Black";"Great Britain";"Victorian";"SG:GB 1";1840-05-06;;;;;Definitive;;;;;;;;;;;;;;;;;;;;;;;;;;
"END of Colnect list"
"""

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(semicolonCsv, "colnect_semicolon.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testColnectImporterWithForeignKeysEnforcedOnFreshDatabase() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(csvFile.readText(), "test_colnect.csv")

            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("King George VI", items[0].title)

            // Verify locations were seeded and their foreign keys to category_schema are valid
            val locations = database.collectiblesQueries.getAllLocations().executeAsList()
            assertTrue(locations.isNotEmpty(), "Locations should be seeded")
            val catId = items[0].categoryId?.value
            assertTrue(catId != null, "Item should have categoryId assigned")
            assertTrue(locations.any { it.category_id == catId }, "Seeded locations must reference valid category ID")
        }
}

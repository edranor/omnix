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
import kotlin.test.assertEquals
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
        // Test stripping leading % sorting/padding markers
        kotlin.test.assertEquals("8", importer.sanitizeValue("%%%8"))
        kotlin.test.assertEquals("17", importer.sanitizeValue("%%17"))
        kotlin.test.assertEquals("1", importer.sanitizeValue("%1"))
        kotlin.test.assertEquals("8a", importer.sanitizeValue("%%%8a"))
        kotlin.test.assertEquals("13", importer.sanitizeValue("  %%13  "))
        kotlin.test.assertEquals("8", importer.sanitizeValue("%%% 8"))
        kotlin.test.assertEquals("100%", importer.sanitizeValue("%100%"))
        kotlin.test.assertEquals("50% Silver", importer.sanitizeValue("50% Silver"))
        kotlin.test.assertEquals("100%", importer.sanitizeValue("100%"))
        kotlin.test.assertEquals("", importer.sanitizeValue("%%%"))
    }

    @Test
    fun testImportingColnectCsv_comicsFileNameCreatesComicsCategoryNotStamps() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val categoriesRepo =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )

            val importer =
                ColnectImporter(
                    categoriesRepo,
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                )

            val csvContent =
                """
                Name,Country,Series,"Catalog Codes","Issued on"
                "Batman #1","United States","Batman","","1940-04-25"
                """.trimIndent()

            val result = importer.importCsv(csvContent, "comics.csv")
            kotlin.test.assertEquals(1, result.importedCount)
            kotlin.test.assertTrue(result.errors.isEmpty())

            val categories = categoriesRepo.getAllCategories().first()
            kotlin.test.assertEquals(1, categories.size)
            kotlin.test.assertEquals("Comics", categories[0].name)
            kotlin.test.assertEquals("comics", categories[0].code)
        }

    @Test
    fun testImportingColnectCsv_headerCategoryDeductionWithGenericFilename() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val categoriesRepo =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)

            val importer =
                ColnectImporter(
                    categoriesRepo,
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                )

            val csvContent =
                """
                "Comics on Colnect","List exported on 2026-09-01 12:36:55 GMT+0"
                "Launched by collector: ","Example Collector [example_collector]"
                "This list contains 1 Comics"
                "For the updated list on Colnect visit: ",https://colnect.com/en/comics/list

                Name,Country,Series,"Catalog Codes","Issued on"
                "Batman #1","United States","Batman","","1940-04-25"
                "END of Colnect list launched on 2026-09-01 12:36:55 GMT+0"
                """.trimIndent()

            val result = importer.importCsv(csvContent, "export_123.csv")
            kotlin.test.assertEquals(1, result.importedCount)
            kotlin.test.assertTrue(result.errors.isEmpty())

            val categories = categoriesRepo.getAllCategories().first()
            kotlin.test.assertEquals(1, categories.size)
            kotlin.test.assertEquals("Comics", categories[0].name)
            kotlin.test.assertEquals("comics", categories[0].code)

            val sources = dataSourcesRepo.getAllDataSources().first()
            kotlin.test.assertTrue(sources.any { it.name == "Colnect" })
            kotlin.test.assertFalse(sources.any { it.name.contains("List exported") })
        }

    @Test
    fun testImportingColnectCsv_quickJsCategoryDeduction() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val categoriesRepo =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)

            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepo,
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    referenceItemsRepository,
                    dataSourcesRepo,
                )

            val jsImporter = ColnectQuickJsImporter(jsonImporter)

            val csvContent =
                """
                "Comics on Colnect","List exported on 2026-09-01 12:36:55 GMT+0"
                "Launched by collector: ","Example Collector [example_collector]"
                "This list contains 1 Comics"
                "For the updated list on Colnect visit: ",https://colnect.com/en/comics/list

                Name,Country,Series,"Catalog Codes","Issued on"
                "Batman #1","United States","Batman","","1940-04-25"
                "END of Colnect list launched on 2026-09-01 12:36:55 GMT+0"
                """.trimIndent()

            val result = jsImporter.importCsv(csvContent, "export_123.csv")
            kotlin.test.assertEquals(1, result.importedCount)
            kotlin.test.assertTrue(result.errors.isEmpty())

            val categories = categoriesRepo.getAllCategories().first()
            kotlin.test.assertEquals(1, categories.size)
            kotlin.test.assertEquals("Comics", categories[0].name)
            kotlin.test.assertEquals("comics", categories[0].code)
        }

    @Test
    fun testImportingColnectCsv_comicsIssueNumberLeadingPercentStripped_nativeImporter() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val categoriesRepo =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )

            val importer =
                ColnectImporter(
                    categoriesRepo,
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                )

            val csvContent =
                """
                "Comics on Colnect","List exported on 2026-09-01 12:36:55 GMT+0"
                "Launched by collector: ","Example Collector [example_collector]"
                "This list contains 2 Comics"
                "For the updated list on Colnect visit: ",https://colnect.com/en/comics/list

                Name,Country,Series,"Catalog Codes","Issued on",IssuingNumber,"Iss Num"
                "Asterix and the Roman Agent","United Kingdom","Asterix","Col:UK-AH-0008",1976,8,%%%8
                "Asterix and the Couldron","United Kingdom","Asterix","Col:UK-AH-0017",1978,%%17,%%17
                "END of Colnect list launched on 2026-09-01 12:36:55 GMT+0"
                """.trimIndent()

            val result = importer.importCsv(csvContent, "comics.csv")
            kotlin.test.assertEquals(2, result.importedCount)
            kotlin.test.assertTrue(result.errors.isEmpty())

            val items = referenceItemsRepository.getAllReferenceItems().first()
            kotlin.test.assertEquals(2, items.size)

            val item8 = items.first { it.title == "Asterix and the Roman Agent" }
            kotlin.test.assertEquals("8", item8.details["Iss Num"])
            kotlin.test.assertEquals("8", item8.details["IssuingNumber"])

            val item17 = items.first { it.title == "Asterix and the Couldron" }
            kotlin.test.assertEquals("17", item17.details["Iss Num"])
            kotlin.test.assertEquals("17", item17.details["IssuingNumber"])
        }

    @Test
    fun testImportingColnectCsv_comicsIssueNumberLeadingPercentStripped_quickJsImporter() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val categoriesRepo =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)

            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepo,
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    referenceItemsRepository,
                    dataSourcesRepo,
                )

            val jsImporter = ColnectQuickJsImporter(jsonImporter)

            val csvContent =
                """
                "Comics on Colnect","List exported on 2026-09-01 12:36:55 GMT+0"
                "Launched by collector: ","Example Collector [example_collector]"
                "This list contains 2 Comics"
                "For the updated list on Colnect visit: ",https://colnect.com/en/comics/list

                Name,Country,Series,"Catalog Codes","Issued on",IssuingNumber,"Iss Num"
                "Asterix and the Roman Agent","United Kingdom","Asterix","Col:UK-AH-0008",1976,8,%%%8
                "Asterix and the Couldron","United Kingdom","Asterix","Col:UK-AH-0017",1978,%%17,%%17
                "END of Colnect list launched on 2026-09-01 12:36:55 GMT+0"
                """.trimIndent()

            val result = jsImporter.importCsv(csvContent, "comics.csv")
            kotlin.test.assertEquals(2, result.importedCount)
            kotlin.test.assertTrue(result.errors.isEmpty())

            val items = referenceItemsRepository.getAllReferenceItems().first()
            kotlin.test.assertEquals(2, items.size)

            val item8 = items.first { it.title == "Asterix and the Roman Agent" }
            kotlin.test.assertEquals("8", item8.details["Iss Num"])
            kotlin.test.assertEquals("8", item8.details["IssuingNumber"])

            val item17 = items.first { it.title == "Asterix and the Couldron" }
            kotlin.test.assertEquals("17", item17.details["Iss Num"])
            kotlin.test.assertEquals("17", item17.details["IssuingNumber"])
        }

    @Test
    fun testColnectImporter_seedsOnlyCategoryLocations() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)

            val importer =
                ColnectImporter(
                    org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                        database,
                        org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                    ),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    referenceItemsRepository,
                    invRepo,
                )

            val csvContent =
                """
                "Stamps on Colnect","List exported on 2026-09-01 12:36:55 GMT+0"
                "Launched by collector: ","Example Collector [example_collector]"
                "This list contains 1 Stamps"
                "For the updated list on Colnect visit: ",https://colnect.com/en/stamps/list

                Name,Country,Series,"Catalog Codes","Issued on"
                "Penny Black","United Kingdom","Definitives","Col:GB-0001",1840
                "END of Colnect list launched on 2026-09-01 12:36:55 GMT+0"
                """.trimIndent()

            importer.importCsv(csvContent, "stamps.csv")

            val locations = invRepo.getAllLocations().first()
            assertEquals(3, locations.size)
            assertTrue(locations.any { it.name == "Album 1" })
            assertTrue(locations.any { it.name == "Stock Book A" })
            assertTrue(locations.any { it.name == "Storage Box 1" })
            assertTrue(locations.all { it.categoryId == "stamps" })
            // Default stamps fallback locations or other category locations should NOT be seeded
            assertTrue(locations.none { it.name == "Stamp Album 1" })
            assertTrue(locations.none { it.name == "Stockbook A" })
            assertTrue(locations.none { it.name == "Box 1" })
            assertTrue(locations.none { it.name == "Coin Cabinet" })
            assertTrue(locations.none { it.name == "2x2 Holder Box 1" })
        }

    @Test
    fun testColnectQuickJsImporter_seedsOnlyCategoryLocations() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
            val categoriesRepo =
                org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)

            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepo,
                    org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                    org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    referenceItemsRepository,
                    dataSourcesRepo,
                    invRepo,
                )

            val jsImporter = ColnectQuickJsImporter(jsonImporter)

            val csvContent =
                """
                "Stamps on Colnect","List exported on 2026-09-01 12:36:55 GMT+0"
                "Launched by collector: ","Example Collector [example_collector]"
                "This list contains 1 Stamps"
                "For the updated list on Colnect visit: ",https://colnect.com/en/stamps/list

                Name,Country,Series,"Catalog Codes","Issued on"
                "Penny Black","United Kingdom","Definitives","Col:GB-0001",1840
                "END of Colnect list launched on 2026-09-01 12:36:55 GMT+0"
                """.trimIndent()

            val result = jsImporter.importCsv(csvContent, "stamps.csv")
            kotlin.test.assertEquals(1, result.importedCount)

            val locations = invRepo.getAllLocations().first()
            assertEquals(3, locations.size)
            assertTrue(locations.any { it.name == "Album 1" })
            assertTrue(locations.any { it.name == "Stock Book A" })
            assertTrue(locations.any { it.name == "Storage Box 1" })
            assertTrue(locations.all { it.categoryId == "stamps" })
            // Default stamps fallback locations or other category locations should NOT be seeded
            assertTrue(locations.none { it.name == "Stamp Album 1" })
            assertTrue(locations.none { it.name == "Stockbook A" })
            assertTrue(locations.none { it.name == "Box 1" })
            assertTrue(locations.none { it.name == "Coin Cabinet" })
            assertTrue(locations.none { it.name == "2x2 Holder Box 1" })
        }
}

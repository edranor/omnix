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

class CustomQuickJsImporterTest {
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
        return OmnixJsonImporter(
            categoriesRepo,
            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
            referenceItemsRepository,
            dataSourcesRepo,
        )
    }

    @Test
    fun testCustomImporterWithColnectToOmnixJsFile() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val scriptFile =
                File("../tools/colnect_to_omnix.js").takeIf { it.exists() }
                    ?: File("tools/colnect_to_omnix.js")
            assertTrue(scriptFile.exists(), "tools/colnect_to_omnix.js must exist")

            val customImporter = CustomQuickJsImporter(jsonImporter, scriptFile.readText())

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val result = customImporter.importCsv(csvFile.readText(), csvFile.name)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("King George VI", items[0].title)
        }

    @Test
    fun testCustomImporterWithProcessCsvContents() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    const parsed = JSON.parse(inputStr);
                    const file = parsed[0];
                    return JSON.stringify({
                        source: "Omnix",
                        version: "1.0",
                        dbSchemaVersion: 2,
                        categoryName: "Coins",
                        items: [{
                            item: {
                                id: "custom_coin_1",
                                title: "Roman Denarius",
                                categoryName: "Coins"
                            }
                        }]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("dummy,csv,data", "coins.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testCustomImporterAllowsItemWithErrorInDescription() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        source: "Omnix",
                        version: "1.0",
                        dbSchemaVersion: 2,
                        categoryName: "Stamps",
                        items: [{
                            item: {
                                id: "error_stamp_1",
                                title: "Inverted Jenny with Printing Error",
                                description: "Famous color error: blue vignette printed upside down",
                                categoryName: "Stamps",
                                details: {
                                    "error_type": "inverted center",
                                    "notes": "error: inverted"
                                }
                            }
                        }]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("sample,csv", "stamps.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("Inverted Jenny with Printing Error", items[0].title)
        }

    @Test
    fun testCustomImporterPropagatesJsErrorMessage() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        error: "Invalid CSV header: missing 'Name' column"
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("bad,header", "test.csv")

            assertEquals(0, result.importedCount)
            assertEquals(1, result.errors.size)
            assertEquals("Invalid CSV header: missing 'Name' column", result.errors[0])
        }

    @Test
    fun testCustomImporterAllowsNullOrFalseErrorField() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        source: "Omnix",
                        version: "1.0",
                        dbSchemaVersion: 2,
                        categoryName: "Stamps",
                        error: null,
                        items: [{
                            item: {
                                id: "null_error_stamp",
                                title: "Regular Stamp",
                                description: "Sample",
                                categoryName: "Stamps"
                            }
                        }]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("sample,csv", "stamps.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testCustomImporterHandlesObjectError() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        error: { code: 500, message: "Parsing failed internally" }
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("bad,csv", "test.csv")

            assertEquals(0, result.importedCount)
            assertEquals(1, result.errors.size)
            assertTrue(result.errors[0].contains("Parsing failed internally"))
        }

    @Test
    fun testCustomImporterWithCleanItemHook_modifiesItemFields() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function cleanItem(item) {
                    if (item.item && item.item.title === "King George VI") {
                        item.item.title = "King George VI (Cleaned)";
                        item.item.faceValue = "5s Pre-Decimal";
                    }
                    return item;
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val result = customImporter.importCsv(csvFile.readText(), csvFile.name)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("King George VI (Cleaned)", items[0].title)
            assertEquals("5s Pre-Decimal", items[0].faceValue)
        }

    @Test
    fun testCustomImporterWithCleanItemHook_filtersOutItemWhenReturningNull() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function cleanItem(item) {
                    if (item.item && item.item.title === "King George VI") {
                        return null;
                    }
                    return item;
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val result = customImporter.importCsv(csvFile.readText(), csvFile.name)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(0, items.size)
        }
}

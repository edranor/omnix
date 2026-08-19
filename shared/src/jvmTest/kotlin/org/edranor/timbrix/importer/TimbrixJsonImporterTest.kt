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

class TimbrixJsonImporterTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var importer: TimbrixJsonImporter

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        importer =
            TimbrixJsonImporter(
                CategoriesRepository(database),
                CountriesRepository(database),
                PublishersRepository(database),
                ReferenceItemsRepository(database, driver),
                DataSourcesRepository(database),
            )
    }

    @Test
    fun testImportJson() =
        runTest {
            CategoriesRepository(database).ensureCategoryExists("stamps", "Stamps")
            val json =
                """
                {
                  "source": "Timbrix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_1",
                        "categoryId": "stamps",
                        "countryId": null,
                        "countryName": "Testland",
                        "countryShortName": "TL",
                        "title": "Test Stamp JSON",
                        "issueYear": 2023,
                        "issueDate": "2023-01-01",
                        "issueDateNum": 20230101,
                        "faceValue": "10",
                        "faceValueNum": 10.0,
                        "denominationId": null,
                        "denominationName": null,
                        "denominationSymbol": null,
                        "denominationDisplayName": null,
                        "denominationIsSymbolPrefix": false,
                        "sourceId": "src_timbrix",
                        "sourceRef": "item_1",
                        "majorVariantRootSourceId": null,
                        "majorVariantRootSourceRef": null,
                        "minorVariantRootSourceId": null,
                        "minorVariantRootSourceRef": null,
                        "overprintRootSourceId": null,
                        "overprintRootSourceRef": null,
                        "catalogCode": null,
                        "defaultCatalogName": null,
                        "details": {}
                      },
                      "exportCategory": null,
                      "country": null,
                      "denomination": null,
                      "source": null
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            if (result.errors.isNotEmpty()) {
                println("IMPORT ERRORS: ${result.errors}")
            }
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("Test Stamp JSON", items[0].title)
            assertEquals(2023L, items[0].issueYear)
        }

    @Test
    fun testImportJson_invalidSource() =
        runTest {
            val json =
                """
                {
                  "source": "OtherCatalog",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": []
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
            assertTrue(result.errors[0].contains("missing or incorrect Source"))
        }

    @Test
    fun testImportJson_malformedJsonSyntax() =
        runTest {
            val json =
                """
                {
                  "source": "Timbrix",
                  "version": "1.0",
                  "items": [
                    { "item": { "id": "1", } // trailing comma error
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
            assertTrue(result.errors[0].contains("Invalid Timbrix JSON format"))
        }

    @Test
    fun testImportJson_missingRequiredFields() =
        runTest {
            val json =
                """
                {
                  "source": "Timbrix",
                  "version": "1.0",
                  "items": [
                    {
                      "item": {
                        "id": "item_1",
                        "title": null
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertTrue(result.errors.isNotEmpty())
        }
}

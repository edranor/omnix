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

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OmnixCsvImporterTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var importer: OmnixCsvImporter

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        importer =
            OmnixCsvImporter(
                CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null)),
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
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                "item_1","Test Stamp","Stamps","Testland","","Omnix Native","2023","2023-01-01","10","","","","",""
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
                Source:Omnix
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
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                "item_1"
                "item_2","Test Stamp","Stamps","Testland","","Omnix Native","InvalidYear","2023-01-01","10","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)
            // item_1 is malformed due to column mismatch. item_2 has an invalid year but it might just be ignored or saved as null/0 depending on logic.
            // But we should expect some errors.
            assertTrue(result.errors.isNotEmpty())
        }

    @Test
    fun testImportCsv_createsOnlyComicsCategoryWhenSpecifiedInRow() =
        runTest {
            val csv =
                """
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                "comic_1","Action Comics #1","Comics","USA","","Omnix Native","1938","1938-06-01","10c","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val categoriesRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val categories = categoriesRepo.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("Comics", categories[0].name)
            assertEquals("comics", categories[0].code)

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("Action Comics #1", items[0].title)
            assertEquals(categories[0].id, items[0].categoryId?.value)
        }

    @Test
    fun testImportCsv_withUtf8Bom() =
        runTest {
            val csv =
                "\uFEFF" +
                    """
                    Source:Omnix
                    Version:1.0
                    DbSchemaVersion:1
                    Category:Comics
                    "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                    "comic_1","Spider-Man #1","Comics","USA","","Omnix Native","1963","1963-03-01","12c","","","","",""
                    """.trimIndent()

            val result = importer.importCsv(csv)

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val categoriesRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val categories = categoriesRepo.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("Comics", categories[0].name)
        }

    @Test
    fun testImportCsv_createsMultipleCategoriesAcrossRowsWithoutStamps() =
        runTest {
            val csv =
                """
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                "item_1","Batman #1","Comics","USA","","Omnix Native","1940","1940-04-25","10c","","","","",""
                "item_2","One Piece #1","Manga","Japan","","Omnix Native","1997","1997-12-24","400 Yen","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)

            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val categoriesRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val categories = categoriesRepo.getAllCategories().first()
            assertEquals(2, categories.size)
            assertTrue(categories.any { it.name == "Comics" && it.code == "comics" })
            assertTrue(categories.any { it.name == "Manga" && it.code == "manga" })
            assertTrue(categories.none { it.name.contains("Stamps", ignoreCase = true) })
            assertTrue(categories.none { it.name.contains("Unknown", ignoreCase = true) })
        }

    @Test
    fun testImportCsv_headerCategoryUsedWhenRowCategoryEmpty() =
        runTest {
            val csv =
                """
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                Category:Comics
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                "comic_1","Spider-Man #1","","USA","","Omnix Native","1963","1963-03-01","12c","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val categoriesRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val categories = categoriesRepo.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("Comics", categories[0].name)
            assertEquals("comics", categories[0].code)
        }

    @Test
    fun testImportCsv_autoAllocatesSectionByDateAndCountry() =
        runTest {
            val sectionRepo = CatalogSectionRepository(database)
            val countryRepo = CountriesRepository(database)
            val categoriesRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )

            val catId = categoriesRepo.ensureCategoryExists("stamps", "Stamps")
            val countryId = countryRepo.getOrCreateCountry("Great Britain", "GB", "UK")

            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = catId,
                    countryId = countryId,
                    name = "King George VI",
                    displayName = "KGVI",
                    startYear = 1936L,
                    endYear = 1952L,
                ),
            )

            val csv =
                """
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","omnix_category","omnix_country","omnix_denomination","omnix_source"
                "stamp_kgvi","1937 Coronation","Stamps","Great Britain","","Omnix Native","1937","1937-05-12","1 1/2d","","","","",""
                "stamp_unsectioned","1920 Stamp","Stamps","Great Britain","","Omnix Native","1920","1920-01-01","1d","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)
            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val allItems = itemsRepo.getAllReferenceItems().first()
            val kgviItem = allItems.find { it.title == "1937 Coronation" }
            assertNotNull(kgviItem)
            assertEquals("sec_kgvi", kgviItem.sectionId)
            assertEquals("King George VI", kgviItem.sectionName)

            val unsectionedItem = allItems.find { it.title == "1920 Stamp" }
            assertNotNull(unsectionedItem)
            assertNull(unsectionedItem.sectionId)
        }

    @Test
    fun testImportCsv_explicitSectionColumn() =
        runTest {
            val sectionRepo = CatalogSectionRepository(database)
            val categoriesRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val catId = categoriesRepo.ensureCategoryExists("stamps", "Stamps")

            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_special",
                    categoryId = catId,
                    name = "Special Delivery",
                    sectionType = CatalogSectionModel.TYPE_SPECIALTY,
                ),
            )

            val csv =
                """
                Source:Omnix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Section","Year","Issue Date"
                "stamp_special","Express Stamp","Stamps","Great Britain","Special Delivery","1940","1940-06-01"
                """.trimIndent()

            val result = importer.importCsv(csv)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val item = itemsRepo.getAllReferenceItems().first().find { it.title == "Express Stamp" }
            assertNotNull(item)
            assertEquals("sec_special", item.sectionId)
            assertEquals("Special Delivery", item.sectionName)
        }
}

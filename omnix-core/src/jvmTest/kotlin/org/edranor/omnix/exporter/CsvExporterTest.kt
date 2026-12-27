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

package org.edranor.omnix.exporter

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CsvExporterTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var exporter: CsvExporter
    private lateinit var categoriesRepository: CategoriesRepository

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null))
        exporter =
            CsvExporter(
                categoriesRepository,
                CountriesRepository(database),
                DataSourcesRepository(database),
                PublishersRepository(database),
                org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
            )
    }

    @Test
    fun testExportCsv() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val item =
                ReferenceItemModel(
                    id = "test_item_1",
                    categoryId = CategoryId("stamps"),
                    categoryCode = "stamps", categoryName = "Stamps", countryId = null,
                    countryName = "Test Country",
                    countryShortName = "TC",
                    title = "Test Stamp",
                    issueYear = 2024,
                    issueDate = "2023-01-01",
                    issueDateNum = 20230101L,
                    faceValue = "1",
                    faceValueNum = 1.0,
                    denominationId = DenominationId("d1"),
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = DataSourceId("src_omnix"),
                    dataSourceItemId = "ref1",
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = mapOf("Color" to "Red"),
                )

            val csv = exporter.exportCsv(listOf(item), catId)

            assertTrue(csv.contains("Source:Omnix"))
            assertTrue(csv.contains("Category:Stamps"))
            assertTrue(csv.contains("Test Stamp"))
            assertTrue(csv.contains("2024"))
            assertTrue(csv.contains("Red"))
        }

    @Test
    fun testExportCsvWithProgressCallback() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val item1 =
                ReferenceItemModel(
                    id = "csv_prog_1",
                    categoryId = CategoryId("stamps"),
                    title = "CSV Progress Stamp 1",
                    issueYear = 2024,
                    details = emptyMap(),
                )
            val item2 =
                ReferenceItemModel(
                    id = "csv_prog_2",
                    categoryId = CategoryId("stamps"),
                    title = "CSV Progress Stamp 2",
                    issueYear = 2024,
                    details = emptyMap(),
                )

            val progressUpdates = mutableListOf<Triple<Int, Int, String>>()
            val csv =
                exporter.exportCsv(
                    items = listOf(item1, item2),
                    categoryId = catId,
                    onProgress = { current, total, message ->
                        progressUpdates.add(Triple(current, total, message))
                    },
                )

            assertTrue(csv.contains("CSV Progress Stamp 1"))
            assertTrue(progressUpdates.isNotEmpty())
            assertEquals(0, progressUpdates.first().first)
            assertEquals(2, progressUpdates.first().second)
            val lastUpdate = progressUpdates.last()
            assertEquals(2, lastUpdate.first)
            assertEquals(2, lastUpdate.second)
            assertTrue(lastUpdate.third.contains("Formatting row 2 of 2"))
        }

    @Test
    fun testExportCsvPublicSafeRedactionAndRoundTrip() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val dataSourcesRepo = DataSourcesRepository(database)
            dataSourcesRepo.addDataSource("src_colnect", "Colnect", "colnect")

            val item =
                ReferenceItemModel(
                    id = "colnect_555",
                    categoryId = CategoryId(catId),
                    countryName = "Great Britain",
                    title = "Penny Black",
                    issueYear = 1840,
                    faceValue = "1d",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "555",
                    allCatalogs =
                        listOf(
                            org.edranor.omnix.feature.catalog.domain.CatalogReference("SG", "Stanley Gibbons", "GB 1"),
                        ),
                    details =
                        mapOf(
                            "Colors" to "Black",
                            "Description" to "Editorial text to strip",
                            "Link" to "https://colnect.com/en/stamps/stamp/555",
                            "ColnectGroupId" to "555",
                        ),
                )

            val csv =
                exporter.exportCsv(
                    items = listOf(item),
                    categoryId = catId,
                    redactionOptions = ExportRedactionOptions.PUBLIC_SAFE,
                )

            assertFalse(csv.contains("SG:GB 1"), "CSV must not contain catalog codes")
            assertFalse(csv.contains("colnect_555", ignoreCase = true), "CSV must not contain Colnect item ID")
            assertFalse(csv.contains("colnect.com", ignoreCase = true), "CSV must not contain Colnect URLs")
            assertFalse(csv.contains("src_colnect", ignoreCase = true), "CSV must not contain src_colnect")
            assertFalse(csv.contains("Editorial text to strip"), "CSV must not contain descriptions")
            assertTrue(csv.contains("Penny Black"))
            assertTrue(csv.contains("Black"))

            // Round-trip import into a fresh database
            val freshDriver =
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY,
                )
            OmnixDatabase.Schema.create(freshDriver)
            val freshDb = OmnixDatabase(freshDriver)
            val importer =
                org.edranor.omnix.importer.OmnixCsvImporter(
                    categoriesRepository =
                        CategoriesRepository(freshDb, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null)),
                    countriesRepository = CountriesRepository(freshDb),
                    publishersRepository = PublishersRepository(freshDb),
                    referenceItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(freshDb, freshDriver),
                    dataSourcesRepository = DataSourcesRepository(freshDb),
                )

            val importResult = importer.importCsv(csv)
            assertEquals(1, importResult.importedCount)
            assertTrue(importResult.errors.isEmpty(), "Expected no CSV import errors, got: ${importResult.errors}")
        }

    @Test
    fun testExportCsvDefaultPreservesImageDetailsAndIncludeImagesFalseStripsThem() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val item =
                ReferenceItemModel(
                    id = "csv_img_1",
                    categoryId = CategoryId(catId),
                    title = "Stamp With Image Detail",
                    issueYear = 2024,
                    details = mapOf("Colors" to "Blue", "Images" to "12345.jpg"),
                )

            val defaultCsv = exporter.exportCsv(items = listOf(item), categoryId = catId)
            assertTrue(defaultCsv.contains("Images"), "Default INCLUDE_ALL CSV export must preserve Images column")
            assertTrue(defaultCsv.contains("12345.jpg"), "Default INCLUDE_ALL CSV export must preserve Images value")

            val noImageCsv =
                exporter.exportCsv(
                    items = listOf(item),
                    categoryId = catId,
                    redactionOptions = ExportRedactionOptions.PUBLIC_SAFE,
                    includeImages = false,
                )
            assertFalse(noImageCsv.contains("12345.jpg"), "CSV export with includeImages=false must strip Images value")
            assertTrue(noImageCsv.contains("Blue"))
        }
}

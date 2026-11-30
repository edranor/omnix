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
}

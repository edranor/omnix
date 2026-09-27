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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JsonExporterTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var exporter: JsonExporter
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
    private lateinit var imageRepository: org.edranor.omnix.feature.catalog.data.ImageRepository

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null))
        referenceItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver)
        imageRepository = org.edranor.omnix.feature.catalog.data.ImageRepository(database)
        exporter =
            JsonExporter(
                categoriesRepository,
                CountriesRepository(database),
                DataSourcesRepository(database),
                PublishersRepository(database),
                org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                referenceItemsRepository,
                imageRepository = imageRepository,
            )
    }

    @Test
    fun testExportJson() =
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

            val json = exporter.exportJson(listOf(item), catId)

            assertTrue(json.contains("\"source\": \"Omnix\""))
            assertTrue(json.contains("\"categoryName\": \"Stamps\""))
            assertTrue(json.contains("\"title\": \"Test Stamp\""))
            assertTrue(json.contains("\"issueYear\": 2024"))
            assertTrue(json.contains("\"Color\": \"Red\""))
        }

    @Test
    fun testExportJsonWithImages() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val item =
                ReferenceItemModel(
                    id = "test_item_img",
                    categoryId = CategoryId("stamps"),
                    categoryCode = "stamps", categoryName = "Stamps", countryId = null,
                    countryName = "Test Country",
                    countryShortName = "TC",
                    title = "Test Stamp With Image",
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
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)
            val rawBytes = byteArrayOf(1, 2, 3, 4)
            imageRepository.insertImage(item.id, rawBytes, "sample.png")

            val json = exporter.exportJson(listOf(item), catId, includeImages = true)

            assertTrue(json.contains("\"images\": ["))
            assertTrue(json.contains("\"base64Data\": \"AQIDBA==\""))
        }

    @Test
    fun testExportJsonWithDatasets() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val savedDatasetsRepository = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database)
            savedDatasetsRepository.saveDataset(catId, "19th Century", "issueYear < 1900", "issueYear ASC")

            val exporterWithDatasets =
                JsonExporter(
                    categoriesRepository,
                    CountriesRepository(database),
                    DataSourcesRepository(database),
                    PublishersRepository(database),
                    org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository,
                    imageRepository = imageRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                )

            val json = exporterWithDatasets.exportJson(emptyList(), catId)
            assertTrue(json.contains("\"datasets\": ["))
            assertTrue(json.contains("\"name\": \"19th Century\""))
            assertTrue(json.contains("\"queryString\": \"issueYear < 1900\""))
        }

    @Test
    fun testExportJsonWithSelectiveDatasets() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val savedDatasetsRepository = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database)
            savedDatasetsRepository.saveDataset(catId, "19th Century", "issueYear < 1900", "issueYear ASC")
            savedDatasetsRepository.saveDataset(catId, "20th Century", "issueYear >= 1900", "issueYear ASC")
            val datasets = savedDatasetsRepository.getDatasetsByCategory(catId)
            val ds1 = datasets.first { it.name == "19th Century" }
            val ds2 = datasets.first { it.name == "20th Century" }

            val exporterWithDatasets =
                JsonExporter(
                    categoriesRepository,
                    CountriesRepository(database),
                    DataSourcesRepository(database),
                    PublishersRepository(database),
                    org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository,
                    imageRepository = imageRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                )

            // Export only ds1
            val jsonSelective = exporterWithDatasets.exportJson(emptyList(), catId, datasetIds = setOf(ds1.id))
            assertTrue(jsonSelective.contains("\"name\": \"19th Century\""))
            assertFalse(jsonSelective.contains("\"name\": \"20th Century\""))

            // Export only ds2
            val jsonSelective2 = exporterWithDatasets.exportJson(emptyList(), catId, datasetIds = setOf(ds2.id))
            assertFalse(jsonSelective2.contains("\"name\": \"19th Century\""))
            assertTrue(jsonSelective2.contains("\"name\": \"20th Century\""))

            // Export with emptySet (when Include Saved Datasets is unchecked)
            val jsonEmptyDatasets = exporterWithDatasets.exportJson(emptyList(), catId, datasetIds = emptySet())
            assertFalse(jsonEmptyDatasets.contains("\"datasets\": ["))
            assertFalse(jsonEmptyDatasets.contains("\"19th Century\""))
            assertFalse(jsonEmptyDatasets.contains("\"20th Century\""))
        }
}

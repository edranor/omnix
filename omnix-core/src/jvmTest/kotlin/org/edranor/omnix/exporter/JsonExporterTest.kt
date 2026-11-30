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
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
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

    @Test
    fun testExportJsonWithRelevantSetsAndSections() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database)
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database)

            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = catId,
                    name = "King George VI",
                ),
            )

            val item1 =
                ReferenceItemModel(
                    id = "item_1",
                    categoryId = CategoryId("stamps"),
                    title = "1937 1/2d",
                    issueYear = 1937,
                    sectionId = "sec_kgvi",
                    details = emptyMap(),
                )
            val item2 =
                ReferenceItemModel(
                    id = "item_2",
                    categoryId = CategoryId("stamps"),
                    title = "1937 1d",
                    issueYear = 1937,
                    sectionId = "sec_kgvi",
                    details = emptyMap(),
                )
            val item3 =
                ReferenceItemModel(
                    id = "item_3",
                    categoryId = CategoryId("stamps"),
                    title = "1953 2d",
                    issueYear = 1953,
                    details = emptyMap(),
                )

            referenceItemsRepository.insertReferenceItem(item1)
            referenceItemsRepository.insertReferenceItem(item2)
            referenceItemsRepository.insertReferenceItem(item3)

            setRepo.saveSet(
                CollectibleSetModel(
                    id = "set_coronation",
                    categoryId = catId,
                    sectionId = "sec_kgvi",
                    name = "1937 Coronation",
                ),
            )
            setRepo.setItems("set_coronation", listOf("item_1", "item_2"))

            setRepo.saveSet(
                CollectibleSetModel(
                    id = "set_unrelated",
                    categoryId = catId,
                    name = "1953 Coronation",
                ),
            )
            setRepo.setItems("set_unrelated", listOf("item_3"))

            val exporterWithSets =
                JsonExporter(
                    categoriesRepository,
                    CountriesRepository(database),
                    DataSourcesRepository(database),
                    PublishersRepository(database),
                    org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository,
                    imageRepository = imageRepository,
                    collectibleSetRepository = setRepo,
                    catalogSectionRepository = sectionRepo,
                )

            // Export ONLY item_1
            val json =
                exporterWithSets.exportJson(
                    items = listOf(item1),
                    categoryId = catId,
                    includeSets = true,
                    includeSections = true,
                )

            // Relevant set should be present, unrelated set should NOT be present
            assertTrue(json.contains("\"sets\": ["))
            assertTrue(json.contains("\"1937 Coronation\""))
            assertFalse(json.contains("\"1953 Coronation\""))

            // Within the exported set, only item_1 should be in memberItemIds (not item_2)
            assertTrue(json.contains("\"referenceItemId\": \"item_1\""))
            assertFalse(json.contains("\"referenceItemId\": \"item_2\""))

            // Referenced section should be present
            assertTrue(json.contains("\"sections\": ["))
            assertTrue(json.contains("\"King George VI\""))
        }

    @Test
    fun testExportJsonWithoutSetsAndSections() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database)
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database)

            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = catId,
                    name = "King George VI",
                ),
            )

            val item1 =
                ReferenceItemModel(
                    id = "item_1",
                    categoryId = CategoryId("stamps"),
                    title = "1937 1/2d",
                    issueYear = 1937,
                    sectionId = "sec_kgvi",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item1)
            setRepo.saveSet(
                CollectibleSetModel(
                    id = "set_coronation",
                    categoryId = catId,
                    sectionId = "sec_kgvi",
                    name = "1937 Coronation",
                ),
            )
            setRepo.setItems("set_coronation", listOf("item_1"))

            val exporterWithSets =
                JsonExporter(
                    categoriesRepository,
                    CountriesRepository(database),
                    DataSourcesRepository(database),
                    PublishersRepository(database),
                    org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository,
                    imageRepository = imageRepository,
                    collectibleSetRepository = setRepo,
                    catalogSectionRepository = sectionRepo,
                )

            val json =
                exporterWithSets.exportJson(
                    items = listOf(item1),
                    categoryId = catId,
                    includeSets = false,
                    includeSections = false,
                )

            assertFalse(json.contains("\"sets\": ["))
            assertFalse(json.contains("\"sections\": ["))
        }

    @Test
    fun testExportJsonWithProgressCallback() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val item1 =
                ReferenceItemModel(
                    id = "item_progress_1",
                    categoryId = CategoryId("stamps"),
                    title = "Progress Stamp 1",
                    issueYear = 2020,
                    details = emptyMap(),
                )
            val item2 =
                ReferenceItemModel(
                    id = "item_progress_2",
                    categoryId = CategoryId("stamps"),
                    title = "Progress Stamp 2",
                    issueYear = 2021,
                    details = emptyMap(),
                )

            val progressUpdates = mutableListOf<Triple<Int, Int, String>>()
            val json =
                exporter.exportJson(
                    items = listOf(item1, item2),
                    categoryId = catId,
                    onProgress = { current, total, message ->
                        progressUpdates.add(Triple(current, total, message))
                    },
                )

            assertTrue(json.isNotBlank())
            assertTrue(progressUpdates.isNotEmpty(), "Progress updates should have been reported")
            assertEquals(0, progressUpdates.first().first)
            assertEquals(2, progressUpdates.first().second)
            assertTrue(
                progressUpdates.any { it.third == "Exporting item 1 of 2 (including images)..." },
                "Expected progress update with '(including images)...'",
            )
            val lastUpdate = progressUpdates.last()
            assertEquals(2, lastUpdate.first)
            assertEquals(2, lastUpdate.second)
            assertTrue(lastUpdate.third.contains("Encoding", ignoreCase = true) || lastUpdate.third.contains("JSON", ignoreCase = true))

            val progressWithoutImages = mutableListOf<Triple<Int, Int, String>>()
            exporter.exportJson(
                items = listOf(item1, item2),
                categoryId = catId,
                includeImages = false,
                onProgress = { current, total, message ->
                    progressWithoutImages.add(Triple(current, total, message))
                },
            )
            assertTrue(
                progressWithoutImages.any { it.third == "Exporting item 1 of 2..." },
                "Expected progress update without images",
            )
        }
}

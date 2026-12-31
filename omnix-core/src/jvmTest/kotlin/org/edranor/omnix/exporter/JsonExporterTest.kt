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
import kotlinx.coroutines.flow.first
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

    @Test
    fun testExportJsonPublicSafeRedactionAndVariantRoundTrip() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val dataSourcesRepo = DataSourcesRepository(database)
            dataSourcesRepo.addDataSource("src_colnect", "Colnect", "colnect")
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database)
            val valRepo = org.edranor.omnix.feature.valuation.data.ValuationRepositoryImpl(database)

            val parentItem =
                ReferenceItemModel(
                    id = "colnect_10001",
                    categoryId = CategoryId(catId),
                    countryName = "Great Britain",
                    title = "Penny Black",
                    issueYear = 1840,
                    faceValue = "1d",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "10001",
                    dataSourceCode = "colnect",
                    dataSource = "Colnect",
                    catalogCode = "SG 1",
                    allCatalogs =
                        listOf(
                            org.edranor.omnix.feature.catalog.domain.CatalogReference("SG", "Stanley Gibbons", "GB 1"),
                        ),
                    primaryImage = "https://colnect.com/img/10001.jpg",
                    details =
                        mapOf(
                            "Colors" to "Black",
                            "Description" to "Copyrighted editorial description",
                            "Link" to "https://colnect.com/en/stamps/stamp/10001",
                            "ColnectGroupId" to "10001",
                            "Images" to "10001.jpg",
                        ),
                )
            val minorVariant =
                ReferenceItemModel(
                    id = "item-minor-1",
                    categoryId = CategoryId(catId),
                    countryName = "Great Britain",
                    title = "Penny Black Plate 1b",
                    issueYear = 1840,
                    faceValue = "1d",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "10002",
                    minorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    minorVariantRootDataSourceItemId = "10001",
                    details =
                        mapOf(
                            "Colors" to "Black",
                            "ColnectVariantGroupId" to "10001",
                            "Variant Note" to "Plate 1b",
                        ),
                )
            val majorVariant =
                ReferenceItemModel(
                    id = "item-major-1",
                    categoryId = CategoryId(catId),
                    countryName = "Great Britain",
                    title = "Penny Black VR Official",
                    issueYear = 1840,
                    faceValue = "1d",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "10003",
                    majorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    majorVariantRootDataSourceItemId = "10001",
                    details = mapOf("Colors" to "Black"),
                )

            referenceItemsRepository.insertReferenceItem(parentItem)
            referenceItemsRepository.insertReferenceItem(minorVariant)
            referenceItemsRepository.insertReferenceItem(majorVariant)
            imageRepository.insertImage(parentItem.id, byteArrayOf(1, 2, 3), "10001.jpg")
            setRepo.saveSet(
                CollectibleSetModel(
                    id = "set_1840",
                    categoryId = catId,
                    name = "1840 Issue",
                    description = "Editorial set description",
                ),
            )
            setRepo.addItemToSet("set_1840", parentItem.id, 1L)
            valRepo.saveCatalogBaseline(
                org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel(
                    id = "cb_1",
                    referenceItemId = parentItem.id,
                    marketState = "used",
                    catalogValue = 350.0,
                    currencyCode = "GBP",
                    catalogSource = "SG",
                ),
            )

            val fullExporter =
                JsonExporter(
                    categoriesRepository,
                    CountriesRepository(database),
                    dataSourcesRepo,
                    PublishersRepository(database),
                    org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository,
                    imageRepository = imageRepository,
                    collectibleSetRepository = setRepo,
                    valuationRepository = valRepo,
                )

            val json =
                fullExporter.exportJson(
                    items = listOf(parentItem, minorVariant, majorVariant),
                    categoryId = catId,
                    includeImages = false,
                    redactionOptions = ExportRedactionOptions.PUBLIC_SAFE,
                )

            // Verify zero leaked third-party item data
            assertFalse(json.contains("src_colnect", ignoreCase = true), "Export must not contain src_colnect")
            assertFalse(json.contains("colnect.com", ignoreCase = true), "Export must not contain Colnect URLs")
            assertFalse(json.contains("colnect_10001", ignoreCase = true), "Export must not contain Colnect item ID")
            assertFalse(json.contains("10001"), "Export must not contain Colnect item ID 10001")
            assertFalse(json.contains("Stanley Gibbons"), "Export must not contain catalog publisher name")
            assertFalse(json.contains("SG 1"), "Export must not contain catalog code")
            assertFalse(json.contains("Copyrighted editorial description"), "Export must not contain item description")
            assertFalse(json.contains("Editorial set description"), "Export must not contain set description")
            assertFalse(json.contains("350.0"), "Export must not contain catalog baseline valuations")
            assertTrue(
                json.contains("\"defaultCatalogId\": null"),
                "Category defaultCatalogId must be cleared when catalog refs are excluded",
            )
            assertTrue(json.contains("\"excludedFields\""))
            assertTrue(json.contains("\"catalog_refs\""))
            assertTrue(json.contains("\"source_refs\""))
            assertTrue(json.contains("\"Black\""))

            // Round-trip import into a fresh database and verify variants + idempotent re-import
            val freshDriver =
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY,
                )
            OmnixDatabase.Schema.create(freshDriver)
            val freshDb = OmnixDatabase(freshDriver)
            val freshCatRepo =
                CategoriesRepository(freshDb, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null))
            val freshCountriesRepo = CountriesRepository(freshDb)
            val freshPubRepo = PublishersRepository(freshDb)
            val freshRefRepo = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(freshDb, freshDriver)
            val freshDataSourcesRepo = DataSourcesRepository(freshDb)
            val freshVariantsRepo = org.edranor.omnix.feature.catalog.data.VariantsRepository(freshDb)
            val freshSetRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(freshDb)

            val importer =
                org.edranor.omnix.importer.OmnixJsonImporter(
                    categoriesRepository = freshCatRepo,
                    countriesRepository = freshCountriesRepo,
                    publishersRepository = freshPubRepo,
                    referenceItemsRepository = freshRefRepo,
                    dataSourcesRepository = freshDataSourcesRepo,
                    variantsRepository = freshVariantsRepo,
                    collectibleSetRepository = freshSetRepo,
                )

            val importResult = importer.importJson(json, notifyOnCompletion = false)
            assertEquals(3, importResult.importedCount)
            assertTrue(importResult.errors.isEmpty(), "Expected no import errors, got: ${importResult.errors}")

            val importedItems = freshDb.collectiblesQueries.getAllReferenceItems(100, 0).executeAsList()
            assertEquals(3, importedItems.size)
            val importedParent = importedItems.first { it.title == "Penny Black" }
            assertEquals("src_omnix", importedParent.data_source_id)

            // Verify variant hierarchies survived via remapped Omnix UUIDs
            val linkedMinor =
                freshDb.collectiblesQueries.getMinorVariants(
                    rootDataSourceId = importedParent.data_source_id,
                    rootDataSourceItemId = importedParent.data_source_item_id!!,
                    limit = 10,
                    offset = 0,
                ).executeAsList()
            assertTrue(
                linkedMinor.any { it.title == "Penny Black Plate 1b" },
                "Expected minor variant to remain linked after public-safe round-trip, got: ${linkedMinor.map { it.title }}",
            )

            val linkedMajor =
                freshDb.collectiblesQueries.getMajorVariants(
                    rootDataSourceId = importedParent.data_source_id,
                    rootDataSourceItemId = importedParent.data_source_item_id,
                    limit = 10,
                    offset = 0,
                ).executeAsList()
            assertTrue(
                linkedMajor.any { it.title == "Penny Black VR Official" },
                "Expected major variant to remain linked after public-safe round-trip, got: ${linkedMajor.map { it.title }}",
            )

            // Verify set membership was remapped to the new opaque parent ID
            val setMembers = freshSetRepo.getSetItems("set_1840").first()
            assertEquals(1, setMembers.size)
            assertEquals(importedParent.id, setMembers.single().referenceItemId)

            // Re-importing the same redacted JSON updates in place (0 duplicates)
            val reimportResult = importer.importJson(json, notifyOnCompletion = false)
            assertEquals(3, reimportResult.importedCount)
            assertEquals(3, freshDb.collectiblesQueries.getAllReferenceItems(100, 0).executeAsList().size)
        }

    @Test
    fun testExportAndImportRoundTripPreservesGroupScopedSectionAndCountryGroups() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val countriesRepo = CountriesRepository(database)
            val gbId = "co_gb"
            val bmId = "co_bm"
            database.collectiblesQueries.insertCountry(gbId, "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCountry(bmId, "Bermuda", "BM", "Bermuda")
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database)

            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    displayName = "Commonwealth",
                    memberCountryIds = listOf(gbId, bmId),
                ),
            )
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_cw_kgvi",
                    categoryId = catId,
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                    countryGroupId = "grp_cw",
                ),
            )
            val item =
                ReferenceItemModel(
                    id = "item_bm_kgvi",
                    categoryId = CategoryId(catId),
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId(bmId),
                    sectionId = "sec_cw_kgvi",
                    title = "Bermuda 1938 1d",
                    issueYear = 1938L,
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val groupExporter =
                JsonExporter(
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepo,
                    dataSourcesRepository = DataSourcesRepository(database),
                    publishersRepository = PublishersRepository(database),
                    databaseSettingsRepository = org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository = referenceItemsRepository,
                    catalogSectionRepository = sectionRepo,
                    countryGroupRepository = groupRepo,
                )

            val json =
                groupExporter.exportJson(
                    items = listOf(item),
                    categoryId = catId,
                    includeImages = false,
                    includeSets = false,
                    includeSections = true,
                )
            assertTrue(json.contains("\"countryGroups\""))
            assertTrue(json.contains("\"British Commonwealth\""))

            // Import into a brand-new database with no pre-existing groups or sections
            val freshDriver =
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY,
                )
            OmnixDatabase.Schema.create(freshDriver)
            freshDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val freshDb = OmnixDatabase(freshDriver)
            val freshCats =
                CategoriesRepository(
                    freshDb,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val freshCountries = CountriesRepository(freshDb)
            val freshGroups = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(freshDb)
            val freshSections = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(freshDb)
            val freshItems = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(freshDb, freshDriver)
            val importer =
                org.edranor.omnix.importer.OmnixJsonImporter(
                    categoriesRepository = freshCats,
                    countriesRepository = freshCountries,
                    publishersRepository = PublishersRepository(freshDb),
                    referenceItemsRepository = freshItems,
                    dataSourcesRepository = DataSourcesRepository(freshDb),
                    catalogSectionRepository = freshSections,
                    countryGroupRepository = freshGroups,
                )

            val importResult = importer.importJson(json, notifyOnCompletion = false)
            assertTrue(importResult.errors.isEmpty(), "Expected no import errors, got: ${importResult.errors}")
            assertEquals(1, importResult.importedCount)

            val importedGroups = freshGroups.getAllGroups().first()
            assertEquals(1, importedGroups.size)
            assertEquals("British Commonwealth", importedGroups.single().name)
            assertEquals(2, importedGroups.single().memberCountryIds.size)

            val importedSection = freshSections.getSectionById("sec_cw_kgvi").first()
            kotlin.test.assertNotNull(importedSection)
            assertEquals(importedGroups.single().id, importedSection.countryGroupId)
            assertEquals(null, importedSection.countryId)
            assertFalse(importedSection.appliesToAllCountries)

            val importedItem = freshItems.getAllReferenceItems().first().single()
            assertEquals("sec_cw_kgvi", importedItem.sectionId)
            freshDriver.close()
        }

    @Test
    fun testExportIncludesParentSectionAndGroupAndOrdersRootBeforeChild() =
        runTest {
            val catId = categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val countriesRepo = CountriesRepository(database)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCountry("co_bm", "Bermuda", "BM", "Bermuda")
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database)

            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_bm"),
                ),
            )
            // Deliberately give child lower sortOrder than parent to verify root-before-child export ordering
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_cw_qeii",
                    categoryId = catId,
                    name = "Queen Elizabeth II",
                    startYear = 1952L,
                    endYear = 2022L,
                    sortOrder = 10L,
                    countryGroupId = "grp_cw",
                ),
            )
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_gb_early_qeii",
                    categoryId = catId,
                    countryId = "co_gb",
                    parentSectionId = "sec_cw_qeii",
                    name = "Pre-Decimal QEII",
                    startYear = 1952L,
                    endYear = 1970L,
                    sortOrder = 1L,
                ),
            )
            val item =
                ReferenceItemModel(
                    id = "item_gb_1960",
                    categoryId = CategoryId(catId),
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId("co_gb"),
                    sectionId = "sec_gb_early_qeii",
                    title = "GB 1960 Stamp",
                    issueYear = 1960L,
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val hierarchyExporter =
                JsonExporter(
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepo,
                    dataSourcesRepository = DataSourcesRepository(database),
                    publishersRepository = PublishersRepository(database),
                    databaseSettingsRepository = org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                    referenceItemsRepository = referenceItemsRepository,
                    catalogSectionRepository = sectionRepo,
                    countryGroupRepository = groupRepo,
                )

            val json =
                hierarchyExporter.exportJson(
                    items = listOf(item),
                    categoryId = catId,
                    includeImages = false,
                    includeSets = false,
                    includeSections = true,
                )
            val sectionsJson = json.substringAfter("\"sections\":")
            assertTrue(sectionsJson.contains("\"sec_cw_qeii\""), "Parent section must be included in export")
            assertTrue(sectionsJson.contains("\"sec_gb_early_qeii\""), "Child section must be included in export")
            assertTrue(json.contains("\"British Commonwealth\""), "Parent section's country group must be included in export")
            assertTrue(
                sectionsJson.indexOf("\"sec_cw_qeii\"") < sectionsJson.indexOf("\"sec_gb_early_qeii\""),
                "Parent section must appear before child section in exported sections array",
            )

            // Round-trip into a fresh DB with FK checks enabled
            val freshDriver =
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY,
                )
            OmnixDatabase.Schema.create(freshDriver)
            freshDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val freshDb = OmnixDatabase(freshDriver)
            val freshCats =
                CategoriesRepository(
                    freshDb,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val freshGroups = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(freshDb)
            val freshSections = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(freshDb)
            val freshItems = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(freshDb, freshDriver)
            val importer =
                org.edranor.omnix.importer.OmnixJsonImporter(
                    categoriesRepository = freshCats,
                    countriesRepository = CountriesRepository(freshDb),
                    publishersRepository = PublishersRepository(freshDb),
                    referenceItemsRepository = freshItems,
                    dataSourcesRepository = DataSourcesRepository(freshDb),
                    catalogSectionRepository = freshSections,
                    countryGroupRepository = freshGroups,
                )

            val importResult = importer.importJson(json, notifyOnCompletion = false)
            assertTrue(importResult.errors.isEmpty(), "Expected no round-trip errors, got: ${importResult.errors}")
            val importedChild = freshSections.getSectionById("sec_gb_early_qeii").first()
            kotlin.test.assertNotNull(importedChild)
            assertEquals("sec_cw_qeii", importedChild.parentSectionId)
            freshDriver.close()
        }
}

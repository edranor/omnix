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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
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

class OmnixJsonImporterTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var importer: OmnixJsonImporter
    private lateinit var referenceItemsRepository: ReferenceItemsRepositoryImpl
    private lateinit var variantsRepository: org.edranor.omnix.feature.catalog.data.VariantsRepository
    private lateinit var imageRepository: org.edranor.omnix.feature.catalog.data.ImageRepository
    private lateinit var savedDatasetsRepository: org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var catalogSectionRepository: CatalogSectionRepository

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        referenceItemsRepository = ReferenceItemsRepository(database, driver)
        variantsRepository = org.edranor.omnix.feature.catalog.data.VariantsRepository(database, normalizer = org.edranor.omnix.importer.ColnectVariantNormalizer())
        imageRepository = org.edranor.omnix.feature.catalog.data.ImageRepository(database)
        savedDatasetsRepository = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null))
        countriesRepository = CountriesRepository(database)
        catalogSectionRepository = CatalogSectionRepository(database)

        importer =
            OmnixJsonImporter(
                categoriesRepository,
                countriesRepository,
                PublishersRepository(database),
                referenceItemsRepository,
                DataSourcesRepository(database),
                variantsRepository = variantsRepository,
                imageRepository = imageRepository,
                savedDatasetsRepository = savedDatasetsRepository,
                catalogSectionRepository = catalogSectionRepository,
            )
    }

    @Test
    fun testImportJson() =
        runTest {
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            ).ensureCategoryExists("stamps", "Stamps")
            val json =
                """
                {
                  "source": "Omnix",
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
                        "dataSourceId": "src_omnix",
                        "dataSourceItemId": "item_1",
                        "majorVariantRootDataSourceId": null,
                        "majorVariantRootDataSourceItemId": null,
                        "minorVariantRootDataSourceId": null,
                        "minorVariantRootDataSourceItemId": null,
                        "overprintRootDataSourceId": null,
                        "overprintRootDataSourceItemId": null,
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
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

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
                  "source": "Omnix",
                  "version": "1.0",
                  "items": [
                    { "item": { "id": "1", } // trailing comma error
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
            assertTrue(result.errors[0].contains("Invalid Omnix JSON format"))
        }

    @Test
    fun testImportJson_missingRequiredFields() =
        runTest {
            val json =
                """
                {
                  "source": "Omnix",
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

    @Test
    fun testImportJson_legacyFieldNames() =
        runTest {
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            ).ensureCategoryExists("stamps", "Stamps")

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_legacy_1",
                        "categoryId": "stamps",
                        "title": "Legacy Field Name Stamp",
                        "issueYear": 2021,
                        "sourceId": "src_colnect",
                        "sourceRef": "legacy_ref_1",
                        "majorVariantRootSourceId": "src_colnect",
                        "majorVariantRootSourceRef": "maj_legacy_root",
                        "minorVariantRootSourceId": "src_colnect",
                        "minorVariantRootSourceRef": "min_legacy_root",
                        "overprintRootSourceId": "src_colnect",
                        "overprintRootSourceRef": "ovp_legacy_root",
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
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val items = referenceItemsRepository.getReferenceItemById("item_legacy_1").first()
            kotlin.test.assertNotNull(items)
            assertEquals("src_colnect", items.dataSourceId?.value)
            assertEquals("legacy_ref_1", items.dataSourceItemId)
            assertEquals("maj_legacy_root", items.majorVariantRootDataSourceItemId)
            assertEquals("min_legacy_root", items.minorVariantRootDataSourceItemId)
            assertEquals("ovp_legacy_root", items.overprintRootDataSourceItemId)
        }

    @Test
    fun testImportJson_normalizesColnectGroupVariants() =
        runTest {
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            ).ensureCategoryExists("coins", "Coins")

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Coins",
                  "items": [
                    {
                      "item": {
                        "id": "coin_1",
                        "categoryId": "coins",
                        "title": "1 Crown 1893 LVI",
                        "issueYear": 1893,
                        "issueDate": "1893-01-01",
                        "issueDateNum": 18930101,
                        "dataSourceId": "src_colnect",
                        "dataSourceItemId": "coin_1893_hash1",
                        "details": {
                          "ColnectGroupId": "colnect_page_km857",
                          "Variant Note": "LVI"
                        }
                      },
                      "exportCategory": null,
                      "country": null,
                      "denomination": null,
                      "source": null
                    },
                    {
                      "item": {
                        "id": "coin_2",
                        "categoryId": "coins",
                        "title": "1 Crown 1897 LXI",
                        "issueYear": 1897,
                        "issueDate": "1897-01-01",
                        "issueDateNum": 18970101,
                        "dataSourceId": "src_colnect",
                        "dataSourceItemId": "coin_1897_hash2",
                        "details": {
                          "ColnectGroupId": "colnect_page_km857",
                          "Variant Note": "LXI"
                        }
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
            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val item1 = referenceItemsRepository.getReferenceItemById("coin_1").first()
            val item2 = referenceItemsRepository.getReferenceItemById("coin_2").first()
            kotlin.test.assertNotNull(item1)
            kotlin.test.assertNotNull(item2)

            // Both items should have their minor variant root linked to the root item
            assertEquals("coin_1893_hash1", item1.minorVariantRootDataSourceItemId)
            assertEquals("coin_1893_hash1", item2.minorVariantRootDataSourceItemId)

            val variants = variantsRepository.getMinorVariants("src_colnect", "coin_1893_hash1").first()
            assertEquals(2, variants.size)
        }

    @Test
    fun testImportJson_createsOnlyComicsCategoryWhenSpecifiedInExportCategory() =
        runTest {
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "comic_1",
                        "categoryId": "cat_comics",
                        "title": "Action Comics #1",
                        "dataSourceId": "src_omnix",
                        "dataSourceItemId": "comic_1"
                      },
                      "exportCategory": {
                        "category": {
                          "id": "cat_comics",
                          "code": "comics",
                          "name": "Comics",
                          "schemaDefinition": "[]",
                          "inventorySchemaDefinition": "[]",
                          "defaultCatalogId": null
                        },
                        "defaultCatalog": null
                      },
                      "country": null,
                      "denomination": null,
                      "source": null
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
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
    fun testImportJsonWithImages() =
        runTest {
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_with_img",
                        "title": "Stamp with Image",
                        "dataSourceId": "src_omnix",
                        "dataSourceItemId": "item_with_img"
                      },
                      "images": [
                        {
                          "id": "img_123",
                          "isPrimary": true,
                          "createdAt": "2026-01-01T00:00:00Z",
                          "base64Data": "AQIDBA=="
                        }
                      ]
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val images = imageRepository.getAllReferenceItemImages()
            assertEquals(1, images.size)
            assertEquals("img_123", images[0].id)
            assertEquals("item_with_img", images[0].referenceItemId)
            val blob = imageRepository.getImageBlob("img_123")
            assertTrue(blob != null && blob.contentEquals(byteArrayOf(1, 2, 3, 4)))
        }

    @Test
    fun testImportJsonWithDatasets() =
        runTest {
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [],
                  "datasets": [
                    {
                      "id": "ds_1",
                      "categoryId": "stamps",
                      "name": "Queen Victoria",
                      "queryString": "title LIKE '%Victoria%'",
                      "sortQuery": "issueYear ASC",
                      "target": "CATALOG"
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val datasets = savedDatasetsRepository.getAllDatasets()
            assertEquals(1, datasets.size)
            assertEquals("Queen Victoria", datasets[0].name)
            assertEquals("title LIKE '%Victoria%'", datasets[0].queryString)
        }

    @Test
    fun testImportDatasetsBundle() =
        runTest {
            val json =
                """
                {
                  "source": "OmnixDatasets",
                  "version": "1.0",
                  "datasets": [
                    {
                      "id": "ds_bundle_1",
                      "categoryId": "stamps",
                      "name": "Definitives",
                      "queryString": "format = 'Stamp'",
                      "sortQuery": null,
                      "target": "CATALOG"
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val datasets = savedDatasetsRepository.getAllDatasets()
            assertEquals(1, datasets.size)
            assertEquals("Definitives", datasets[0].name)
        }

    @Test
    fun testImportJsonWithDifferentCategoryId() =
        runTest {
            val catRepo =
                CategoriesRepository(
                    database,
                    org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                )
            val initialCatId = catRepo.ensureCategoryExists("stamps", "Stamps")

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_foreign_1",
                        "categoryId": "foreign_cat_uuid",
                        "title": "Penny Black",
                        "issueYear": 1840
                      },
                      "exportCategory": {
                        "category": {
                          "id": "foreign_cat_uuid",
                          "code": "stamps",
                          "name": "Stamps"
                        }
                      }
                    }
                  ],
                  "datasets": [
                    {
                      "id": "ds_foreign_1",
                      "categoryId": "foreign_cat_uuid",
                      "name": "Victorian Era",
                      "queryString": "issueYear <= 1901",
                      "sortQuery": "issueYear ASC",
                      "target": "CATALOG"
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val allCats = catRepo.getAllCategories().first()
            assertEquals(1, allCats.size)
            assertEquals(initialCatId, allCats[0].id)

            val datasets = savedDatasetsRepository.getAllDatasets()
            assertEquals(1, datasets.size)
            assertEquals("Victorian Era", datasets[0].name)
            assertEquals(initialCatId, datasets[0].categoryId)

            val datasetsByInitial = savedDatasetsRepository.getDatasetsByCategory(initialCatId)
            assertEquals(1, datasetsByInitial.size)
            assertEquals("Victorian Era", datasetsByInitial[0].name)

            val item = referenceItemsRepository.getReferenceItemById("item_foreign_1").first()
            org.junit.Assert.assertNotNull(item)
            assertEquals(initialCatId, item?.categoryId?.value)
        }

    @Test
    fun testImport_preservesDistinctItemsSharingTitleYearAndFaceValue() =
        runTest {
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            ).ensureCategoryExists("stamps", "Stamps")

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "kgvi_1d_normal",
                        "categoryId": "stamps",
                        "title": "King George VI",
                        "issueYear": 1937,
                        "faceValue": "1d",
                        "sourceId": "src_colnect",
                        "sourceRef": "colnect_1001",
                        "details": {}
                      },
                      "country": {
                        "id": "gb",
                        "name": "United Kingdom",
                        "code": "GB",
                        "displayName": "United Kingdom"
                      }
                    },
                    {
                      "item": {
                        "id": "kgvi_1d_inverted",
                        "categoryId": "stamps",
                        "title": "King George VI",
                        "issueYear": 1937,
                        "faceValue": "1d",
                        "sourceId": "src_colnect",
                        "sourceRef": "colnect_1002",
                        "details": {}
                      },
                      "country": {
                        "id": "gb",
                        "name": "United Kingdom",
                        "code": "GB",
                        "displayName": "United Kingdom"
                      }
                    },
                    {
                      "item": {
                        "id": "kgvi_1d_sideways",
                        "categoryId": "stamps",
                        "title": "King George VI",
                        "issueYear": 1937,
                        "faceValue": "1d",
                        "sourceId": "src_colnect",
                        "sourceRef": "colnect_1003",
                        "details": {}
                      },
                      "country": {
                        "id": "gb",
                        "name": "United Kingdom",
                        "code": "GB",
                        "displayName": "United Kingdom"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(3, result.importedCount)

            val item1 = referenceItemsRepository.getReferenceItemById("kgvi_1d_normal").first()
            val item2 = referenceItemsRepository.getReferenceItemById("kgvi_1d_inverted").first()
            val item3 = referenceItemsRepository.getReferenceItemById("kgvi_1d_sideways").first()
            org.junit.Assert.assertNotNull(item1)
            org.junit.Assert.assertNotNull(item2)
            org.junit.Assert.assertNotNull(item3)
            val count = referenceItemsRepository.getReferenceItemsCount(null).first()
            assertEquals(3L, count)
        }

    @Test
    fun testImportJsonWithNotifyOnCompletionFlag() =
        runTest {
            val eventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
            var notifiedCount = 0
            backgroundScope.launch {
                eventBus.referenceItemEvents.collect {
                    notifiedCount++
                }
            }

            val testImporter =
                OmnixJsonImporter(
                    CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null)),
                    CountriesRepository(database),
                    PublishersRepository(database),
                    referenceItemsRepository,
                    DataSourcesRepository(database),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    appEventBus = eventBus,
                )

            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            ).ensureCategoryExists("stamps", "Stamps")

            val json1 =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_batch_1",
                        "categoryId": "stamps",
                        "countryId": null,
                        "countryName": "Testland",
                        "countryShortName": "TL",
                        "title": "Batch Item 1",
                        "details": {}
                      }
                    }
                  ]
                }
                """.trimIndent()

            // Import with notifyOnCompletion = false
            testImporter.importJson(json1, notifyOnCompletion = false)
            kotlinx.coroutines.yield()
            assertEquals(0, notifiedCount, "Should not notify when notifyOnCompletion is false")

            val json2 =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_batch_2",
                        "categoryId": "stamps",
                        "countryId": null,
                        "countryName": "Testland",
                        "countryShortName": "TL",
                        "title": "Batch Item 2",
                        "details": {}
                      }
                    }
                  ]
                }
                """.trimIndent()

            // Import with notifyOnCompletion = true
            testImporter.importJson(json2, notifyOnCompletion = true)
            kotlinx.coroutines.yield()
            assertEquals(1, notifiedCount, "Should notify when notifyOnCompletion is true")
        }

    @Test
    fun testImportJson_autoAllocatesSectionByDateAndCountry() =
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

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "stamp_kgvi_json",
                        "categoryId": "stamps",
                        "countryId": "$countryId",
                        "countryName": "Great Britain",
                        "title": "Coronation Stamp JSON",
                        "issueYear": 1937,
                        "issueDate": "1937-05-12",
                        "issueDateNum": 19370512,
                        "details": {}
                      }
                    },
                    {
                      "item": {
                        "id": "stamp_pre_kgvi_json",
                        "categoryId": "stamps",
                        "countryId": "$countryId",
                        "countryName": "Great Britain",
                        "title": "Pre-KGVI Stamp JSON",
                        "issueYear": 1920,
                        "issueDate": "1920-01-01",
                        "issueDateNum": 19200101,
                        "details": {}
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json)
            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val kgviItem = referenceItemsRepository.getReferenceItemById("stamp_kgvi_json").first()
            assertNotNull(kgviItem)
            assertEquals("sec_kgvi", kgviItem.sectionId)
            assertEquals("King George VI", kgviItem.sectionName)

            val preItem = referenceItemsRepository.getReferenceItemById("stamp_pre_kgvi_json").first()
            assertNotNull(preItem)
            assertNull(preItem.sectionId)
        }

    @Test
    fun testImportJsonWithSetsAndSections() =
        runTest {
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            ).ensureCategoryExists("stamps", "Stamps")

            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database)

            val importerWithSets =
                OmnixJsonImporter(
                    CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null)),
                    CountriesRepository(database),
                    PublishersRepository(database),
                    referenceItemsRepository,
                    DataSourcesRepository(database),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    collectibleSetRepository = setRepo,
                    catalogSectionRepository = sectionRepo,
                )

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Stamps",
                  "sections": [
                    {
                      "id": "sec_imported_1",
                      "categoryId": "stamps",
                      "name": "King George VI"
                    }
                  ],
                  "items": [
                    {
                      "item": {
                        "id": "stamp_import_1",
                        "categoryId": "stamps",
                        "title": "Coronation",
                        "issueYear": 1937,
                        "sectionId": "sec_imported_1",
                        "details": {}
                      }
                    }
                  ],
                  "sets": [
                    {
                      "id": "set_imported_1",
                      "categoryId": "stamps",
                      "sectionId": "sec_imported_1",
                      "name": "1937 Coronation",
                      "memberItemIds": [
                        {
                          "referenceItemId": "stamp_import_1",
                          "sequenceOrder": 0
                        }
                      ]
                    }
                  ]
                }
                """.trimIndent()

            val result = importerWithSets.importJson(json)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            // Verify section imported
            val section = sectionRepo.getSectionById("sec_imported_1").first()
            assertNotNull(section)
            assertEquals("King George VI", section.name)

            // Verify item imported
            val item = referenceItemsRepository.getReferenceItemById("stamp_import_1").first()
            assertNotNull(item)
            assertEquals("Coronation", item.title)

            // Verify set imported with isImported = true
            val set = setRepo.getSetById("set_imported_1").first()
            assertNotNull(set)
            assertEquals("1937 Coronation", set.name)
            assertTrue(set.isImported)

            // Verify set members linked
            val setItems = setRepo.getSetItems("set_imported_1").first()
            assertEquals(1, setItems.size)
            assertEquals("stamp_import_1", setItems[0].referenceItemId)
        }

    @Test
    fun testImportJsonWithInventoryItemsAndFinancials() =
        runTest {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepository =
                        CategoriesRepository(
                            database,
                            org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                        ),
                    countriesRepository = CountriesRepository(database),
                    publishersRepository = PublishersRepository(database),
                    referenceItemsRepository = referenceItemsRepository,
                    dataSourcesRepository = DataSourcesRepository(database),
                    inventoryRepository = invRepo,
                    conditionsRepository = conditionsRepo,
                )

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Coins",
                  "items": [
                    {
                      "item": {
                        "id": "coin_specimen_1",
                        "categoryId": "coins",
                        "title": "1887 Double Florin",
                        "issueYear": 1887,
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "FOR_SALE",
                        "conditionGrade": "VF",
                        "location": "Store Stock > GB Coins > Double Florin",
                        "quantity": 1,
                        "acquisitionDate": "2024-01-10",
                        "acquiredFrom": "Auction",
                        "dispositionNotes": "Toned edge"
                      },
                      "financial": {
                        "askingPrice": 75.0,
                        "soldPrice": 70.0,
                        "currency": "GBP"
                      }
                    },
                    {
                      "item": {
                        "id": "coin_specimen_2",
                        "categoryId": "coins",
                        "title": "1902 Crown",
                        "issueYear": 1902,
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "SOLD",
                        "conditionGrade": "EF",
                        "soldDate": "2024-05-12",
                        "soldTo": "Collector A"
                      },
                      "financial": {
                        "askingPrice": 120.0,
                        "soldPrice": 115.0,
                        "currency": "GBP"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = jsonImporter.importJson(json)
            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty())

            // Verify inventory items created
            val inv1 = invRepo.getInventoryItemsForReferenceItem("coin_specimen_1").first()
            assertEquals(1, inv1.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE, inv1[0].status)
            assertEquals("Toned edge", inv1[0].dispositionNotes)
            assertEquals(75.0, inv1[0].financialDetails?.currentValue)
            assertEquals(1, inv1[0].locationQuantities.size)
            assertEquals("Store Stock > GB Coins > Double Florin", inv1[0].locationQuantities.first().locationName)

            val inv2 = invRepo.getInventoryItemsForReferenceItem("coin_specimen_2").first()
            assertEquals(1, inv2.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD, inv2[0].status)
            assertEquals("Collector A", inv2[0].soldTo)
            assertEquals(115.0, inv2[0].financialDetails?.soldPrice)
            assertTrue(inv2[0].locationQuantities.isEmpty())

            // Re-importing same payload (upsert idempotency check)
            val reimportResult = jsonImporter.importJson(json)
            assertEquals(2, reimportResult.importedCount)
            assertTrue(reimportResult.errors.isEmpty())
        }

    @Test
    fun testImportJson_reportsActualProgress_andVerifiesHeaderTotals() =
        runTest {
            val progressUpdates = mutableListOf<Triple<Int, Int, String>>()

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "header": {
                    "source": "Coins on a Budget",
                    "category": "Coins",
                    "version": "1.0",
                    "totalItems": 2,
                    "activeItems": 2
                  },
                  "totalItems": 2,
                  "items": [
                    {
                      "item": {
                        "id": "progress_coin_1",
                        "categoryId": "coins",
                        "title": "1889 Crown",
                        "issueYear": 1889,
                        "details": {}
                      }
                    },
                    {
                      "item": {
                        "id": "progress_coin_2",
                        "categoryId": "coins",
                        "title": "1890 Crown",
                        "issueYear": 1890,
                        "details": {}
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result =
                importer.importJson(
                    jsonContent = json,
                    notifyOnCompletion = false,
                    onProgress = { imported, total, stage ->
                        progressUpdates.add(Triple(imported, total, stage))
                    },
                )

            assertEquals(2, result.importedCount)
            assertEquals(2, result.expectedCount)
            assertTrue(result.errors.isEmpty(), "Expected no integrity errors: ${result.errors}")

            // Verify progress callbacks fired
            assertTrue(progressUpdates.isNotEmpty(), "Progress updates must not be empty")
            val lastUpdate = progressUpdates.last()
            assertEquals(2, lastUpdate.first, "Final imported count should be 2")
            assertEquals(2, lastUpdate.second, "Total items should be 2")
            assertEquals("Finalizing import...", lastUpdate.third)
        }

    @Test
    fun testImportJson_headerIntegrityMismatch_recordsError() =
        runTest {
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "header": {
                    "totalItems": 5
                  },
                  "totalItems": 5,
                  "items": [
                    {
                      "item": {
                        "id": "mismatch_coin_1",
                        "categoryId": "coins",
                        "title": "1889 Crown",
                        "issueYear": 1889,
                        "details": {}
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json, notifyOnCompletion = false)
            assertEquals(1, result.importedCount)
            assertEquals(5, result.expectedCount)
            assertTrue(result.errors.any { it.contains("Integrity check mismatch") }, "Must flag integrity mismatch error")
        }

    @Test
    fun testImportJson_preSeededCountries_resolvesCorrectly() =
        runTest {
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "header": {
                    "totalItems": 2,
                    "countriesCount": 1
                  },
                  "countries": [
                    {
                      "id": "co_australia_custom",
                      "name": "Australia",
                      "code": "AU",
                      "displayName": "Commonwealth of Australia"
                    }
                  ],
                  "sections": [
                    {
                      "id": "sec_aus_decimal",
                      "categoryId": "coins",
                      "countryId": "Australia",
                      "name": "Decimal Coinage"
                    }
                  ],
                  "items": [
                    {
                      "item": {
                        "id": "coin_aus_1",
                        "categoryId": "coins",
                        "countryName": "Australia",
                        "sectionId": "sec_aus_decimal",
                        "title": "1966 50 Cents Round",
                        "issueYear": 1966,
                        "details": {}
                      }
                    },
                    {
                      "item": {
                        "id": "coin_aus_2",
                        "categoryId": "coins",
                        "countryName": "Australia",
                        "sectionId": "sec_aus_decimal",
                        "title": "1988 $2 First Year of Issue",
                        "issueYear": 1988,
                        "details": {}
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json, notifyOnCompletion = false)
            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            // Verify country was created with custom display name
            val countries = countriesRepository.getAllCountries().first()
            val aus = countries.find { it.name.equals("Australia", ignoreCase = true) }
            assertNotNull(aus, "Australia must be in countries repository")
            assertEquals("AU", aus.code)
            assertEquals("Commonwealth of Australia", aus.displayName)

            // Verify section linked to country
            val category = categoriesRepository.getCategoryByCodeOrName("coins")
            assertNotNull(category, "Coins category must exist")
            val sections = catalogSectionRepository.getSectionsByCategory(category.id).first()
            val sec = sections.find { it.id == "sec_aus_decimal" }
            assertNotNull(sec, "Section must exist")
            assertEquals(aus.id, sec.countryId, "Section countryId should resolve to Australia's ID")
        }

    @Test
    fun testImportJson_preservesForSaleWhenPriced_andMapsZeroPriceToOwned() =
        runTest {
            val testSettings =
                org.edranor.omnix.data.repository.SettingsRepositoryImpl(
                    com.russhwolf.settings.MapSettings(),
                )
            testSettings.updateSellingEnabled(false)
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepository,
                    publishersRepository = PublishersRepository(database),
                    referenceItemsRepository = referenceItemsRepository,
                    dataSourcesRepository = DataSourcesRepository(database),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    settingsRepository = testSettings,
                    inventoryRepository = invRepo,
                )

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "items": [
                    {
                      "item": {
                        "id": "coin_disabled_selling_1",
                        "categoryId": "coins",
                        "title": "1935 Crown",
                        "issueYear": 1935,
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "FOR_SALE",
                        "conditionGrade": "EF",
                        "quantity": 1
                      },
                      "financial": {
                        "askingPrice": 25.0,
                        "currency": "GBP"
                      }
                    },
                    {
                      "item": {
                        "id": "coin_zero_price_1",
                        "categoryId": "coins",
                        "title": "1936 Penny",
                        "issueYear": 1936,
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "FOR_SALE",
                        "conditionGrade": "VF",
                        "quantity": 1
                      },
                      "financial": {
                        "askingPrice": 0.0,
                        "currency": "GBP"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = jsonImporter.importJson(json, notifyOnCompletion = false)
            assertEquals(2, result.importedCount)

            val invItems1 = invRepo.getInventoryItemsForReferenceItem("coin_disabled_selling_1").first()
            assertEquals(1, invItems1.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE, invItems1[0].status)

            // If marked FOR_SALE_INVALID due to missing images, importing an image heals it back to FOR_SALE
            invRepo.updateInventoryItemsStatus(
                listOf(invItems1[0].id),
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID,
            )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID,
                invRepo.getInventoryItemsForReferenceItem("coin_disabled_selling_1").first()[0].status,
            )
            imageRepository.insertImage(
                itemId = "coin_disabled_selling_1",
                imageData = byteArrayOf(1, 2, 3, 4),
                originalFilename = "1935-crown-front.jpg",
                caption = "Obverse",
                imageId = "img_heal_test_1",
                isPrimary = true,
                isAltImage = 0L,
                sortOrder = 0L,
            )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                invRepo.getInventoryItemsForReferenceItem("coin_disabled_selling_1").first()[0].status,
            )

            val invItems2 = invRepo.getInventoryItemsForReferenceItem("coin_zero_price_1").first()
            assertEquals(1, invItems2.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED, invItems2[0].status)
        }

    @Test
    fun testImportJson_routesIncompleteForSaleItemsToValidationAndOnlyHealsWhenComplete() =
        runTest {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepository,
                    publishersRepository = PublishersRepository(database),
                    referenceItemsRepository = referenceItemsRepository,
                    dataSourcesRepository = DataSourcesRepository(database),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    inventoryRepository = invRepo,
                )

            // Item 34915 scenario: Thailand 10 Baht with price > 0 and image filename, but missing issueYear
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "header": {
                    "source": "Coins on a Budget Drupal 7",
                    "category": "Coins"
                  },
                  "items": [
                    {
                      "item": {
                        "id": "thai_34915",
                        "categoryId": "coins",
                        "countryName": "Thailand",
                        "countryCode": "TH",
                        "title": null,
                        "issueYear": null,
                        "faceValue": "10 Baht",
                        "faceValueNum": 10.0,
                        "dataSourceId": "src_drupal",
                        "dataSourceItemId": "34915",
                        "images": ["THAI 10B FP 34915.jpg"],
                        "details": {
                          "Images": "THAI 10B FP 34915.jpg"
                        }
                      },
                      "inventoryItem": {
                        "status": "FOR_SALE",
                        "conditionGrade": "GF",
                        "quantity": 1
                      },
                      "financial": {
                        "askingPrice": 0.30,
                        "currency": "GBP"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = jsonImporter.importJson(json, notifyOnCompletion = false)
            assertEquals(1, result.importedCount)

            // Because issueYear is null, it must be imported as FOR_SALE_INVALID instead of FOR_SALE
            val invBefore = invRepo.getInventoryItemsForReferenceItem("thai_34915").first()
            assertEquals(1, invBefore.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID, invBefore[0].status)

            // Attaching an image while issueYear is still null must NOT heal it to FOR_SALE
            imageRepository.insertImage(
                itemId = "thai_34915",
                imageData = byteArrayOf(10, 20, 30),
                originalFilename = "THAI 10B FP 34915",
                isPrimary = true,
            )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID,
                invRepo.getInventoryItemsForReferenceItem("thai_34915").first()[0].status,
            )

            // Once the missing year is entered on the reference item, it heals to FOR_SALE
            referenceItemsRepository.updateReferenceItem(
                id = "thai_34915",
                title = null,
                issueYear = 1996L,
                issueDate = "1996",
                issueDateNum = 19960101L,
                faceValue = "10 Baht",
                faceValueNum = 10.0,
                faceValueInscription = null,
                additionalText = null,
                denominationId = null,
                detailsJson = """{"Images":"THAI 10B FP 34915.jpg"}""",
                majorVariantRootSourceId = null,
                majorVariantRootSourceRef = null,
                minorVariantRootSourceId = null,
                minorVariantRootSourceRef = null,
                overprintRootSourceId = null,
                overprintRootSourceRef = null,
                catalogs = null,
            )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                invRepo.getInventoryItemsForReferenceItem("thai_34915").first()[0].status,
            )
        }

    @Test
    fun testImportSectionsNeverDowngradesCountryScopeToAllCountriesAndDeduplicatesGlobalSpecialty() =
        runTest {
            val coinsCatId = categoriesRepository.ensureCategoryExists("coins", "Coins")
            val gbId = countriesRepository.getOrCreateCountry("Great Britain", "GB", "Great Britain", "co_gb")

            catalogSectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_gb_elizabeth_ii",
                    categoryId = coinsCatId,
                    countryId = gbId,
                    name = "Elizabeth II",
                    startYear = 1953,
                    endYear = 2022,
                    sectionType = "TEMPORAL",
                    appliesToAllCountries = false,
                ),
            )
            catalogSectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_proof_1",
                    categoryId = coinsCatId,
                    countryId = null,
                    name = "Proof & Mint Sets",
                    sectionType = "SPECIALTY",
                    appliesToAllCountries = true,
                ),
            )

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "sections": [
                    {
                      "id": "sec_gb_elizabeth_ii",
                      "categoryId": "coins",
                      "countryId": "co_unknown_ref",
                      "name": "Elizabeth II",
                      "startYear": 1953,
                      "endYear": 2022,
                      "sectionType": "TEMPORAL",
                      "appliesToAllCountries": false
                    },
                    {
                      "id": "sec_proof_2",
                      "categoryId": "coins",
                      "countryId": null,
                      "name": "Proof & Mint Sets",
                      "sectionType": "SPECIALTY",
                      "appliesToAllCountries": true
                    }
                  ],
                  "items": [
                    {
                      "item": {
                        "id": "item_proof_ca",
                        "categoryId": "coins",
                        "countryId": null,
                        "countryName": "Canada",
                        "countryShortName": "CA",
                        "sectionId": "sec_proof_2",
                        "sectionName": "Proof & Mint Sets",
                        "title": "Canada 1975 Proof Set",
                        "issueYear": 1975,
                        "dataSourceId": "src_omnix",
                        "dataSourceItemId": "proof_item_1",
                        "details": {}
                      },
                      "exportCategory": null,
                      "country": { "id": "co_ca", "name": "Canada", "code": "CA", "displayName": "Canada", "shortName": "CA" },
                      "denomination": null,
                      "source": null
                    },
                    {
                      "item": {
                        "id": "item_ca_1975",
                        "categoryId": "coins",
                        "countryId": null,
                        "countryName": "Canada",
                        "countryShortName": "CA",
                        "sectionId": null,
                        "title": "Canada 1975 10 Cents",
                        "issueYear": 1975,
                        "dataSourceId": "src_omnix",
                        "dataSourceItemId": "ca_1975",
                        "details": {}
                      },
                      "exportCategory": null,
                      "country": { "id": "co_ca", "name": "Canada", "code": "CA", "displayName": "Canada", "shortName": "CA" },
                      "denomination": null,
                      "source": null
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importJson(json, notifyOnCompletion = false)
            assertEquals(2, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val coinSections = catalogSectionRepository.getSectionsByCategory(coinsCatId).first()
            val elizabeth = coinSections.firstOrNull { it.id == "sec_gb_elizabeth_ii" }
            assertNotNull(elizabeth)
            assertEquals(gbId, elizabeth.countryId, "Elizabeth II must preserve Great Britain countryId")
            assertEquals(false, elizabeth.appliesToAllCountries)

            val proofSections = coinSections.filter { it.name == "Proof & Mint Sets" }
            assertEquals(1, proofSections.size, "Duplicate Proof & Mint Sets section must be consolidated")
            assertEquals("sec_proof_1", proofSections.single().id)

            val items = referenceItemsRepository.getAllReferenceItems().first()
            val proofItem = items.first { it.dataSourceItemId == "proof_item_1" }
            assertEquals("sec_proof_1", proofItem.sectionId, "Item referencing sec_proof_2 must remap to canonical sec_proof_1")

            val caItem = items.first { it.dataSourceItemId == "ca_1975" }
            assertNull(caItem.sectionId, "Canada 1975 coin must not be backfilled into Elizabeth II")
        }

    @Test
    fun testImportJson_routesUnknownCountryAndDeletingLastImageToForSaleInvalid() =
        runTest {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepository,
                    publishersRepository = PublishersRepository(database),
                    referenceItemsRepository = referenceItemsRepository,
                    dataSourcesRepository = DataSourcesRepository(database),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    inventoryRepository = invRepo,
                )

            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Coins",
                  "items": [
                    {
                      "item": {
                        "id": "coin_unk_country_1",
                        "categoryId": "coins",
                        "countryName": "Unknown Country",
                        "title": "Unidentified Silver Coin",
                        "issueYear": 1920,
                        "faceValue": "1 Shilling",
                        "dataSourceId": "src_drupal",
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "FOR_SALE",
                        "quantity": 1
                      },
                      "financial": {
                        "askingPrice": 12.0,
                        "currency": "GBP"
                      }
                    },
                    {
                      "item": {
                        "id": "coin_valid_for_img_del",
                        "categoryId": "coins",
                        "countryName": "Great Britain",
                        "countryCode": "GB",
                        "title": "1935 Crown",
                        "issueYear": 1935,
                        "faceValue": "1 Crown",
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "FOR_SALE",
                        "quantity": 1
                      },
                      "financial": {
                        "askingPrice": 25.0,
                        "currency": "GBP"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val res = jsonImporter.importJson(json, notifyOnCompletion = false)
            assertEquals(2, res.importedCount)

            val unkInv = invRepo.getInventoryItemsForReferenceItem("coin_unk_country_1").first().single()
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID,
                unkInv.status,
                "FOR_SALE item with Unknown Country must import as FOR_SALE_INVALID",
            )

            // Attach an image to coin_valid_for_img_del, then delete it -> must demote to FOR_SALE_INVALID
            val imgId =
                imageRepository.insertImage(
                    itemId = "coin_valid_for_img_del",
                    imageData = byteArrayOf(1, 2, 3, 4),
                    originalFilename = "crown.jpg",
                    isPrimary = true,
                )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                invRepo.getInventoryItemsForReferenceItem("coin_valid_for_img_del").first().single().status,
            )
            imageRepository.deleteReferenceItemImage(imgId)
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE_INVALID,
                invRepo.getInventoryItemsForReferenceItem("coin_valid_for_img_del").first().single().status,
                "Deleting the last image on a FOR_SALE item must demote it to FOR_SALE_INVALID",
            )
        }

    @Test
    fun testColnectImportCreatesNoOmnixSource() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps")
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Stamps",
                  "items": [
                    {
                      "item": {
                        "id": "item_colnect_only",
                        "categoryId": "stamps",
                        "countryName": "Testland",
                        "title": "Test Stamp JSON",
                        "dataSourceId": "src_colnect",
                        "dataSourceItemId": "123",
                        "details": {}
                      },
                      "source": {
                        "id": "src_colnect",
                        "name": "Colnect",
                        "code": "colnect"
                      }
                    }
                  ]
                }
                """.trimIndent()

            importer.importJson(json)

            val sources =
                org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)
                    .getAllDataSources().first().map { it.id }
            kotlin.test.assertFalse(sources.contains("src_omnix"), "src_omnix should NOT be created!")
        }

    @Test
    fun testSkipExistingPreservesModifiedItemsAndImportsOnlyNewItems() =
        runTest {
            val initialJson =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Coins",
                  "totalItems": 1,
                  "items": [
                    {
                      "item": {
                        "id": "coin-1",
                        "categoryId": "cat_coins",
                        "title": "1 Sovereign (Original)",
                        "faceValue": "1",
                        "dataSourceItemId": "21245_85732013",
                        "details": {}
                      },
                      "source": {
                        "id": "src_colnect",
                        "name": "Colnect",
                        "code": "colnect"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val firstResult = importer.importJson(initialJson, notifyOnCompletion = false)
            assertEquals(1, firstResult.importedCount)
            assertEquals(0, firstResult.skippedCount)

            // Simulate sanitizer / manual edit on coin-1
            val existing = referenceItemsRepository.getReferenceItemByIdSync("coin-1")!!
            referenceItemsRepository.insertReferenceItem(
                existing.copy(title = "1 Sovereign (Sanitized)", faceValue = "1 Sovereign"),
            )

            // Re-import with skipExisting = true containing coin-1 (with raw Colnect data) + new coin-2
            val reimportJson =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Coins",
                  "totalItems": 2,
                  "items": [
                    {
                      "item": {
                        "id": "coin-1-new-uuid",
                        "categoryId": "cat_coins",
                        "title": "1 Sovereign (Raw Colnect)",
                        "faceValue": "1",
                        "dataSourceItemId": "21245_85732013",
                        "details": {}
                      },
                      "source": {
                        "id": "src_colnect",
                        "name": "Colnect",
                        "code": "colnect"
                      }
                    },
                    {
                      "item": {
                        "id": "coin-2",
                        "categoryId": "cat_coins",
                        "title": "Half Sovereign",
                        "faceValue": "1/2",
                        "dataSourceItemId": "21246_11223344",
                        "details": {}
                      },
                      "source": {
                        "id": "src_colnect",
                        "name": "Colnect",
                        "code": "colnect"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val skipResult = importer.importJson(reimportJson, notifyOnCompletion = false, skipExisting = true)
            assertEquals(1, skipResult.importedCount)
            assertEquals(1, skipResult.skippedCount)
            assertTrue(skipResult.errors.isEmpty(), "Should not report integrity error when items are skipped: ${skipResult.errors}")

            val afterSkipCoin1 = referenceItemsRepository.getReferenceItemByIdSync("coin-1")!!
            assertEquals("1 Sovereign (Sanitized)", afterSkipCoin1.title)
            assertEquals("1 Sovereign", afterSkipCoin1.faceValue)
            assertNotNull(referenceItemsRepository.getReferenceItemByIdSync("coin-2"))

            // Re-import with skipExisting = false (default) overwrites coin-1 as before
            val overwriteResult = importer.importJson(reimportJson, notifyOnCompletion = false, skipExisting = false)
            assertEquals(2, overwriteResult.importedCount)
            assertEquals(0, overwriteResult.skippedCount)
            val afterOverwriteCoin1 = referenceItemsRepository.getReferenceItemByIdSync("coin-1")!!
            assertEquals("1 Sovereign (Raw Colnect)", afterOverwriteCoin1.title)
            assertEquals("1", afterOverwriteCoin1.faceValue)
        }

    @Test
    fun testImportGroupScopedSectionWithoutCountryGroupRepositoryFallsBackToUnassignedWithoutFkError() =
        runTest {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            categoriesRepository.ensureCategoryExists("stamps", "Stamps")
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Stamps",
                  "countryGroups": [
                    {
                      "id": "grp_cw_unimported",
                      "name": "British Commonwealth",
                      "memberCountryIds": []
                    }
                  ],
                  "sections": [
                    {
                      "id": "sec_cw_fallback",
                      "categoryId": "stamps",
                      "name": "King George VI",
                      "startYear": 1936,
                      "endYear": 1952,
                      "countryGroupId": "grp_cw_unimported",
                      "appliesToAllCountries": false
                    }
                  ],
                  "items": []
                }
                """.trimIndent()

            // `importer` in setup() is intentionally constructed with countryGroupRepository = null
            val result = importer.importJson(json, notifyOnCompletion = false)
            assertTrue(result.errors.isEmpty(), "Expected no FK errors when countryGroupRepository is null, got: ${result.errors}")

            val savedSection = catalogSectionRepository.getSectionById("sec_cw_fallback").first()
            assertNotNull(savedSection)
            assertNull(savedSection.countryGroupId)
            assertNull(savedSection.countryId)
            assertEquals(false, savedSection.appliesToAllCountries)
        }

    @Test
    fun testImportChildSectionBeforeParentAndWithRemappedParentSucceeds() =
        runTest {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val stampsCatId = categoriesRepository.ensureCategoryExists("stamps", "Stamps")
            catalogSectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_existing_qeii",
                    categoryId = stampsCatId,
                    name = "Queen Elizabeth II",
                    startYear = 1952L,
                    endYear = 2022L,
                    appliesToAllCountries = true,
                ),
            )

            // Child sections appear BEFORE their parent sections in JSON, and two sub-sections share the name "Definitives" under different parents
            val json =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 2,
                  "categoryName": "Stamps",
                  "sections": [
                    {
                      "id": "sec_child_predecimal",
                      "categoryId": "stamps",
                      "parentSectionId": "sec_foreign_qeii",
                      "name": "Pre-Decimal",
                      "startYear": 1952,
                      "endYear": 1970,
                      "appliesToAllCountries": true
                    },
                    {
                      "id": "sec_def_qeii",
                      "categoryId": "stamps",
                      "parentSectionId": "sec_foreign_qeii",
                      "name": "Definitives",
                      "appliesToAllCountries": true
                    },
                    {
                      "id": "sec_def_kgvi",
                      "categoryId": "stamps",
                      "parentSectionId": "sec_foreign_kgvi",
                      "name": "Definitives",
                      "appliesToAllCountries": true
                    },
                    {
                      "id": "sec_foreign_qeii",
                      "categoryId": "stamps",
                      "name": "Queen Elizabeth II",
                      "startYear": 1952,
                      "endYear": 2022,
                      "appliesToAllCountries": true
                    },
                    {
                      "id": "sec_foreign_kgvi",
                      "categoryId": "stamps",
                      "name": "King George VI",
                      "startYear": 1936,
                      "endYear": 1952,
                      "appliesToAllCountries": true
                    }
                  ],
                  "items": []
                }
                """.trimIndent()

            val result = importer.importJson(json, notifyOnCompletion = false)
            assertTrue(result.errors.isEmpty(), "Expected no section import errors, got: ${result.errors}")

            val preDecimal = catalogSectionRepository.getSectionById("sec_child_predecimal").first()
            assertNotNull(preDecimal)
            assertEquals(
                "sec_existing_qeii",
                preDecimal.parentSectionId,
                "Child parentSectionId must remap to canonical deduplicated parent ID",
            )

            val defQeii = catalogSectionRepository.getSectionById("sec_def_qeii").first()
            val defKgvi = catalogSectionRepository.getSectionById("sec_def_kgvi").first()
            assertNotNull(defQeii)
            assertNotNull(defKgvi)
            assertEquals("sec_existing_qeii", defQeii.parentSectionId)
            assertEquals("sec_foreign_kgvi", defKgvi.parentSectionId)
        }
}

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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReferenceItemsRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepositoryImpl
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var tagRepository: TagRepository
    private lateinit var variantsRepository: VariantsRepository
    private lateinit var imageRepository: ImageRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        tagRepository = TagRepository(database, testDispatcher)
        variantsRepository = VariantsRepository(database, normalizer = org.edranor.omnix.importer.ColnectVariantNormalizer(), dispatcher = testDispatcher)
        imageRepository = ImageRepository(database, testDispatcher)
    }

    @Test
    fun testGetDistinctDetailKeys() =
        runTest {
            // First ensure a category and country exists to satisfy foreign keys
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            // Item 1
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = CountryId("co1"),
                    countryName = "United Kingdom",
                    countryShortName = "UK",
                    title = "Stamp 1",
                    issueYear = 2000,
                    issueDate = "2000-01-01",
                    issueDateNum = 20000101L,
                    faceValue = "1.00",
                    faceValueNum = 1.0,
                    denominationId = DenominationId("d1"),
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "c1",
                    catalogCode = null,
                    defaultCatalogName = null,
                    details =
                        mapOf(
                            "Watermark" to "Crown",
                            "Color" to "Red",
                        ),
                ),
            )

            // Item 2
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item2",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = CountryId("co1"),
                    countryName = "United Kingdom",
                    countryShortName = "UK",
                    title = "Stamp 2",
                    issueYear = 2001,
                    issueDate = "2001-01-01",
                    issueDateNum = 20010101L,
                    faceValue = "2.00",
                    faceValueNum = 2.0,
                    denominationId = DenominationId("d1"),
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "c2",
                    catalogCode = null,
                    defaultCatalogName = null,
                    details =
                        mapOf(
                            "Color" to "Blue",
                            "Printer" to "Harrison & Sons",
                        ),
                ),
            )

            // Call getDistinctDetailKeys
            val keys = repository.getDistinctDetailKeys()

            // Assert keys are correctly deduplicated and sorted alphabetically
            assertEquals(listOf("Color", "Printer", "Watermark"), keys)
        }

    @Test
    fun testGetAllTags() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(
                createDummyItem("tag-1", "Stamp 1").copy(
                    details =
                        mapOf(
                            "Themes" to "Animals, Cats",
                        ),
                ),
            )
            repository.insertReferenceItem(
                createDummyItem("tag-2", "Stamp 2").copy(
                    details =
                        mapOf(
                            "Tags" to "Dogs|Animals",
                        ),
                ),
            )
            repository.insertReferenceItem(
                createDummyItem("tag-3", "Stamp 3").copy(
                    details =
                        mapOf(
                            "tags" to "Birds",
                        ),
                ),
            )

            val tags = tagRepository.getAllTags().first()
            assertEquals(listOf("Animals", "Birds", "Cats", "Dogs"), tags)
        }

    @Test
    fun testDataSources() =
        runTest {
            // Test that ensureDataSourceExists inserts successfully
            repository.ensureDataSourceExists("src_colnect", "Colnect")

            // Test that ensuring again with same ID does not fail
            repository.ensureDataSourceExists("src_colnect", "Colnect Updated")

            // Test that we can get all data sources
            val sources = repository.getAllDataSources()
            assertEquals(1, sources.size)
            assertEquals("src_colnect", sources[0].id)
            assertEquals("Colnect Updated", sources[0].name)

            // Test inserting another source
            repository.ensureDataSourceExists("src_other", "Other", null)
            val allSources = repository.getAllDataSources()
            assertEquals(2, allSources.size)
        }

    @Test
    fun testGetAllDataSourceItemIdsForDataSource() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            repository.ensureDataSourceExists("src_colnect", "Colnect")
            repository.ensureDataSourceExists("src_other", "Other")

            database.collectiblesQueries.insertReferenceItem(
                id = "item_1",
                category_id = "cat1", country_id = null, title = "Item 1",
                issue_year = null, issue_date = null, issue_date_num = null,
                face_value = null, face_value_num = null, denomination_id = null,
                data_source_id = "src_colnect", data_source_item_id = "colnect_123", details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_2",
                category_id = "cat1", country_id = null, title = "Item 2",
                issue_year = null, issue_date = null, issue_date_num = null,
                face_value = null, face_value_num = null, denomination_id = null,
                data_source_id = "src_colnect", data_source_item_id = "colnect_456", details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_3",
                category_id = "cat1", country_id = null, title = "Item 3",
                issue_year = null, issue_date = null, issue_date_num = null,
                face_value = null, face_value_num = null, denomination_id = null,
                data_source_id = "src_other", data_source_item_id = "other_789", details = "{}",
            )

            val colnectIds = repository.getAllDataSourceItemIdsForDataSource("src_colnect")
            assertEquals(listOf("colnect_123", "colnect_456"), colnectIds.sorted())

            val otherIds = repository.getAllDataSourceItemIdsForDataSource("src_other")
            assertEquals(listOf("other_789"), otherIds)

            val emptyIds = repository.getAllDataSourceItemIdsForDataSource("nonexistent")
            assertTrue(emptyIds.isEmpty())
        }

    @Test
    fun testInsertImage() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val itemId = "item_for_image"
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = itemId,
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = CountryId("co1"),
                    countryName = "United Kingdom",
                    countryShortName = "UK",
                    title = "Stamp with Image",
                    issueYear = 2000,
                    issueDate = "2000-01-01",
                    issueDateNum = 20000101L,
                    faceValue = "1.00",
                    faceValueNum = 1.0,
                    denominationId = DenominationId("d1"),
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "c_image",
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = emptyMap(),
                ),
            )

            val dummyBytes = byteArrayOf(1, 2, 3, 4, 5)
            imageRepository.insertImage(itemId, dummyBytes, "DATABASE_BLOB")

            val image = database.collectiblesQueries.getPrimaryImageForReferenceItem(itemId).executeAsOneOrNull()
            assertEquals("DATABASE_BLOB", image?.original_filename)
            val imageData = image?.id?.let { imageRepository.getImageBlob(it) }
            assertEquals(5, imageData?.size)
            assertEquals(dummyBytes.toList(), imageData?.toList())

            val images = imageRepository.getImagesForReferenceItem(itemId).first()
            assertEquals(1, images.size)
            assertNotNull(images[0].imageData)
            assertEquals(dummyBytes.toList(), images[0].imageData?.toList())

            val allImages = imageRepository.getAllReferenceItemImages()
            val insertedImage = allImages.find { it.id == images[0].id }
            assertNotNull(insertedImage)
            assertNotNull(insertedImage.imageData)
            assertEquals(dummyBytes.toList(), insertedImage.imageData.toList())
        }

    @Test
    fun testGetImagesPopulatesImageData() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val itemId = "item_for_images_test"
            repository.insertReferenceItem(createDummyItem(itemId, "Item For Images"))

            val imageBytes1 = byteArrayOf(10, 20, 30)
            val imageBytes2 = byteArrayOf(40, 50, 60)
            imageRepository.insertImage(itemId, imageBytes1, "front.png")
            imageRepository.insertImage(itemId, imageBytes2, "back.png")

            val images = imageRepository.getImagesForReferenceItem(itemId).first()
            assertEquals(2, images.size)
            assertNotNull(images[0].imageData)
            assertEquals(imageBytes1.toList(), images[0].imageData?.toList())
            assertNotNull(images[1].imageData)
            assertEquals(imageBytes2.toList(), images[1].imageData?.toList())

            val allImages = imageRepository.getAllReferenceItemImages()
            val allForThisItem = allImages.filter { it.referenceItemId == itemId }
            assertEquals(2, allForThisItem.size)
            val allMap = allForThisItem.associateBy { it.originalFilename }
            assertNotNull(allMap["front.png"]?.imageData)
            assertEquals(imageBytes1.toList(), allMap["front.png"]?.imageData?.toList())
            assertNotNull(allMap["back.png"]?.imageData)
            assertEquals(imageBytes2.toList(), allMap["back.png"]?.imageData?.toList())
        }

    @Test
    fun testImageDeduplication() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val item1Id = "item_for_image_1"
            repository.insertReferenceItem(createDummyItem(item1Id, "Stamp 1"))
            val item2Id = "item_for_image_2"
            repository.insertReferenceItem(createDummyItem(item2Id, "Stamp 2"))

            val identicalBytes = byteArrayOf(9, 9, 9, 9, 9)

            // Upload to first item
            imageRepository.insertImage(item1Id, identicalBytes, "image1")
            // Upload to second item
            imageRepository.insertImage(item2Id, identicalBytes, "image2")

            val imageCount = database.collectiblesQueries.countImages().executeAsOne()
            assertEquals(1L, imageCount, "Images table should only have 1 row for identical blobs")
        }

    @Test
    fun testSetPrimaryImagePersistsPrimaryFlagAndClearsOthers() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val itemId = "item_primary_test"
            repository.insertReferenceItem(createDummyItem(itemId, "Item Primary Test"))

            val id1 = imageRepository.insertImage(itemId, byteArrayOf(1), "img1.png", isPrimary = true, sortOrder = 0)
            val id2 = imageRepository.insertImage(itemId, byteArrayOf(2), "img2.png", isPrimary = false, sortOrder = 1)
            val id3 = imageRepository.insertImage(itemId, byteArrayOf(3), "img3.png", isPrimary = false, sortOrder = 2)

            // Initially img1 is primary
            val initialImages = imageRepository.getImagesForReferenceItem(itemId).first()
            assertEquals(1L, initialImages.first { it.id == id1 }.isPrimary)
            assertEquals(0L, initialImages.first { it.id == id2 }.isPrimary)
            assertEquals(0L, initialImages.first { it.id == id3 }.isPrimary)

            // Set img2 as primary
            imageRepository.setPrimaryImage(itemId, id2)

            val updatedImages = imageRepository.getImagesForReferenceItem(itemId).first()
            assertEquals(0L, updatedImages.first { it.id == id1 }.isPrimary)
            assertEquals(1L, updatedImages.first { it.id == id2 }.isPrimary)
            assertEquals(0L, updatedImages.first { it.id == id3 }.isPrimary)

            // getPrimaryImageForReferenceItem query returns img2 even though img1 has lower sort_order
            val primaryFromQuery = database.collectiblesQueries.getPrimaryImageForReferenceItem(itemId).executeAsOne()
            assertEquals(id2, primaryFromQuery.id)

            // Set img3 as primary using setReferenceItemImagePrimary
            imageRepository.setReferenceItemImagePrimary(itemId, id3)

            val finalImages = imageRepository.getImagesForReferenceItem(itemId).first()
            assertEquals(0L, finalImages.first { it.id == id1 }.isPrimary)
            assertEquals(0L, finalImages.first { it.id == id2 }.isPrimary)
            assertEquals(1L, finalImages.first { it.id == id3 }.isPrimary)

            val finalPrimary = database.collectiblesQueries.getPrimaryImageForReferenceItem(itemId).executeAsOne()
            assertEquals(id3, finalPrimary.id)
        }

    @Test
    fun testSetPrimaryImageIsolationBetweenItems() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val itemA = "item_A"
            val itemB = "item_B"
            repository.insertReferenceItem(createDummyItem(itemA, "Item A"))
            repository.insertReferenceItem(createDummyItem(itemB, "Item B"))

            val idA1 = imageRepository.insertImage(itemA, byteArrayOf(1), "a1.png", isPrimary = true, sortOrder = 0)
            val idA2 = imageRepository.insertImage(itemA, byteArrayOf(2), "a2.png", isPrimary = false, sortOrder = 1)

            val idB1 = imageRepository.insertImage(itemB, byteArrayOf(3), "b1.png", isPrimary = true, sortOrder = 0)
            val idB2 = imageRepository.insertImage(itemB, byteArrayOf(4), "b2.png", isPrimary = false, sortOrder = 1)

            // Both items have their respective first image as primary
            assertEquals(1L, imageRepository.getImagesForReferenceItem(itemA).first().first { it.id == idA1 }.isPrimary)
            assertEquals(1L, imageRepository.getImagesForReferenceItem(itemB).first().first { it.id == idB1 }.isPrimary)

            // Setting primary on Item A should not affect Item B
            imageRepository.setPrimaryImage(itemA, idA2)

            val imagesA = imageRepository.getImagesForReferenceItem(itemA).first()
            assertEquals(0L, imagesA.first { it.id == idA1 }.isPrimary)
            assertEquals(1L, imagesA.first { it.id == idA2 }.isPrimary)

            val imagesB = imageRepository.getImagesForReferenceItem(itemB).first()
            assertEquals(1L, imagesB.first { it.id == idB1 }.isPrimary)
            assertEquals(0L, imagesB.first { it.id == idB2 }.isPrimary)
        }

    @Test
    fun testInsertImageWithPrimaryClearsPreviousPrimaryForSameItemOnly() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val itemA = "item_insert_A"
            val itemB = "item_insert_B"
            repository.insertReferenceItem(createDummyItem(itemA, "Item Insert A"))
            repository.insertReferenceItem(createDummyItem(itemB, "Item Insert B"))

            val idA1 = imageRepository.insertImage(itemA, byteArrayOf(1), "a1.png", isPrimary = true, sortOrder = 0)
            val idB1 = imageRepository.insertImage(itemB, byteArrayOf(2), "b1.png", isPrimary = true, sortOrder = 0)

            // Insert a new primary image into itemA
            val idA2 = imageRepository.insertImage(itemA, byteArrayOf(3), "a2.png", isPrimary = true, sortOrder = 1)

            val imagesA = imageRepository.getImagesForReferenceItem(itemA).first()
            assertEquals(0L, imagesA.first { it.id == idA1 }.isPrimary)
            assertEquals(1L, imagesA.first { it.id == idA2 }.isPrimary)

            // Item B must remain untouched
            val imagesB = imageRepository.getImagesForReferenceItem(itemB).first()
            assertEquals(1L, imagesB.first { it.id == idB1 }.isPrimary)
        }

    private fun createDummyItem(
        id: String,
        title: String,
        categoryId: String = "cat1",
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId(categoryId),
        categoryCode = null, categoryName = null, countryId = CountryId("co1"),
        countryName = "United Kingdom",
        countryShortName = "UK",
        title = title,
        issueYear = 2000,
        issueDate = "2000-01-01",
        issueDateNum = 20000101L,
        faceValue = "1.00",
        faceValueNum = 1.0,
        denominationId = DenominationId("d1"),
        denominationName = "Pound",
        denominationSymbol = "£",
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        dataSourceId = DataSourceId("src_colnect"),
        dataSourceItemId = "c_$id",
        catalogCode = null,
        defaultCatalogName = null,
        details = emptyMap(),
    )

    @Test
    fun testInsertAndGetItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val item = createDummyItem("item-1", "Test Stamp")
            repository.insertReferenceItem(item)

            val fetchedItem = repository.getReferenceItemById("item-1").first()
            kotlin.test.assertNotNull(fetchedItem)
            kotlin.test.assertEquals("Test Stamp", fetchedItem.title)
            kotlin.test.assertEquals(2000L, fetchedItem.issueYear)
        }

    @Test
    fun testPaginationAndCount() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat2", "code", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(createDummyItem("item-1", "Stamp 1", "cat1"))
            repository.insertReferenceItem(createDummyItem("item-2", "Stamp 2", "cat1"))
            repository.insertReferenceItem(createDummyItem("item-3", "Coin 1", "cat2"))

            val totalCat1Count = repository.getReferenceItemsCount("cat1").first()
            kotlin.test.assertEquals(2L, totalCat1Count)

            val totalCat2Count = repository.getReferenceItemsCount("cat2").first()
            kotlin.test.assertEquals(1L, totalCat2Count)

            val pagedItems = repository.getReferenceItemsPaged(limit = 1, offset = 1, categoryId = "cat1").first()
            kotlin.test.assertEquals(1, pagedItems.size)
            // Order by issue_year ASC, title ASC by default.
            // Stamp 1 is item-1, Stamp 2 is item-2.
            kotlin.test.assertEquals("Stamp 2", pagedItems[0].title)
        }

    @Test
    fun testDeleteReferenceItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(createDummyItem("item-to-delete", "To Delete"))
            kotlin.test.assertNotNull(repository.getReferenceItemById("item-to-delete").first())

            repository.deleteReferenceItem("item-to-delete")
            kotlin.test.assertNull(repository.getReferenceItemById("item-to-delete").first())
        }

    @Test
    fun testSearchBasic() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(createDummyItem("item-1", "Apple Stamp"))
            repository.insertReferenceItem(createDummyItem("item-2", "Banana Stamp"))

            val searchResult = repository.searchReferenceItemsPaged("Apple", 10, 0).first()
            kotlin.test.assertEquals(1, searchResult.size)
            kotlin.test.assertEquals("Apple Stamp", searchResult[0].title)
        }

    @Test
    fun testSearchByAstCount() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(createDummyItem("ast-1", "Apple Stamp 1999").copy(issueYear = 1999))
            repository.insertReferenceItem(createDummyItem("ast-2", "Apple Stamp 2000").copy(issueYear = 2000))

            assertEquals(1L, repository.searchReferenceItemsCount("1999", "cat1").first())
        }

    @Test
    fun testReapplySchemaToCategory() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(
                createDummyItem("schema-1", "Stamp 1").copy(
                    details =
                        mapOf(
                            "OldKey" to "Value",
                        ),
                ),
            )

            val schema =
                listOf(
                    org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                        name = "NewKey",
                        type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    ),
                )

            repository.reapplySchemaToCategory("cat1", schema)

            val updatedItem = kotlin.test.assertNotNull(repository.getReferenceItemById("schema-1").first())

            // details object shouldn't be null
            kotlin.test.assertNotNull(updatedItem.details)
        }

    @Test
    fun testInsertAndRetrieveVariants() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val item =
                createDummyItem("item-var", "Variant Stamp").copy(
                    majorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    majorVariantRootDataSourceItemId = "maj_root",
                    minorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    minorVariantRootDataSourceItemId = "min_root",
                    overprintRootDataSourceId = DataSourceId("src_colnect"),
                    overprintRootDataSourceItemId = "ovp_root",
                )
            repository.insertReferenceItem(item)

            val fetched = repository.getReferenceItemById("item-var").first()
            kotlin.test.assertNotNull(fetched)
            assertEquals("maj_root", fetched.majorVariantRootDataSourceItemId)
            assertEquals("maj_root", fetched.majorVariantRootSourceRef)
            assertEquals("min_root", fetched.minorVariantRootDataSourceItemId)
            assertEquals("min_root", fetched.minorVariantRootSourceRef)
            assertEquals("ovp_root", fetched.overprintRootDataSourceItemId)
            assertEquals("ovp_root", fetched.overprintRootSourceRef)

            val majorVariants = variantsRepository.getMajorVariants("src_colnect", "maj_root").first()
            assertEquals(1, majorVariants.size)
            assertEquals("item-var", majorVariants[0].id)

            val minorVariants = variantsRepository.getMinorVariants("src_colnect", "min_root").first()
            assertEquals(1, minorVariants.size)
            assertEquals("item-var", minorVariants[0].id)

            val overprintVariants = variantsRepository.getOverprintVariants("src_colnect", "ovp_root").first()
            assertEquals(1, overprintVariants.size)
            assertEquals("item-var", overprintVariants[0].id)
        }

    @Test
    fun testUpdateReferenceItemVariants() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val item = createDummyItem("item-upd-var", "Initial Variant Stamp")
            repository.insertReferenceItem(item)

            repository.updateReferenceItem(
                id = "item-upd-var",
                title = "Updated Variant Stamp",
                issueYear = 2000,
                issueDate = "2000-01-01",
                issueDateNum = 20000101L,
                faceValue = "1.00",
                denominationId = null,
                detailsJson = "{}",
                majorVariantRootSourceId = "src_colnect",
                majorVariantRootSourceRef = "new_maj_root",
            )

            val fetched = repository.getReferenceItemById("item-upd-var").first()
            kotlin.test.assertNotNull(fetched)
            assertEquals("new_maj_root", fetched.majorVariantRootDataSourceItemId)

            // Now update without modifying variants
            repository.updateReferenceItem(
                id = "item-upd-var",
                title = "Updated Variant Stamp 2",
                issueYear = 2000,
                issueDate = "2000-01-01",
                issueDateNum = 20000101L,
                faceValue = "1.00",
                denominationId = null,
                detailsJson = "{}",
                updateVariants = false,
            )

            val fetchedAfterPreserve = repository.getReferenceItemById("item-upd-var").first()
            kotlin.test.assertNotNull(fetchedAfterPreserve)
            assertEquals("new_maj_root", fetchedAfterPreserve.majorVariantRootDataSourceItemId)
        }

    @Test
    fun testDeleteReferenceItemCleansUpVariantsWithoutForeignKeyPragma() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val item =
                createDummyItem("item-del-var", "Stamp to Delete").copy(
                    minorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    minorVariantRootDataSourceItemId = "min_root_del",
                )
            repository.insertReferenceItem(item)
            assertEquals(1, database.collectiblesQueries.getReferenceItemVariants("item-del-var").executeAsList().size)

            repository.deleteReferenceItem("item-del-var")
            assertTrue(database.collectiblesQueries.getReferenceItemVariants("item-del-var").executeAsList().isEmpty())
        }

    @Test
    fun testSearchReferenceItemsWithViewColumnsAndSorting() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")
            database.collectiblesQueries.insertCountry("co2", "France", "FR", "FR")
            database.collectiblesQueries.insertPublisher("pub1", "SG", "Stanley Gibbons", 1L)
            database.collectiblesQueries.insertCountryDefaultPublisher("co1", "cat1", "pub1")

            repository.insertReferenceItem(
                createDummyItem("item-uk-1", "UK Queen 1953").copy(
                    countryId = CountryId("co1"),
                    countryName = "United Kingdom",
                    issueYear = 1953,
                    catalogCode = "SG 500",
                ),
            )
            database.collectiblesQueries.insertPublisherCode("item-uk-1", "pub1", "SG 500")

            repository.insertReferenceItem(
                createDummyItem("item-uk-2", "UK King 1937").copy(
                    countryId = CountryId("co1"),
                    countryName = "United Kingdom",
                    issueYear = 1937,
                    catalogCode = "SG 400",
                ),
            )
            database.collectiblesQueries.insertPublisherCode("item-uk-2", "pub1", "SG 400")
            repository.insertReferenceItem(
                createDummyItem("item-fr-1", "France Marianne 1945").copy(
                    countryId = CountryId("co2"),
                    countryName = "France",
                    issueYear = 1945,
                ),
            )

            // Test query filtering by country name through reference_item_view
            val ukItems = repository.searchReferenceItemsPaged("country = 'United Kingdom'", 10, 0, sortQuery = "year DESC").first()
            assertEquals(2, ukItems.size)
            assertEquals("UK Queen 1953", ukItems[0].title)
            assertEquals("UK King 1937", ukItems[1].title)

            // Test query filtering by direct view column name and multi-word sort
            val ukItemsDirect =
                repository.searchReferenceItemsPaged(
                    "country_name = 'United Kingdom'",
                    10,
                    0,
                    sortQuery = "Issue Year ASC",
                ).first()
            assertEquals(2, ukItemsDirect.size)
            assertEquals("UK King 1937", ukItemsDirect[0].title)
            assertEquals("UK Queen 1953", ukItemsDirect[1].title)

            // Test catalog_code filtering
            val sg500 = repository.searchReferenceItemsPaged("catalog_code = 'SG 500'", 10, 0).first()
            assertEquals(1, sg500.size)
            assertEquals("UK Queen 1953", sg500[0].title)

            // Test searchReferenceItemsCount with AST and category
            val ukCount = repository.searchReferenceItemsCount("country = 'United Kingdom'", "cat1").first()
            assertEquals(2L, ukCount)

            val ukCountDirect = repository.searchReferenceItemsCount("country_name = 'United Kingdom'", "cat1").first()
            assertEquals(2L, ukCountDirect)

            // Test getFieldSuggestions
            val titleSuggestions = repository.getFieldSuggestions("title", "country = 'United Kingdom'", "cat1")
            assertTrue(titleSuggestions.contains("UK King 1937"))
            assertTrue(titleSuggestions.contains("UK Queen 1953"))

            // Test getFieldSuggestions with text search filtering
            val queenSuggestions = repository.getFieldSuggestions("title", "Queen", "cat1")
            assertEquals(listOf("UK Queen 1953"), queenSuggestions)

            val countrySuggestions = repository.getFieldSuggestions("country", "", "cat1")
            assertTrue(countrySuggestions.contains("United Kingdom"))
            assertTrue(countrySuggestions.contains("France"))

            val countryDirectSuggestions = repository.getFieldSuggestions("country_name", "", "cat1")
            assertTrue(countryDirectSuggestions.contains("United Kingdom"))
            assertTrue(countryDirectSuggestions.contains("France"))

            val catalogCodeSuggestions = repository.getFieldSuggestions("catalog_code", "", "cat1")
            assertTrue(catalogCodeSuggestions.contains("SG 400"))
            assertTrue(catalogCodeSuggestions.contains("SG 500"))
        }

    @Test
    fun testGetOrCreateCountryId_matchesByNameOrDisplayName() {
        database.collectiblesQueries.insertCountry("co_uk", "United Kingdom of Great Britain", "GB", "Great Britain")

        // Matching by full name
        val idByName = repository.getOrCreateCountryId("United Kingdom of Great Britain")
        assertEquals("co_uk", idByName)

        // Matching by display_name
        val idByDisplayName = repository.getOrCreateCountryId("Great Britain")
        assertEquals("co_uk", idByDisplayName)

        // Non-existing creates new
        val newId = repository.getOrCreateCountryId("Canada")
        assertTrue(newId.isNotBlank())
        val fetchedCanada = database.collectiblesQueries.getCountryById(newId).executeAsOneOrNull()
        assertNotNull(fetchedCanada)
        assertEquals("Canada", fetchedCanada.name)
        assertEquals("Canada", fetchedCanada.display_name)
    }

    @Test
    fun testGetOrCreateDenominationId_matchesByNameOrDisplayName() =
        runTest {
            database.collectiblesQueries.insertCountry("co_uk", "United Kingdom", "GB", "Great Britain")
            database.collectiblesQueries.insertCountryDenomination(
                id = "den_shilling",
                country_id = "co_uk",
                name = "s - British shilling",
                symbol = "s",
                display_name = "Shilling",
                is_symbol_prefix = 0L,
                base_multiplier = 1.0,
            )

            // Matching by display name
            val idByDisplay = repository.getOrCreateDenominationId("Shilling", "co_uk")
            assertEquals("den_shilling", idByDisplay)

            // Matching by import name
            val idByName = repository.getOrCreateDenominationId("s - British shilling", "co_uk")
            assertEquals("den_shilling", idByName)

            // Non-existing creates new with display_name set
            val newDenomId = repository.getOrCreateDenominationId("Penny", "co_uk", "d")
            assertTrue(newDenomId.startsWith("denom_"))
            val fetchedPenny =
                database.collectiblesQueries
                    .getDenominationByNameOrDisplayNameAndCountry("Penny", "co_uk")
                    .executeAsOneOrNull()
            assertNotNull(fetchedPenny)
            assertEquals("Penny", fetchedPenny.display_name)
            assertEquals("d", fetchedPenny.symbol)
        }

    @Test
    fun testGetReferenceItemsByIds_emptyAndExisting() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_test", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_test", "United Kingdom", "GB", "UK")

            val emptyResult = repository.getReferenceItemsByIds(emptyList()).first()
            assertTrue(emptyResult.isEmpty())

            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "batch_item_1",
                    categoryId = CategoryId("cat_test"),
                    categoryCode = null, categoryName = null, countryId = CountryId("co_test"),
                    countryName = "United Kingdom", countryShortName = "UK",
                    title = "Batch 1", issueYear = 2020, issueDate = null, issueDateNum = null,
                    faceValue = null, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null, denominationDisplayName = null,
                    denominationIsSymbolPrefix = false, dataSourceId = null, dataSourceItemId = null,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "batch_item_2",
                    categoryId = CategoryId("cat_test"),
                    categoryCode = null, categoryName = null, countryId = CountryId("co_test"),
                    countryName = "United Kingdom", countryShortName = "UK",
                    title = "Batch 2", issueYear = 2021, issueDate = null, issueDateNum = null,
                    faceValue = null, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null, denominationDisplayName = null,
                    denominationIsSymbolPrefix = false, dataSourceId = null, dataSourceItemId = null,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                ),
            )

            val result = repository.getReferenceItemsByIds(listOf("batch_item_1", "batch_item_2", "non_existent")).first()
            assertEquals(2, result.size)
            assertTrue(result.any { it.id == "batch_item_1" })
            assertTrue(result.any { it.id == "batch_item_2" })
        }

    @Test
    fun testGetReferenceItemsByIds_chunkingOver500() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_chunk", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_chunk", "United Kingdom", "GB", "UK")

            // Insert 550 items across chunk boundary
            val ids = (1..550).map { "chunk_item_$it" }
            database.collectiblesQueries.transaction {
                ids.forEach { id ->
                    database.collectiblesQueries.insertReferenceItem(
                        id = id,
                        category_id = "cat_chunk",
                        country_id = "co_chunk",
                        title = "Chunk Item $id",
                        issue_year = 2024L,
                        issue_date = null,
                        issue_date_num = null,
                        face_value = null,
                        face_value_num = null,
                        denomination_id = null,
                        data_source_id = null,
                        data_source_item_id = null,
                        details = "{}",
                    )
                }
            }

            val fetched = repository.getReferenceItemsByIds(ids).first()
            assertEquals(550, fetched.size)
        }

    @Test
    fun testSearchReferenceItemsWithInventoryFieldDoesNotCrash() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_inv_fld", "code", "Stamps", "[]", "[]", null)
            repository.insertReferenceItem(createDummyItem("ref_safe_1", "Safe Stamp", "cat_inv_fld"))

            // Querying reference items with an inventory-only field (like status) must return empty list
            // without crashing with SQLite error "no such column: i.status".
            val results =
                repository.searchReferenceItemsPaged(
                    query = "status = WANTED",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_inv_fld",
                    sortQuery = null,
                ).first()

            assertEquals(0, results.size)
        }

    @Test
    fun testSearchReferenceItemIds() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_ids_test", "code", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_ids", "United Kingdom", "GB", "UK")

            val item1 = createDummyItem("ids_1", "Silver Sovereign", "cat_ids_test").copy(issueYear = 2020)
            val item2 = createDummyItem("ids_2", "Gold Sovereign", "cat_ids_test").copy(issueYear = 2021)
            val item3 = createDummyItem("ids_3", "Bronze Coin", "cat_ids_test").copy(issueYear = 2022)

            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)
            repository.insertReferenceItem(item3)

            val sovereignIds =
                repository.searchReferenceItemIds(
                    query = "Sovereign",
                    categoryId = "cat_ids_test",
                    sortQuery = "title ASC",
                ).first()

            assertEquals(listOf("ids_2", "ids_1"), sovereignIds)

            val sortedByYearDesc =
                repository.searchReferenceItemIds(
                    query = "",
                    categoryId = "cat_ids_test",
                    sortQuery = "issue_year DESC",
                ).first()

            assertEquals(listOf("ids_3", "ids_2", "ids_1"), sortedByYearDesc)
        }

    @Test
    fun testSearchReferenceItemsPaged_chunkingHandlesOver500Items() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_paged_chunk", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_paged_chunk", "United Kingdom", "GB", "UK")

            val ids = (1..600).map { "paged_chunk_$it" }
            database.collectiblesQueries.transaction {
                ids.forEach { id ->
                    database.collectiblesQueries.insertReferenceItem(
                        id = id,
                        category_id = "cat_paged_chunk",
                        country_id = "co_paged_chunk",
                        title = "Paged Chunk Item $id",
                        issue_year = 2024L,
                        issue_date = null,
                        issue_date_num = null,
                        face_value = null,
                        face_value_num = null,
                        denomination_id = null,
                        data_source_id = null,
                        data_source_item_id = null,
                        details = "{}",
                    )
                }
            }

            val paged =
                repository.searchReferenceItemsPaged(
                    query = "",
                    limit = 1000,
                    offset = 0,
                    categoryId = "cat_paged_chunk",
                    sortQuery = null,
                ).first()

            assertEquals(600, paged.size)

            val idsOnly =
                repository.searchReferenceItemIds(
                    query = "",
                    categoryId = "cat_paged_chunk",
                    sortQuery = null,
                ).first()

            assertEquals(600, idsOnly.size)
        }

    @Test
    fun testSearchReferenceItemIds_dynamicJsonSortAndBooleanBinds() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_dyn_json", "code_dyn", "Militaria", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_dyn", "United Kingdom", "GB", "UK")

            val itemA =
                createDummyItem("dyn_a", "Alpha Medal", "cat_dyn_json").copy(
                    details = mapOf("rarity" to "Common", "is_mint" to "true"),
                )
            val itemB =
                createDummyItem("dyn_b", "Beta Medal", "cat_dyn_json").copy(
                    details = mapOf("rarity" to "Ultra-Rare", "is_mint" to "false"),
                )
            val itemC =
                createDummyItem("dyn_c", "Gamma Medal", "cat_dyn_json").copy(
                    details = mapOf("rarity" to "Rare", "is_mint" to "true"),
                )

            repository.insertReferenceItem(itemA)
            repository.insertReferenceItem(itemB)
            repository.insertReferenceItem(itemC)

            // Test sorting by dynamic JSON detail attribute
            val sortedByRarityAsc =
                repository.searchReferenceItemIds(
                    query = "",
                    categoryId = "cat_dyn_json",
                    sortQuery = "rarity ASC",
                ).first()

            assertEquals(listOf("dyn_a", "dyn_c", "dyn_b"), sortedByRarityAsc)

            // Test query filtering by boolean bind
            val mintIds =
                repository.searchReferenceItemIds(
                    query = "is_mint:true",
                    categoryId = "cat_dyn_json",
                    sortQuery = "title ASC",
                ).first()

            assertEquals(listOf("dyn_a", "dyn_c"), mintIds)
        }

    @Test
    fun testEventsEmittedOnInsertAndUpdate() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher()
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val db = OmnixDatabase(driver)
            val eventBus = org.edranor.omnix.core.events.DefaultOmnixEventBus(this)
            val repo = ReferenceItemsRepository(db, driver, testDispatcher, eventBus = eventBus)

            val emittedEvents = mutableListOf<org.edranor.omnix.core.events.OmnixEvent>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    eventBus.events.collect { emittedEvents.add(it) }
                }
            testScheduler.runCurrent()

            val item =
                ReferenceItemModel(
                    id = "ref_event_test",
                    categoryId = CategoryId("cat_test"),
                    title = "Event Test Item",
                )
            repo.insertReferenceItem(item)

            repo.updateReferenceItem(
                id = "ref_event_test",
                title = "Updated Title",
                issueYear = 2026,
                issueDate = null,
                issueDateNum = null,
                faceValue = null,
                faceValueNum = null,
                denominationId = null,
                detailsJson = "{}",
                majorVariantRootSourceId = null,
                majorVariantRootSourceRef = null,
                minorVariantRootSourceId = null,
                minorVariantRootSourceRef = null,
                overprintRootSourceId = null,
                overprintRootSourceRef = null,
                catalogs = null,
                countryId = null,
                updateVariants = false,
            )
            testScheduler.runCurrent()

            assertEquals(2, emittedEvents.size)
            assertTrue(emittedEvents[0] is org.edranor.omnix.core.events.OmnixEvent.ItemImported)
            assertEquals("ref_event_test", (emittedEvents[0] as org.edranor.omnix.core.events.OmnixEvent.ItemImported).itemId)
            assertTrue(emittedEvents[1] is org.edranor.omnix.core.events.OmnixEvent.ItemUpdated)
            assertEquals("ref_event_test", (emittedEvents[1] as org.edranor.omnix.core.events.OmnixEvent.ItemUpdated).itemId)

            job.cancel()
        }
}

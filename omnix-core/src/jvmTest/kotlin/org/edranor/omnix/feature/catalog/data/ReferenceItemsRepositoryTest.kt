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
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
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
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepositoryImpl
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var tagRepository: TagRepository
    private lateinit var variantsRepository: VariantsRepository
    private lateinit var imageRepository: ImageRepository

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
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
            val insertedImage = assertNotNull(allImages.find { it.id == images[0].id })
            val insertedImageData = assertNotNull(insertedImage.imageData)
            assertEquals(dummyBytes.toList(), insertedImageData.toList())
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
    fun testDeleteReferenceItemsAndCategoryRemoveLinkedInventory() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertReferenceItem(createDummyItem("ref-1", "Stamp 1"))
            repository.insertReferenceItem(createDummyItem("ref-2", "Stamp 2"))
            repository.insertReferenceItem(createDummyItem("ref-3", "Stamp 3"))

            listOf("1", "2", "3").forEach { n ->
                driver.execute(
                    null,
                    "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv-$n', 'ref-$n', 'FOR_SALE');",
                    0,
                )
                driver.execute(
                    null,
                    "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('inv-$n', 5.0, 'GBP');",
                    0,
                )
                driver.execute(
                    null,
                    "INSERT INTO inventory_item_storefront (inventory_item_id, sku, target_channel, listing_status) " +
                        "VALUES ('inv-$n', 'SKU-$n', 'DIRECT', 'ACTIVE');",
                    0,
                )
            }

            fun countTable(sql: String): Long =
                driver.executeQuery(
                    identifier = null,
                    sql = sql,
                    mapper = { c: app.cash.sqldelight.db.SqlCursor ->
                        c.next()
                        app.cash.sqldelight.db.QueryResult.Value(c.getLong(0) ?: 0L)
                    },
                    parameters = 0,
                    binders = null,
                ).value

            // Single delete removes linked inventory + child rows
            repository.deleteReferenceItem("ref-1")
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv-1';"))
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item_financial WHERE inventory_item_id = 'inv-1';"))
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item_storefront WHERE inventory_item_id = 'inv-1';"))

            // Batch delete removes linked inventory + child rows
            repository.deleteReferenceItems(listOf("ref-2"))
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv-2';"))
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item_financial WHERE inventory_item_id = 'inv-2';"))

            // Category delete removes remaining linked inventory + child rows
            repository.deleteCategory("cat1")
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv-3';"))
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item_financial WHERE inventory_item_id = 'inv-3';"))
            assertEquals(0L, countTable("SELECT COUNT(*) FROM inventory_item_storefront WHERE inventory_item_id = 'inv-3';"))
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
            database.collectiblesQueries.insertPublisherCode("item-uk-1", "pub1", "SG 500", "SG ", 500.0, null)

            repository.insertReferenceItem(
                createDummyItem("item-uk-2", "UK King 1937").copy(
                    countryId = CountryId("co1"),
                    countryName = "United Kingdom",
                    issueYear = 1937,
                    catalogCode = "SG 400",
                ),
            )
            database.collectiblesQueries.insertPublisherCode("item-uk-2", "pub1", "SG 400", "SG ", 400.0, null)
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
    fun testGetFieldSuggestions_orderedAscendingAndSupportsLargeLists() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_years", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_test", "Test Country", "TC", "TC")

            // Insert 30 items with out-of-order years (1930 to 1959)
            val years = (1930..1959).toList().shuffled()
            for ((idx, yr) in years.withIndex()) {
                repository.insertReferenceItem(
                    createDummyItem("item_yr_$idx", "Stamp $yr").copy(
                        categoryId = CategoryId("cat_years"),
                        countryId = CountryId("co_test"),
                        issueYear = yr.toLong(),
                    ),
                )
            }

            val result = repository.getFieldSuggestions("year", "", "cat_years")
            // Must return all 30 years without being truncated at 20
            assertEquals(30, result.size)
            // Must be strictly ordered ascending
            val expected = (1930..1959).map { it.toString() }
            assertEquals(expected, result)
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

    @Test
    fun testCatalogCodeNaturalSorting() =
        runTest {
            val pubRepo = PublishersRepository(database, UnconfinedTestDispatcher(testScheduler))
            database.collectiblesQueries.insertCategory("cat_nat", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_nat", "Great Britain", "GB", "GB")
            database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)
            database.collectiblesQueries.insertCountryDefaultPublisher("co_nat", "cat_nat", "pub_sg")

            // Insert GB 1142
            repository.insertReferenceItem(
                createDummyItem("item-1142", "Stamp 1142").copy(
                    categoryId = CategoryId("cat_nat"),
                    countryId = CountryId("co_nat"),
                    catalogCode = "GB 1142",
                ),
            )
            pubRepo.insertPublisherCode("item-1142", "pub_sg", "GB 1142")

            // Insert GB 516
            repository.insertReferenceItem(
                createDummyItem("item-516", "Stamp 516").copy(
                    categoryId = CategoryId("cat_nat"),
                    countryId = CountryId("co_nat"),
                    catalogCode = "GB 516",
                ),
            )
            pubRepo.insertPublisherCode("item-516", "pub_sg", "GB 516")

            // Insert GB 516a
            repository.insertReferenceItem(
                createDummyItem("item-516a", "Stamp 516a").copy(
                    categoryId = CategoryId("cat_nat"),
                    countryId = CountryId("co_nat"),
                    catalogCode = "GB 516a",
                ),
            )
            pubRepo.insertPublisherCode("item-516a", "pub_sg", "GB 516a")

            // Search with natural sort ASC
            val ascItems =
                repository.searchReferenceItemsPaged(
                    "",
                    10,
                    0,
                    categoryId = "cat_nat",
                    sortQuery = "Catalog Ref ASC",
                ).first()

            val ascCodes = ascItems.map { it.catalogCode }
            assertEquals(listOf("GB 516", "GB 516a", "GB 1142"), ascCodes)

            // Search with natural sort DESC
            val descItems =
                repository.searchReferenceItemsPaged(
                    "",
                    10,
                    0,
                    categoryId = "cat_nat",
                    sortQuery = "Catalog Ref DESC",
                ).first()

            val descCodes = descItems.map { it.catalogCode }
            assertEquals(listOf("GB 1142", "GB 516a", "GB 516"), descCodes)
        }

    @Test
    fun testSectionFilteringDifferentiatesMonarchChangeInSameYear() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher()
            val sectionRepo = CatalogSectionRepository(database, testDispatcher)

            database.collectiblesQueries.insertCategory("cat_gb_stamps", "gb_stamps", "GB Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb_monarch", "Great Britain", "GB", "United Kingdom")

            // 1. King George V reigned until 20 Jan 1936
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgv",
                    categoryId = "cat_gb_stamps",
                    countryId = "co_gb_monarch",
                    name = "King George V",
                    startDate = "1910-05-06",
                    endDate = "1936-01-20",
                ),
            )

            // 2. King Edward VIII reigned 20 Jan 1936 to 11 Dec 1936
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_keviii",
                    categoryId = "cat_gb_stamps",
                    countryId = "co_gb_monarch",
                    name = "King Edward VIII",
                    startDate = "1936-01-20",
                    endDate = "1936-12-11",
                ),
            )

            // 3. King George VI reigned 11 Dec 1936 to 6 Feb 1952
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = "cat_gb_stamps",
                    countryId = "co_gb_monarch",
                    name = "King George VI",
                    startDate = "1936-12-11",
                    endDate = "1952-02-06",
                ),
            )

            // Seed 3 stamps, all issued in 1936 but on distinct dates under different monarchs
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_kgv_1936",
                    categoryId = CategoryId("cat_gb_stamps"),
                    countryId = CountryId("co_gb_monarch"),
                    title = "KGV Photogravure 1d",
                    issueYear = 1936,
                    issueDate = "1936-01-10",
                    issueDateNum = 19360110,
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_keviii_1936",
                    categoryId = CategoryId("cat_gb_stamps"),
                    countryId = CountryId("co_gb_monarch"),
                    title = "KEVIII 1/2d Green",
                    issueYear = 1936,
                    issueDate = "1936-09-01",
                    issueDateNum = 19360901,
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_kgvi_1936",
                    categoryId = CategoryId("cat_gb_stamps"),
                    countryId = CountryId("co_gb_monarch"),
                    title = "KGVI Coronation Preparation",
                    issueYear = 1936,
                    issueDate = "1936-12-15",
                    issueDateNum = 19361215,
                ),
            )

            // Filter by King George V -> only stamp_kgv_1936 should match
            val kgvResults =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_kgv\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_gb_stamps",
                ).first()
            assertEquals(1, kgvResults.size)
            assertEquals("stamp_kgv_1936", kgvResults[0].id)

            // Filter by King Edward VIII -> only stamp_keviii_1936 should match
            val keviiiResults =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_keviii\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_gb_stamps",
                ).first()
            assertEquals(1, keviiiResults.size)
            assertEquals("stamp_keviii_1936", keviiiResults[0].id)

            // Filter by King George VI -> only stamp_kgvi_1936 should match
            val kgviResults =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_kgvi\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_gb_stamps",
                ).first()
            assertEquals(1, kgviResults.size)
            assertEquals("stamp_kgvi_1936", kgviResults[0].id)
        }

    @Test
    fun testSectionFilteringExplicitSetSectionTakesPrecedenceOverDateRangeOverlap() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher()
            val sectionRepo = CatalogSectionRepository(database, testDispatcher)
            val setRepo = CollectibleSetRepository(database, testDispatcher)

            database.collectiblesQueries.insertCategory("cat_gb_stamps_2", "gb_stamps_2", "GB Stamps 2", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb_monarch_2", "Great Britain 2", "GB2", "United Kingdom")

            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgv_2",
                    categoryId = "cat_gb_stamps_2",
                    countryId = "co_gb_monarch_2",
                    name = "King George V",
                    startDate = "1910-05-06",
                    endDate = "1936-01-20",
                ),
            )
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_keviii_2",
                    categoryId = "cat_gb_stamps_2",
                    countryId = "co_gb_monarch_2",
                    name = "King Edward VIII",
                    startDate = "1936-01-20",
                    endDate = "1936-12-11",
                ),
            )

            // A KGV stamp issued in February 1936 (after George V's death on Jan 20)
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_kgv_posthumous",
                    categoryId = CategoryId("cat_gb_stamps_2"),
                    countryId = CountryId("co_gb_monarch_2"),
                    title = "KGV 1 1/2d Photogravure issued Feb 1936",
                    issueYear = 1936,
                    issueDate = "1936-02-15",
                    issueDateNum = 19360215,
                ),
            )

            // The stamp belongs to a set explicitly assigned to King George V
            val setId =
                setRepo.saveSet(
                    org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                        id = "",
                        categoryId = "cat_gb_stamps_2",
                        countryId = "co_gb_monarch_2",
                        name = "KGV Photogravure Issues",
                        sectionId = "sec_kgv_2",
                    ),
                )
            setRepo.addItemToSet(setId, "stamp_kgv_posthumous")
            setRepo.assignSectionToSetItems(setId, "sec_kgv_2")

            // Querying Edward VIII must NOT return the posthumous KGV stamp even though its date is Feb 1936
            val keviiiResults =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_keviii_2\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_gb_stamps_2",
                ).first()
            assertTrue(keviiiResults.isEmpty(), "Posthumous KGV stamp should not match KEVIII when its set is assigned to KGV")

            // Querying King George V must return the stamp via its set
            val kgvResults =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_kgv_2\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_gb_stamps_2",
                ).first()
            assertEquals(1, kgvResults.size)
            assertEquals("stamp_kgv_posthumous", kgvResults[0].id)
        }

    @Test
    fun testSectionFilteringEffectiveDatesOverrideReignDates() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_eff_test", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_eff_test", "United Kingdom", "GB", "UK")

            val sectionRepo = CatalogSectionRepository(database)

            // Section 1: King George V - reigned until 1936-01-20, but stamps issued until 1936-08-31
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_kgv_eff",
                    categoryId = "cat_eff_test",
                    countryId = "co_eff_test",
                    name = "King George V",
                    startDate = "1910-05-06",
                    endDate = "1936-01-20",
                    startDateNum = 19100506,
                    endDateNum = 19360120,
                    effectiveStartDate = "1910-05-06",
                    effectiveEndDate = "1936-08-31",
                    effectiveStartDateNum = 19100506,
                    effectiveEndDateNum = 19360831,
                ),
            )

            // Section 2: King Edward VIII - reigned 1936-01-20 to 1936-12-11, but stamps issued from 1936-09-01
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_keviii_eff",
                    categoryId = "cat_eff_test",
                    countryId = "co_eff_test",
                    name = "King Edward VIII",
                    startDate = "1936-01-20",
                    endDate = "1936-12-11",
                    startDateNum = 19360120,
                    endDateNum = 19361211,
                    effectiveStartDate = "1936-09-01",
                    effectiveEndDate = "1936-12-11",
                    effectiveStartDateNum = 19360901,
                    effectiveEndDateNum = 19361211,
                ),
            )

            // Standalone stamp issued Feb 1936 (during Edward VIII reign, but KGV stamp emissions)
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_feb_1936",
                    categoryId = CategoryId("cat_eff_test"),
                    countryId = CountryId("co_eff_test"),
                    title = "KGV 1 1/2d Brown - Issued Feb 1936",
                    issueYear = 1936,
                    issueDate = "1936-02-15",
                    issueDateNum = 19360215,
                ),
            )

            // Standalone stamp issued Sept 1936 (KEVIII emission)
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_sep_1936",
                    categoryId = CategoryId("cat_eff_test"),
                    countryId = CountryId("co_eff_test"),
                    title = "KEVIII 1/2d Green - Issued Sep 1936",
                    issueYear = 1936,
                    issueDate = "1936-09-01",
                    issueDateNum = 19360901,
                ),
            )

            // Querying King Edward VIII:
            // Must return stamp_sep_1936 and MUST NOT return stamp_feb_1936
            val keviiiItems =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_keviii_eff\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_eff_test",
                ).first()
            assertEquals(1, keviiiItems.size)
            assertEquals("stamp_sep_1936", keviiiItems[0].id)

            // Querying King George V:
            // Must return stamp_feb_1936 because effectiveEndDate is 1936-08-31
            val kgvItems =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_kgv_eff\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_eff_test",
                ).first()
            assertEquals(1, kgvItems.size)
            assertEquals("stamp_feb_1936", kgvItems[0].id)
        }

    @Test
    fun testParentSectionMatchesItemsInChildSections() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_hierarchy_test", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_hierarchy_test", "United Kingdom", "GB", "UK")

            val sectionRepo = CatalogSectionRepository(database)

            // Parent section: Queen Victoria
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_victoria",
                    categoryId = "cat_hierarchy_test",
                    countryId = "co_hierarchy_test",
                    name = "Queen Victoria",
                    startYear = 1840,
                    endYear = 1901,
                ),
            )

            // Child section: Line-Engraved Issues
            sectionRepo.saveSection(
                CatalogSectionModel(
                    id = "sec_line_engraved",
                    categoryId = "cat_hierarchy_test",
                    countryId = "co_hierarchy_test",
                    name = "Line-Engraved Issues",
                    parentSectionId = "sec_victoria",
                    startYear = 1840,
                    endYear = 1879,
                ),
            )

            // Set in Child Section
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_penny_black",
                category_id = "cat_hierarchy_test",
                country_id = "co_hierarchy_test",
                name = "1840 Penny Black Issue",
                code = null,
                set_type = "DEFINITIVE",
                description = null,
                start_year = 1840,
                end_year = 1840,
                expected_items_count = 1,
                is_auto_discovered = 0,
                is_imported = 0,
                parent_set_id = null,
            )

            // Set in Parent Section directly
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_jubilee",
                category_id = "cat_hierarchy_test",
                country_id = "co_hierarchy_test",
                name = "1887 Jubilee Issue",
                code = null,
                set_type = "COMMEMORATIVE",
                description = null,
                start_year = 1887,
                end_year = 1887,
                expected_items_count = 1,
                is_auto_discovered = 0,
                is_imported = 0,
                parent_set_id = null,
            )

            // Items
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_penny_black",
                    categoryId = CategoryId("cat_hierarchy_test"),
                    countryId = CountryId("co_hierarchy_test"),
                    sectionId = "sec_line_engraved",
                    title = "1840 1d Penny Black",
                    issueYear = 1840,
                ),
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_penny_black", "item_penny_black", 1)

            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_jubilee",
                    categoryId = CategoryId("cat_hierarchy_test"),
                    countryId = CountryId("co_hierarchy_test"),
                    sectionId = "sec_victoria",
                    title = "1887 1/2d Vermilion Jubilee",
                    issueYear = 1887,
                ),
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_jubilee", "item_jubilee", 1)

            // 1. Querying child section by ID returns ONLY child item
            val childById =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_line_engraved\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_hierarchy_test",
                ).first()
            assertEquals(1, childById.size)
            assertEquals("item_penny_black", childById[0].id)

            // 2. Querying parent section by ID returns BOTH parent and child items
            val parentById =
                repository.searchReferenceItemsPaged(
                    query = "section_id:\"sec_victoria\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_hierarchy_test",
                ).first()
            assertEquals(2, parentById.size)
            val parentByIdIds = parentById.map { it.id }.toSet()
            assertTrue(parentByIdIds.contains("item_penny_black"))
            assertTrue(parentByIdIds.contains("item_jubilee"))

            // 3. Querying child section by name returns ONLY child item
            val childByName =
                repository.searchReferenceItemsPaged(
                    query = "section:\"Line-Engraved Issues\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_hierarchy_test",
                ).first()
            assertEquals(1, childByName.size)
            assertEquals("item_penny_black", childByName[0].id)

            // 4. Querying parent section by name returns BOTH parent and child items
            val parentByName =
                repository.searchReferenceItemsPaged(
                    query = "section:\"Queen Victoria\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_hierarchy_test",
                ).first()
            assertEquals(2, parentByName.size)
            val parentByNameIds = parentByName.map { it.id }.toSet()
            assertTrue(parentByNameIds.contains("item_penny_black"))
            assertTrue(parentByNameIds.contains("item_jubilee"))
        }

    @Test
    fun testParentSetQueryMatchesItemsInChildSubSets() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_set_test", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_set_test", "United Kingdom", "GB", "UK")

            // Parent Set: "Definitive Issues"
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_parent_definitives",
                category_id = "cat_set_test",
                country_id = "co_set_test",
                name = "Definitive Issues",
                code = null,
                set_type = "DEFINITIVE",
                description = null,
                start_year = 1902,
                end_year = 1913,
                expected_items_count = null,
                is_auto_discovered = 0,
                is_imported = 0,
                parent_set_id = null,
            )

            // Child Sub-Set: "1911-13 Somerset House"
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_child_somerset",
                category_id = "cat_set_test",
                country_id = "co_set_test",
                name = "1911-13 Somerset House",
                code = null,
                set_type = "DEFINITIVE",
                description = null,
                start_year = 1911,
                end_year = 1913,
                expected_items_count = null,
                is_auto_discovered = 0,
                is_imported = 0,
                parent_set_id = "set_parent_definitives",
            )

            // Direct item in parent set
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_edward_direct",
                    categoryId = CategoryId("cat_set_test"),
                    countryId = CountryId("co_set_test"),
                    title = "1902 1d Edward VII",
                    issueYear = 1902,
                ),
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_parent_definitives", "item_edward_direct", 1)

            // Item in child sub-set
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_somerset_child",
                    categoryId = CategoryId("cat_set_test"),
                    countryId = CountryId("co_set_test"),
                    title = "1911 1/2d Somerset House",
                    issueYear = 1911,
                ),
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_child_somerset", "item_somerset_child", 1)

            // 1. Querying child sub-set by ID returns ONLY child item
            val childById =
                repository.searchReferenceItemsPaged(
                    query = "set_id:\"set_child_somerset\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_set_test",
                ).first()
            assertEquals(1, childById.size)
            assertEquals("item_somerset_child", childById[0].id)

            // 2. Querying parent set by ID returns BOTH parent direct item and child sub-set item
            val parentById =
                repository.searchReferenceItemsPaged(
                    query = "set_id:\"set_parent_definitives\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_set_test",
                ).first()
            assertEquals(2, parentById.size)
            val parentByIdIds = parentById.map { it.id }.toSet()
            assertTrue(parentByIdIds.contains("item_edward_direct"))
            assertTrue(parentByIdIds.contains("item_somerset_child"))

            // 3. Querying child sub-set by name returns ONLY child item
            val childByName =
                repository.searchReferenceItemsPaged(
                    query = "set:\"1911-13 Somerset House\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_set_test",
                ).first()
            assertEquals(1, childByName.size)
            assertEquals("item_somerset_child", childByName[0].id)

            // 4. Querying parent set by name returns BOTH parent direct item and child sub-set item
            val parentByName =
                repository.searchReferenceItemsPaged(
                    query = "set:\"Definitive Issues\"",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_set_test",
                ).first()
            assertEquals(2, parentByName.size)
            val parentByNameIds = parentByName.map { it.id }.toSet()
            assertTrue(parentByNameIds.contains("item_edward_direct"))
            assertTrue(parentByNameIds.contains("item_somerset_child"))
        }

    @Test
    fun testUpdateReferenceItemSectionDirectly() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_direct_sec", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_direct_target",
                category_id = "cat_direct_sec",
                country_id = null,
                parent_section_id = null,
                name = "Direct Section Target",
                display_name = "DST",
                code = "DST",
                start_year = 1920,
                end_year = 1930,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "Direct Section",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_direct_sec_test",
                    categoryId = CategoryId("cat_direct_sec"),
                    title = "Stamp without initial section",
                    issueYear = 1910,
                ),
            )

            val before = repository.getReferenceItemById("stamp_direct_sec_test").first()
            kotlin.test.assertNull(before?.sectionId)

            repository.updateReferenceItemSection("stamp_direct_sec_test", "sec_direct_target")

            val after = repository.getReferenceItemById("stamp_direct_sec_test").first()
            assertNotNull(after)
            assertEquals("sec_direct_target", after.sectionId)
            assertEquals("Direct Section Target", after.sectionName)
            assertEquals("DST", after.sectionDisplayName)

            // Clearing section to null
            repository.updateReferenceItemSection("stamp_direct_sec_test", null)
            val cleared = repository.getReferenceItemById("stamp_direct_sec_test").first()
            kotlin.test.assertNull(cleared?.sectionId)
            kotlin.test.assertNull(cleared?.sectionName)
        }

    @Test
    fun testAutoAssignSectionOnInsertReferenceItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_auto_sec", "code", "Auto Sec Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_auto", "Auto Land", "AL", "AL")

            database.collectiblesQueries.insertCatalogSection(
                id = "sec_auto_1930s",
                category_id = "cat_auto_sec",
                country_id = "co_auto",
                parent_section_id = null,
                name = "1930s Era",
                display_name = "30s",
                code = "SEC30",
                start_year = 1930L,
                end_year = 1939L,
                start_date = "1930-01-01",
                end_date = "1939-12-31",
                start_date_num = 19300101L,
                end_date_num = 19391231L,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "1930s Era",
                country_group_id = null,
                applies_to_all_countries = 0L,
            )

            // Test resolveSectionId directly
            val resolved =
                repository.resolveSectionId(
                    categoryId = "cat_auto_sec",
                    countryId = "co_auto",
                    issueDateNum = 19350601L,
                    issueYear = 1935L,
                )
            assertEquals("sec_auto_1930s", resolved)

            // Auto-assign on insert when sectionId is null
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_auto_assigned",
                    categoryId = CategoryId("cat_auto_sec"),
                    countryId = CountryId("co_auto"),
                    title = "1935 Stamp",
                    issueYear = 1935L,
                    issueDate = "1935-06-01",
                    issueDateNum = 19350601L,
                ),
            )
            val autoItem = repository.getReferenceItemById("item_auto_assigned").first()
            assertNotNull(autoItem)
            assertEquals("sec_auto_1930s", autoItem.sectionId)
            assertEquals("1930s Era", autoItem.sectionName)

            // When sectionId is explicitly provided, it should not be overwritten
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_explicit_override",
                category_id = "cat_auto_sec",
                country_id = null,
                parent_section_id = null,
                name = "Special Override",
                display_name = "SO",
                code = "SO",
                start_year = null,
                end_year = null,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 2,
                section_type = "SPECIALTY",
                description = "Special",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_explicit_sec",
                    categoryId = CategoryId("cat_auto_sec"),
                    countryId = CountryId("co_auto"),
                    sectionId = "sec_explicit_override",
                    title = "Explicit Section Stamp",
                    issueYear = 1935L,
                ),
            )
            val explicitItem = repository.getReferenceItemById("item_explicit_sec").first()
            assertNotNull(explicitItem)
            assertEquals("sec_explicit_override", explicitItem.sectionId)
        }

    @Test
    fun testItemCountsByCountryAndSection_properlyScopesCountsPerCountry() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCountry("co_sr", "Southern Rhodesia", "SR", "Southern Rhodesia")

            // Insert universal sections (country_id = null)
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qv",
                category_id = "cat_stamps",
                country_id = null,
                parent_section_id = null,
                name = "Queen Victoria",
                display_name = "QV",
                code = "QV",
                start_year = 1840,
                end_year = 1901,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "QV",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_kgv",
                category_id = "cat_stamps",
                country_id = null,
                parent_section_id = null,
                name = "King George V",
                display_name = "KGV",
                code = "KGV",
                start_year = 1910,
                end_year = 1936,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 2,
                section_type = "TEMPORAL",
                description = "KGV",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            // Insert 2 items for Great Britain in QV
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "ri_gb_1",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_qv",
                    title = "Penny Black",
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "ri_gb_2",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_qv",
                    title = "2d Blue",
                ),
            )

            // Insert 1 item for Southern Rhodesia in KGV
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "ri_sr_1",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_sr"),
                    sectionId = "sec_kgv",
                    title = "SR 1924 1/2d KGV",
                ),
            )

            val countsByCountryAndSection = repository.getItemCountsByCountryAndSection("cat_stamps").first()

            // Great Britain QV should be 2
            assertEquals(2L, countsByCountryAndSection["co_gb" to "sec_qv"])
            // Southern Rhodesia KGV should be 1
            assertEquals(1L, countsByCountryAndSection["co_sr" to "sec_kgv"])

            // Southern Rhodesia must NOT be credited with QV items (should be null / 0)
            assertEquals(null, countsByCountryAndSection["co_sr" to "sec_qv"])
            // Great Britain must NOT be credited with SR KGV items (should be null / 0)
            assertEquals(null, countsByCountryAndSection["co_gb" to "sec_kgv"])

            // Verify global count function still aggregates across all countries
            val globalSectionCounts = repository.getItemCountsBySection("cat_stamps").first()
            assertEquals(2L, globalSectionCounts["sec_qv"])
            assertEquals(1L, globalSectionCounts["sec_kgv"])
        }

    @Test
    fun testBackfillSectionIds_populatesMissingSectionIdsAndHarmonizesCounts() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps_backfill", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "Great Britain")

            // Insert section QV (1840 - 1901)
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qv_bf",
                category_id = "cat_stamps_backfill",
                country_id = null,
                parent_section_id = null,
                name = "Queen Victoria",
                display_name = "QV",
                code = "QV",
                start_year = 1840,
                end_year = 1901,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "QV",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            // 2 items with explicit section
            for (i in 1..2) {
                repository.insertReferenceItem(
                    ReferenceItemModel(
                        id = "ri_explicit_$i",
                        categoryId = CategoryId("cat_stamps_backfill"),
                        countryId = CountryId("co_gb"),
                        sectionId = "sec_qv_bf",
                        title = "QV Explicit $i",
                        issueYear = 1850,
                    ),
                )
            }

            // 37 items with NULL section_id inserted directly (simulating pre-section import)
            for (i in 1..37) {
                database.collectiblesQueries.insertReferenceItem(
                    id = "ri_unassigned_$i",
                    category_id = "cat_stamps_backfill",
                    country_id = "co_gb",
                    title = "QV Unassigned $i",
                    issue_year = 1880,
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

            // Before backfill, only the 2 explicit items are counted
            val countsBefore = repository.getItemCountsByCountryAndSection("cat_stamps_backfill").first()
            assertEquals(2L, countsBefore["co_gb" to "sec_qv_bf"])

            // Execute backfill
            repository.backfillSectionIds("cat_stamps_backfill")

            // After backfill, all 39 items are counted
            val countsAfter = repository.getItemCountsByCountryAndSection("cat_stamps_backfill").first()
            assertEquals(39L, countsAfter["co_gb" to "sec_qv_bf"])

            // Verify individual item has its section_id populated
            val sampleItem = repository.getReferenceItemById("ri_unassigned_1").first()
            assertNotNull(sampleItem)
            assertEquals("sec_qv_bf", sampleItem.sectionId)
        }

    @Test
    fun testInsertAndUpdateReferenceItemWithInscriptionAndAdditionalText() =
        runTest {
            val item =
                createDummyItem("item_insc_test", "Two Shillings St Pauls").copy(
                    faceValue = "2/-",
                    faceValueNum = 24.0,
                    faceValueInscription = "TWO SHILLINGS",
                    additionalText = "ST. PAUL'S CATHEDRAL",
                )
            repository.insertReferenceItem(item)

            val retrieved = repository.getReferenceItemById("item_insc_test").first()
            assertNotNull(retrieved)
            assertEquals("2/-", retrieved.faceValue)
            assertEquals(24.0, retrieved.faceValueNum)
            assertEquals("TWO SHILLINGS", retrieved.faceValueInscription)
            assertEquals("ST. PAUL'S CATHEDRAL", retrieved.additionalText)

            // Update with new inscription and additional text
            repository.updateReferenceItem(
                id = "item_insc_test",
                title = "Updated Coin",
                issueYear = 1953L,
                issueDate = "1953-06-02",
                issueDateNum = 19530602L,
                faceValue = "2/6",
                faceValueNum = 30.0,
                faceValueInscription = "HALF CROWN",
                additionalText = "CORONATION",
                denominationId = null,
                detailsJson = "{}",
            )

            val updated = repository.getReferenceItemById("item_insc_test").first()
            assertNotNull(updated)
            assertEquals("2/6", updated.faceValue)
            assertEquals(30.0, updated.faceValueNum)
            assertEquals("HALF CROWN", updated.faceValueInscription)
            assertEquals("CORONATION", updated.additionalText)
        }
}

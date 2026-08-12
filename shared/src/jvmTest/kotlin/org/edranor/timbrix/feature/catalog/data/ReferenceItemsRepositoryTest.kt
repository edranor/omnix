package org.edranor.timbrix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ReferenceItemsRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
    }

    @Test
    fun testGetDistinctDetailKeys() =
        runTest {
            // First ensure a category and country exists to satisfy foreign keys
            database.collectiblesQueries.insertCategory("cat1", "Stamps", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            // Item 1
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item1",
                    categoryId = "cat1",
                    countryId = "co1",
                    countryName = "United Kingdom",
                    countryShortName = "UK",
                    title = "Stamp 1",
                    issueYear = 2000,
                    issueDate = "2000-01-01",
                    issueDateNum = 20000101L,
                    faceValue = "1.00",
                    faceValueNum = 1.0,
                    denominationId = "d1",
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    sourceId = "src_colnect",
                    sourceRef = "c1",
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details =
                        buildJsonObject {
                            put("Watermark", "Crown")
                            put("Color", "Red")
                        },
                ),
            )

            // Item 2
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item2",
                    categoryId = "cat1",
                    countryId = "co1",
                    countryName = "United Kingdom",
                    countryShortName = "UK",
                    title = "Stamp 2",
                    issueYear = 2001,
                    issueDate = "2001-01-01",
                    issueDateNum = 20010101L,
                    faceValue = "2.00",
                    faceValueNum = 2.0,
                    denominationId = "d1",
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    sourceId = "src_colnect",
                    sourceRef = "c2",
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details =
                        buildJsonObject {
                            put("Color", "Blue")
                            put("Printer", "Harrison & Sons")
                        },
                ),
            )

            // Call getDistinctDetailKeys
            val keys = repository.getDistinctDetailKeys()

            // Assert keys are correctly deduplicated and sorted alphabetically
            assertEquals(listOf("Color", "Printer", "Watermark"), keys)
        }

    @Test
    fun testDataSources() =
        runTest {
            // Test that ensureDataSourceExists inserts successfully
            repository.ensureDataSourceExists("src_colnect", "Colnect", "https://colnect.com")

            // Test that ensuring again with same ID does not fail
            repository.ensureDataSourceExists("src_colnect", "Colnect Updated", "https://colnect.com/updated")

            // Test that we can get all data sources
            val sources = repository.getAllDataSources()
            assertEquals(1, sources.size)
            assertEquals("src_colnect", sources[0].id)
            assertEquals("Colnect Updated", sources[0].name)
            assertEquals("https://colnect.com/updated", sources[0].base_url)

            // Test inserting another source
            repository.ensureDataSourceExists("src_other", "Other", null)
            val allSources = repository.getAllDataSources()
            assertEquals(2, allSources.size)
        }

    @Test
    fun testInsertImage() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "Stamps", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            val itemId = "item_for_image"
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = itemId,
                    categoryId = "cat1",
                    countryId = "co1",
                    countryName = "United Kingdom",
                    countryShortName = "UK",
                    title = "Stamp with Image",
                    issueYear = 2000,
                    issueDate = "2000-01-01",
                    issueDateNum = 20000101L,
                    faceValue = "1.00",
                    faceValueNum = 1.0,
                    denominationId = "d1",
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    sourceId = "src_colnect",
                    sourceRef = "c_image",
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = buildJsonObject { },
                ),
            )

            val dummyBytes = byteArrayOf(1, 2, 3, 4, 5)
            repository.insertImage(itemId, dummyBytes, "DATABASE_BLOB")

            val image = database.collectiblesQueries.getPrimaryImageForReferenceItem(itemId).executeAsOneOrNull()
            assertEquals("DATABASE_BLOB", image?.image_path)
            assertEquals(5, image?.image_data?.size)
            assertEquals(dummyBytes.toList(), image?.image_data?.toList())
        }
}

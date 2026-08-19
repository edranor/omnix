package org.edranor.timbrix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.runBlocking
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BulkImageImportUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: TimbrixDatabase
    private lateinit var useCase: BulkImageImportUseCase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)
        useCase = BulkImageImportUseCase(database)

        // Setup initial data for testing

        // Insert category and country to satisfy constraints if needed
        database.collectiblesQueries.insertCategory("CAT-1", "code", "Stamps", "[]", null)

        // Insert a datasource
        database.collectiblesQueries.insertDataSource("DS-1", "Colnect", "Cn", "http://colnect.com")

        // Insert a reference item
        database.collectiblesQueries.insertReferenceItem(
            id = "ITEM-1",
            category_id = "CAT-1",
            country_id = null,
            title = "Test Item",
            issue_year = null,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            source_id = "DS-1",
            source_ref = "12345",
            major_variant_root_source_id = null,
            major_variant_root_source_ref = null,
            minor_variant_root_source_id = null,
            minor_variant_root_source_ref = null,
            overprint_root_source_id = null,
            overprint_root_source_ref = null,
            details = "{}",
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `test valid filename imports successfully and creates new image`() =
        runBlocking {
            val result = useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))
            assertNull(result) // Success returns null

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, images.size)
            assertEquals("front", images[0].original_filename)
            // Check image data
            assertEquals(3, images[0].image_data?.size)
        }

    @Test
    fun `test invalid filename format returns error`() =
        runBlocking {
            val result = useCase.processImage("invalid_name.jpg", byteArrayOf())
            assertEquals("Invalid filename format", result)
        }

    @Test
    fun `test unknown data source returns error`() =
        runBlocking {
            val result = useCase.processImage("UnknownSource-12345-front.jpg", byteArrayOf())
            assertEquals("Data source 'UnknownSource' not found", result)
        }

    @Test
    fun `test unknown reference item returns error`() =
        runBlocking {
            val result = useCase.processImage("Colnect-99999-front.jpg", byteArrayOf())
            assertEquals("Item with ref '99999' not found", result)
        }

    @Test
    fun `test valid filename updates existing image`() =
        runBlocking {
            // First insert
            useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1, 2, 3))

            // Second insert with same original filename
            val result = useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(4, 5, 6))
            assertNull(result) // Success returns null

            val images = database.collectiblesQueries.getImagesForReferenceItem("ITEM-1").executeAsList()
            assertEquals(1, images.size) // Should still be 1
            assertEquals("front", images[0].original_filename)

            // Check image data was updated
            val updatedData = database.collectiblesQueries.getImageByOriginalFilename("ITEM-1", "front").executeAsOneOrNull()
            assertNotNull(updatedData)
            assertEquals(3, updatedData.image_data?.size)
            assertEquals(4.toByte(), updatedData.image_data?.get(0))
        }
}

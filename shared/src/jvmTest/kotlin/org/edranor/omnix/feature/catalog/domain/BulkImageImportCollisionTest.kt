package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.database.OmnixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class BulkImageImportCollisionTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var useCase: BulkImageImportUseCase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        useCase = BulkImageImportUseCase(database)
        database.collectiblesQueries.insertCategory("CAT-1", "code", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertDataSource("DS-1", "Colnect", "Cn")

        // Exact match item (e.g. a stamp)
        database.collectiblesQueries.insertReferenceItem(
            id = "ITEM-EXACT",
            category_id = "CAT-1", country_id = null, title = "Exact",
            issue_year = null, issue_date = null, issue_date_num = null, face_value = null,
            face_value_num = null, denomination_id = null, source_id = "DS-1",
            source_ref = "12345",
            major_variant_root_source_id = null, major_variant_root_source_ref = null,
            minor_variant_root_source_id = null, minor_variant_root_source_ref = null,
            overprint_root_source_id = null, overprint_root_source_ref = null, details = "{}",
        )
        // Hash matched item (e.g. a coin)
        database.collectiblesQueries.insertReferenceItem(
            id = "ITEM-HASH",
            category_id = "CAT-1", country_id = null, title = "Hash",
            issue_year = null, issue_date = null, issue_date_num = null, face_value = null,
            face_value_num = null, denomination_id = null, source_id = "DS-1",
            source_ref = "12345_a1b2c3d4",
            major_variant_root_source_id = null, major_variant_root_source_ref = null,
            minor_variant_root_source_id = null, minor_variant_root_source_ref = null,
            overprint_root_source_id = null, overprint_root_source_ref = null, details = "{}",
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testExactMatchDoesNotApplyToHash() =
        runBlocking {
            useCase.processImage("Colnect-12345-front.jpg", byteArrayOf(1))

            val exactImages = database.collectiblesQueries.getImagesForReferenceItem("ITEM-EXACT").executeAsList()
            assertEquals(1, exactImages.size, "Exact item should get the image")

            val hashImages = database.collectiblesQueries.getImagesForReferenceItem("ITEM-HASH").executeAsList()
            assertEquals(0, hashImages.size, "Hash item should NOT get the image if exact match exists")
        }
}

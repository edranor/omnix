package org.edranor.timbrix.importer

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.CountriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimbrixCsvImporterTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var importer: TimbrixCsvImporter

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        importer =
            TimbrixCsvImporter(
                CategoriesRepository(database),
                CountriesRepository(database),
                PublishersRepository(database),
                ReferenceItemsRepository(database, driver),
                DataSourcesRepository(database),
            )
    }

    @Test
    fun testImportCsv() =
        runTest {
            val csv =
                """
                Source:Timbrix
                Version:1.0
                DbSchemaVersion:1
                Category:Stamps
                "Id","Title","Category","Country","Denomination","Source","Year","Issue Date","Face Value","Catalog Codes","timbrix_category","timbrix_country","timbrix_denomination","timbrix_source"
                "item_1","Test Stamp","Stamps","Testland","","Timbrix Native","2023","2023-01-01","10","","","","",""
                """.trimIndent()

            val result = importer.importCsv(csv)

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("Test Stamp", items[0].title)
            assertEquals(2023L, items[0].issueYear)
        }
}

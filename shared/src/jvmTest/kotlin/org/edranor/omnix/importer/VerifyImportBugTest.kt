package org.edranor.omnix.importer

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.Test

class VerifyImportBugTest {
    @Test
    fun testColnectImportCreatesNoOmnixSource() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)

            val dataSourcesRepository = DataSourcesRepository(database)
            val importer =
                OmnixJsonImporter(
                    CategoriesRepository(database, CategoryGradingDefaultsManager(null)),
                    CountriesRepository(database),
                    PublishersRepository(database),
                    ReferenceItemsRepository(database, driver),
                    dataSourcesRepository,
                )

            CategoriesRepository(database, CategoryGradingDefaultsManager(null))
                .ensureCategoryExists("stamps", "Stamps")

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
                        "id": "item_1",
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

            val sources = dataSourcesRepository.getAllDataSources().first().map { it.id }
            println("SOURCES AFTER IMPORT: " + sources)
            kotlin.test.assertFalse(sources.contains("src_omnix"), "src_omnix should NOT be created!")
        }
}

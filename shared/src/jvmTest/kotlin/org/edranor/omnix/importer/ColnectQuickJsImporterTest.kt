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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ColnectQuickJsImporterTest {
    private fun createJsonImporter(
        database: OmnixDatabase,
        driver: app.cash.sqldelight.db.SqlDriver,
    ): OmnixJsonImporter {
        val categoriesRepo =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            )
        val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)
        val referenceItemsRepository = ReferenceItemsRepository(database, driver)
        return OmnixJsonImporter(
            categoriesRepo,
            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
            referenceItemsRepository,
            dataSourcesRepo,
        )
    }

    @Test
    fun testColnectImporterAllowsItemWithErrorInDescription() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val baseContent = csvFile.readText()
            // Inject "color printing error: watermark inverted" into the Description
            val contentWithError =
                baseContent.replace(
                    "Containing SG nrs 485",
                    "Major printing error: inverted watermark, error in red frame. Containing SG nrs 485",
                )

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(contentWithError, "colnect_error_test.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Should not report errors for item containing 'error' in description")

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertTrue(items[0].details["Description"]?.contains("Major printing error: inverted watermark") == true)
        }

    @Test
    fun testColnectImporterRejectsInvalidCsv() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv("Invalid header, not colnect", "bad.csv")

            // Empty items array since header doesn't match
            assertEquals(0, result.importedCount)
        }
}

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
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.SourceId
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class JsonExporterTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: SqlDriver
    private lateinit var exporter: JsonExporter
    private lateinit var categoriesRepository: CategoriesRepository

    @BeforeTest
    fun setup() {
        driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null))
        exporter =
            JsonExporter(
                categoriesRepository,
                CountriesRepository(database),
                DataSourcesRepository(database),
                PublishersRepository(database),
                org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver),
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
                    sourceId = SourceId("src_omnix"),
                    sourceRef = "ref1",
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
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
}

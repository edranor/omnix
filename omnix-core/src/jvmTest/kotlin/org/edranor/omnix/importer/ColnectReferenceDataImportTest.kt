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
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ColnectReferenceDataImportTest {
    private data class TestContext(
        val database: OmnixDatabase,
        val driver: SqlDriver,
        val jsonImporter: OmnixJsonImporter,
        val settingsRepository: SettingsRepository,
    )

    private fun setupTestEnvironment(settingsRepository: SettingsRepository = SettingsRepository(MapSettings())): TestContext {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        val database = OmnixDatabase(driver)

        val categoriesRepo =
            CategoriesRepository(
                database = database,
                categoryGradingDefaultsManager = CategoryGradingDefaultsManager(null),
                settingsRepository = settingsRepository,
            )
        val countriesRepo =
            CountriesRepository(
                database = database,
                settingsRepository = settingsRepository,
            )
        val publishersRepo = PublishersRepository(database)
        val referenceItemsRepo = ReferenceItemsRepository(database, driver)
        val dataSourcesRepo = DataSourcesRepository(database)
        val inventoryRepo = InventoryRepository(database)
        val currenciesRepo = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database)

        val jsonImporter =
            OmnixJsonImporter(
                categoriesRepository = categoriesRepo,
                countriesRepository = countriesRepo,
                publishersRepository = publishersRepo,
                referenceItemsRepository = referenceItemsRepo,
                dataSourcesRepository = dataSourcesRepo,
                inventoryRepository = inventoryRepo,
                settingsRepository = settingsRepository,
                currenciesRepository = currenciesRepo,
            )

        return TestContext(database, driver, jsonImporter, settingsRepository)
    }

    @Test
    fun testColnectImportUsesReferenceDataDefaults() =
        runTest {
            val context = setupTestEnvironment()
            val database = context.database
            val driver = context.driver
            val jsonImporter = context.jsonImporter

            val scriptFile =
                File("../tools/colnect_to_omnix.js").takeIf { it.exists() }
                    ?: File("tools/colnect_to_omnix.js")
            assertTrue(scriptFile.exists(), "tools/colnect_to_omnix.js must exist")

            val customImporter = CustomQuickJsImporter(jsonImporter, scriptFile.readText())

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            // Test with raw 2'6 face value from CSV to verify pre-decimal faceValueNum calculation (30.0)
            val csvContent = csvFile.readText()
            val result = customImporter.importCsv(csvContent, csvFile.name)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            // 1. Verify country displayName and code resolved from colnect_reference_data.json
            val countriesRepo = CountriesRepository(database)
            val countries = countriesRepo.getAllCountries(100, 0).first()
            val ukCountry = countries.find { it.name == "United Kingdom of Great Britain & Northern Ireland" }
            assertNotNull(ukCountry)
            assertEquals("Great Britain", ukCountry.displayName)
            assertEquals("GB", ukCountry.code)

            // 2. Verify category defaultCatalog resolved to "Sg" (Stanley Gibbons)
            val categoriesRepo =
                CategoriesRepository(
                    database,
                    CategoryGradingDefaultsManager(null),
                )
            val categories = categoriesRepo.getAllCategories(100, 0).first()
            val stampsCat = categories.find { it.name.equals("Stamps", ignoreCase = true) }
            assertNotNull(stampsCat)
            assertNotNull(stampsCat.defaultCatalogId)
            val publishersRepo = PublishersRepository(database)
            val pub = publishersRepo.getAllPublishers(100, 0).first().find { it.id == stampsCat.defaultCatalogId }
            assertNotNull(pub)
            assertEquals("Sg", pub.code)

            // 3. Verify denomination base multiplier resolved from colnect_reference_data.json (12.0)
            // and faceValueNum calculation (2.5 * 12.0 = 30.0)
            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            val item = items[0]
            assertEquals(null, item.title)
            assertEquals(null, item.subject)
            val denominationId = assertNotNull(item.denominationId)
            val den = countriesRepo.getDenominationById(denominationId.value)
            assertNotNull(den)
            assertEquals(12.0, den.baseMultiplier)
            assertEquals("shilling", den.displayName)
            assertNotNull(item.faceValueNum)
            assertEquals(30.0, item.faceValueNum)

            // 4. Verify inventory starter locations were seeded from colnect_reference_data.json
            val invRepo = InventoryRepository(database)
            val locations = invRepo.getAllLocations().first()
            assertTrue(locations.any { it.name == "Album 1" && it.type == "Album" })
            assertTrue(locations.any { it.name == "Stock Book A" && it.type == "Stockbook" })
            assertTrue(locations.any { it.name == "Storage Box 1" && it.type == "Box" })
        }

    @Test
    fun testColnectImportUsesCustomDiskOverridesFromReferenceDataDir() =
        runTest {
            val tempDir = createTempDirectory("omnix_refdata_test").toFile()
            try {
                val customJson =
                    """
                    {
                      "globalDefaultCatalog": "CustomGlobal",
                      "categories": [
                        {
                          "name": "Stamps",
                          "code": "stamps",
                          "defaultCatalog": "CustomStampCat",
                          "locations": [
                            {
                              "name": "Custom Stamp Cabinet",
                              "type": "Cabinet"
                            }
                          ]
                        }
                      ],
                      "countries": [
                        {
                          "name": "United Kingdom of Great Britain & Northern Ireland",
                          "code": "UK_OVERRIDE",
                          "displayName": "Great Britain Custom Disk Override"
                        }
                      ],
                      "denominations": [
                        {
                          "countryName": "United Kingdom of Great Britain & Northern Ireland",
                          "names": ["s - British shilling"],
                          "symbol": "s",
                          "displayName": "custom_shilling",
                          "isSymbolPrefix": false,
                          "baseMultiplier": 24.0
                        }
                      ],
                      "locations": [
                        {
                          "name": "Custom Stamp Cabinet",
                          "type": "Cabinet"
                        }
                      ],
                      "publishers": {
                        "CustomStampCat": "Custom Stamp Publisher"
                      }
                    }
                    """.trimIndent()

                File(tempDir, "colnect_reference_data.json").writeText(customJson)

                val settingsRepo = SettingsRepository(MapSettings())
                settingsRepo.updateReferenceDataLocation(tempDir.absolutePath)

                val context = setupTestEnvironment(settingsRepo)
                val database = context.database
                val driver = context.driver
                val jsonImporter = context.jsonImporter

                val scriptFile =
                    File("../tools/colnect_to_omnix.js").takeIf { it.exists() }
                        ?: File("tools/colnect_to_omnix.js")
                assertTrue(scriptFile.exists(), "tools/colnect_to_omnix.js must exist")

                val customImporter = CustomQuickJsImporter(jsonImporter, scriptFile.readText())

                val csvFile =
                    File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                        ?: File("shared/src/jvmTest/resources/test_colnect.csv")
                assertTrue(csvFile.exists(), "test_colnect.csv must exist")

                val csvContent = csvFile.readText().replace("2'6", "2.5")
                val result = customImporter.importCsv(csvContent, csvFile.name)
                assertEquals(1, result.importedCount)
                assertTrue(result.errors.isEmpty())

                // 1. Verify country override loaded from disk file
                val countriesRepo = CountriesRepository(database, settingsRepository = settingsRepo)
                val ukCountry =
                    countriesRepo.getAllCountries(100, 0).first().find {
                        it.name == "United Kingdom of Great Britain & Northern Ireland"
                    }
                assertNotNull(ukCountry)
                assertEquals("Great Britain Custom Disk Override", ukCountry.displayName)
                assertEquals("UK_OVERRIDE", ukCountry.code)

                // 2. Verify category defaultCatalog override loaded from disk file
                val categoriesRepo =
                    CategoriesRepository(
                        database,
                        CategoryGradingDefaultsManager(null),
                        settingsRepository = settingsRepo,
                    )
                val stampsCat = categoriesRepo.getAllCategories(100, 0).first().find { it.name.equals("Stamps", ignoreCase = true) }
                assertNotNull(stampsCat)
                val publishersRepo = PublishersRepository(database)
                val pub = publishersRepo.getAllPublishers(100, 0).first().find { it.id == stampsCat.defaultCatalogId }
                assertNotNull(pub)
                assertEquals("CustomStampCat", pub.code)
                assertEquals("Custom Stamp Publisher", pub.name)

                // 3. Verify denomination base multiplier override from disk (2.5 * 24.0 = 60.0)
                val itemsRepo = ReferenceItemsRepository(database, driver)
                val item = itemsRepo.getAllReferenceItems().first()[0]
                val denominationId = assertNotNull(item.denominationId)
                val den = countriesRepo.getDenominationById(denominationId.value)
                assertNotNull(den)
                assertEquals(24.0, den.baseMultiplier)
                assertEquals("custom_shilling", den.displayName)
                assertEquals(60.0, item.faceValueNum)

                // 4. Verify custom starter locations loaded from disk file
                val invRepo = InventoryRepository(database)
                val locations = invRepo.getAllLocations().first()
                assertTrue(locations.any { it.name == "Custom Stamp Cabinet" && it.type == "Cabinet" })
            } finally {
                tempDir.deleteRecursively()
            }
        }

    @Test
    fun testColnectImportSeedsCurrencies() =
        runTest {
            val context = setupTestEnvironment()
            val database = context.database
            val jsonImporter = context.jsonImporter

            val scriptFile =
                File("../tools/colnect_to_omnix.js").takeIf { it.exists() }
                    ?: File("tools/colnect_to_omnix.js")
            val customImporter = CustomQuickJsImporter(jsonImporter, scriptFile.readText())

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            val csvContent = csvFile.readText()

            val result = customImporter.importCsv(csvContent, csvFile.name)
            assertEquals(1, result.importedCount)

            // Verify currencies are present in currency_rate table
            val currencies = database.collectiblesQueries.getAllCurrencyRates().executeAsList()
            assertTrue(currencies.isNotEmpty(), "Currencies should be seeded")
            val gbp = currencies.find { it.code == "GBP" }
            assertNotNull(gbp)
            assertEquals(1L, gbp.is_base)
            val usd = currencies.find { it.code == "USD" }
            assertNotNull(usd)
            assertEquals(0L, usd.is_base)
            val eur = currencies.find { it.code == "EUR" }
            assertNotNull(eur)
            assertEquals(0L, eur.is_base)
        }
}

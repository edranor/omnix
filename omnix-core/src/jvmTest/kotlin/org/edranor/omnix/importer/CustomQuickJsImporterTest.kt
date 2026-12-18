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
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CustomQuickJsImporterTest {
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
    fun testCustomImporterWithColnectToOmnixJsFile() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val scriptFile =
                File("../tools/colnect_to_omnix.js").takeIf { it.exists() }
                    ?: File("tools/colnect_to_omnix.js")
            assertTrue(scriptFile.exists(), "tools/colnect_to_omnix.js must exist")

            val customImporter = CustomQuickJsImporter(jsonImporter, scriptFile.readText())

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val result = customImporter.importCsv(csvFile.readText(), csvFile.name)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals(null, items[0].title)
            assertEquals(null, items[0].subject)
        }

    @Test
    fun testCustomImporterWithProcessCsvContents() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    const parsed = JSON.parse(inputStr);
                    const file = parsed[0];
                    return JSON.stringify({
                        source: "Omnix",
                        version: "1.0",
                        dbSchemaVersion: 2,
                        categoryName: "Coins",
                        items: [{
                            item: {
                                id: "custom_coin_1",
                                title: "Roman Denarius",
                                categoryName: "Coins"
                            }
                        }]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("dummy,csv,data", "coins.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testCustomImporterAllowsItemWithErrorInDescription() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        source: "Omnix",
                        version: "1.0",
                        dbSchemaVersion: 2,
                        categoryName: "Stamps",
                        items: [{
                            item: {
                                id: "error_stamp_1",
                                title: "Inverted Jenny with Printing Error",
                                description: "Famous color error: blue vignette printed upside down",
                                categoryName: "Stamps",
                                details: {
                                    "error_type": "inverted center",
                                    "notes": "error: inverted"
                                }
                            }
                        }]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("sample,csv", "stamps.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("Inverted Jenny with Printing Error", items[0].title)
        }

    @Test
    fun testCustomImporterPropagatesJsErrorMessage() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        error: "Invalid CSV header: missing 'Name' column"
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("bad,header", "test.csv")

            assertEquals(0, result.importedCount)
            assertEquals(1, result.errors.size)
            assertEquals("Invalid CSV header: missing 'Name' column", result.errors[0])
        }

    @Test
    fun testCustomImporterAllowsNullOrFalseErrorField() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        source: "Omnix",
                        version: "1.0",
                        dbSchemaVersion: 2,
                        categoryName: "Stamps",
                        error: null,
                        items: [{
                            item: {
                                id: "null_error_stamp",
                                title: "Regular Stamp",
                                description: "Sample",
                                categoryName: "Stamps"
                            }
                        }]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("sample,csv", "stamps.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testCustomImporterHandlesObjectError() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        error: { code: 500, message: "Parsing failed internally" }
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)
            val result = customImporter.importCsv("bad,csv", "test.csv")

            assertEquals(0, result.importedCount)
            assertEquals(1, result.errors.size)
            assertTrue(result.errors[0].contains("Parsing failed internally"))
        }

    @Test
    fun testCustomImporterWithCleanItemHook_modifiesItemFields() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function cleanItem(item) {
                    if (item.item && item.item.details && item.item.details.Series === "King George VI - Definitives") {
                        item.item.title = "King George VI (Cleaned)";
                        item.item.faceValue = "5s Pre-Decimal";
                    }
                    return item;
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val result = customImporter.importCsv(csvFile.readText(), csvFile.name)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals("King George VI (Cleaned)", items[0].title)
            assertEquals("5s Pre-Decimal", items[0].faceValue)
        }

    @Test
    fun testCustomImporterWithCleanItemHook_filtersOutItemWhenReturningNull() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customJs =
                """
                function cleanItem(item) {
                    if (item.item && item.item.details && item.item.details.Series === "King George VI - Definitives") {
                        return null;
                    }
                    return item;
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, customJs)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val result = customImporter.importCsv(csvFile.readText(), csvFile.name)
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(0, items.size)
        }

    @Test
    fun testCustomImporterWithGbStampsPreDecimalPreset_cleansFaceValueAndCalculatesPenceNumeric() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customImporter =
                CustomQuickJsImporter(
                    jsonImporter,
                    CustomScriptPresets.GB_STAMPS_PRE_DECIMAL.scriptContent,
                )

            fun makeRow(
                id: Int,
                title: String,
                currency: String,
                faceValue: String,
                year: String = "1943-08",
            ): String =
                "\"$title\",\"United Kingdom of Great Britain & Northern Ireland\",\"Series\",\"Code$id\",$year,,,,\"Watermark\",Booklet,Definitive,\"perf\",Photogravure,,,,,,467853,\"$currency\",\"$faceValue\",,0,,,,,Green,\"Designer\",\"Printer\",\"Themes\",\"Desc\",https://colnect.com/stamps/stamp/$id,,,,,"

            val csvContent =
                """
                "Stamps on Colnect","List exported"
                Name,Country,Series,"Catalog Codes","Issued on","Expiry date",Width,Height,Watermark,Format,Emission,Perforation,Printing,Paper,Gum,"Ord Mi","Ord Sn","Ord Yt","Ord Sg",Currency,FaceValue,"Print run","Parent Item",Variant,"Overprint Variant",Score,Accuracy,Colors,ZstStampDesigner,ZstStampPrinter,Themes,Description,Link,List,Quantity,Condition,"Public Note","Private Note"
                ${makeRow(1, "Stamp 2/6", "s - British shilling", "2'6s")}
                ${makeRow(2, "Stamp 10/-", "s - British shilling", "10s")}
                ${makeRow(3, "Stamp 1/2d", "d - British penny", "1/2d")}
                ${makeRow(4, "Stamp £1", "£ - British pound", "£1")}
                ${makeRow(5, "Stamp 5p Decimal", "British penny", "5", year = "1972-05")}
                "END of Colnect list"
                """.trimIndent()

            val result = customImporter.importCsv(csvContent, "gb_stamps_test.csv")
            assertEquals(5, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(5, items.size)

            val item26 = items.first { it.dataSourceItemId == "1" }
            assertEquals("2/6", item26.faceValue)
            assertEquals(30.0, item26.faceValueNum)

            val item10s = items.first { it.dataSourceItemId == "2" }
            assertEquals("10/-", item10s.faceValue)
            assertEquals(120.0, item10s.faceValueNum)

            val itemHalfD = items.first { it.dataSourceItemId == "3" }
            assertEquals("½d", itemHalfD.faceValue)
            assertEquals(0.5, itemHalfD.faceValueNum)

            val itemPound = items.first { it.dataSourceItemId == "4" }
            assertEquals("£1", itemPound.faceValue)
            assertEquals(240.0, itemPound.faceValueNum)

            val itemDecimal = items.first { it.dataSourceItemId == "5" }
            assertEquals("5p", itemDecimal.faceValue)
            assertEquals(5.0, itemDecimal.faceValueNum)
        }

    @Test
    fun testCustomImporterWithGbCoinsCleanerPreset_cleansCoinsAndDetectsTransitionalIssues() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val customImporter =
                CustomQuickJsImporter(
                    jsonImporter,
                    CustomScriptPresets.GB_COINS_CLEANER.scriptContent,
                )

            fun makeCoinRow(
                id: Int,
                title: String,
                currency: String,
                faceValue: String,
                catCodes: String = "",
                year: String = "1960",
            ): String =
                "\"$title\",\"United Kingdom of Great Britain & Northern Ireland\",\"Series\",\"$catCodes\",$year,,,,\"Watermark\",Coin,Definitive,\"perf\",Milled,,,,,,467853,\"$currency\",\"$faceValue\",,0,,,,,Silver,\"Designer\",\"Printer\",\"Themes\",\"Desc\",https://colnect.com/coins/coin/$id,,,,,"

            val csvContent =
                """
                "Coins on Colnect","List exported"
                Name,Country,Series,"Catalog Codes","Issued on","Expiry date",Width,Height,Watermark,Format,Emission,Perforation,Printing,Paper,Gum,"Ord Mi","Ord Sn","Ord Yt","Ord Sg",Currency,FaceValue,"Print run","Parent Item",Variant,"Overprint Variant",Score,Accuracy,Colors,ZstStampDesigner,ZstStampPrinter,Themes,Description,Link,List,Quantity,Condition,"Public Note","Private Note"
                ${makeCoinRow(101, "1 Penny Victoria", "British penny", "1", year = "1890")}
                ${makeCoinRow(102, "5 New Pence", "British penny", "5", catCodes = "KM:911", year = "1968")}
                ${makeCoinRow(103, "Half Crown Coin", "British shilling", "Half Crown", year = "1953")}
                ${makeCoinRow(104, "Farthing Coin", "British penny", "Farthing", year = "1940")}
                "END of Colnect list"
                """.trimIndent()

            val result = customImporter.importCsv(csvContent, "gb_coins_test.csv")
            assertEquals(4, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(4, items.size)

            val penny1890 = items.first { it.title == "1 Penny Victoria" }
            assertEquals(1.0, penny1890.faceValueNum)
            val countriesRepo = CountriesRepository(database)
            val penny1890Denom = countriesRepo.getDenominationById(penny1890.denominationId!!.value)
            assertNotNull(penny1890Denom)
            assertEquals("British penny", penny1890Denom.name)
            assertEquals("d", penny1890Denom.symbol)

            val fivePence1968 = items.first { it.title == "5 New Pence" }
            assertEquals(5.0, fivePence1968.faceValueNum)
            val fivePence1968Denom = countriesRepo.getDenominationById(fivePence1968.denominationId!!.value)
            assertNotNull(fivePence1968Denom)
            assertEquals("British new pence", fivePence1968Denom.name)
            assertEquals("p", fivePence1968Denom.symbol)

            val halfCrown = items.first { it.title == "Half Crown Coin" }
            assertEquals(30.0, halfCrown.faceValueNum)

            val farthing = items.first { it.title == "Farthing Coin" }
            assertEquals(0.25, farthing.faceValueNum)
        }

    @Test
    fun testCustomImporterReturningOcfPayloadDirectly_routesThroughOcfProcessor() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val thirdPartyOcfAdapterJs =
                """
                function processCsvContents(inputStr) {
                    return JSON.stringify({
                        format: "omnix_catalog_v1",
                        source: "Numista Custom Adapter",
                        category: "Coins",
                        preserve_titles: true,
                        items: [
                            {
                                id: "numista_999",
                                title: "Victoria Bun Head Halfpenny",
                                country: "Great Britain",
                                issue_date: "1860-06-01",
                                face_value: "1/2d",
                                denomination: "British penny",
                                catalog_codes: "KM:754, Sp:3956"
                            }
                        ]
                    });
                }
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, thirdPartyOcfAdapterJs)
            val result = customImporter.importCsv("dummy,csv", "numista.csv")

            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)

            val coin = items.first()
            assertEquals("Victoria Bun Head Halfpenny", coin.title)
            assertEquals("½d", coin.faceValue)
            assertEquals("Half Penny", coin.faceValueInscription)
            assertEquals(1860L, coin.issueYear)
            assertEquals(18600601L, coin.issueDateNum)
            assertEquals("GB", coin.countryCode)
        }

    @Test
    fun testGenericStampCsvImporterExampleScript() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = driver)
            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val jsonImporter =
                OmnixJsonImporter(
                    categoriesRepository =
                        org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                            database,
                            org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                        ),
                    countriesRepository = CountriesRepository(database),
                    publishersRepository = org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                    referenceItemsRepository = ReferenceItemsRepository(database, driver),
                    dataSourcesRepository = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                    inventoryRepository = invRepo,
                    conditionsRepository = conditionsRepo,
                )

            val scriptFile =
                File("../tools/custom_stamp_csv_importer.js").takeIf { it.exists() }
                    ?: File("tools/custom_stamp_csv_importer.js")
            assertTrue(scriptFile.exists(), "tools/custom_stamp_csv_importer.js must exist")

            val sampleCsv =
                """
                Country,Year,Issue Date,Title,Series,Face Value,Catalog Code,Condition,Location,Quantity,Purchase Price,Currency,Status,Notes
                Great Britain,1953,1953-06-03,"Coronation of Queen Elizabeth II","Coronation","2 1/2d","SG:532, Sc:313","MNH","GB Album 1",2,1.50,GBP,OWNED,"Plate block, fine"
                United States,1893,,"Columbian Exposition 1c","Columbian","1c","Sc:230","",,,,,,,
                """.trimIndent()

            val customImporter = CustomQuickJsImporter(jsonImporter, scriptFile.readText())
            val result = customImporter.importCsv(sampleCsv, "my_stamps.csv")

            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(2, result.importedCount)

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(2, items.size)

            val gbStamp = items.first { it.title == "Coronation of Queen Elizabeth II" }
            assertEquals("GB", gbStamp.countryCode)
            assertEquals(1953L, gbStamp.issueYear)
            assertEquals(19530603L, gbStamp.issueDateNum)

            val usStamp = items.first { it.title == "Columbian Exposition 1c" }
            assertEquals("United States", usStamp.countryName)
            assertEquals(1893L, usStamp.issueYear)

            val gbInv = invRepo.getInventoryItemsForReferenceItem(gbStamp.id).first()
            assertEquals(1, gbInv.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED, gbInv[0].status)
            assertEquals(1.50, gbInv[0].financialDetails?.purchasePrice)
            assertEquals("GB Album 1", gbInv[0].locationQuantities.first().locationName)
            assertEquals(2, gbInv[0].locationQuantities.first().quantity)

            val usInv = invRepo.getInventoryItemsForReferenceItem(usStamp.id).first()
            assertTrue(usInv.isEmpty())
        }
}

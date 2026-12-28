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
        val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
        return OmnixJsonImporter(
            categoriesRepo,
            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
            referenceItemsRepository,
            dataSourcesRepo,
            inventoryRepository = inventoryRepo,
        )
    }

    @Test
    fun testColnectImporterAllowsItemWithErrorInDescription() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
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

    @Test
    fun testColnectImporterSupportsQuotedHeadersAndCrlf() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            // Simulate exported CSV with quoted headers and CRLF line endings
            val rawContent = csvFile.readText()
            val quotedContent = rawContent.replace("Name,Country,Series", "\"Name\",\"Country\",\"Series\"").replace("\n", "\r\n")

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(quotedContent, "colnect_quoted.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testColnectImporterSupportsSemicolonDelimiter() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            // Minimal semicolon-delimited Colnect CSV
            val semicolonCsv =
                """"Stamps on Colnect";"List exported on 2025-04-25"
"Launched by collector: ";"Collector"
Name;Country;Series;Catalog Codes;Issued on;Expiry date;Width;Height;Watermark;Format;Emission;Perforation;Printing;Paper;Gum;Ord Mi;Ord Sn;Ord Yt;Ord Sg;Currency;FaceValue;Print run;Parent Item;Variant;Overprint Variant;Score;Accuracy;Colors;ZstStampDesigner;ZstStampPrinter;Themes;Description;Link;List;Quantity;Condition;Public Note;Private Note
"Penny Black";"Great Britain";"Victorian";"SG:GB 1";1840-05-06;;;;;Definitive;;;;;;;;;;;;;;;;;;;;;;;;;;
"END of Colnect list"
"""

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(semicolonCsv, "colnect_semicolon.csv")

            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty())
        }

    @Test
    fun testColnectImporterWithForeignKeysEnforcedOnFreshDatabase() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvFile =
                File("src/jvmTest/resources/test_colnect.csv").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_colnect.csv")
            assertTrue(csvFile.exists(), "test_colnect.csv must exist")

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(csvFile.readText(), "test_colnect.csv")

            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)
            assertEquals(null, items[0].title)
            assertEquals(null, items[0].subject)
            assertEquals("Comb 15 × 14", items[0].details["Perforation"])

            // Verify locations were seeded and their foreign keys to category_schema are valid
            val locations = database.collectiblesQueries.getAllLocations().executeAsList()
            assertTrue(locations.isNotEmpty(), "Locations should be seeded")
            val catId = items[0].categoryId?.value
            assertTrue(catId != null, "Item should have categoryId assigned")
            assertTrue(locations.any { it.category_id == catId }, "Seeded locations must reference valid category ID")
        }

    @Test
    fun testColnectUnifiedOcfPipeline_populatesFaceValueInscriptionCatalogsAndVariants() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvContent =
                """
                "Coins on Colnect","List exported on 2026-01-01"
                Name,Country,Series,"Catalog Codes","Issued on","Expiry date",Width,Height,Watermark,Format,Emission,Perforation,Printing,Paper,Gum,"Ord Mi","Ord Sn","Ord Yt","Ord Sg",Currency,FaceValue,"Print run","Parent Item",Variant,"Overprint Variant",Score,Accuracy,Colors,ZstStampDesigner,ZstStampPrinter,Themes,Description,Link,List,Quantity,Condition,"Public Note","Private Note"
                "Half Crown George VI","United Kingdom of Great Britain & Northern Ireland","George VI","KM:856, Sp:4080",1944-05-10,,,,"",Coin,Standard circulation,,"Milled",,,,,,467853,"s - British shilling","2'6s",,1001,2002,3003,,,Silver,,,"Royal Mint",,"https://colnect.com/en/coins/coin/55555-Half_Crown",,,,,
                "END of Colnect list"
                """.trimIndent()

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(csvContent, "colnect_coins_ocf_test.csv")

            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(1, items.size)

            val coin = items.first()
            assertEquals("Half Crown George VI", coin.title)
            assertEquals("2/6", coin.faceValue)
            assertEquals("Half Crown", coin.faceValueInscription)
            assertEquals(1944L, coin.issueYear)
            assertEquals("1944-05-10", coin.issueDate)
            assertEquals(19440510L, coin.issueDateNum)
            assertTrue(coin.dataSourceItemId?.startsWith("55555_") == true)
            assertEquals("55555", coin.details["ColnectGroupId"])
            assertEquals("1001", coin.minorVariantRootSourceRef)
            assertEquals("2002", coin.majorVariantRootSourceRef)
            assertEquals("3003", coin.overprintRootSourceRef)

            val catalogCodes = coin.allCatalogs
            assertEquals(2, catalogCodes.size)
            assertTrue(catalogCodes.any { it.value == "856" })
            assertTrue(catalogCodes.any { it.value == "4080" })

            // Reference-only row must not create inventory
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val invList = inventoryRepo.getInventoryItemsForReferenceItem(coin.id).first()
            assertTrue(invList.isEmpty(), "Reference-only Colnect row must not create an inventory item")
        }

    @Test
    fun testColnectUnifiedOcfPipeline_handlesPersonalCollectionInventoryWhenPresent() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val csvContent =
                """
                "Stamps on Colnect","List exported on 2026-01-01"
                Name,Country,Series,"Catalog Codes","Issued on","Expiry date",Width,Height,Watermark,Format,Emission,Perforation,Printing,Paper,Gum,"Ord Mi","Ord Sn","Ord Yt","Ord Sg",Currency,FaceValue,"Print run","Parent Item",Variant,"Overprint Variant",Score,Accuracy,Colors,ZstStampDesigner,ZstStampPrinter,Themes,Description,Link,List,Quantity,Condition,"Public Note","Private Note"
                "Penny Black","Great Britain","Victorian","SG:1",1840-05-06,,,,,Stamp,Definitive,,,,,,,,,"d - British penny","1d",,,,,,,,,,,,https://colnect.com/en/stamps/stamp/101-Penny_Black,Collection,3,VF,"Red Maltese Cross","Album 1"
                "Two Pence Blue","Great Britain","Victorian","SG:2",1840-05-08,,,,,Stamp,Definitive,,,,,,,,,"d - British penny","2d",,,,,,,,,,,,https://colnect.com/en/stamps/stamp/102-Two_Pence_Blue,Wish,1,,,"Looking for four margins",
                "Penny Red","Great Britain","Victorian","SG:7",1841-02-10,,,,,Stamp,Definitive,,,,,,,,,"d - British penny","1d",,,,,,,,,,,,https://colnect.com/en/stamps/stamp/103-Penny_Red,Swap,2,F,"Duplicate for trade",
                "Reference Only Stamp","Great Britain","Victorian","SG:8",1841-02-10,,,,,Stamp,Definitive,,,,,,,,,"d - British penny","1d",,,,,,,,,,,,https://colnect.com/en/stamps/stamp/104-Reference_Only,,,,,
                "END of Colnect list"
                """.trimIndent()

            val importer = ColnectQuickJsImporter(jsonImporter)
            val result = importer.importCsv(csvContent, "colnect_personal_collection.csv")

            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(4, result.importedCount)

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(4, items.size)

            val ownedStamp = items.first { it.dataSourceItemId == "101" }
            val ownedInv = inventoryRepo.getInventoryItemsForReferenceItem(ownedStamp.id).first()
            assertEquals(1, ownedInv.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED, ownedInv.first().status)
            assertTrue(ownedInv.first().customAttributes.contains("\"quantity\":\"3\""))
            assertTrue(ownedInv.first().dispositionNotes?.contains("Red Maltese Cross") == true)
            assertTrue(ownedInv.first().dispositionNotes?.contains("Album 1") == true)

            val wantedStamp = items.first { it.dataSourceItemId == "102" }
            val wantedInv = inventoryRepo.getInventoryItemsForReferenceItem(wantedStamp.id).first()
            assertEquals(1, wantedInv.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED, wantedInv.first().status)
            assertEquals("Looking for four margins", wantedInv.first().dispositionNotes)

            val swapStamp = items.first { it.dataSourceItemId == "103" }
            val swapInv = inventoryRepo.getInventoryItemsForReferenceItem(swapStamp.id).first()
            assertEquals(1, swapInv.size)
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE, swapInv.first().status)
            assertTrue(swapInv.first().customAttributes.contains("\"quantity\":\"2\""))

            val refOnlyStamp = items.first { it.dataSourceItemId == "104" }
            val refOnlyInv = inventoryRepo.getInventoryItemsForReferenceItem(refOnlyStamp.id).first()
            assertTrue(refOnlyInv.isEmpty(), "Reference-only item should have no inventory record")
        }

    @Test
    fun testColnectImporterIncludeVariantsFalseCollapsesYearProofAndMinorVariants() =
        runTest {
            val csvContent =
                """
                "Coins on Colnect","List exported on 2026-01-01"
                Name,Country,Series,"Catalog Codes","Issued on","Last issue date",Distribution,Composition,Edge,Orientation,Shape,Rim,Weight,Diameter,Thickness,Currency,FaceValue,"Known mintage","Parent Item","Variant Note",Link
                "1 Sovereign (Elizabeth II)","United Kingdom of Great Britain & Northern Ireland","Elizabeth II","KM:908",1957,1968,"Bullion Coinage",Gold,Reeded,Medal,Circular,Raised,7.9881,22.05,,"£ - British pound",1,45583000,,"Proof","https://colnect.com/en/coins/coin/21245-1_Sovereign"
                "1 Sovereign (Elizabeth II)","United Kingdom of Great Britain & Northern Ireland","Elizabeth II","KM:908",1957,1968,"Bullion Coinage",Gold,Reeded,Medal,Circular,Raised,7.9881,22.05,,"£ - British pound",1,45583000,,,"https://colnect.com/en/coins/coin/21245-1_Sovereign"
                "1 Sovereign (Elizabeth II)","United Kingdom of Great Britain & Northern Ireland","Elizabeth II","KM:908",1958,1968,"Bullion Coinage",Gold,Reeded,Medal,Circular,Raised,7.9881,22.05,,"£ - British pound",1,45583000,,,"https://colnect.com/en/coins/coin/21245-1_Sovereign"
                "1 Sovereign (Elizabeth II) minor","United Kingdom of Great Britain & Northern Ireland","Elizabeth II","KM:908a",1958,1968,"Bullion Coinage",Gold,Reeded,Medal,Circular,Raised,7.9881,22.05,,"£ - British pound",1,1000,21245,,"https://colnect.com/en/coins/coin/21299-1_Sovereign_minor"
                "1/2 Penny (Elizabeth II)","United Kingdom of Great Britain & Northern Ireland","Elizabeth II","KM:896",1953,1953,"Standard Circulation",Bronze,Plain,Medal,Circular,Raised,5.67,25.5,,"d - British penny",1/2,8925000,,,"https://colnect.com/en/coins/coin/30001-Half_Penny"
                "END of Colnect list"
                """.trimIndent()

            // 1. includeVariants = false -> skips minor variant and collapses duplicate URL-ID rows (preferring non-Proof)
            val driverNoVariants = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driverNoVariants)
            driverNoVariants.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val dbNoVariants = OmnixDatabase(driverNoVariants)
            val importerNoVariants = ColnectQuickJsImporter(createJsonImporter(dbNoVariants, driverNoVariants))

            val resNoVariants =
                importerNoVariants.importCsv(
                    csvContent,
                    "colnect_coins_no_variants.csv",
                    includeVariants = false,
                )
            assertTrue(resNoVariants.errors.isEmpty(), "Import errors: ${resNoVariants.errors}")
            assertEquals(2, resNoVariants.importedCount)

            val noVariantItems = ReferenceItemsRepository(dbNoVariants, driverNoVariants).getAllReferenceItems().first()
            assertEquals(2, noVariantItems.size)
            val sovereign = noVariantItems.first { it.details["ColnectGroupId"] == "21245" }
            assertEquals(1957L, sovereign.issueYear)
            assertTrue(sovereign.details["Variant Note"].isNullOrBlank(), "Non-Proof row should be preferred over Proof")
            assertTrue(noVariantItems.any { it.details["ColnectGroupId"] == "30001" })

            // 2. includeVariants = true (default) -> imports all 5 rows
            val driverWithVariants = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driverWithVariants)
            driverWithVariants.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val dbWithVariants = OmnixDatabase(driverWithVariants)
            val importerWithVariants = ColnectQuickJsImporter(createJsonImporter(dbWithVariants, driverWithVariants))

            val resWithVariants =
                importerWithVariants.importCsv(
                    csvContent,
                    "colnect_coins_with_variants.csv",
                    includeVariants = true,
                )
            assertTrue(resWithVariants.errors.isEmpty(), "Import errors: ${resWithVariants.errors}")
            assertEquals(5, resWithVariants.importedCount)
        }

    @Test
    fun testColnectStampNameRoutingAndFieldNormalization() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val importer = ColnectQuickJsImporter(createJsonImporter(database, driver))

            val csvContent =
                """
                "Stamps on Colnect","List exported on 2026-01-01"
                Name,Country,Series,"Catalog Codes","Issued on",Emission,Perforation,Colors,Themes,Currency,FaceValue,Link
                "King George VI - 1/2d","United Kingdom","King George VI - Definitives","Sg:GB 462",1937-05-10,Definitive,"comb 14 1/2 x 14","Green,Yellow , green","Royalty,Kings,royalty","d - British penny","1/2","https://colnect.com/en/stamps/stamp/101"
                "Postage Due","United Kingdom","Postage Dues","Sg:GB D27",1938-01-01,,"imperf.","Carmine","Postage Due","d - British penny","1","https://colnect.com/en/stamps/stamp/102"
                "Fly Agaric - 10p","United Kingdom","Mushrooms","Sg:GB 1001",1978-09-01,Commemorative,"14x14","Red,White","Fungi,Mushrooms","p - British penny","10","https://colnect.com/en/stamps/stamp/103"
                "Mushrooms","United Kingdom","Mushrooms","Sg:GB 1002",1978-09-01,Commemorative,"line 14 x 14 1/4","Brown","Fungi","p - British penny","12","https://colnect.com/en/stamps/stamp/104"
                "Mushrooms","United Kingdom","","Sg:GB 1003",1978-09-01,Commemorative,"harrow 15 x 14","Blue","Fungi","p - British penny","15","https://colnect.com/en/stamps/stamp/105"
                "World Cup - 1966","United Kingdom","Sports","Sg:GB 1004",1966-06-01,Commemorative,"14x14","Red","Sports","d - British penny","4","https://colnect.com/en/stamps/stamp/106"
                "Overprint black on New Zealand stamp","Cook Islands","Airmail","Sg:CK C9A",1932-01-01,Air Mail,"14x14","Black","Overprints","d - British penny","2","https://colnect.com/en/stamps/stamp/107"
                "Australian Flora - Blue Gum","Australia","Flora","Sg:AU 500",1975-01-01,Commemorative,"14x14","Green","Flora","c - Australian cent","10","https://colnect.com/en/stamps/stamp/108"
                "19th-century Lifeboats (phosphor)","United Kingdom","International Lifeboat Conference","Sg:GB 640p",1963-05-31,Commemorative,"15x14","Blue","Ships","d - British penny","4","https://colnect.com/en/stamps/stamp/109"
                "END of Colnect list"
                """.trimIndent()

            val result = importer.importCsv(csvContent, "colnect_stamps_subject_test.csv")
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(9, result.importedCount)

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            val byRef = items.associateBy { it.dataSourceItemId }

            val kg6 = byRef["101"]!!
            assertEquals(null, kg6.title)
            assertEquals(null, kg6.subject)
            assertEquals("Comb 14½ × 14", kg6.details["Perforation"])
            assertEquals("Green, Yellow", kg6.details["Colors"])
            assertEquals("Royalty, Kings", kg6.details["Tags"])

            val pd = byRef["102"]!!
            assertEquals(null, pd.title)
            assertEquals(null, pd.subject)
            assertEquals("Postage Due", pd.details["Emission"])
            assertEquals("Imperforate", pd.details["Perforation"])

            val flyAgaric = byRef["103"]!!
            assertEquals(null, flyAgaric.title)
            assertEquals("Fly Agaric", flyAgaric.subject)
            assertEquals("14 × 14", flyAgaric.details["Perforation"])

            val dupSeries = byRef["104"]!!
            assertEquals(null, dupSeries.title)
            assertEquals(null, dupSeries.subject)
            assertEquals("Line 14 × 14¼", dupSeries.details["Perforation"])

            val noSeries = byRef["105"]!!
            assertEquals(null, noSeries.title)
            assertEquals("Mushrooms", noSeries.subject)
            assertEquals("Harrow 15 × 14", noSeries.details["Perforation"])

            val worldCup = byRef["106"]!!
            assertEquals(null, worldCup.title)
            assertEquals("World Cup - 1966", worldCup.subject)

            val overprint = byRef["107"]!!
            assertEquals(null, overprint.title)
            assertEquals(null, overprint.subject)
            assertEquals("Overprint black on New Zealand stamp", overprint.additionalText)

            val blueGum = byRef["108"]!!
            assertEquals(null, blueGum.title)
            assertEquals("Australian Flora - Blue Gum", blueGum.subject)
            assertEquals(null, blueGum.additionalText)

            val lifeboats = byRef["109"]!!
            assertEquals(null, lifeboats.title)
            assertEquals("19th-century Lifeboats", lifeboats.subject)
            assertEquals("phosphor", lifeboats.additionalText)
        }

    @Test
    fun testImportPageItemStampNormalizesHtmlLabelsAndImports() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = ColnectQuickJsImporter(jsonImporter)

            val pageItem =
                ColnectPageItemInput(
                    pageUrl = "https://colnect.com/en/stamps/stamp/12345-Penny_Black-Great_Britain",
                    title = "Penny Black",
                    fields =
                        mapOf(
                            "Country:" to "Great Britain",
                            "Series:" to "Queen Victoria",
                            "Catalog codes:" to "SG:GB 1, Mi:GB 1",
                            "Issued on:" to "1840-05-06",
                            "Face value:" to "1 d - British penny",
                            "Size:" to "21 x 24 mm",
                            "Perforation:" to "Imperforate",
                            "Colors:" to "Black | Gray",
                            "Variants:" to "Click to see variants",
                            "Watermark:" to "Small Crown",
                        ),
                )

            val result = importer.importPageItem(pageItem)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            assertEquals(1, items.size)
            val imported = items.first()
            assertEquals("12345", imported.dataSourceItemId)
            assertEquals("12345", imported.details["ColnectGroupId"])
            assertEquals("21", imported.details["Width"])
            assertEquals("24", imported.details["Height"])
            assertEquals("Imperforate", imported.details["Perforation"])
            assertEquals("Black, Gray", imported.details["Colors"])
            assertEquals("Small Crown", imported.details["Watermark"])
            assertEquals(null, imported.details["Variant"])
            assertEquals("Penny Black", imported.subject)
        }

    @Test
    fun testImportPageItemCoinInfersCategoryAndGeneratesVariantHash() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = ColnectQuickJsImporter(jsonImporter)

            val pageItem =
                ColnectPageItemInput(
                    pageUrl = "https://colnect.com/en/coins/coin/5555-1_Penny-United_Kingdom",
                    title = "1 Penny (Edward VII)",
                    fields =
                        mapOf(
                            "Country" to "United Kingdom",
                            "Issued on" to "1902",
                            "Face value" to "1 d - British penny",
                            "Composition" to "Bronze",
                            "Catalog codes" to "KM:794",
                        ),
                )

            val result = importer.importPageItem(pageItem)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            assertEquals(1, items.size)
            val imported = items.first()
            assertEquals("Coins", imported.categoryName)
            assertTrue(imported.dataSourceItemId?.startsWith("5555_") == true)
            assertEquals("5555", imported.details["ColnectGroupId"])
            assertEquals("Bronze", imported.details["Composition"])
        }

    @Test
    fun testImportPageItemRejectsEmptyPayload() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = ColnectQuickJsImporter(jsonImporter)

            val result = importer.importPageItem(ColnectPageItemInput(pageUrl = ""))
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
        }

    @Test
    fun testColnectShillingPenceFaceValuesPreserveSlashNotation() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val importer = ColnectQuickJsImporter(createJsonImporter(database, driver))

            val csvContent =
                """
                "Stamps on Colnect","List exported on 2026-01-01"
                Name,Country,Series,"Catalog Codes","Issued on",Emission,Currency,FaceValue,Link
                "British Ships - QE2","United Kingdom of Great Britain & Northern Ireland","British Ships","Sg:GB 786",1969-01-15,Commemorative,"s - British shilling","1/6","https://colnect.com/en/stamps/stamp/78601"
                "Concorde","United Kingdom of Great Britain & Northern Ireland","Concorde","Sg:GB 794",1969-03-03,Commemorative,"s - British shilling","1'6","https://colnect.com/en/stamps/stamp/79401"
                "Coronation 1/3","United Kingdom of Great Britain & Northern Ireland","Coronation","Sg:GB 534",1953-06-03,Commemorative,"s - British shilling","1/3","https://colnect.com/en/stamps/stamp/53401"
                "Halfpenny Wilding","United Kingdom of Great Britain & Northern Ireland","Wilding","Sg:GB 515",1953-08-31,Definitive,"d - British penny","1/2","https://colnect.com/en/stamps/stamp/51501"
                "END of Colnect list"
                """.trimIndent()

            val result = importer.importCsv(csvContent, "gb_qe2_shillings.csv")
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")
            assertEquals(4, result.importedCount)

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            val byRef = items.associateBy { it.dataSourceItemId }

            val gb786 = byRef["78601"]!!
            assertEquals("1/6", gb786.faceValue, "1/6 under British shilling must not convert to Unicode ⅙")
            assertEquals("1/6", gb786.displayFaceValue)
            assertEquals(18.0, gb786.faceValueNum)

            val gb794 = byRef["79401"]!!
            assertEquals("1/6", gb794.faceValue, "1'6 under British shilling must normalize to 1/6, not ⅙")
            assertEquals("1/6", gb794.displayFaceValue)
            assertEquals(18.0, gb794.faceValueNum)

            val gb534 = byRef["53401"]!!
            assertEquals("1/3", gb534.faceValue, "1/3 under British shilling must not convert to Unicode ⅓")
            assertEquals("1/3", gb534.displayFaceValue)
            assertEquals(15.0, gb534.faceValueNum)

            val halfPenny = byRef["51501"]!!
            assertEquals("½", halfPenny.faceValue, "1/2 under British penny should still convert to Unicode ½")
            assertEquals("½d", halfPenny.displayFaceValue)
            assertEquals(0.5, halfPenny.faceValueNum)
        }
}

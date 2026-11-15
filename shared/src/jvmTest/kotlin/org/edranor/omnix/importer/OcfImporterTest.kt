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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.data.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OcfImporterTest {
    private fun createJsonImporter(
        database: OmnixDatabase,
        driver: app.cash.sqldelight.db.SqlDriver,
        sectionRepository: CatalogSectionRepository? = null,
        setRepository: CollectibleSetRepository? = null,
        inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository? = null,
    ): OmnixJsonImporter {
        val categoriesRepo =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
            )
        val dataSourcesRepo = org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database)
        val referenceItemsRepository = ReferenceItemsRepository(database, driver)
        val invRepo = inventoryRepository ?: org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
        val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
        return OmnixJsonImporter(
            categoriesRepo,
            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
            referenceItemsRepository,
            dataSourcesRepo,
            inventoryRepository = invRepo,
            collectibleSetRepository = setRepository,
            catalogSectionRepository = sectionRepository,
            conditionsRepository = conditionsRepo,
        )
    }

    @Test
    fun testImportDrupalCoinsSample20() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('USD', 'US Dollar', '$', 1.3, 0);",
                0,
            )
            val database = OmnixDatabase(driver)
            val sectionRepo = CatalogSectionRepository(database)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val setRepo =
                CollectibleSetRepository(
                    database = database,
                    dispatcher = kotlinx.coroutines.Dispatchers.IO,
                    referenceItemsRepository = referenceItemsRepository,
                )
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo)

            val sampleFile =
                File("src/jvmTest/resources/test_drupal_coins_sample_20.json").takeIf { it.exists() }
                    ?: File("shared/src/jvmTest/resources/test_drupal_coins_sample_20.json")
            assertTrue(sampleFile.exists(), "test_drupal_coins_sample_20.json must exist")

            val jsonContent = sampleFile.readText()
            assertTrue(OcfQuickJsImporter.isOcfFormat(jsonContent), "Must detect as OCF format")

            val importer = OcfQuickJsImporter(jsonImporter)
            val result = importer.importOcf(jsonContent, "sample_coins.json")

            assertEquals(20, result.importedCount, "Should import all 20 sample items")
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(20, items.size)

            // Test Item 1: Canada 1 Cent (Sold item with order and buyer attributes)
            val canadaCoin =
                items.firstOrNull {
                    it.displayTitle.contains("Canada", ignoreCase = true) && it.displayTitle.contains("1 Cent", ignoreCase = true)
                }
            assertNotNull(canadaCoin, "Canada 1 Cent must be in imported items")
            assertNull(canadaCoin.title, "Redundant standard title should be null")
            assertEquals("Canada", canadaCoin.countryName)
            assertEquals(1935L, canadaCoin.issueYear)
            assertEquals("1 Cent", canadaCoin.faceValue)
            assertEquals("SOLD", canadaCoin.details["Status"])
            assertEquals("NVF", canadaCoin.details["Grade"])
            assertEquals("0.75 GBP", canadaCoin.details["Price"])
            assertNull(canadaCoin.details["Sold To"], "Buyer PII 'Sold To' must be stripped from catalog details")
            assertEquals("2011-05-05", canadaCoin.details["Sold Date"])
            assertEquals("0.75 GBP", canadaCoin.details["Sold Price"])
            assertEquals("26", canadaCoin.details["Order Id"])
            assertNull(canadaCoin.details["Buyer"], "Buyer PII 'Buyer' must be stripped from catalog details")
            assertNull(canadaCoin.details["Email"], "Buyer PII 'Email' must be stripped from catalog details")
            assertEquals("Legacy Drupal Store", canadaCoin.details["Channel"])
            assertTrue(canadaCoin.additionalText?.contains("NICE SHARP COIN") == true)
            assertNull(canadaCoin.details["Notes"])
            assertTrue(canadaCoin.details["Images"]?.contains("CANADA  1 CENT 1935  .jpg") == true)

            // Verify Inventory Item for Canada 1 Cent:
            // Under Option 1 (clean dual-stream separation), SOLD items do not create inventory records in Omnix Desktop
            val canInvList = inventoryRepo.getInventoryItemsForReferenceItem(canadaCoin.id).first()
            assertTrue(canInvList.isEmpty(), "Under Option 1, sold items must not create inventory records in Omnix Desktop")
            assertEquals("1935", canadaCoin.issueDate)
            assertEquals("CA", canadaCoin.countryCode)

            // Test Item 2: Denmark 1 Krone (Active item for sale)
            val denmarkCoin =
                items.firstOrNull {
                    it.displayTitle.contains("Denmark", ignoreCase = true) && it.displayTitle.contains("1 Krone", ignoreCase = true)
                }
            assertNotNull(denmarkCoin, "Denmark 1 Krone must be in imported items")
            assertNull(denmarkCoin.title, "Redundant standard title should be null")
            assertEquals("Denmark", denmarkCoin.countryName)
            assertEquals(1939L, denmarkCoin.issueYear)
            assertEquals("1939", denmarkCoin.issueDate)
            assertEquals("DK", denmarkCoin.countryCode)
            assertEquals("1 Krone", denmarkCoin.faceValue)
            assertEquals("FOR_SALE", denmarkCoin.details["Status"])
            assertEquals("NF", denmarkCoin.details["Grade"])
            assertEquals("1.20 GBP", denmarkCoin.details["Price"])
            assertTrue(denmarkCoin.additionalText?.contains("HAS MARK AT BOTTOM") == true)
            assertNull(denmarkCoin.details["Notes"])

            // Verify Inventory Item for Denmark 1 Krone (Active item for sale)
            val denInvList = inventoryRepo.getInventoryItemsForReferenceItem(denmarkCoin.id).first()
            assertEquals(1, denInvList.size, "Denmark 1 Krone must have 1 linked inventory record")
            val denInv = denInvList.first()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE, denInv.status)
            assertEquals(1.20, denInv.currentValue)
            assertEquals("GBP", denInv.currency)
            assertEquals(1, denInv.locationQuantities.size, "Active item must have a location mapping")
            assertEquals("Store Coin Stock", denInv.locationQuantities.first().locationName)

            // Test Item 3: British Half Crown 1944 (Monarch section & Half Crowns set)
            val halfCrown = items.firstOrNull { it.displayTitle.contains("Half Crown", ignoreCase = true) && it.displayTitle.contains("1944") }
            assertNotNull(halfCrown, "Half Crown 1944 must be in imported items")
            assertEquals("George VI", halfCrown.details["Section"])
            assertNotNull(halfCrown.sectionId)

            val section = sectionRepo.getSectionById(halfCrown.sectionId!!).firstOrNull()
            assertNotNull(section, "Section record for George VI must exist in database")
            assertEquals("George VI", section.name)
            assertEquals(19361211L, section.startDateNum)
            assertEquals(19370101L, section.effectiveStartDateNum)

            val sets = setRepo.getAllSets().first()
            val halfCrownSet = sets.firstOrNull { it.name == "Half Crowns" }
            assertNotNull(halfCrownSet, "Half Crowns set must be created in database")
            val members = setRepo.getSetItems(halfCrownSet.id).first()
            assertTrue(members.isNotEmpty(), "Half Crowns set must have members linked")

            // Test Conditions imported into reference database
            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val conditions = conditionsRepo.getAllConditions().first()
            assertTrue(conditions.any { it.code == "UNC" }, "UNC condition should be imported")
            val circCond = conditions.firstOrNull { it.code == "CIRC" }
            assertNotNull(circCond, "CIRC condition should be imported")
            assertEquals("Circulated", circCond.description, "CIRC condition description should be Circulated")
            assertTrue(conditions.any { it.code == "NVF" }, "NVF condition should be imported")
            assertTrue(conditions.any { it.code == "GVF" }, "GVF condition should be imported")
            assertFalse(conditions.any { it.code == "AU" }, "AU default should be overwritten and replaced by OCF conditions")
            assertFalse(conditions.any { it.code == "XF" }, "XF default should be overwritten and replaced by OCF conditions")

            // Test Country Default Publishers set by migration
            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database)
            val coinsCat = database.collectiblesQueries.getCategoryByCodeOrName("coins").executeAsOneOrNull()
            assertNotNull(coinsCat, "Coins category must exist")

            val gbCountry = countriesRepo.getCountryByName("Great Britain")
            assertNotNull(gbCountry, "Great Britain must exist")
            val gbPubId = countriesRepo.getCountryDefaultPublishers(gbCountry.id)[coinsCat.id]
            assertNotNull(gbPubId, "Great Britain must have default publisher for Coins")
            val gbPub = database.collectiblesQueries.getPublisherById(gbPubId).executeAsOneOrNull()
            assertEquals("SPINK", gbPub?.code, "Great Britain default publisher must be SPINK")

            val canCountry = countriesRepo.getCountryByName("Canada")
            assertNotNull(canCountry, "Canada must exist")
            val canPubId = countriesRepo.getCountryDefaultPublishers(canCountry.id)[coinsCat.id]
            assertNotNull(canPubId, "Canada must have default publisher for Coins")
            val canPub = database.collectiblesQueries.getPublisherById(canPubId).executeAsOneOrNull()
            assertEquals("KM", canPub?.code, "Canada default publisher must be KM")

            val denmarkCountry = countriesRepo.getCountryByName("Denmark")
            assertNotNull(denmarkCountry, "Denmark must exist")
            val denPubId = countriesRepo.getCountryDefaultPublishers(denmarkCountry.id)[coinsCat.id]
            assertNotNull(denPubId, "Denmark must have default publisher for Coins")
            val denPub = database.collectiblesQueries.getPublisherById(denPubId).executeAsOneOrNull()
            assertEquals("KM", denPub?.code, "Denmark default publisher must be KM")
        }

    @Test
    fun testIsOcfFormatDetection() {
        val ocfPayload = """{"source": "Shopify", "items": [{"title": "Coin", "condition_grade": "VF", "sell_price": 5.0}]}"""
        assertTrue(OcfQuickJsImporter.isOcfFormat(ocfPayload))

        val ocfExplicit = """{"format": "omnix_catalog_v1", "items": []}"""
        assertTrue(OcfQuickJsImporter.isOcfFormat(ocfExplicit))

        val nativeOmnix = """{"source": "Omnix", "version": "1.0", "dbSchemaVersion": 2, "items": []}"""
        kotlin.test.assertFalse(OcfQuickJsImporter.isOcfFormat(nativeOmnix))
    }

    @Test
    fun testMalformedJsonHandling() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)

            val importer = OcfQuickJsImporter(jsonImporter)
            val result = importer.importOcf("{ bad json ...", "broken.json")

            assertEquals(0, result.importedCount)
            assertTrue(result.errors.isNotEmpty())
        }

    @Test
    fun testYearInferredFromDescriptionAndInvalidYearSanitized() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('USD', 'US Dollar', '$', 1.3, 0);",
                0,
            )
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                    "source": "Drupal Export",
                    "items": [
                        {
                            "sku": "\t34570",
                            "title": "JAPAN ONE SEN NICE CIRC",
                            "year": null,
                            "description_clean": "ISSUED BETWEEN 1916  1938"
                        },
                        {
                            "sku": "1048",
                            "title": "GEORGE 6TH THREEPENCE 1938 ABFINE",
                            "year": 193,
                            "description_clean": null
                        },
                        {
                            "sku": "2749",
                            "title": "THAILAND HALF PAI 18?? CIRC",
                            "year": 18,
                            "description_clean": "SOME VERDIGRIS AND NICKS BUT INTERESTING DATES EITHER 1874 76 82"
                        },
                        {
                            "sku": "28627",
                            "title": "ELIZ SHILLING 1954S CIRC",
                            "year": 16954,
                            "description_clean": "SCOTTISH TYPE"
                        }
                    ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "year_inference_test.json")
            assertEquals(4, result.importedCount, "Should import all 4 items without DB error")
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(4, items.size)

            val japanItem = items.first { it.displayTitle.contains("Japan", ignoreCase = true) }
            assertEquals(1916L, japanItem.issueYear, "Should infer 1916 from description")
            assertEquals("34570", japanItem.dataSourceItemId, "SKU should have leading tab trimmed")

            val gbItem = items.first { it.displayTitle.contains("Threepence", ignoreCase = true) }
            assertEquals(1938L, gbItem.issueYear, "Should infer 1938 from title when year was corrupt 193")

            val thaiItem = items.first { it.displayTitle.contains("Thailand", ignoreCase = true) }
            assertEquals(1874L, thaiItem.issueYear, "Should infer 1874 from description when year was 18")

            val elizItem = items.first { it.displayTitle.contains("Shilling", ignoreCase = true) }
            assertEquals(1954L, elizItem.issueYear, "Should deduce 1954 from title with numismatic S suffix when year was 16954")
        }

    @Test
    fun testUnmatchedConditionsDoNotCreateNewConditions() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('USD', 'US Dollar', '$', 1.3, 0);",
                0,
            )
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                    "source": "Coins Test",
                    "category": "Coins",
                    "conditions": [
                        { "code": "UNC", "name": "Uncirculated" },
                        { "code": "VF", "name": "Very Fine" }
                    ],
                    "items": [
                        {
                            "sku": "coin_1",
                            "title": "Valid VF Coin",
                            "condition_grade": "VF",
                            "inventory": { "condition_grade": "VF", "status": "FOR_SALE" }
                        },
                        {
                            "sku": "coin_2",
                            "title": "Bogus Grade Coin",
                            "condition_grade": "PENNY",
                            "inventory": { "condition_grade": "1977", "status": "FOR_SALE" }
                        }
                    ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "unmatched_conditions_test.json")
            assertEquals(2, result.importedCount)

            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val conditions = conditionsRepo.getAllConditions().first()

            val conditionCodes = conditions.map { it.code }
            assertTrue("UNC" in conditionCodes)
            assertTrue("VF" in conditionCodes)
            kotlin.test.assertFalse("PENNY" in conditionCodes, "PENNY should not be created as a condition")
            kotlin.test.assertFalse("1977" in conditionCodes, "1977 should not be created as a condition")

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            val coin2 = items.first { it.title == "Bogus Grade Coin" }
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val invList = invRepo.getInventoryItemsForReferenceItem(coin2.id).first()
            assertEquals(1, invList.size)
            kotlin.test.assertNull(invList.first().conditionId, "Condition ID should not be set when condition cannot be matched")
        }

    @Test
    fun testOcfConditionsOverwriteDefaultsForNewCategoryAndPruneUnused() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('USD', 'US Dollar', '$', 1.3, 0);",
                0,
            )
            val database = OmnixDatabase(driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = OcfQuickJsImporter(jsonImporter)

            // Step 1: Import initial batch with custom condition scale (MNH, MH, UNUSED)
            val payload1 =
                """
                {
                    "source": "Stamp Exporter",
                    "category": "Stamps",
                    "conditions": [
                        { "code": "MNH", "name": "Mint Never Hinged" },
                        { "code": "MH", "name": "Mint Hinged" },
                        { "code": "UNUSED", "name": "Unused Stamp" }
                    ],
                    "items": [
                        {
                            "sku": "s1",
                            "title": "Penny Black",
                            "condition_grade": "MNH",
                            "inventory": { "condition_grade": "MNH", "status": "OWNED" }
                        }
                    ]
                }
                """.trimIndent()

            importer.importOcf(payload1, "stamps_1.json")

            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val conditionsAfterFirst = conditionsRepo.getAllConditions().first().map { it.code }
            // Initial defaults like "MNG" or "CTO" should have been overwritten on clean-slate import
            assertTrue("MNH" in conditionsAfterFirst)
            assertTrue("MH" in conditionsAfterFirst)
            assertTrue("UNUSED" in conditionsAfterFirst)
            assertFalse("MNG" in conditionsAfterFirst, "MNG default should have been overwritten on new category")

            // Step 2: Now import an updated OCF feed that defines (MNH, CTO) but drops MH and UNUSED
            // Because MNH is in use by s1, MNH must stay.
            // MH and UNUSED have 0 items referencing them, so they should be safely pruned!
            val payload2 =
                """
                {
                    "source": "Stamp Exporter",
                    "category": "Stamps",
                    "conditions": [
                        { "code": "MNH", "name": "Mint Never Hinged Updated" },
                        { "code": "CTO", "name": "Cancelled To Order" }
                    ],
                    "items": [
                        {
                            "sku": "s2",
                            "title": "Two Penny Blue",
                            "condition_grade": "CTO",
                            "inventory": { "condition_grade": "CTO", "status": "FOR_SALE" }
                        }
                    ]
                }
                """.trimIndent()

            importer.importOcf(payload2, "stamps_2.json")

            val conditionsAfterSecond = conditionsRepo.getAllConditions().first().map { it.code }
            assertTrue("MNH" in conditionsAfterSecond, "In-use MNH condition must be preserved")
            assertTrue("CTO" in conditionsAfterSecond, "Newly declared CTO condition must be added")
            assertFalse("MH" in conditionsAfterSecond, "Unused MH condition should be pruned")
            assertFalse("UNUSED" in conditionsAfterSecond, "Unused UNUSED condition should be pruned")
        }

    @Test
    fun testCountryIsoCodeAndDenominationAndIssueDateInference() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val jsonImporter = createJsonImporter(database, driver)

            val ocfPayload =
                """
                {
                    "source": "Coins on a Budget Drupal 7",
                    "category": "Coins",
                    "items": [
                        {
                            "drupal_nid": 487,
                            "sku": "487",
                            "title": "BANGLADESH FIFTY POISHA 1973",
                            "status": "SOLD",
                            "is_published": false,
                            "sell_price": 0.25,
                            "year": 1973,
                            "condition_grade": "VF",
                            "country": "BANGLADESH",
                            "denomination": null
                        },
                        {
                            "drupal_nid": 28627,
                            "sku": "28627",
                            "title": "ELIZ SHILLING 1954S CIRC",
                            "status": "FOR_SALE",
                            "is_published": true,
                            "sell_price": 1.50,
                            "condition_grade": "CIRC",
                            "country": "Great Britain",
                            "denomination": "Shilling"
                        },
                        {
                            "drupal_nid": 99999,
                            "sku": "99999",
                            "title": "CANADA 10 CENTS CIRC",
                            "status": "FOR_SALE",
                            "is_published": true,
                            "sell_price": 0.50,
                            "year": 1965,
                            "condition_grade": "CIRC",
                            "country": "Canada",
                            "denomination": null
                        }
                    ]
                }
                """.trimIndent()

            val importer = OcfQuickJsImporter(jsonImporter)
            val result = importer.importOcf(ocfPayload, "test_denom.json")
            assertEquals(3, result.importedCount)
            assertTrue(result.errors.isEmpty())

            val items = referenceItemsRepository.getAllReferenceItems().first()

            val bdCoin = items.first { it.displayTitle.contains("Bangladesh", ignoreCase = true) }
            assertEquals(1973L, bdCoin.issueYear)
            assertEquals("1973", bdCoin.issueDate)
            assertEquals(19730101L, bdCoin.issueDateNum)
            assertEquals("BD", bdCoin.countryCode)
            assertEquals("50 Poisha", bdCoin.faceValue)

            val shillingCoin = items.first { it.displayTitle.contains("Shilling", ignoreCase = true) }
            assertEquals(1954L, shillingCoin.issueYear)
            assertEquals("1954", shillingCoin.issueDate)
            assertEquals("GB", shillingCoin.countryCode)
            assertEquals("Shilling", shillingCoin.faceValue)

            val canadaCoin = items.first { it.displayTitle.contains("10 Cents", ignoreCase = true) }
            assertEquals(1965L, canadaCoin.issueYear)
            assertEquals("1965", canadaCoin.issueDate)
            assertEquals("CA", canadaCoin.countryCode)
            assertEquals("10 Cents", canadaCoin.faceValue)

            // Verify country table has ISO codes populated
            val countryRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database)
            assertEquals("BD", countryRepo.getCountryByName("Bangladesh")?.code)
            assertEquals("GB", countryRepo.getCountryByName("Great Britain")?.code)
            assertEquals("CA", countryRepo.getCountryByName("Canada")?.code)

            // Verify CIRC ("Circulated") grade is added even when Drupal OCF has no top-level conditions array
            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val conditions = conditionsRepo.getAllConditions().first()
            val circCondition = conditions.firstOrNull { it.code == "CIRC" }
            assertNotNull(circCondition, "Drupal migration/import should add CIRC condition grade")
            assertEquals("Circulated", circCondition.description, "CIRC condition description should be Circulated")

            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val shillingInv = inventoryRepo.getInventoryItemsForReferenceItem(shillingCoin.id).first().first()
            assertEquals("CIRC", shillingInv.conditionCode)
            assertEquals("Circulated", shillingInv.conditionName)
        }

    @Test
    fun testPseudoCountriesEliminatedAndConvertedToSectionsAndLots() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('USD', 'US Dollar', '$', 1.3, 0);",
                0,
            )
            val database = OmnixDatabase(driver)
            val sectionRepo = CatalogSectionRepository(database)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val setRepo =
                CollectibleSetRepository(
                    database = database,
                    dispatcher = kotlinx.coroutines.Dispatchers.IO,
                    referenceItemsRepository = referenceItemsRepository,
                )
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                    "source": "Drupal Export",
                    "items": [
                        {
                            "sku": "11824",
                            "title": "GB 1965 YEAR SET VFPLUS",
                            "country": "COIN SETS / CASED ITEMS",
                            "year": 1965,
                            "inventory": { "status": "FOR_SALE", "sell_price": 15.0 }
                        },
                        {
                            "sku": "36688",
                            "title": "ELIZ 1964S SHILLINGS X 20 EFPLUS",
                            "country": "BULK LOTS",
                            "year": 1964,
                            "inventory": { "status": "FOR_SALE", "sell_price": 25.0 }
                        },
                        {
                            "sku": "99999",
                            "title": "WORLD MIXED COINS 1KG ACCUMULATION",
                            "country": "BULK COLLECTIONS",
                            "year": null,
                            "inventory": { "status": "FOR_SALE", "sell_price": 30.0 }
                        }
                    ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "pseudo_country_test.json")
            assertEquals(3, result.importedCount, "Should import all 3 items")
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val countryRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database)
            val allCountries = countryRepo.getAllCountries().first().map { it.name }

            // Recommendation 1: Eliminate pseudo-countries from country table
            assertFalse("COIN SETS / CASED ITEMS" in allCountries, "Pseudo-country COIN SETS must not exist")
            assertFalse("BULK LOTS" in allCountries, "Pseudo-country BULK LOTS must not exist")
            assertFalse("BULK COLLECTIONS" in allCountries, "Pseudo-country BULK COLLECTIONS must not exist")

            val items = referenceItemsRepository.getAllReferenceItems().first()

            // Recommendation 2: Resolved real country
            val setItem = items.first { it.dataSourceItemId == "11824" }
            assertEquals("Great Britain", setItem.countryName, "Coin set must resolve real country Great Britain")
            assertEquals("GB", setItem.countryCode)

            val bulkGbItem = items.first { it.dataSourceItemId == "36688" }
            assertEquals("Great Britain", bulkGbItem.countryName, "British bulk lot must resolve real country Great Britain")

            val worldBulkItem = items.first { it.dataSourceItemId == "99999" }
            assertNull(worldBulkItem.countryName, "World mixed lot must have null country")
            assertNull(worldBulkItem.countryId, "World mixed lot must have null countryId")

            // Recommendation 3: Map Coin Sets / Cased Items to catalog_section (Proof & Mint Sets)
            assertEquals("Proof & Mint Sets", setItem.sectionName)
            assertNotNull(setItem.sectionId)
            val proofSection = sectionRepo.getSectionById(setItem.sectionId!!).firstOrNull()
            assertNotNull(proofSection)
            assertEquals("Proof & Mint Sets", proofSection.name)
            assertEquals("SPECIALTY", proofSection.sectionType)

            // Recommendation 4: Map Bulk Lots / Collections to inventory_lot or collectible_set with set_type = LOT
            assertEquals("Bulk Lots & Accumulations", bulkGbItem.sectionName)
            assertNotNull(bulkGbItem.sectionId)
            val bulkSection = sectionRepo.getSectionById(bulkGbItem.sectionId!!).firstOrNull()
            assertNotNull(bulkSection)
            assertEquals("Bulk Lots & Accumulations", bulkSection.name)
            assertEquals("SPECIALTY", bulkSection.sectionType)

            val invGb = inventoryRepo.getInventoryItemsForReferenceItem(bulkGbItem.id).first().first()
            assertTrue(invGb.customAttributes.contains("\"lot_type\":\"LOT\""))
            assertTrue(invGb.customAttributes.contains("\"is_lot\":\"true\""))
            assertTrue(invGb.customAttributes.contains("\"lot_item_count\":\"20\""))

            val sets = setRepo.getAllSets().first()
            val yearSet = sets.firstOrNull { it.name == "GB 1965 YEAR SET VFPLUS" }
            assertNotNull(yearSet, "Coin set must exist in collectible_set")
            assertEquals("SERIES", yearSet.setType)
            assertEquals(proofSection.id, yearSet.sectionId)

            val bulkLotSet = sets.firstOrNull { it.name == "ELIZ 1964S SHILLINGS X 20 EFPLUS" }
            assertNotNull(bulkLotSet, "Bulk lot must exist in collectible_set")
            assertEquals("LOT", bulkLotSet.setType)
            assertEquals(20L, bulkLotSet.expectedItemsCount)

            val worldLotSet = sets.firstOrNull { it.name == "WORLD MIXED COINS 1KG ACCUMULATION" }
            assertNotNull(worldLotSet, "World lot must exist in collectible_set")
            assertEquals("LOT", worldLotSet.setType)
            assertNull(worldLotSet.countryId, "World lot collectible_set must have null countryId")
        }

    @Test
    fun testOcfImport_soldItemExcludedFromInventory_andActiveItemImported() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val jsonImporter = createJsonImporter(database, driver, inventoryRepository = inventoryRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "source": "Coins on a Budget",
                  "items": [
                    {
                      "drupal_nid": 101,
                      "sku": "101",
                      "title": "AUSTRALIA 1/2 PENNY 1914H",
                      "country": "AUSTRALIA",
                      "country_code": "AU",
                      "year": 1914,
                      "denomination": "1/2 Penny",
                      "status": "FOR_SALE",
                      "sell_price": 5.0,
                      "condition_grade": "VF"
                    },
                    {
                      "drupal_nid": 102,
                      "sku": "102",
                      "title": "CANADA 1 CENT 1935",
                      "country": "CANADA",
                      "country_code": "CA",
                      "year": 1935,
                      "denomination": "Cent",
                      "status": "SOLD",
                      "sell_price": 0.75,
                      "sold_price": 0.75,
                      "sold_date": "2011-05-05",
                      "sold_to": "Example Buyer (Order #26)",
                      "custom_attributes": {
                        "order_id": 26,
                        "buyer": "Example Buyer",
                        "email": "buyer@example.com"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "sold_item_test.json")
            assertEquals(2, result.importedCount, "Both items must be imported into reference catalog")
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val refItems = referenceItemsRepository.getAllReferenceItems().first()
            assertEquals(2, refItems.size, "Reference catalog must contain both items")

            val activeRef = refItems.first { it.dataSourceItemId == "101" }
            val soldRef = refItems.first { it.dataSourceItemId == "102" }

            // Active item must have physical inventory stock
            val activeInventory = inventoryRepo.getInventoryItemsForReferenceItem(activeRef.id).first()
            assertEquals(1, activeInventory.size, "Active item must have 1 physical inventory item")
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE, activeInventory.first().status)

            // Sold item must NOT have physical inventory stock in Omnix Desktop
            val soldInventory = inventoryRepo.getInventoryItemsForReferenceItem(soldRef.id).first()
            assertTrue(soldInventory.isEmpty(), "SOLD item must have 0 inventory allocations in Omnix Desktop")
        }

    @Test
    fun testOcfImport_fractionalFaceValues_useUnicodeEquivalents() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "source": "Coins on a Budget",
                  "category": "Coins",
                  "items": [
                    {
                      "country": "Australia",
                      "title": "Australia 1/2 Penny 1914H",
                      "face_value": "1/2d",
                      "year": 1914
                    },
                    {
                      "country": "Great Britain",
                      "title": "Great Britain 1/2 Farthing 1844",
                      "face_value": "1/2 Farthing",
                      "year": 1844
                    },
                    {
                      "country": "Netherlands",
                      "title": "Netherlands 2 1/2 Cents 1941",
                      "face_value": "2 1/2 Cents",
                      "year": 1941
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "fractions_test.json")
            assertEquals(3, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val items = referenceItemsRepository.getAllReferenceItems().first()
            val aus = items.first { it.countryName == "Australia" }
            assertEquals("½d", aus.faceValue)

            val gb = items.first { it.countryName == "Great Britain" }
            assertEquals("½ Farthing", gb.faceValue)

            val nl = items.first { it.countryName == "Netherlands" }
            assertEquals("2½ Cents", nl.faceValue)
        }

    @Test
    fun testZeroPriceItemDowngradedToOwnedStatusOnMigration() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val jsonImporter = createJsonImporter(database, driver, inventoryRepository = inventoryRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                    "source": "Coins on a Budget",
                    "category": "Coins",
                    "items": [
                        {
                            "sku": "zero_price_1",
                            "title": "Zero Price Coin",
                            "country": "Great Britain",
                            "year": 1950,
                            "inventory": { "status": "FOR_SALE", "sell_price": 0.0 }
                        },
                        {
                            "sku": "missing_price_1",
                            "title": "Missing Price Coin",
                            "country": "Great Britain",
                            "year": 1951,
                            "status": "FOR_SALE"
                        },
                        {
                            "sku": "valid_price_1",
                            "title": "Valid Price Coin",
                            "country": "Great Britain",
                            "year": 1952,
                            "inventory": { "status": "FOR_SALE", "sell_price": 4.50 }
                        }
                    ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "zero_price_migration_test.json")
            assertEquals(3, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val allRefs = referenceItemsRepository.getAllReferenceItems().first()
            val zeroRef = allRefs.first { it.displayTitle.contains("Zero Price Coin", ignoreCase = true) }
            val missingRef = allRefs.first { it.displayTitle.contains("Missing Price Coin", ignoreCase = true) }
            val validRef = allRefs.first { it.displayTitle.contains("Valid Price Coin", ignoreCase = true) }

            val zeroInv = inventoryRepo.getInventoryItemsForReferenceItem(zeroRef.id).first().first()
            val missingInv = inventoryRepo.getInventoryItemsForReferenceItem(missingRef.id).first().first()
            val validInv = inventoryRepo.getInventoryItemsForReferenceItem(validRef.id).first().first()

            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                zeroInv.status,
            )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                missingInv.status,
            )
            assertEquals(
                org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE,
                validInv.status,
            )
        }

    @Test
    fun testOcfImport_notesDeduplicatedAgainstDerivedTitle() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val jsonImporter = createJsonImporter(database, driver)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "source": "Coins on a Budget",
                  "category": "Coins",
                  "items": [
                    {
                      "drupal_nid": 201,
                      "sku": "201",
                      "country": "Belgium",
                      "face_value": "1 Franc",
                      "denomination": "Franc",
                      "year": 1951,
                      "description_clean": "BELGIE"
                    },
                    {
                      "drupal_nid": 202,
                      "sku": "202",
                      "country": "Great Britain",
                      "title": "Scottish",
                      "face_value": "1/-",
                      "denomination": "Shilling",
                      "year": 1959,
                      "description_clean": "SCOTTISH TYPE KEY DATE"
                    },
                    {
                      "drupal_nid": 203,
                      "sku": "203",
                      "country": "Angola",
                      "face_value": "5 Kwanzas",
                      "denomination": "Kwanza",
                      "year": 1977,
                      "description_clean": "NO DATE TYPE (1977)"
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "notes_dedup_test.json")
            assertEquals(3, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val allRefs = referenceItemsRepository.getAllReferenceItems().first()
            val bel = allRefs.first { it.dataSourceItemId == "201" }
            assertNull(bel.title)
            assertNull(bel.additionalText, "Pure country note 'BELGIE' must be removed")
            assertNull(bel.details["Notes"], "details['Notes'] must not exist")

            val gb = allRefs.first { it.dataSourceItemId == "202" }
            assertNull(gb.title, "Title must be null when country + face_value + year exist")
            assertEquals(
                "Scottish - KEY DATE",
                gb.additionalText,
                "Distinguishing title and deduplicated note must be merged into additionalText",
            )
            assertNull(gb.details["Notes"], "details['Notes'] must not exist")

            val ang = allRefs.first { it.dataSourceItemId == "203" }
            assertNull(ang.title)
            assertEquals("NO DATE TYPE", ang.additionalText, "Duplicate year '(1977)' must be stripped and stored in additionalText")
            assertNull(ang.details["Notes"], "details['Notes'] must not exist")
        }

    @Test
    fun testIsOcfFormatDetectsOmnixCommonV1AndLegacyCatalogV1() {
        val commonV1 = """{"format": "omnix_common_v1", "items": [], "customers": [], "orders": []}"""
        val catalogV1 = """{"format": "omnix_catalog_v1", "items": []}"""
        val nonOcf = """{"format": "custom_other_v2", "items": []}"""

        assertTrue(OcfQuickJsImporter.isOcfFormat(commonV1), "omnix_common_v1 must be detected as OCF")
        assertTrue(OcfQuickJsImporter.isOcfFormat(catalogV1), "omnix_catalog_v1 must remain backward-compatible")
        assertFalse(OcfQuickJsImporter.isOcfFormat(nonOcf), "Unknown format must not be detected as OCF")
    }

    @Test
    fun testOmnixCommonIgnoresCommerceSectionsAndStripsPii() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            driver.execute(
                null,
                "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                0,
            )
            val database = OmnixDatabase(driver)
            val sectionRepo = CatalogSectionRepository(database)
            val referenceItemsRepository = ReferenceItemsRepository(database, driver)
            val setRepo =
                CollectibleSetRepository(
                    database = database,
                    dispatcher = kotlinx.coroutines.Dispatchers.IO,
                    referenceItemsRepository = referenceItemsRepository,
                )
            val inventoryRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, kotlinx.coroutines.Dispatchers.IO)
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "version": "1.0",
                  "source": "Shopify Migration",
                  "category": "Coins",
                  "customers": [
                    {
                      "email": "alice@example.com",
                      "fullName": "Alice Collector",
                      "phone": "+44 7700 900123",
                      "notes": "VIP buyer"
                    }
                  ],
                  "orders": [
                    {
                      "orderNumber": "ORD-900",
                      "customerEmail": "alice@example.com",
                      "customerName": "Alice Collector",
                      "totalAmount": 25.00,
                      "items": [{"sku": "SKU-ACT-1", "title": "Active Crown", "unitPrice": 25.00}]
                    }
                  ],
                  "pages": {
                    "aboutMarkdown": "# About Us"
                  },
                  "items": [
                    {
                      "sku": "SKU-ACT-1",
                      "country": "Great Britain",
                      "face_value": "1 Crown",
                      "year": 1935,
                      "status": "FOR_SALE",
                      "sell_price": 25.00,
                      "currency": "GBP",
                      "buyer_email": "alice@example.com",
                      "custom_attributes": {
                        "Buyer": "Alice Collector",
                        "Phone": "+44 7700 900123",
                        "Shipping Address": "10 High St",
                        "Mint": "Royal Mint"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "omnix_common.json", excludeSoldInventory = true)
            assertEquals(1, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val ref = referenceItemsRepository.getAllReferenceItems().first().single()
            assertEquals("Royal Mint", ref.details["Mint"])
            assertNull(ref.details["Buyer"])
            assertNull(ref.details["Phone"])
            assertNull(ref.details["Shipping Address"])
            assertNull(ref.details["Email"])

            val invList = inventoryRepo.getInventoryItemsForReferenceItem(ref.id).first()
            assertEquals(1, invList.size)
            val inv = invList.single()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.FOR_SALE, inv.status)
            assertNull(inv.soldTo)
            val attrs = kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(inv.customAttributes)
            assertEquals("Royal Mint", attrs["Mint"])
            assertNull(attrs["Buyer"])
            assertNull(attrs["Phone"])
            assertNull(attrs["Shipping Address"])
        }

    @Test
    fun testImportSoldInventoryOptInControlsSoldInventoryCreation() =
        runTest {
            suspend fun runWithFlag(excludeSold: Boolean): List<org.edranor.omnix.feature.inventory.domain.InventoryItemModel> {
                val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
                OmnixDatabase.Schema.create(driver)
                driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
                driver.execute(
                    null,
                    "INSERT INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
                    0,
                )
                val database = OmnixDatabase(driver)
                val sectionRepo = CatalogSectionRepository(database)
                val referenceItemsRepository = ReferenceItemsRepository(database, driver)
                val setRepo =
                    CollectibleSetRepository(
                        database = database,
                        dispatcher = kotlinx.coroutines.Dispatchers.IO,
                        referenceItemsRepository = referenceItemsRepository,
                    )
                val inventoryRepo =
                    org.edranor.omnix.feature.inventory.data.InventoryRepository(
                        database,
                        kotlinx.coroutines.Dispatchers.IO,
                    )
                val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo)
                val importer = OcfQuickJsImporter(jsonImporter)

                val payload =
                    """
                    {
                      "format": "omnix_common_v1",
                      "category": "Coins",
                      "items": [
                        {
                          "sku": "SKU-SOLD-42",
                          "country": "Canada",
                          "face_value": "1 Dollar",
                          "year": 1967,
                          "status": "SOLD",
                          "sold_price": 18.50,
                          "sold_date": "2024-02-10",
                          "sold_to": "Private Collector",
                          "order_id": "26",
                          "buyer_name": "Jane Doe",
                          "buyer_email": "jane@example.com",
                          "custom_attributes": {
                            "Grade": "UNC",
                            "Email": "jane@example.com",
                            "Customer Phone": "555-0100"
                          }
                        }
                      ]
                    }
                    """.trimIndent()

                val res = importer.importOcf(payload, "sold_toggle.json", excludeSoldInventory = excludeSold)
                assertEquals(1, res.importedCount)
                assertTrue(res.errors.isEmpty(), "Import errors: ${res.errors}")
                val ref = referenceItemsRepository.getAllReferenceItems().first().single()
                assertNull(ref.details["Sold To"])
                assertNull(ref.details["Buyer"])
                assertNull(ref.details["Email"])
                return inventoryRepo.getInventoryItemsForReferenceItem(ref.id).first()
            }

            // Default (excludeSold = true): no inventory record created for SOLD items
            val excludedInv = runWithFlag(excludeSold = true)
            assertTrue(excludedInv.isEmpty(), "SOLD item must not create inventory when excludeSoldInventory=true")

            // Opt-in (excludeSold = false): SOLD inventory created without buyer PII
            val includedInv = runWithFlag(excludeSold = false)
            assertEquals(1, includedInv.size, "SOLD item must create inventory when excludeSoldInventory=false")
            val inv = includedInv.single()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD, inv.status)
            assertEquals(18.50, inv.soldPrice)
            assertNull(inv.soldTo, "InventoryItemModel.soldTo must stay null (no buyer PII)")
            assertEquals("Order #26", inv.dispositionNotes, "Non-PII order reference must stay in dispositionNotes")
            val attrs = kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(inv.customAttributes)
            assertEquals("UNC", attrs["Grade"])
            assertNull(attrs["Email"])
            assertNull(attrs["Customer Phone"])
        }

    @Test
    fun testOcfScriptMatchesToolsCliScript() {
        val cliFile =
            File("tools/ocf_to_omnix.js").takeIf { it.exists() }
                ?: File("../tools/ocf_to_omnix.js")
        assertTrue(cliFile.exists(), "tools/ocf_to_omnix.js must exist")

        val embeddedCore = OcfScript.SCRIPT.lines().map { it.trimEnd() }.joinToString("\n").trim()
        val cliContent = cliFile.readText()
        val cliCore =
            cliContent
                .substringBefore("if (typeof module !== 'undefined' && module.exports)")
                .lines()
                .map { it.trimEnd() }
                .joinToString("\n")
                .trim()

        assertEquals(embeddedCore, cliCore, "OcfScript.SCRIPT and tools/ocf_to_omnix.js core must stay in sync")
    }
}

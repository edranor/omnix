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
        storefrontRepository: org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository? = null,
        countryGroupRepository: org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository? = null,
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
        val sfRepo =
            storefrontRepository
                ?: org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(database, kotlinx.coroutines.Dispatchers.IO)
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
            storefrontRepository = sfRepo,
            countryGroupRepository = countryGroupRepository,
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

            // Verify Inventory Item & Storefront Link for Canada 1 Cent (SOLD):
            val canInvList = inventoryRepo.getInventoryItemsForReferenceItem(canadaCoin.id).first()
            assertEquals(1, canInvList.size, "SOLD items must create a SOLD inventory record by default")
            val canInv = canInvList.single()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD, canInv.status)
            assertEquals(0.75, canInv.soldPrice)
            assertEquals("2011-05-05", canInv.soldDate)
            assertNull(canInv.soldTo, "Buyer PII must remain null on SOLD inventory records")

            val storefrontRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(database, kotlinx.coroutines.Dispatchers.IO)
            val canSf = storefrontRepo.getStorefrontListingSync(canInv.id)
            assertNotNull(canSf, "SOLD item must create a matching inventory_item_storefront row")
            assertEquals(canadaCoin.details["SKU"], canSf.sku)
            assertEquals(canadaCoin.details["Drupal NID"], canSf.storefrontListingId)
            assertEquals(org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.SOLD, canSf.listingStatus)
            assertEquals(0.75, canSf.askingPrice)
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

            val section = sectionRepo.getSectionById(halfCrown.sectionId).firstOrNull()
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

            // Verify Great Britain monarch sections keep Great Britain country scope and non-GB coins do not fall into Elizabeth II
            val coinSections = sectionRepo.getSectionsByCategory(coinsCat.id).first()
            val monarchSections = coinSections.filter { it.sectionType == "TEMPORAL" }
            assertTrue(monarchSections.isNotEmpty(), "Great Britain monarch sections must be present")
            monarchSections.forEach { sec ->
                assertEquals(
                    gbCountry.id,
                    sec.countryId,
                    "Monarch section '${sec.name}' must be scoped to Great Britain, not All Countries",
                )
                assertFalse(
                    sec.appliesToAllCountries,
                    "Monarch section '${sec.name}' must not have appliesToAllCountries=true",
                )
            }
            val nonGbRegularCoins =
                items.filter { item ->
                    item.countryId?.value != gbCountry.id &&
                        item.issueYear in 1953L..2022L &&
                        item.sectionName !in listOf("Proof & Mint Sets", "Bulk Lots & Accumulations")
                }
            assertTrue(nonGbRegularCoins.isNotEmpty(), "Sample must include non-GB coins in 1953..2022")
            nonGbRegularCoins.forEach { nonGbCoin ->
                assertNull(
                    nonGbCoin.sectionId,
                    "Non-GB coin '${nonGbCoin.displayTitle}' (${nonGbCoin.countryName}) must not be assigned a GB monarch section",
                )
            }
        }

    @Test
    fun testIsOcfFormatDetection() {
        val unformattedPayload = """{"source": "Shopify", "items": [{"title": "Coin", "condition_grade": "VF", "sell_price": 5.0}]}"""
        assertFalse(OcfQuickJsImporter.isOcfFormat(unformattedPayload), "Payloads without explicit OCF format must be rejected")

        val ocfCommon = """{"format": "omnix_common_v1", "items": []}"""
        assertTrue(OcfQuickJsImporter.isOcfFormat(ocfCommon))

        val ocfExplicit = """{"format": "omnix_catalog_v1", "items": []}"""
        assertTrue(OcfQuickJsImporter.isOcfFormat(ocfExplicit))

        val nativeOmnix = """{"format": "omnix_common_v1", "source": "Omnix", "version": "1.0", "dbSchemaVersion": 2, "items": []}"""
        assertFalse(OcfQuickJsImporter.isOcfFormat(nativeOmnix), "Native Omnix archives with dbSchemaVersion must not match OCF")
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
    fun testInvalidYearAndUntrimmedSkuFailValidation() =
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
                    "format": "omnix_common_v1",
                    "version": "1.0",
                    "source": "Drupal Export",
                    "category": "Coins",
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

            val result = importer.importOcf(payload, "invalid_year_sku_test.json")
            assertEquals(0, result.importedCount, "Validation errors must fail fast before importing items")
            assertTrue(result.errors.isNotEmpty(), "Expected validation errors for untrimmed SKU and invalid years")
            val combinedErrors = result.errors.joinToString("\n")
            assertTrue(combinedErrors.contains("sku", ignoreCase = true), "Errors should flag untrimmed SKU: $combinedErrors")
            assertTrue(combinedErrors.contains("193"), "Errors should flag invalid year 193: $combinedErrors")
            assertTrue(combinedErrors.contains("18"), "Errors should flag invalid year 18: $combinedErrors")
            assertTrue(combinedErrors.contains("16954"), "Errors should flag invalid year 16954: $combinedErrors")

            val itemsRepo = ReferenceItemsRepository(database, driver)
            val items = itemsRepo.getAllReferenceItems().first()
            assertEquals(0, items.size, "Fail-fast validation must leave database reference items empty")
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
                    "format": "omnix_common_v1",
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
                    "format": "omnix_common_v1",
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

            val res1 = importer.importOcf(payload1, "stamps_1.json")
            assertTrue(res1.errors.isEmpty(), "First stamps import errors: ${res1.errors}")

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
                    "format": "omnix_common_v1",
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

            val res2 = importer.importOcf(payload2, "stamps_2.json")
            assertTrue(res2.errors.isEmpty(), "Second stamps import errors: ${res2.errors}")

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
                    "format": "omnix_common_v1",
                    "version": "1.0",
                    "source": "Coins on a Budget Drupal 7",
                    "category": "Coins",
                    "conditions": [
                        { "code": "VF", "name": "Very Fine" },
                        { "code": "CIRC", "name": "Circulated" }
                    ],
                    "items": [
                        {
                            "drupal_nid": 487,
                            "sku": "487",
                            "title": null,
                            "status": "SOLD",
                            "is_published": false,
                            "sell_price": 0.25,
                            "year": 1973,
                            "condition_grade": "VF",
                            "country": "BANGLADESH",
                            "denomination": "Poisha",
                            "face_value": "50 Poisha"
                        },
                        {
                            "drupal_nid": 28627,
                            "sku": "28627",
                            "title": null,
                            "status": "FOR_SALE",
                            "is_published": true,
                            "sell_price": 1.50,
                            "year": 1954,
                            "condition_grade": "CIRC",
                            "country": "Great Britain",
                            "denomination": "Shilling",
                            "face_value": "Shilling"
                        },
                        {
                            "drupal_nid": 99999,
                            "sku": "99999",
                            "title": null,
                            "status": "FOR_SALE",
                            "is_published": true,
                            "sell_price": 0.50,
                            "year": 1965,
                            "condition_grade": "CIRC",
                            "country": "Canada",
                            "denomination": "Cent",
                            "face_value": "10 Cents"
                        }
                    ]
                }
                """.trimIndent()

            val importer = OcfQuickJsImporter(jsonImporter)
            val result = importer.importOcf(ocfPayload, "test_denom.json")
            assertEquals(3, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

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

            // Verify only declared conditions (VF, CIRC) exist — no undeclared grades are auto-injected
            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val conditions = conditionsRepo.getAllConditions().first()
            assertEquals(listOf("CIRC", "VF"), conditions.map { it.code }.sorted())
            val circCondition = conditions.firstOrNull { it.code == "CIRC" }
            assertNotNull(circCondition, "Declared CIRC condition grade should be imported")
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
                    "format": "omnix_common_v1",
                    "version": "1.0",
                    "source": "Drupal Export",
                    "category": "Coins",
                    "sections": [
                        {
                            "id": "sec_proof_mint_sets",
                            "name": "Proof & Mint Sets",
                            "country": null,
                            "category": "Coins",
                            "section_type": "SPECIALTY",
                            "applies_to_all_countries": true
                        },
                        {
                            "id": "sec_bulk_lots",
                            "name": "Bulk Lots & Accumulations",
                            "country": null,
                            "category": "Coins",
                            "section_type": "SPECIALTY",
                            "applies_to_all_countries": true
                        }
                    ],
                    "sets": [
                        {
                            "id": "set_11824",
                            "name": "GB 1965 YEAR SET VFPLUS",
                            "code": "11824",
                            "country": "Great Britain",
                            "category": "Coins",
                            "section_id": "sec_proof_mint_sets",
                            "set_type": "SERIES",
                            "start_year": 1965,
                            "end_year": 1965,
                            "member_skus": ["11824"]
                        },
                        {
                            "id": "lot_36688",
                            "name": "ELIZ 1964S SHILLINGS X 20 EFPLUS",
                            "code": "36688",
                            "country": "Great Britain",
                            "category": "Coins",
                            "section_id": "sec_bulk_lots",
                            "set_type": "LOT",
                            "start_year": 1964,
                            "end_year": 1964,
                            "expected_items_count": 20,
                            "member_skus": ["36688"]
                        },
                        {
                            "id": "lot_99999",
                            "name": "WORLD MIXED COINS 1KG ACCUMULATION",
                            "code": "99999",
                            "country": null,
                            "category": "Coins",
                            "section_id": "sec_bulk_lots",
                            "set_type": "LOT",
                            "expected_items_count": 1,
                            "member_skus": ["99999"]
                        }
                    ],
                    "items": [
                        {
                            "sku": "11824",
                            "title": "GB 1965 YEAR SET VFPLUS",
                            "country": "Great Britain",
                            "section_name": "Proof & Mint Sets",
                            "year": 1965,
                            "inventory": { "status": "FOR_SALE", "sell_price": 15.0 }
                        },
                        {
                            "sku": "36688",
                            "title": "ELIZ 1964S SHILLINGS X 20 EFPLUS",
                            "country": "Great Britain",
                            "section_name": "Bulk Lots & Accumulations",
                            "year": 1964,
                            "is_lot": true,
                            "lot_count": 20,
                            "inventory": { "status": "FOR_SALE", "sell_price": 25.0 }
                        },
                        {
                            "sku": "99999",
                            "title": "WORLD MIXED COINS 1KG ACCUMULATION",
                            "country": null,
                            "section_name": "Bulk Lots & Accumulations",
                            "year": null,
                            "is_lot": true,
                            "lot_count": 1,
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

            // Recommendation 3: Map Coin Sets / Cased Items to single All-Countries catalog_section (Proof & Mint Sets)
            assertEquals("Proof & Mint Sets", setItem.sectionName)
            assertNotNull(setItem.sectionId)
            val proofSection = sectionRepo.getSectionById(setItem.sectionId).firstOrNull()
            assertNotNull(proofSection)
            assertEquals("Proof & Mint Sets", proofSection.name)
            assertEquals("SPECIALTY", proofSection.sectionType)
            assertNull(proofSection.countryId, "Proof & Mint Sets section must use All Countries scope (null countryId)")
            assertTrue(proofSection.appliesToAllCountries, "Proof & Mint Sets section must set appliesToAllCountries=true")

            // Recommendation 4: Map Bulk Lots / Collections to single All-Countries section and collectible_set with set_type = LOT
            assertEquals("Bulk Lots & Accumulations", bulkGbItem.sectionName)
            assertNotNull(bulkGbItem.sectionId)
            val bulkSection = sectionRepo.getSectionById(bulkGbItem.sectionId).firstOrNull()
            assertNotNull(bulkSection)
            assertEquals("Bulk Lots & Accumulations", bulkSection.name)
            assertEquals("SPECIALTY", bulkSection.sectionType)
            assertNull(bulkSection.countryId, "Bulk Lots & Accumulations section must use All Countries scope (null countryId)")
            assertTrue(bulkSection.appliesToAllCountries, "Bulk Lots & Accumulations section must set appliesToAllCountries=true")
            assertEquals("Bulk Lots & Accumulations", worldBulkItem.sectionName)
            assertEquals(bulkSection.id, worldBulkItem.sectionId, "World bulk lot must reuse the single Bulk Lots & Accumulations section")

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
            assertEquals(bulkSection.id, worldLotSet.sectionId)
        }

    @Test
    fun testOcfImport_soldItemCreatesSoldInventoryAndStorefront_andActiveItemImported() =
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
            val storefrontRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(database, kotlinx.coroutines.Dispatchers.IO)
            val jsonImporter =
                createJsonImporter(
                    database,
                    driver,
                    inventoryRepository = inventoryRepo,
                    storefrontRepository = storefrontRepo,
                )
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget",
                  "category": "Coins",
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
                      "purchase_price": 0.25,
                      "acquisition_date": "2010-08-12",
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

            // Sold item must have SOLD inventory stock and matching SOLD storefront row
            val soldInventory = inventoryRepo.getInventoryItemsForReferenceItem(soldRef.id).first()
            assertEquals(1, soldInventory.size, "SOLD item must create 1 SOLD inventory record")
            val soldInv = soldInventory.single()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD, soldInv.status)
            assertEquals(0.75, soldInv.soldPrice)
            assertEquals("2011-05-05", soldInv.soldDate)
            assertEquals(0.25, soldInv.purchasePrice)
            assertEquals("2010-08-12", soldInv.acquisitionDate)
            assertNull(soldInv.soldTo, "Buyer PII must remain null")

            val soldStorefront = storefrontRepo.getStorefrontListingSync(soldInv.id)
            assertNotNull(soldStorefront, "SOLD item must have a matching inventory_item_storefront row")
            assertEquals("102", soldStorefront.sku)
            assertEquals("102", soldStorefront.storefrontListingId)
            assertEquals(org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.SOLD, soldStorefront.listingStatus)
            assertEquals(0.75, soldStorefront.askingPrice)
            assertEquals("GBP", soldStorefront.currency)
            assertEquals(soldInv.id, storefrontRepo.getStorefrontListingBySku("102")?.inventoryItemId)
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
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "frac_au",
                      "country": "Australia",
                      "title": "Australia 1/2 Penny 1914H",
                      "face_value": "1/2d",
                      "year": 1914
                    },
                    {
                      "sku": "frac_gb",
                      "country": "Great Britain",
                      "title": "Great Britain 1/2 Farthing 1844",
                      "face_value": "1/2 Farthing",
                      "year": 1844
                    },
                    {
                      "sku": "frac_nl",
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
                    "format": "omnix_common_v1",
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
    fun testOcfImporterPreservesTitlesLocationsAndNotesVerbatim() =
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
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget Drupal 7",
                  "category": "Coins",
                  "conditions": [
                    { "code": "VF", "name": "Very Fine" }
                  ],
                  "items": [
                    {
                      "drupal_nid": 201,
                      "sku": "201",
                      "country": "Belgium",
                      "title": null,
                      "face_value": "1 Franc",
                      "denomination": "Franc",
                      "year": 1951,
                      "additional_text": "BELGIE",
                      "condition_grade": "VF",
                      "status": "FOR_SALE",
                      "sell_price": 2.00,
                      "inventory": { "status": "FOR_SALE", "sell_price": 2.00, "location": "Store Stock > Tray 1" }
                    },
                    {
                      "drupal_nid": 202,
                      "sku": "202",
                      "country": "Great Britain",
                      "title": "Scottish",
                      "face_value": "1/-",
                      "denomination": "Shilling",
                      "year": 1959,
                      "description_clean": "SCOTTISH TYPE KEY DATE",
                      "condition_grade": "VF",
                      "status": "FOR_SALE",
                      "sell_price": 5.00,
                      "inventory": { "status": "FOR_SALE", "sell_price": 5.00, "location": "Vault Tray A > Slot 4" }
                    },
                    {
                      "drupal_nid": 203,
                      "sku": "203",
                      "country": "Angola",
                      "title": null,
                      "face_value": "5 Kwanzas",
                      "denomination": "Kwanza",
                      "year": 1977,
                      "description_clean": "NO DATE TYPE (1977)"
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "verbatim_preservation_test.json")
            assertEquals(3, result.importedCount)
            assertTrue(result.errors.isEmpty(), "Import errors: ${result.errors}")

            val allRefs = referenceItemsRepository.getAllReferenceItems().first()
            val bel = allRefs.first { it.dataSourceItemId == "201" }
            assertNull(bel.title)
            assertEquals("BELGIE", bel.additionalText, "additional_text must be preserved verbatim")
            assertNull(bel.details["Notes"], "details['Notes'] must not exist")

            val gb = allRefs.first { it.dataSourceItemId == "202" }
            assertEquals("Scottish", gb.title, "Title must be preserved verbatim without wiping")
            assertEquals("SCOTTISH TYPE KEY DATE", gb.additionalText, "Notes/description must be preserved verbatim")
            assertNull(gb.details["Notes"], "details['Notes'] must not exist")

            val ang = allRefs.first { it.dataSourceItemId == "203" }
            assertNull(ang.title)
            assertEquals("NO DATE TYPE (1977)", ang.additionalText, "Year parentheticals must not be stripped from notes")
            assertNull(ang.details["Notes"], "details['Notes'] must not exist")

            val belInv = inventoryRepo.getInventoryItemsForReferenceItem(bel.id).first().single()
            assertEquals("Store Stock > Tray 1", belInv.locationQuantities.single().locationName)
            val gbInv = inventoryRepo.getInventoryItemsForReferenceItem(gb.id).first().single()
            assertEquals("Vault Tray A > Slot 4", gbInv.locationQuantities.single().locationName)

            val conditionsRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database)
            val conditionCodes = conditionsRepo.getAllConditions().first().map { it.code }
            assertEquals(listOf("VF"), conditionCodes, "CIRC must not be auto-injected on Drupal imports")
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
            suspend fun runWithFlag(
                excludeSold: Boolean,
            ): Pair<List<org.edranor.omnix.feature.inventory.domain.InventoryItemModel>, org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel?> {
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
                val storefrontRepo =
                    org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(
                        database,
                        kotlinx.coroutines.Dispatchers.IO,
                    )
                val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo, storefrontRepo)
                val importer = OcfQuickJsImporter(jsonImporter)

                val payload =
                    """
                    {
                      "format": "omnix_common_v1",
                      "category": "Coins",
                      "items": [
                        {
                          "sku": "SKU-SOLD-42",
                          "listingId": "listing-420",
                          "country": "Canada",
                          "face_value": "1 Dollar",
                          "year": 1967,
                          "status": "SOLD",
                          "asking_price": 20.00,
                          "sold_price": 18.50,
                          "sold_date": "2024-02-10",
                          "purchase_price": 10.00,
                          "acquisition_date": "2023-06-15",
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
                val invList = inventoryRepo.getInventoryItemsForReferenceItem(ref.id).first()
                val sf = storefrontRepo.getStorefrontListingBySku("SKU-SOLD-42")
                return invList to sf
            }

            // Explicit opt-out (excludeSold = true): no inventory or storefront record created for SOLD items
            val (excludedInv, excludedSf) = runWithFlag(excludeSold = true)
            assertTrue(excludedInv.isEmpty(), "SOLD item must not create inventory when excludeSoldInventory=true")
            assertNull(excludedSf, "SOLD item must not create storefront row when excludeSoldInventory=true")

            // Default (excludeSold = false): SOLD inventory & storefront created without buyer PII
            val (includedInv, includedSf) = runWithFlag(excludeSold = false)
            assertEquals(1, includedInv.size, "SOLD item must create inventory when excludeSoldInventory=false")
            val inv = includedInv.single()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.SOLD, inv.status)
            assertEquals(18.50, inv.soldPrice)
            assertEquals("2024-02-10", inv.soldDate)
            assertEquals(10.00, inv.purchasePrice)
            assertEquals("2023-06-15", inv.acquisitionDate)
            assertNull(inv.soldTo, "InventoryItemModel.soldTo must stay null (no buyer PII)")
            assertEquals("Order #26", inv.dispositionNotes, "Non-PII order reference must stay in dispositionNotes")
            val attrs = kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(inv.customAttributes)
            assertEquals("UNC", attrs["Grade"])
            assertNull(attrs["Email"])
            assertNull(attrs["Customer Phone"])

            assertNotNull(includedSf, "SOLD item must create matching inventory_item_storefront row")
            assertEquals(inv.id, includedSf.inventoryItemId)
            assertEquals("SKU-SOLD-42", includedSf.sku)
            assertEquals("listing-420", includedSf.storefrontListingId)
            assertEquals(org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.SOLD, includedSf.listingStatus)
            assertEquals(20.00, includedSf.askingPrice)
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

    @Test
    fun testSpecialtySectionsCreatedOnceWithAllCountriesScope() =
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
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo))

            val payloadOne =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Drupal Coins",
                  "category": "Coins",
                  "sections": [
                    {
                      "id": "sec_proof_mint_sets",
                      "name": "Proof & Mint Sets",
                      "country": null,
                      "category": "Coins",
                      "section_type": "SPECIALTY",
                      "applies_to_all_countries": true
                    },
                    {
                      "id": "sec_bulk_lots",
                      "name": "Bulk Lots & Accumulations",
                      "country": null,
                      "category": "Coins",
                      "section_type": "SPECIALTY",
                      "applies_to_all_countries": true
                    }
                  ],
                  "items": [
                    { "sku": "SET-GB", "title": "GB 1970 Proof Set", "country": "Great Britain", "section_name": "Proof & Mint Sets", "year": 1970 },
                    { "sku": "SET-CA", "title": "Canada 1975 Proof Set", "country": "Canada", "section_name": "Proof & Mint Sets", "year": 1975 },
                    { "sku": "LOT-AU", "title": "Australia Mixed Coins x 10", "country": "Australia", "section_name": "Bulk Lots & Accumulations", "is_lot": true, "year": 1965 },
                    { "sku": "LOT-WORLD", "title": "World Mixed Coins 1kg", "country": null, "section_name": "Bulk Lots & Accumulations", "is_lot": true, "year": null }
                  ]
                }
                """.trimIndent()

            val payloadTwo =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Drupal Coins Batch 2",
                  "category": "Coins",
                  "sections": [
                    {
                      "id": "sec_proof_mint_sets_b2",
                      "name": "Proof & Mint Sets",
                      "country": null,
                      "category": "Coins",
                      "section_type": "SPECIALTY",
                      "applies_to_all_countries": true
                    },
                    {
                      "id": "sec_bulk_lots_b2",
                      "name": "Bulk Lots & Accumulations",
                      "country": null,
                      "category": "Coins",
                      "section_type": "SPECIALTY",
                      "applies_to_all_countries": true
                    }
                  ],
                  "items": [
                    { "sku": "SET-US", "title": "USA 1980 Proof Set", "country": "USA", "section_name": "Proof & Mint Sets", "year": 1980 },
                    { "sku": "LOT-FR", "title": "France Lot of 5 Coins", "country": "France", "section_name": "Bulk Lots & Accumulations", "is_lot": true, "year": 1950 }
                  ]
                }
                """.trimIndent()

            val res1 = importer.importOcf(payloadOne, "batch1.json")
            assertTrue(res1.errors.isEmpty(), "Batch 1 errors: ${res1.errors}")
            val res2 = importer.importOcf(payloadTwo, "batch2.json")
            assertTrue(res2.errors.isEmpty(), "Batch 2 errors: ${res2.errors}")

            val coinsCat = database.collectiblesQueries.getCategoryByCodeOrName("coins").executeAsOneOrNull()
            assertNotNull(coinsCat, "Coins category must exist")
            val coinSections = sectionRepo.getSectionsByCategory(coinsCat.id).first()
            val proofSections = coinSections.filter { it.name == "Proof & Mint Sets" }
            val bulkSections = coinSections.filter { it.name == "Bulk Lots & Accumulations" }

            assertEquals(1, proofSections.size, "Proof & Mint Sets must only exist once per category")
            assertEquals(1, bulkSections.size, "Bulk Lots & Accumulations must only exist once per category")

            val proofSection = proofSections.single()
            val bulkSection = bulkSections.single()
            assertNull(proofSection.countryId)
            assertTrue(proofSection.appliesToAllCountries)
            assertEquals("SPECIALTY", proofSection.sectionType)
            assertNull(bulkSection.countryId)
            assertTrue(bulkSection.appliesToAllCountries)
            assertEquals("SPECIALTY", bulkSection.sectionType)

            val allItems = referenceItemsRepository.getAllReferenceItems().first()
            listOf("SET-GB", "SET-CA", "SET-US").forEach { sku ->
                val item = allItems.first { it.dataSourceItemId == sku }
                assertEquals(proofSection.id, item.sectionId, "Set item $sku must point to canonical Proof & Mint Sets section")
            }
            listOf("LOT-AU", "LOT-WORLD", "LOT-FR").forEach { sku ->
                val item = allItems.first { it.dataSourceItemId == sku }
                assertEquals(bulkSection.id, item.sectionId, "Bulk item $sku must point to canonical Bulk Lots & Accumulations section")
            }
        }

    @Test
    fun testSequentialMultiCategoryDrupalImportPreservesGbSectionScopes() =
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
            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver, sectionRepo))

            val coinsSectionsJson =
                """
                [
                  {
                    "id": "sec_gb_george_vi",
                    "name": "George VI",
                    "country": "Great Britain",
                    "category": "Coins",
                    "start_year": 1937,
                    "end_year": 1952,
                    "start_date_num": 19361211,
                    "end_date_num": 19520206,
                    "section_type": "TEMPORAL"
                  },
                  {
                    "id": "sec_gb_elizabeth_ii",
                    "name": "Elizabeth II",
                    "country": "Great Britain",
                    "category": "Coins",
                    "start_year": 1953,
                    "end_year": 2022,
                    "start_date_num": 19520206,
                    "end_date_num": 20220908,
                    "section_type": "TEMPORAL"
                  },
                  {
                    "id": "sec_fr_fifth_rep",
                    "name": "Fifth Republic",
                    "country": "France",
                    "category": "Coins",
                    "start_year": 1958,
                    "end_year": null,
                    "start_date_num": 19581004,
                    "end_date_num": null,
                    "section_type": "TEMPORAL"
                  },
                  {
                    "id": "sec_proof_mint_sets",
                    "name": "Proof & Mint Sets",
                    "country": null,
                    "category": "Coins",
                    "section_type": "SPECIALTY",
                    "applies_to_all_countries": true
                  }
                ]
                """.trimIndent()

            val coinsPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget",
                  "category": "Coins",
                  "sections": $coinsSectionsJson,
                  "items": [
                    { "sku": "COIN-GB-75", "title": "1975 10 New Pence", "country": "Great Britain", "category": "Coins", "section_name": "Elizabeth II", "year": 1975 },
                    { "sku": "COIN-FR-75", "title": "1975 10 Francs", "country": "France", "category": "Coins", "section_name": "Fifth Republic", "year": 1975 },
                    { "sku": "COIN-CA-75", "title": "1975 10 Cents", "country": "Canada", "category": "Coins", "year": 1975 },
                    { "sku": "COIN-NZ-74", "title": "1974 1 Dollar Xth British Commonwealth Games", "country": "New Zealand", "category": "Coins", "year": 1974 },
                    { "sku": "SET-GB-70", "title": "GB 1970 Proof Set", "country": "Great Britain", "category": "Coins", "section_name": "Proof & Mint Sets", "year": 1970 }
                  ]
                }
                """.trimIndent()

            val banknotesPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget",
                  "category": "Banknotes",
                  "items": [
                    { "sku": "NOTE-US-75", "title": "1975 1 Dollar", "country": "United States", "category": "Banknotes", "year": 1975 }
                  ]
                }
                """.trimIndent()

            val stampsPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget",
                  "category": "Stamps",
                  "items": [
                    { "sku": "STAMP-FR-75", "title": "1975 1 Franc Stamp", "country": "France", "category": "Stamps", "year": 1975 },
                    { "sku": "33274", "title": "BAHRAIN O/PRINT 1NP ON ELIZ 5D", "country": "Bahrain", "category": "Stamps" },
                    { "sku": "35263", "title": "TANGANYKA GEORGE V 2 SHILLINGs", "country": "Tanganyika", "category": "Stamps" },
                    { "sku": "33785", "title": "GUERNSEY £5.00 STAMP AND COIN PRESENTATION PACK", "country": "Guernsey", "category": "Stamps", "year": 2004 }
                  ]
                }
                """.trimIndent()

            val medalsPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Coins on a Budget",
                  "category": "Medals_Tokens",
                  "items": [
                    { "sku": "MEDAL-DE-75", "title": "1975 Commemorative Medal", "country": "Germany", "category": "Medals_Tokens", "year": 1975 },
                    { "sku": "33803", "title": "QUEEN ELIZABETH 80TH B/DAY MEDALLION", "country": "Great Britain", "category": "Medals_Tokens", "year": 2006 },
                    { "sku": "18966", "title": "royal wedding medallion 1981", "country": null, "category": "Medals_Tokens", "year": 1981 }
                  ]
                }
                """.trimIndent()

            assertTrue(importer.importOcf(coinsPayload, "coins_coins.json").errors.isEmpty())
            assertTrue(importer.importOcf(banknotesPayload, "coins_banknotes.json").errors.isEmpty())
            assertTrue(importer.importOcf(stampsPayload, "coins_stamps.json").errors.isEmpty())
            assertTrue(importer.importOcf(medalsPayload, "coins_medals_tokens.json").errors.isEmpty())

            val coinsCat = database.collectiblesQueries.getCategoryByCodeOrName("coins").executeAsOneOrNull()
            assertNotNull(coinsCat, "Coins category must exist")

            val gbCountry = countriesRepo.getCountryByName("Great Britain")
            assertNotNull(gbCountry, "Great Britain must exist")
            val frCountry = countriesRepo.getCountryByName("France")
            assertNotNull(frCountry, "France must exist")

            val elizabethSec = sectionRepo.getSectionById("sec_gb_elizabeth_ii").firstOrNull()
            assertNotNull(elizabethSec, "sec_gb_elizabeth_ii must exist")
            assertEquals(coinsCat.id, elizabethSec.categoryId)
            assertEquals(gbCountry.id, elizabethSec.countryId, "Elizabeth II must stay scoped to Great Britain")
            assertFalse(elizabethSec.appliesToAllCountries)

            val georgeSec = sectionRepo.getSectionById("sec_gb_george_vi").firstOrNull()
            assertNotNull(georgeSec, "sec_gb_george_vi must exist")
            assertEquals(coinsCat.id, georgeSec.categoryId)
            assertEquals(gbCountry.id, georgeSec.countryId, "George VI must stay scoped to Great Britain")
            assertFalse(georgeSec.appliesToAllCountries)

            val franceSec = sectionRepo.getSectionById("sec_fr_fifth_rep").firstOrNull()
            assertNotNull(franceSec, "Generic non-GB temporal section in OCF must be imported faithfully")
            assertEquals(coinsCat.id, franceSec.categoryId)
            assertEquals(frCountry.id, franceSec.countryId)
            assertFalse(franceSec.appliesToAllCountries)

            val allCategories = database.collectiblesQueries.getAllCategories(limit = 100L, offset = 0L).executeAsList()
            val allSections = allCategories.flatMap { cat -> sectionRepo.getSectionsByCategory(cat.id).first() }
            val allProofSections = allSections.filter { it.name == "Proof & Mint Sets" }
            assertEquals(1, allProofSections.size, "Proof & Mint Sets must exist exactly once across the entire database")
            assertEquals(coinsCat.id, allProofSections.single().categoryId)
            assertNull(allProofSections.single().countryId)
            assertTrue(allProofSections.single().appliesToAllCountries)

            val allNonCoinCategories = allCategories.filter { it.id != coinsCat.id }
            assertEquals(3, allNonCoinCategories.size, "Banknotes, Stamps, Medals & Tokens categories must exist")
            allNonCoinCategories.forEach { foreignCat ->
                val catSections = sectionRepo.getSectionsByCategory(foreignCat.id).first()
                assertTrue(
                    catSections.isEmpty(),
                    "Category '${foreignCat.name}' (${foreignCat.id}) must have no sections, found: ${catSections.map { it.name }}",
                )
            }

            val allItems = referenceItemsRepository.getAllReferenceItems().first()
            assertEquals("sec_gb_elizabeth_ii", allItems.first { it.dataSourceItemId == "COIN-GB-75" }.sectionId)
            assertEquals("sec_fr_fifth_rep", allItems.first { it.dataSourceItemId == "COIN-FR-75" }.sectionId)
            assertEquals(allProofSections.single().id, allItems.first { it.dataSourceItemId == "SET-GB-70" }.sectionId)
            val unsectionedSkus =
                listOf(
                    "COIN-CA-75",
                    "COIN-NZ-74",
                    "NOTE-US-75",
                    "STAMP-FR-75",
                    "33274",
                    "35263",
                    "33785",
                    "MEDAL-DE-75",
                    "33803",
                    "18966",
                )
            unsectionedSkus.forEach { sku ->
                val item = allItems.first { it.dataSourceItemId == sku }
                assertNull(item.sectionId, "Item '$sku' must not receive a sectionId")
                assertNull(item.details["Section"], "Item '$sku' must not carry Section in details")
            }
        }

    @Test
    fun testValidationRejectsMissingOrUnsupportedFormatAndCommerceOnlyArchive() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val missingFormat = """{"source": "Legacy", "category": "Coins", "items": [{"sku": "C1", "title": "Coin 1"}]}"""
            val missingRes = importer.importOcf(missingFormat, "missing_format.json")
            assertEquals(0, missingRes.importedCount)
            assertTrue(missingRes.errors.any { it.contains("format", ignoreCase = true) })

            val unsupportedFormat = """{"format": "omnix_unknown_v9", "category": "Coins", "items": []}"""
            val unsupportedRes = importer.importOcf(unsupportedFormat, "bad_format.json")
            assertEquals(0, unsupportedRes.importedCount)
            assertTrue(unsupportedRes.errors.any { it.contains("format", ignoreCase = true) })

            val commerceOnly = """{"format": "omnix_common_v1", "customers": [{"fullName": "Alice"}], "orders": []}"""
            val commerceRes = importer.importOcf(commerceOnly, "commerce_only.json")
            assertEquals(0, commerceRes.importedCount)
            assertTrue(commerceRes.errors.any { it.contains("commerce", ignoreCase = true) })
        }

    @Test
    fun testValidationRejectsHeaderCountMismatches() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val refRepo = ReferenceItemsRepository(database, driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "header": {
                    "total_items": 5,
                    "sections_count": 2
                  },
                  "sections": [],
                  "items": [
                    { "sku": "C1", "title": "1950 Coin", "year": 1950 }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "count_mismatch.json")
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.size >= 2, "Expected total_items and sections_count mismatch errors: ${result.errors}")
            assertTrue(refRepo.getAllReferenceItems().first().isEmpty(), "Fail-fast validation must persist zero items")
        }

    @Test
    fun testValidationRejectsMissingSkuDuplicateSkuAndBlankUnidentifiedItem() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val missingSku = """{"format": "omnix_common_v1", "category": "Coins", "items": [{"title": "Unidentified"}]}"""
            val missingRes = importer.importOcf(missingSku, "missing_sku.json")
            assertEquals(0, missingRes.importedCount)
            assertTrue(missingRes.errors.any { it.contains("identifier", ignoreCase = true) })

            val duplicateSku =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    { "sku": "DUP-1", "title": "First Coin" },
                    { "sku": "DUP-1", "title": "Second Coin" }
                  ]
                }
                """.trimIndent()
            val dupRes = importer.importOcf(duplicateSku, "dup_sku.json")
            assertEquals(0, dupRes.importedCount)
            assertTrue(dupRes.errors.any { it.contains("duplicate", ignoreCase = true) })

            val blankItem =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    { "sku": "BLK-1", "country": "Great Britain" }
                  ]
                }
                """.trimIndent()
            val blankRes = importer.importOcf(blankItem, "blank_item.json")
            assertEquals(0, blankRes.importedCount)
            assertTrue(blankRes.errors.any { it.contains("unidentifiable", ignoreCase = true) })
        }

    @Test
    fun testValidationRejectsPseudoCountryInvalidStatusNegativePriceInvalidQtyAndMalformedDates() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val refRepo = ReferenceItemsRepository(database, driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "BAD-1",
                      "title": "Bulk Lot Coin",
                      "country": "BULK LOTS",
                      "status": "BOGUS_STATUS",
                      "sell_price": -5.0,
                      "sold_date": "15/03/2024",
                      "inventory": {
                        "status": "OWNED",
                        "quantity": 0
                      }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "bad_fields.json")
            assertEquals(0, result.importedCount)
            assertTrue(result.errors.size >= 5, "Expected errors for pseudo-country, status, price, date, qty: ${result.errors}")
            assertTrue(refRepo.getAllReferenceItems().first().isEmpty())
        }

    @Test
    fun testValidationRejectsForeignCategorySectionUndeclaredItemSectionAndDanglingSetMemberSku() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val foreignSection =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Stamps",
                  "sections": [
                    {
                      "id": "sec_coins_only",
                      "name": "George V",
                      "country": "Great Britain",
                      "category": "Coins"
                    }
                  ],
                  "items": [
                    { "sku": "ST-1", "title": "Stamp 1", "country": "Great Britain" }
                  ]
                }
                """.trimIndent()
            val foreignRes = importer.importOcf(foreignSection, "foreign_section.json")
            assertEquals(0, foreignRes.importedCount)
            assertTrue(foreignRes.errors.any { it.contains("foreign category", ignoreCase = true) })

            val undeclaredSection =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "sections": [],
                  "items": [
                    { "sku": "C-1", "title": "1960 Shilling", "country": "Great Britain", "section_name": "Elizabeth II" }
                  ]
                }
                """.trimIndent()
            val undeclaredRes = importer.importOcf(undeclaredSection, "undeclared_section.json")
            assertEquals(0, undeclaredRes.importedCount)
            assertTrue(undeclaredRes.errors.any { it.contains("not declared in sections", ignoreCase = true) })

            val danglingSet =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    { "sku": "C-1", "title": "1960 Shilling", "country": "Great Britain" }
                  ],
                  "sets": [
                    {
                      "id": "set_dangling",
                      "name": "Shilling Set",
                      "category": "Coins",
                      "member_skus": ["MISSING-SKU"]
                    }
                  ]
                }
                """.trimIndent()
            val danglingRes = importer.importOcf(danglingSet, "dangling_set.json")
            assertEquals(0, danglingRes.importedCount)
            assertTrue(danglingRes.errors.any { it.contains("unknown item SKU", ignoreCase = true) })
        }

    @Test
    fun testStorefrontImportUsesBatchSaveSkipsOnInventoryFailureAndReportsErrors() =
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
            val realInvRepo =
                org.edranor.omnix.feature.inventory.data.InventoryRepository(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val realSfRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )

            var batchCalls = 0
            var singleCalls = 0
            var failStorefrontBatch = false
            var failInventoryBatch = false

            val spyInvRepo =
                object : org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository by realInvRepo {
                    override suspend fun upsertInventoryItems(items: List<org.edranor.omnix.feature.inventory.domain.InventoryItemModel>) {
                        if (failInventoryBatch) {
                            error("simulated inventory batch failure")
                        }
                        realInvRepo.upsertInventoryItems(items)
                    }
                }
            val spySfRepo =
                object : org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository by realSfRepo {
                    override suspend fun saveStorefrontListing(
                        listing: org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel,
                    ) {
                        singleCalls++
                        if (failStorefrontBatch) {
                            error("simulated storefront failure")
                        }
                        realSfRepo.saveStorefrontListing(listing)
                    }

                    override suspend fun saveStorefrontListings(
                        listings: List<org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel>,
                    ) {
                        batchCalls++
                        if (failStorefrontBatch) {
                            error("simulated storefront batch failure")
                        }
                        realSfRepo.saveStorefrontListings(listings)
                    }
                }

            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, spyInvRepo, spySfRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            val twoSoldPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "SKU-BATCH-1",
                      "listingId": "lst-b1",
                      "country": "Canada",
                      "face_value": "1 Dollar",
                      "year": 1967,
                      "status": "SOLD",
                      "sold_price": 15.00
                    },
                    {
                      "sku": "SKU-BATCH-2",
                      "listingId": "lst-b2",
                      "country": "Canada",
                      "face_value": "50 Cents",
                      "year": 1968,
                      "status": "SOLD",
                      "sold_price": 12.00
                    }
                  ]
                }
                """.trimIndent()

            // 1. Happy path uses a single batched saveStorefrontListings call and 0 per-row calls
            val okRes = importer.importOcf(twoSoldPayload, "batch_ok.json")
            assertEquals(2, okRes.importedCount)
            assertTrue(okRes.errors.isEmpty(), "Unexpected errors: ${okRes.errors}")
            assertEquals(1, batchCalls, "Expected exactly 1 batched saveStorefrontListings call")
            assertEquals(0, singleCalls, "Expected 0 per-row saveStorefrontListing calls on happy path")
            assertNotNull(realSfRepo.getStorefrontListingBySku("SKU-BATCH-1"))
            assertNotNull(realSfRepo.getStorefrontListingBySku("SKU-BATCH-2"))

            // 2. Non-constraint DB-wide storefront failure is surfaced as a single batch error (no N-item retry flood)
            batchCalls = 0
            singleCalls = 0
            failStorefrontBatch = true
            val sfFailRes = importer.importOcf(twoSoldPayload, "batch_sf_fail.json")
            assertEquals(1, batchCalls, "Expected 1 batch call on DB-wide storefront failure")
            assertEquals(0, singleCalls, "Non-constraint DB-wide failure must not retry every item individually")
            assertEquals(1, sfFailRes.errors.size, "Expected single batch error, got: ${sfFailRes.errors}")
            assertTrue(
                sfFailRes.errors.single().contains("simulated storefront batch failure", ignoreCase = true),
                "Storefront failure must be reported in errors, got: ${sfFailRes.errors}",
            )

            // 3. Inventory batch failure skips storefront writes completely and reports error
            batchCalls = 0
            singleCalls = 0
            failStorefrontBatch = false
            failInventoryBatch = true
            val invFailRes = importer.importOcf(twoSoldPayload, "batch_inv_fail.json")
            assertEquals(0, batchCalls, "Storefront batch save must be skipped when inventory chunk fails")
            assertEquals(0, singleCalls, "Storefront per-row save must be skipped when inventory chunk fails")
            assertTrue(
                invFailRes.errors.any { it.contains("simulated inventory batch failure", ignoreCase = true) },
                "Inventory batch failure must be reported in errors, got: ${invFailRes.errors}",
            )
        }

    @Test
    fun testBlankStorefrontListingIdAndDateFallbacksAndTrimming() =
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
            val inventoryRepo =
                org.edranor.omnix.feature.inventory.data.InventoryRepository(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val storefrontRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo, storefrontRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            // 1. Blank higher-priority listing IDs must fall through to drupal_nid, and dates/acquiredFrom must be trimmed
            val fallbackPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "SKU-FALLBACK-1",
                      "storefront": {
                        "storefront_listing_id": "",
                        "listing_id": "   "
                      },
                      "listingId": "",
                      "drupal_nid": 777,
                      "country": "Canada",
                      "face_value": "1 Dollar",
                      "year": 1967,
                      "status": "SOLD",
                      "sold_price": 18.00,
                      "acquisition_date": "  2023-06-15  ",
                      "acquired_from": "  Heritage Auctions  ",
                      "sold_date": " 2024-02-10 ",
                      "inventory": {
                        "acquisition_date": "",
                        "acquired_from": "   ",
                        "sold_date": ""
                      }
                    }
                  ]
                }
                """.trimIndent()

            val res = importer.importOcf(fallbackPayload, "fallback_ok.json")
            assertEquals(1, res.importedCount)
            assertTrue(res.errors.isEmpty(), "Unexpected errors: ${res.errors}")

            val sf = storefrontRepo.getStorefrontListingBySku("SKU-FALLBACK-1")
            assertNotNull(sf)
            assertEquals("777", sf.storefrontListingId)

            val ref = referenceItemsRepository.getAllReferenceItems().first().single()
            val inv = inventoryRepo.getInventoryItemsForReferenceItem(ref.id).first().single()
            assertEquals("2023-06-15", inv.acquisitionDate)
            assertEquals(20230615L, inv.acquisitionDateNum)
            assertEquals("Heritage Auctions", inv.acquiredFrom)
            assertEquals("2024-02-10", inv.soldDate)
            assertEquals(20240210L, inv.soldDateNum)

            // 2. Empty inventory.acquisition_date must not bypass validation of an invalid top-level acquisition_date
            val invalidAcqDatePayload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "SKU-BAD-ACQ",
                      "country": "Canada",
                      "face_value": "1 Dollar",
                      "year": 1967,
                      "status": "SOLD",
                      "acquisition_date": "not-a-date",
                      "inventory": {
                        "acquisition_date": ""
                      }
                    }
                  ]
                }
                """.trimIndent()
            val badAcqRes = importer.importOcf(invalidAcqDatePayload, "bad_acq.json")
            assertEquals(0, badAcqRes.importedCount)
            assertTrue(
                badAcqRes.errors.any { it.contains("invalid acquisition_date", ignoreCase = true) },
                "Expected invalid acquisition_date validation error, got: ${badAcqRes.errors}",
            )

            // 3. Blank inventory.sold_date must not bypass validation of an invalid top-level sold_date
            val invalidSoldDatePayload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "SKU-BAD-SOLD",
                      "country": "Canada",
                      "face_value": "1 Dollar",
                      "year": 1967,
                      "status": "SOLD",
                      "sold_date": "not-a-date",
                      "inventory": {
                        "sold_date": "   "
                      }
                    }
                  ]
                }
                """.trimIndent()
            val badSoldRes = importer.importOcf(invalidSoldDatePayload, "bad_sold.json")
            assertEquals(0, badSoldRes.importedCount)
            assertTrue(
                badSoldRes.errors.any { it.contains("invalid sold_date", ignoreCase = true) },
                "Expected invalid sold_date validation error, got: ${badSoldRes.errors}",
            )
        }

    @Test
    fun testImportSkuCollisionPreservesExistingStorefrontRowAndReportsError() =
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
            val inventoryRepo =
                org.edranor.omnix.feature.inventory.data.InventoryRepository(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val storefrontRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo, storefrontRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            // Pre-existing active inventory item (different inventory_item_id) already owns SKU-COLLIDE-1
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_existing_active",
                data_source_id = null,
                data_source_item_id = null,
                category_id = null,
                country_id = null,
                title = "Existing Active Coin",
                issue_year = 1967L,
                issue_date = null,
                issue_date_num = null,
                face_value = "1 Dollar",
                face_value_num = 1.0,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_existing_active",
                reference_item_id = "ref_existing_active",
                condition_id = null,
                status = "FOR_SALE",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            storefrontRepo.saveStorefrontListing(
                org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel(
                    inventoryItemId = "inv_existing_active",
                    storefrontListingId = "orig-listing",
                    targetChannel = org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel.DIRECT,
                    listingStatus = org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.ACTIVE,
                    sku = "SKU-COLLIDE-1",
                    askingPrice = 25.00,
                    currency = "GBP",
                ),
            )
            val originalSf = storefrontRepo.getStorefrontListingBySku("SKU-COLLIDE-1")
            assertNotNull(originalSf)
            assertEquals("inv_existing_active", originalSf.inventoryItemId)
            assertEquals("orig-listing", originalSf.storefrontListingId)

            // Importing an OCF file with a different inventory_item_id that collides on SKU-COLLIDE-1 alongside a valid sibling
            val secondPayload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Second Feed",
                  "category": "Coins",
                  "items": [
                    {
                      "sku": "SKU-COLLIDE-1",
                      "listingId": "intruder-listing",
                      "country": "Great Britain",
                      "face_value": "1 Crown",
                      "year": 1935,
                      "status": "SOLD",
                      "sold_price": 30.00
                    },
                    {
                      "sku": "SKU-UNIQUE-2",
                      "listingId": "valid-sibling",
                      "country": "Great Britain",
                      "face_value": "2 Shillings",
                      "year": 1936,
                      "status": "SOLD",
                      "sold_price": 12.00
                    }
                  ]
                }
                """.trimIndent()
            val secondRes = importer.importOcf(secondPayload, "second_feed.json")
            assertTrue(
                secondRes.errors.any { it.contains("SKU-COLLIDE-1") },
                "Expected SKU collision error mentioning SKU-COLLIDE-1, got: ${secondRes.errors}",
            )

            // Original storefront row must remain intact (not evicted)
            val afterSf = storefrontRepo.getStorefrontListingBySku("SKU-COLLIDE-1")
            assertNotNull(afterSf)
            assertEquals(originalSf.inventoryItemId, afterSf.inventoryItemId)
            assertEquals("orig-listing", afterSf.storefrontListingId)

            // Non-colliding sibling in the same chunk must still be saved
            val siblingSf = storefrontRepo.getStorefrontListingBySku("SKU-UNIQUE-2")
            assertNotNull(siblingSf)
            assertEquals("valid-sibling", siblingSf.storefrontListingId)
        }

    @Test
    fun testSameChunkDuplicateSkuPersistsFirstAndReportsErrorForSecond() =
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
            val inventoryRepo =
                org.edranor.omnix.feature.inventory.data.InventoryRepository(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val storefrontRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo, storefrontRepo)

            val directJson =
                """
                {
                  "source": "Omnix",
                  "version": "1.0",
                  "dbSchemaVersion": 1,
                  "categoryName": "Coins",
                  "items": [
                    {
                      "item": {
                        "id": "ref_dup_1",
                        "categoryId": "coins",
                        "title": "First Coin",
                        "issueYear": 1967,
                        "faceValue": "1 Dollar",
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "SOLD",
                        "quantity": 1,
                        "soldDate": " 2024-03-01 "
                      },
                      "financial": {
                        "soldPrice": 20.0,
                        "currency": "GBP"
                      },
                      "storefront": {
                        "sku": "SKU-SAME-CHUNK-DUP",
                        "storefrontListingId": "lst-first",
                        "targetChannel": "DIRECT",
                        "listingStatus": "SOLD",
                        "askingPrice": 20.0,
                        "currency": "GBP"
                      }
                    },
                    {
                      "item": {
                        "id": "ref_dup_2",
                        "categoryId": "coins",
                        "title": "Second Coin",
                        "issueYear": 1968,
                        "faceValue": "2 Dollars",
                        "details": {}
                      },
                      "inventoryItem": {
                        "status": "SOLD",
                        "quantity": 1,
                        "soldDate": "2024-03-02"
                      },
                      "financial": {
                        "soldPrice": 25.0,
                        "currency": "GBP"
                      },
                      "storefront": {
                        "sku": "SKU-SAME-CHUNK-DUP",
                        "storefrontListingId": "lst-second",
                        "targetChannel": "DIRECT",
                        "listingStatus": "SOLD",
                        "askingPrice": 25.0,
                        "currency": "GBP"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val res = jsonImporter.importJson(directJson)
            assertEquals(2, res.importedCount)
            assertTrue(
                res.errors.any { it.contains("inv_ref_dup_2") && it.contains("SKU-SAME-CHUNK-DUP") },
                "Expected SKU collision error for second item in chunk, got: ${res.errors}",
            )

            val persisted = storefrontRepo.getStorefrontListingBySku("SKU-SAME-CHUNK-DUP")
            assertNotNull(persisted)
            assertEquals("inv_ref_dup_1", persisted.inventoryItemId)
            assertEquals("lst-first", persisted.storefrontListingId)
            assertNull(storefrontRepo.getStorefrontListingSync("inv_ref_dup_2"))
        }

    @Test
    fun testSoldStorefrontChannelExternalIdAndZeroAskingPriceFallback() =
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
            val inventoryRepo =
                org.edranor.omnix.feature.inventory.data.InventoryRepository(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val storefrontRepo =
                org.edranor.omnix.feature.storefront.data.StorefrontRepositoryImpl(
                    database,
                    kotlinx.coroutines.Dispatchers.IO,
                )
            val jsonImporter = createJsonImporter(database, driver, sectionRepo, setRepo, inventoryRepo, storefrontRepo)
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Coins",
                  "items": [
                    {
                      "source_ref": "legacy-ebay-1",
                      "country": "Great Britain",
                      "face_value": "1 Crown",
                      "year": 1935,
                      "status": "SOLD",
                      "sell_price": 0,
                      "sold_price": 14.50,
                      "storefront": {
                        "sku": "SKU-EBAY-99",
                        "storefront_listing_id": "lst-ebay-99",
                        "target_channel": "ebay",
                        "external_listing_id": "ebay-item-555"
                      }
                    }
                  ]
                }
                """.trimIndent()

            val res = importer.importOcf(payload, "ebay_sold.json")
            assertEquals(1, res.importedCount)
            assertTrue(res.errors.isEmpty(), "Unexpected errors: ${res.errors}")

            val sf = storefrontRepo.getStorefrontListingBySku("SKU-EBAY-99")
            assertNotNull(sf)
            assertEquals("lst-ebay-99", sf.storefrontListingId)
            assertEquals(org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel.EBAY, sf.targetChannel)
            assertEquals("ebay-item-555", sf.externalListingId)
            assertEquals(org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus.SOLD, sf.listingStatus)
            assertEquals(14.50, sf.askingPrice)
        }

    @Test
    fun testTokensMedallionsPseudoCountryRejectedFailFast() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Medals_Tokens",
                  "items": [
                    {
                      "sku": "33803",
                      "title": "QUEEN ELIZABETH 80TH B/DAY MEDALLION",
                      "country": "Tokens/ Medallions",
                      "category": "Medals_Tokens",
                      "year": 2006
                    }
                  ]
                }
                """.trimIndent()

            val res = importer.importOcf(payload, "coins_medals_tokens.json")
            assertEquals(0, res.importedCount)
            assertTrue(
                res.errors.any { it.contains("pseudo-country", ignoreCase = true) && it.contains("Tokens/ Medallions") },
                "Expected fail-fast pseudo-country rejection for 'Tokens/ Medallions', got: ${res.errors}",
            )
        }

    @Test
    fun testWorldBanknotesPseudoCountryRejectedFailFast() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Banknotes",
                  "items": [
                    {
                      "sku": "35186",
                      "title": "BURMA 1 KYAT",
                      "country": "World Banknotes",
                      "category": "Banknotes"
                    }
                  ]
                }
                """.trimIndent()

            val res = importer.importOcf(payload, "coins_banknotes.json")
            assertEquals(0, res.importedCount)
            assertTrue(
                res.errors.any { it.contains("pseudo-country", ignoreCase = true) && it.contains("World Banknotes") },
                "Expected fail-fast pseudo-country rejection for 'World Banknotes', got: ${res.errors}",
            )
        }

    @Test
    fun testWorldStampsPseudoCountryRejectedFailFast() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "category": "Stamps",
                  "items": [
                    {
                      "sku": "7531",
                      "title": "NETHERLANDS USED STAMP COLLECTION",
                      "country": "World Stamps",
                      "category": "Stamps"
                    }
                  ]
                }
                """.trimIndent()

            val res = importer.importOcf(payload, "coins_stamps.json")
            assertEquals(0, res.importedCount)
            assertTrue(
                res.errors.any { it.contains("pseudo-country", ignoreCase = true) && it.contains("World Stamps") },
                "Expected fail-fast pseudo-country rejection for 'World Stamps', got: ${res.errors}",
            )
        }

    @Test
    fun testIncludeVariantsFalseFiltersMinorAndGroupedVariantsAtOcfLevel() =
        runTest {
            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Colnect",
                  "source_id": "src_colnect",
                  "preserve_titles": true,
                  "category": "Coins",
                  "header": { "total_items": 5 },
                  "items": [
                    {
                      "source_ref": "21245_proof1957",
                      "title": "1 Sovereign (Elizabeth II)",
                      "country": "Great Britain",
                      "year": 1957,
                      "face_value": "1",
                      "denomination": "£ - British pound",
                      "details": { "ColnectGroupId": "21245", "Variant Note": "Proof" }
                    },
                    {
                      "source_ref": "21245_1957",
                      "title": "1 Sovereign (Elizabeth II)",
                      "country": "Great Britain",
                      "year": 1957,
                      "face_value": "1",
                      "denomination": "£ - British pound",
                      "details": { "ColnectGroupId": "21245" }
                    },
                    {
                      "source_ref": "21245_1958",
                      "title": "1 Sovereign (Elizabeth II)",
                      "country": "Great Britain",
                      "year": 1958,
                      "face_value": "1",
                      "denomination": "£ - British pound",
                      "details": { "ColnectGroupId": "21245" }
                    },
                    {
                      "source_ref": "21299",
                      "title": "1 Sovereign (Elizabeth II) minor",
                      "country": "Great Britain",
                      "year": 1958,
                      "face_value": "1",
                      "denomination": "£ - British pound",
                      "minor_variant_ref": "21245",
                      "details": { "ColnectGroupId": "21299" }
                    },
                    {
                      "source_ref": "30001",
                      "title": "1/2 Penny (Elizabeth II)",
                      "country": "Great Britain",
                      "year": 1953,
                      "face_value": "1/2",
                      "denomination": "d - British penny",
                      "details": { "ColnectGroupId": "30001" }
                    }
                  ]
                }
                """.trimIndent()

            // 1. includeVariants = false -> collapses group 21245 to non-Proof row and drops minor variant 21299
            val driverNoVar = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driverNoVar)
            driverNoVar.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val dbNoVar = OmnixDatabase(driverNoVar)
            val importerNoVar = OcfQuickJsImporter(createJsonImporter(dbNoVar, driverNoVar))

            val resNoVar = importerNoVar.importOcf(payload, "qe2_ocf.json", includeVariants = false)
            assertTrue(resNoVar.errors.isEmpty(), "Unexpected errors: ${resNoVar.errors}")
            assertEquals(2, resNoVar.importedCount)

            val noVarItems = ReferenceItemsRepository(dbNoVar, driverNoVar).getAllReferenceItems().first()
            assertEquals(2, noVarItems.size)
            val sovereign = noVarItems.first { it.details["ColnectGroupId"] == "21245" }
            assertEquals("21245_1957", sovereign.dataSourceItemId)
            assertTrue(sovereign.details["Variant Note"].isNullOrBlank(), "Non-Proof strike should be preferred over Proof")
            assertTrue(noVarItems.any { it.details["ColnectGroupId"] == "30001" })

            // 2. includeVariants = true -> imports all 5 items
            val driverAll = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driverAll)
            driverAll.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val dbAll = OmnixDatabase(driverAll)
            val importerAll = OcfQuickJsImporter(createJsonImporter(dbAll, driverAll))

            val resAll = importerAll.importOcf(payload, "qe2_ocf.json", includeVariants = true)
            assertTrue(resAll.errors.isEmpty(), "Unexpected errors: ${resAll.errors}")
            assertEquals(5, resAll.importedCount)
        }

    @Test
    fun testOcfSubjectFieldImportAndValidation() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val importer = OcfQuickJsImporter(createJsonImporter(database, driver))

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Colnect",
                  "source_id": "src_colnect",
                  "category": "Stamps",
                  "items": [
                    {
                      "source_ref": "st_1",
                      "title": null,
                      "subject": "Fly Agaric",
                      "country": "Great Britain",
                      "year": 1978,
                      "face_value": "10p"
                    },
                    {
                      "source_ref": "st_2",
                      "title": null,
                      "country": "Great Britain",
                      "year": 1982,
                      "face_value": "15p",
                      "details": { "Subject": "HMS Victory" }
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "stamps_subject.json")
            assertTrue(result.errors.isEmpty(), "Unexpected errors: ${result.errors}")
            assertEquals(2, result.importedCount)

            val items = ReferenceItemsRepository(database, driver).getAllReferenceItems().first()
            val byRef = items.associateBy { it.dataSourceItemId }
            assertEquals("Fly Agaric", byRef["st_1"]?.subject)
            assertEquals(null, byRef["st_1"]?.title)
            assertEquals("HMS Victory", byRef["st_2"]?.subject)
            assertEquals(null, byRef["st_2"]?.title)
            assertTrue("Subject" !in (byRef["st_2"]?.details ?: emptyMap()))
        }

    @Test
    fun testOcfGroupScopedSectionPreservesCountryGroupIdAndDoesNotDefaultToAllCountries() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            val database = OmnixDatabase(driver)
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database)
            val sectionRepo = CatalogSectionRepository(database)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "Great Britain")
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb"),
                ),
            )

            val jsonImporter =
                createJsonImporter(
                    database = database,
                    driver = driver,
                    sectionRepository = sectionRepo,
                    countryGroupRepository = groupRepo,
                )
            val importer = OcfQuickJsImporter(jsonImporter)

            val payload =
                """
                {
                  "format": "omnix_common_v1",
                  "source": "Colnect",
                  "source_id": "src_colnect",
                  "category": "Stamps",
                  "sections": [
                    {
                      "id": "sec_cw_kgvi",
                      "name": "King George VI",
                      "country_group_id": "grp_cw",
                      "start_year": 1936,
                      "end_year": 1952
                    }
                  ],
                  "items": [
                    {
                      "source_ref": "st_kgvi_1",
                      "title": "1937 Coronation",
                      "country": "Great Britain",
                      "year": 1937,
                      "face_value": "1.5d"
                    }
                  ]
                }
                """.trimIndent()

            val result = importer.importOcf(payload, "stamps_group_section.json")
            assertTrue(result.errors.isEmpty(), "Unexpected errors: ${result.errors}")
            assertEquals(1, result.importedCount)

            val savedSec = sectionRepo.getSectionById("sec_cw_kgvi").firstOrNull()
            assertNotNull(savedSec)
            assertEquals("grp_cw", savedSec.countryGroupId)
            assertNull(savedSec.countryId)
            assertFalse(savedSec.appliesToAllCountries)
        }
}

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

package org.edranor.omnix.feature.referencedata.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.CountryGroupRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReferenceDataImporterTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var publishersRepository: org.edranor.omnix.feature.catalog.data.PublishersRepository
    private lateinit var categoriesRepository: org.edranor.omnix.feature.referencedata.data.CategoriesRepository
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var countryGroupRepository: CountryGroupRepository
    private lateinit var importer: ReferenceDataImporter

    private val testDispatcher = UnconfinedTestDispatcher()
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        inventoryRepository = InventoryRepository(database, testDispatcher)
        publishersRepository = org.edranor.omnix.feature.catalog.data.PublishersRepository(database)
        categoriesRepository =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        val currenciesRepository = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database, testDispatcher)
        val certificationServicesRepository =
            org.edranor.omnix.feature.referencedata.data.CertificationServicesRepositoryImpl(database, testDispatcher)
        countriesRepository = CountriesRepository(database, testDispatcher)
        countryGroupRepository = CountryGroupRepository(database, testDispatcher)
        importer =
            ReferenceDataImporter(
                inventoryRepository = inventoryRepository,
                publishersRepository = publishersRepository,
                categoriesRepository = categoriesRepository,
                currenciesRepository = currenciesRepository,
                certificationServicesRepository = certificationServicesRepository,
                countriesRepository = countriesRepository,
                countryGroupRepository = countryGroupRepository,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testSeedLocations_populatesStarterLocationsWhenEmpty() =
        runTest {
            val initial = inventoryRepository.getAllLocations().first()
            assertTrue(initial.isEmpty())

            val seededCount = importer.seedLocations("stamps_reference_data.json")
            assertTrue(seededCount > 0)

            val locationsAfter = inventoryRepository.getAllLocations().first()
            assertTrue(locationsAfter.any { it.name == "Stamp Album 1" && it.type == "Album" })
            assertTrue(locationsAfter.any { it.name == "Box 1" && it.type == "Box" })
        }

    @Test
    fun testSeedLocations_isIdempotentAndDoesNotDuplicate() =
        runTest {
            val firstPass = importer.seedLocations("stamps_reference_data.json")
            assertTrue(firstPass > 0)

            val locationsCount1 = inventoryRepository.getAllLocations().first().size

            // Running again should insert 0 new locations
            val secondPass = importer.seedLocations("stamps_reference_data.json")
            assertEquals(0, secondPass)

            val locationsCount2 = inventoryRepository.getAllLocations().first().size
            assertEquals(locationsCount1, locationsCount2)
        }

    @Test
    fun testSeedLocations_colnectReferenceData_populatesLocations() =
        runTest {
            val seededCount = importer.seedLocations("colnect_reference_data.json")
            assertTrue(seededCount > 0)

            val locations = inventoryRepository.getAllLocations().first()
            assertTrue(locations.any { it.name == "Album 1" && it.type == "Album" })
            assertTrue(locations.any { it.name == "Stock Book A" && it.type == "Stockbook" })
            assertTrue(locations.any { it.name == "Main Vault Box" && it.type == "Vault" })
        }

    @Test
    fun testEnsureLocationExists_createsIfMissingAndReturnsExisting() =
        runTest {
            val id1 = inventoryRepository.ensureLocationExists("Vault 1", "Cabinet")
            assertTrue(id1.isNotBlank())

            val id2 = inventoryRepository.ensureLocationExists("Vault 1", "Cabinet")
            assertEquals(id1, id2)

            val all = inventoryRepository.getAllLocations().first()
            assertEquals(1, all.size)
            assertEquals("Vault 1", all[0].name)
            assertEquals("Cabinet", all[0].type)
        }

    @Test
    fun testImportReferenceData_seedsAllComponents() =
        runTest {
            val overrides =
                ReferenceDataOverrides(
                    locations =
                        listOf(
                            LocationSeed(name = "Safe Box", type = "Safe"),
                            LocationSeed(name = "Binder Alpha", type = "Binder"),
                        ),
                    publishers =
                        listOf(
                            PublisherSeed("SG", "Stanley Gibbons", isPricingCatalog = true),
                            PublisherSeed("Col", "Colnect", isPricingCatalog = false),
                        ),
                )

            importer.importReferenceData(overrides)

            val locations = inventoryRepository.getAllLocations().first()
            assertEquals(2, locations.size)
            assertTrue(locations.any { it.name == "Safe Box" && it.type == "Safe" })
            assertTrue(locations.any { it.name == "Binder Alpha" && it.type == "Binder" })

            val pub = database.collectiblesQueries.getPublisherByCode("SG").executeAsOneOrNull()
            kotlin.test.assertNotNull(pub)
            assertEquals("Stanley Gibbons", pub.name)
            assertEquals(1L, pub.is_pricing_catalog)

            val colPub = database.collectiblesQueries.getPublisherByCode("Col").executeAsOneOrNull()
            kotlin.test.assertNotNull(colPub)
            assertEquals("Colnect", colPub.name)
            assertEquals(0L, colPub.is_pricing_catalog)
        }

    @Test
    fun testImportReferenceData_seedsCurrencies() =
        runTest {
            val overrides =
                ReferenceDataOverrides(
                    currencies =
                        listOf(
                            CurrencySeed(code = "XYZ", name = "Test Currency", symbol = "X", rateToBase = 2.5, isBase = false),
                        ),
                )

            importer.importReferenceData(overrides)

            val xyz = database.collectiblesQueries.getCurrencyRateByCode("XYZ").executeAsOneOrNull()
            kotlin.test.assertNotNull(xyz)
            assertEquals("XYZ", xyz.code)
            assertEquals(2.5, xyz.rate_to_base)
        }

    @Test
    fun testImportReferenceData_seedsCertificationServices() =
        runTest {
            val overrides =
                ReferenceDataOverrides(
                    certificationServices =
                        listOf(
                            CertificationServiceSeed(
                                code = "BGS",
                                name = "Beckett",
                                categoryId = null,
                                websiteUrl = "https://beckett.com",
                                verificationUrlPattern = "https://beckett.com/cert/{certNumber}",
                            ),
                        ),
                )

            importer.importReferenceData(overrides)

            val bgs = database.collectiblesQueries.getCertificationServiceByCode("BGS").executeAsOneOrNull()
            kotlin.test.assertNotNull(bgs)
            assertEquals("BGS", bgs.code)
            assertEquals("Beckett", bgs.name)
            assertEquals("https://beckett.com/cert/{certNumber}", bgs.verification_url_pattern)
        }

    @Test
    fun testSeedLocations_categorySpecific_seedsOnlyCategoryLocations() =
        runTest {
            val seededCount = importer.seedLocations("colnect_reference_data.json", category = "coins")
            assertTrue(seededCount > 0)

            val locations = inventoryRepository.getAllLocations().first()
            assertTrue(locations.any { it.name == "Coin Album 1" && it.type == "Album" && it.categoryId == "coins" })
            assertTrue(locations.any { it.name == "Main Vault Box" && it.type == "Vault" })
            // Should not contain Stamps category locations
            assertTrue(locations.none { it.name == "Stock Book A" })
        }

    @Test
    fun testCategorySeed_deserializesLocationsInsideCategory() {
        val jsonStr =
            """
            {
              "categories": [
                {
                  "name": "Coins",
                  "code": "coins",
                  "locations": [
                    { "name": "Coin Cabinet", "type": "Cabinet" },
                    { "name": "Tray 1", "type": "Tray" }
                  ]
                }
              ]
            }
            """.trimIndent()
        val parsed = json.decodeFromString<ReferenceDataOverrides>(jsonStr)
        assertEquals(1, parsed.categories.size)
        val category = parsed.categories.first()
        assertEquals("Coins", category.name)
        assertEquals("coins", category.code)
        assertEquals(2, category.locations.size)
        assertEquals("Coin Cabinet", category.locations[0].name)
        assertEquals("Cabinet", category.locations[0].type)
        assertEquals("Tray 1", category.locations[1].name)
        assertEquals("Tray", category.locations[1].type)
    }

    @Test
    fun testEmptyDatabase_hasZeroLocationsByDefault() =
        runTest {
            val locations = inventoryRepository.getAllLocations().first()
            assertEquals(0, locations.size)
        }

    @Test
    fun testImportReferenceData_seedsCountryGroupsAndMembers() =
        runTest {
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
            database.collectiblesQueries.insertCountry("co_bm", "Bermuda", "BM", "Bermuda")

            val overrides =
                ReferenceDataOverrides(
                    countryGroups =
                        listOf(
                            CountryGroupSeed(
                                id = "grp_test",
                                name = "Test Empire",
                                code = "TE",
                                description = "Test group description",
                                countries = listOf("Great Britain", "BM"),
                            ),
                        ),
                )

            importer.importReferenceData(overrides)

            val groups = countryGroupRepository.getAllGroups().first()
            val created = groups.find { it.id == "grp_test" }
            kotlin.test.assertNotNull(created)
            assertEquals("Test Empire", created.name)
            assertEquals("TE", created.code)
            assertEquals("Test group description", created.description)
            assertEquals(2, created.memberCountryIds.size)
            assertTrue(created.memberCountryIds.contains("co_gb"))
            assertTrue(created.memberCountryIds.contains("co_bm"))
        }

    @Test
    fun testImportReferenceData_resolvesCategoryUuidForLocations() =
        runTest {
            val overrides =
                ReferenceDataOverrides(
                    categories =
                        listOf(
                            CategorySeed(
                                code = "stamps",
                                name = "Stamps",
                                locations =
                                    listOf(
                                        LocationSeed(name = "Album Alpha", type = "Album"),
                                    ),
                            ),
                        ),
                )

            importer.importReferenceData(overrides)

            val cat = categoriesRepository.getCategoryByCodeOrName("stamps")
            kotlin.test.assertNotNull(cat)

            val locations = inventoryRepository.getAllLocations().first()
            val album = locations.find { it.name == "Album Alpha" }
            kotlin.test.assertNotNull(album)
            assertEquals(cat.id, album.categoryId)
        }
}

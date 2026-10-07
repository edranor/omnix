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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CatalogSectionRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var sectionRepository: CatalogSectionRepository
    private lateinit var setRepository: CollectibleSetRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        sectionRepository = CatalogSectionRepository(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        setRepository =
            CollectibleSetRepository(
                database = database,
                dispatcher = testDispatcher,
                referenceItemsRepository = referenceItemsRepository,
            )

        database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

        database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
        database.collectiblesQueries.insertCountry("co_us", "United States", "US", "USA")
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testSaveAndRetrieveSection() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "King George VI",
                    displayName = "KGVI",
                    code = "KGVI",
                    startYear = 1936L,
                    endYear = 1952L,
                    sortOrder = 4L,
                    sectionType = "TEMPORAL",
                    description = "Stamps of King George VI reign",
                )

            val savedId = sectionRepository.saveSection(section)
            assertEquals("sec_kgvi", savedId)

            val fetched = sectionRepository.getSectionById("sec_kgvi").first()
            assertNotNull(fetched)
            assertEquals("King George VI", fetched.name)
            assertEquals("KGVI", fetched.displayName)
            assertEquals("KGVI", fetched.code)
            assertEquals(1936L, fetched.startYear)
            assertEquals(1952L, fetched.endYear)
            assertEquals(4L, fetched.sortOrder)
            assertEquals("TEMPORAL", fetched.sectionType)
            assertEquals("co_gb", fetched.countryId)
            assertEquals("cat_stamps", fetched.categoryId)
        }

    @Test
    fun testUpdateExistingSection() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "sec_vic",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Victoria",
                    startYear = 1837L,
                    endYear = 1900L,
                )
            sectionRepository.saveSection(section)

            val updated = section.copy(name = "Victorian Era", displayName = "Victoria", endYear = 1901L, sortOrder = 1L)
            sectionRepository.saveSection(updated)

            val fetched = sectionRepository.getSectionById("sec_vic").first()
            assertNotNull(fetched)
            assertEquals("Victorian Era", fetched.name)
            assertEquals("Victoria", fetched.displayName)
            assertEquals(1901L, fetched.endYear)
            assertEquals(1L, fetched.sortOrder)
        }

    @Test
    fun testAutoGeneratedIdWhenBlank() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Auto Id Section",
                )
            val generatedId = sectionRepository.saveSection(section)
            assertTrue(generatedId.isNotBlank())

            val fetched = sectionRepository.getSectionById(generatedId).first()
            assertNotNull(fetched)
            assertEquals("Auto Id Section", fetched.name)
        }

    @Test
    fun testDeleteSection() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "sec_temp",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Temporary Section",
                )
            sectionRepository.saveSection(section)
            assertNotNull(sectionRepository.getSectionById("sec_temp").first())

            sectionRepository.deleteSection("sec_temp")
            assertNull(sectionRepository.getSectionById("sec_temp").first())
        }

    @Test
    fun testGetSectionsByCountryAndCategoryOrdering() =
        runTest {
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_3",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Era C",
                    sortOrder = 10L,
                    startYear = 1950L,
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_1",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Era A",
                    sortOrder = 1L,
                    startYear = 1840L,
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_2",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Era B",
                    sortOrder = 5L,
                    startYear = 1900L,
                ),
            )
            // Other country / category sections
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_us",
                    categoryId = "cat_stamps",
                    countryId = "co_us",
                    name = "US Era",
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_coin",
                    categoryId = "cat_coins",
                    countryId = "co_gb",
                    name = "Coins Era",
                ),
            )

            val gbStamps = sectionRepository.getSectionsByCountryAndCategory("co_gb", "cat_stamps").first()
            assertEquals(3, gbStamps.size)
            assertEquals("sec_1", gbStamps[0].id)
            assertEquals("sec_2", gbStamps[1].id)
            assertEquals("sec_3", gbStamps[2].id)
        }

    @Test
    fun testCollectibleSetSectionAssociationAndOnDeleteSetNull() =
        runTest {
            val section =
                CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "King George VI",
                    displayName = "KGVI",
                    startYear = 1936L,
                    endYear = 1952L,
                )
            sectionRepository.saveSection(section)

            val item =
                ReferenceItemModel(
                    id = "item_coronation_1",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_kgvi",
                    title = "1937 Coronation Stamp",
                    issueYear = 1937L,
                )
            referenceItemsRepository.insertReferenceItem(item)

            val set =
                CollectibleSetModel(
                    id = "set_coronation_1937",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "1937 Coronation",
                    startYear = 1937L,
                )
            setRepository.saveSet(set)
            setRepository.addItemToSet("set_coronation_1937", "item_coronation_1")

            val loadedSet = setRepository.getSetById("set_coronation_1937").first()
            assertNotNull(loadedSet)
            assertEquals("sec_kgvi", loadedSet.sectionId)
            assertEquals("King George VI", loadedSet.sectionName)
            assertEquals("KGVI", loadedSet.sectionDisplayName)

            val loadedItem = referenceItemsRepository.getReferenceItemById("item_coronation_1").first()
            assertNotNull(loadedItem)
            assertEquals("sec_kgvi", loadedItem.sectionId)

            // When section is deleted, section_id on the item is SET NULL via FK ON DELETE SET NULL,
            // and the set's derived section becomes NULL as well.
            sectionRepository.deleteSection("sec_kgvi")

            val itemAfterDelete = referenceItemsRepository.getReferenceItemById("item_coronation_1").first()
            assertNotNull(itemAfterDelete)
            assertNull(itemAfterDelete.sectionId)

            val setAfterDelete = setRepository.getSetById("set_coronation_1937").first()
            assertNotNull(setAfterDelete)
            assertNull(setAfterDelete.sectionId)
            assertNull(setAfterDelete.sectionName)
            assertNull(setAfterDelete.sectionDisplayName)
        }

    @Test
    fun testGetAllSectionsAndGetSectionsByCategory() =
        runTest {
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_stamps_1",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Stamps Section 1",
                    sortOrder = 1L,
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_stamps_2",
                    categoryId = "cat_stamps",
                    countryId = "co_us",
                    name = "Stamps Section 2",
                    sortOrder = 2L,
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_coins_1",
                    categoryId = "cat_coins",
                    countryId = "co_gb",
                    name = "Coins Section 1",
                    sortOrder = 1L,
                ),
            )

            val all = sectionRepository.getAllSections().first()
            assertEquals(3, all.size)

            val stampsOnly = sectionRepository.getSectionsByCategory("cat_stamps").first()
            assertEquals(2, stampsOnly.size)
            assertTrue(stampsOnly.all { it.categoryId == "cat_stamps" })

            val coinsOnly = sectionRepository.getSectionsByCategory("cat_coins").first()
            assertEquals(1, coinsOnly.size)
            assertEquals("sec_coins_1", coinsOnly.first().id)
        }

    @Test
    fun testForeignKeyCascadeWhenCategoryDeleted() =
        runTest {
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cascade_cat",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Cascade Cat Test",
                ),
            )
            assertNotNull(sectionRepository.getSectionById("sec_cascade_cat").first())

            // Deleting category cascades to sections
            database.collectiblesQueries.deleteCategory("cat_stamps")
            assertNull(sectionRepository.getSectionById("sec_cascade_cat").first())
        }

    @Test
    fun testForeignKeyCascadeWhenCountryDeleted() =
        runTest {
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cascade_country",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Cascade Country Test",
                ),
            )
            assertNotNull(sectionRepository.getSectionById("sec_cascade_country").first())

            // Deleting country cascades to sections (ON DELETE CASCADE)
            database.collectiblesQueries.deleteCountry("co_gb")
            val sectionAfter = sectionRepository.getSectionById("sec_cascade_country").first()
            assertNull(sectionAfter)
        }

    @Test
    fun testMultiCountryAndGroupSectionResolution() =
        runTest {
            database.collectiblesQueries.insertCountry("co_bm", "Bermuda", "BM", "Bermuda")
            database.collectiblesQueries.insertCountry("co_jm", "Jamaica", "JM", "Jamaica")

            database.collectiblesQueries.insertCountryGroup(
                id = "grp_cw",
                name = "Commonwealth",
                display_name = "Commonwealth",
                code = "CW",
                description = "British Commonwealth",
            )
            database.collectiblesQueries.insertCountryGroupMember("grp_cw", "co_gb")
            database.collectiblesQueries.insertCountryGroupMember("grp_cw", "co_bm")
            database.collectiblesQueries.insertCountryGroupMember("grp_cw", "co_jm")

            val kgvi =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    name = "King George VI",
                    code = "KGVI",
                    startYear = 1936L,
                    endYear = 1952L,
                    countryGroupIds = listOf("grp_cw"),
                )
            sectionRepository.saveSection(kgvi)

            val bmSections = sectionRepository.getSectionsByCountryAndCategory("co_bm", "cat_stamps").first()
            assertTrue(
                bmSections.any { it.name == "King George VI" && it.countryId == "co_bm" },
                "Bermuda should have its own King George VI section",
            )

            val jmSections = sectionRepository.getSectionsByCountryAndCategory("co_jm", "cat_stamps").first()
            assertTrue(
                jmSections.any { it.name == "King George VI" && it.countryId == "co_jm" },
                "Jamaica should have its own King George VI section",
            )

            val usSections = sectionRepository.getSectionsByCountryAndCategory("co_us", "cat_stamps").first()
            assertTrue(
                usSections.none { it.name == "King George VI" },
                "US should not resolve King George VI Commonwealth section",
            )
        }

    @Test
    fun testSaveSectionForCountriesBatchCreation() =
        runTest {
            val base =
                CatalogSectionModel(
                    id = "",
                    categoryId = "cat_stamps",
                    name = "Decimalization",
                    startYear = 1971L,
                )
            val createdIds = sectionRepository.saveSectionForCountries(base, listOf("co_gb", "co_us"))
            assertEquals(2, createdIds.size)

            val gbSec = sectionRepository.getSectionById(createdIds[0]).first()
            assertNotNull(gbSec)
            assertEquals("co_gb", gbSec.countryId)
            assertEquals("Decimalization", gbSec.name)

            val usSec = sectionRepository.getSectionById(createdIds[1]).first()
            assertNotNull(usSec)
            assertEquals("co_us", usSec.countryId)
            assertEquals("Decimalization", usSec.name)
        }

    @Test
    fun testAppliesToAllCountriesSectionResolution() =
        runTest {
            val airmail =
                CatalogSectionModel(
                    id = "sec_airmail_global",
                    categoryId = "cat_stamps",
                    name = "Airmail Special Issues",
                    code = "AIR",
                    appliesToAllCountries = true,
                )
            sectionRepository.saveSection(airmail)

            val gbSections = sectionRepository.getSectionsByCountryAndCategory("co_gb", "cat_stamps").first()
            assertTrue(gbSections.any { it.id == "sec_airmail_global" }, "GB should resolve global Airmail section")

            val usSections = sectionRepository.getSectionsByCountryAndCategory("co_us", "cat_stamps").first()
            assertTrue(usSections.any { it.id == "sec_airmail_global" }, "US should resolve global Airmail section")
        }

    @Test
    fun testSaveAndRetrieveSectionWithExactDates() =
        runTest {
            val edward =
                CatalogSectionModel(
                    id = "sec_keviii_dates",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "King Edward VIII",
                    startDate = "1936-01-20",
                    endDate = "1936-12-11",
                )
            sectionRepository.saveSection(edward)

            val fetched = sectionRepository.getSectionById("sec_keviii_dates").first()
            assertNotNull(fetched)
            assertEquals("1936-01-20", fetched.startDate)
            assertEquals("1936-12-11", fetched.endDate)
            assertEquals(1936L, fetched.startYear)
            assertEquals(1936L, fetched.endYear)
            assertEquals(19360120L, fetched.startDateNum)
            assertEquals(19361211L, fetched.endDateNum)
        }

    @Test
    fun testSaveSectionWithYearsPopulatesDateNums() =
        runTest {
            val georgeV =
                CatalogSectionModel(
                    id = "sec_kgv_years",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "King George V",
                    startYear = 1910L,
                    endYear = 1936L,
                )
            sectionRepository.saveSection(georgeV)

            val fetched = sectionRepository.getSectionById("sec_kgv_years").first()
            assertNotNull(fetched)
            assertEquals("1910", fetched.startDate)
            assertEquals("1936", fetched.endDate)
            assertEquals(1910L, fetched.startYear)
            assertEquals(1936L, fetched.endYear)
            assertEquals(19100101L, fetched.startDateNum)
            assertEquals(19361231L, fetched.endDateNum)
        }
}

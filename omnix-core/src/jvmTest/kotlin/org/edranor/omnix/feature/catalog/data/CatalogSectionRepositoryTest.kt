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
                    countryGroupId = "grp_cw",
                )
            val savedId = sectionRepository.saveSection(kgvi)

            // Only ONE section row should be created, scoped to the group
            val allStampsSections = sectionRepository.getSectionsByCategory("cat_stamps").first()
            assertEquals(1, allStampsSections.size, "Group-scoped section should create a single section row")
            assertEquals(savedId, allStampsSections.first().id)
            assertNull(allStampsSections.first().countryId)
            assertEquals("grp_cw", allStampsSections.first().countryGroupId)
            assertEquals(false, allStampsSections.first().appliesToAllCountries)

            val bmSections = sectionRepository.getSectionsByCountryAndCategory("co_bm", "cat_stamps").first()
            assertTrue(
                bmSections.any { it.id == savedId && it.name == "King George VI" && it.countryGroupId == "grp_cw" },
                "Bermuda should resolve the shared British Commonwealth King George VI section",
            )

            val jmSections = sectionRepository.getSectionsByCountryAndCategory("co_jm", "cat_stamps").first()
            assertTrue(
                jmSections.any { it.id == savedId && it.name == "King George VI" && it.countryGroupId == "grp_cw" },
                "Jamaica should resolve the shared British Commonwealth King George VI section",
            )

            val usSections = sectionRepository.getSectionsByCountryAndCategory("co_us", "cat_stamps").first()
            assertTrue(
                usSections.none { it.name == "King George VI" },
                "US should not resolve King George VI Commonwealth section",
            )
        }

    @Test
    fun testCountryOverrideTakesPrecedenceOverGroupSectionAndReconcilesItems() =
        runTest {
            database.collectiblesQueries.insertCountry("co_bm", "Bermuda", "BM", "Bermuda")
            database.collectiblesQueries.insertCountryGroup(
                id = "grp_cw",
                name = "British Commonwealth",
                display_name = "Commonwealth",
                code = "CW",
                description = null,
            )
            database.collectiblesQueries.insertCountryGroupMember("grp_cw", "co_gb")
            database.collectiblesQueries.insertCountryGroupMember("grp_cw", "co_bm")

            val groupQeiiId =
                sectionRepository.saveSection(
                    CatalogSectionModel(
                        id = "sec_cw_qeii",
                        categoryId = "cat_stamps",
                        name = "Queen Elizabeth II",
                        startYear = 1952L,
                        endYear = 2022L,
                        countryGroupId = "grp_cw",
                    ),
                )

            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_gb_1955",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "GB 1955 Stamp",
                    issueYear = 1955L,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_bm_1955",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_bm"),
                    title = "Bermuda 1955 Stamp",
                    issueYear = 1955L,
                ),
            )

            assertEquals(groupQeiiId, referenceItemsRepository.getReferenceItemById("item_gb_1955").first()?.sectionId)
            assertEquals(groupQeiiId, referenceItemsRepository.getReferenceItemById("item_bm_1955").first()?.sectionId)

            // Add a GB-specific override — GB item should upgrade to it while Bermuda stays on the group section
            val gbOverrideId =
                sectionRepository.saveSection(
                    CatalogSectionModel(
                        id = "sec_gb_qeii",
                        categoryId = "cat_stamps",
                        countryId = "co_gb",
                        name = "Queen Elizabeth II (GB)",
                        startYear = 1952L,
                        endYear = 2022L,
                    ),
                )

            assertEquals(gbOverrideId, referenceItemsRepository.getReferenceItemById("item_gb_1955").first()?.sectionId)
            assertEquals(groupQeiiId, referenceItemsRepository.getReferenceItemById("item_bm_1955").first()?.sectionId)
        }

    @Test
    fun testDeletingCountryGroupPreservesSectionsAsUnassignedOrDeletesWhenRequested() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_aus",
                    name = "Australasia",
                    memberCountryIds = listOf("co_gb"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_aus_kgvi",
                    categoryId = "cat_stamps",
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                    countryGroupId = "grp_aus",
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_gb_1940",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "1940 Stamp",
                    issueYear = 1940L,
                ),
            )
            assertEquals("sec_aus_kgvi", referenceItemsRepository.getReferenceItemById("item_gb_1940").first()?.sectionId)

            // Default delete preserves section as unassigned (appliesToAllCountries = false) and keeps item link
            groupRepo.deleteGroup("grp_aus", deleteScopedSections = false)
            val preserved = sectionRepository.getSectionById("sec_aus_kgvi").first()
            assertNotNull(preserved, "Section should be preserved when deleting group without cascade")
            assertNull(preserved.countryGroupId)
            assertNull(preserved.countryId)
            assertEquals(false, preserved.appliesToAllCountries)
            assertTrue(preserved.isUnassigned)
            assertEquals("sec_aus_kgvi", referenceItemsRepository.getReferenceItemById("item_gb_1940").first()?.sectionId)

            // Now test optional cascade delete
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_temp",
                    name = "Temp Group",
                    memberCountryIds = listOf("co_gb"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_temp_grp",
                    categoryId = "cat_stamps",
                    name = "Temp Era",
                    countryGroupId = "grp_temp",
                ),
            )
            groupRepo.deleteGroup("grp_temp", deleteScopedSections = true)
            assertNull(sectionRepository.getSectionById("sec_temp_grp").first())
        }

    @Test
    fun testRemovingCountryFromGroupClearsStaleGroupSectionAssignments() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            database.collectiblesQueries.insertCountry("co_bm", "Bermuda", "BM", "Bermuda")
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_bm"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cw_kgvi",
                    categoryId = "cat_stamps",
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                    countryGroupId = "grp_cw",
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_bm_1940",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_bm"),
                    title = "Bermuda 1940",
                    issueYear = 1940L,
                ),
            )
            assertEquals("sec_cw_kgvi", referenceItemsRepository.getReferenceItemById("item_bm_1940").first()?.sectionId)

            // Remove Bermuda from the group
            groupRepo.setGroupMembers("grp_cw", listOf("co_gb"))
            assertNull(
                referenceItemsRepository.getReferenceItemById("item_bm_1940").first()?.sectionId,
                "Item in removed country should no longer stay assigned to the group section",
            )
        }

    @Test
    fun testAddingCountryToGroupUpgradesItemFromAllCountriesTemporalSection() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            database.collectiblesQueries.insertCountry("co_ca", "Canada", "CA", "Canada")

            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_global_modern",
                    categoryId = "cat_stamps",
                    name = "Global Modern",
                    startYear = 1950L,
                    endYear = 2000L,
                    appliesToAllCountries = true,
                ),
            )
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cw_qeii",
                    categoryId = "cat_stamps",
                    name = "Queen Elizabeth II",
                    startYear = 1952L,
                    endYear = 2022L,
                    countryGroupId = "grp_cw",
                ),
            )

            // Canada isn't in Commonwealth yet, so its 1960 stamp resolves to Global Modern
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_ca_1960",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_ca"),
                    title = "Canada 1960 Stamp",
                    issueYear = 1960L,
                ),
            )
            assertEquals("sec_global_modern", referenceItemsRepository.getReferenceItemById("item_ca_1960").first()?.sectionId)

            // Add Canada to British Commonwealth — item should upgrade from All Countries to Group section
            groupRepo.setGroupMembers("grp_cw", listOf("co_gb", "co_ca"))
            assertEquals("sec_cw_qeii", referenceItemsRepository.getReferenceItemById("item_ca_1960").first()?.sectionId)

            // Converting a loaded group-scoped section to a single country via copy(countryId = ..., countryGroupId = null)
            // must not be overridden by legacy countryGroupIds
            val loadedGroupSec = sectionRepository.getSectionById("sec_cw_qeii").first()
            assertNotNull(loadedGroupSec)
            sectionRepository.saveSection(loadedGroupSec.copy(countryId = "co_gb", countryGroupId = null))
            val converted = sectionRepository.getSectionById("sec_cw_qeii").first()
            assertNotNull(converted)
            assertEquals("co_gb", converted.countryId)
            assertNull(converted.countryGroupId)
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

    @Test
    fun testRenamingTemporalSectionPreservesManuallyAssignedOutOfRangeItem() =
        runTest {
            val kgvi =
                CatalogSectionModel(
                    id = "sec_kgvi_meta",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                )
            sectionRepository.saveSection(kgvi)

            // Manually assign an out-of-range 1953 stamp and an in-range 1951 stamp to KGVI
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_manual_1953",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_kgvi_meta",
                    title = "1953 Late Issue",
                    issueYear = 1953L,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_inrange_1951",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_kgvi_meta",
                    title = "1951 Festival Stamp",
                    issueYear = 1951L,
                ),
            )

            // Metadata-only edit (rename + description) must NOT clobber the manually placed 1953 item
            sectionRepository.saveSection(
                kgvi.copy(
                    name = "King George VI Reign",
                    displayName = "KGVI",
                    description = "Updated reign description",
                ),
            )
            assertEquals(
                "sec_kgvi_meta",
                referenceItemsRepository.getReferenceItemById("item_manual_1953").first()?.sectionId,
                "Metadata-only edit must preserve manually assigned out-of-range item",
            )
            assertEquals(
                "sec_kgvi_meta",
                referenceItemsRepository.getReferenceItemById("item_inrange_1951").first()?.sectionId,
            )

            // Narrowing the date range DOES reconcile items out of the narrowed window
            sectionRepository.saveSection(kgvi.copy(endYear = 1950L, endDate = null, endDateNum = null))
            assertNull(
                referenceItemsRepository.getReferenceItemById("item_inrange_1951").first()?.sectionId,
                "Item outside newly narrowed endYear should be reconciled out",
            )
        }

    @Test
    fun testCreatingTemporalSubSectionDoesNotWipeOutOfRangeOrOtherCountryParentItems() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            database.collectiblesQueries.insertCountry("co_bm", "Bermuda", "BM", "Bermuda")
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_bm"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_gb_kgvi",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cw_qeii",
                    categoryId = "cat_stamps",
                    name = "Queen Elizabeth II",
                    startYear = 1952L,
                    endYear = 2022L,
                    countryGroupId = "grp_cw",
                ),
            )

            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_gb_1960",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "GB 1960 Stamp",
                    issueYear = 1960L,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_gb_1950_manual_in_qeii",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_cw_qeii",
                    title = "GB 1950 Manually In QEII",
                    issueYear = 1950L,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_bm_1960",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_bm"),
                    title = "Bermuda 1960 Stamp",
                    issueYear = 1960L,
                ),
            )

            // Create GB-specific temporal child sub-section under Commonwealth QEII
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_gb_early_qeii",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    parentSectionId = "sec_cw_qeii",
                    name = "Pre-Decimal QEII",
                    startYear = 1952L,
                    endYear = 1970L,
                ),
            )

            assertEquals(
                "sec_gb_early_qeii",
                referenceItemsRepository.getReferenceItemById("item_gb_1960").first()?.sectionId,
                "Matching GB 1960 stamp should upgrade to the GB child sub-section",
            )
            assertEquals(
                "sec_cw_qeii",
                referenceItemsRepository.getReferenceItemById("item_gb_1950_manual_in_qeii").first()?.sectionId,
                "Manually assigned out-of-range item on parent must not be wiped or moved by child creation",
            )
            assertEquals(
                "sec_cw_qeii",
                referenceItemsRepository.getReferenceItemById("item_bm_1960").first()?.sectionId,
                "Bermuda item on Commonwealth parent must remain unaffected by GB-only child",
            )
        }

    @Test
    fun testSelfParentingSectionIdIsIgnored() =
        runTest {
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_self_loop",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    parentSectionId = "sec_self_loop",
                    name = "Self Loop Guard",
                ),
            )
            val loaded = sectionRepository.getSectionById("sec_self_loop").first()
            assertNotNull(loaded)
            assertNull(loaded.parentSectionId, "Section must not persist itself as its own parent")
        }

    @Test
    fun testRenamingCountryGroupWithoutMembershipChangeSkipsReconciliation() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_global",
                    categoryId = "cat_stamps",
                    name = "Global Modern",
                    startYear = 1950L,
                    endYear = 2000L,
                    appliesToAllCountries = true,
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cw_qeii",
                    categoryId = "cat_stamps",
                    name = "QEII",
                    startYear = 1952L,
                    endYear = 2022L,
                    countryGroupId = "grp_cw",
                ),
            )
            // Manually place a GB 1960 stamp in the global section
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_gb_manual_global",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    sectionId = "sec_global",
                    title = "GB 1960 Manual Global",
                    issueYear = 1960L,
                ),
            )

            // Rename group without changing members — manual assignment must remain untouched
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "Commonwealth of Nations",
                    memberCountryIds = listOf("co_gb"),
                ),
            )
            assertEquals(
                "sec_global",
                referenceItemsRepository.getReferenceItemById("item_gb_manual_global").first()?.sectionId,
                "Metadata-only group rename must not re-reconcile existing item assignments",
            )
        }

    @Test
    fun testCountryOverrideDoesNotOverwriteUnassignedSectionAssignment() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_aus",
                    name = "Australasia",
                    memberCountryIds = listOf("co_gb"),
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_preserved_unassigned",
                    categoryId = "cat_stamps",
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                    countryGroupId = "grp_aus",
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_gb_1940",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "GB 1940 Stamp",
                    issueYear = 1940L,
                ),
            )
            assertEquals("sec_preserved_unassigned", referenceItemsRepository.getReferenceItemById("item_gb_1940").first()?.sectionId)

            // Delete the group without deleting its section -> section becomes Unassigned, keeping item link
            groupRepo.deleteGroup("grp_aus", deleteScopedSections = false)
            assertEquals("sec_preserved_unassigned", referenceItemsRepository.getReferenceItemById("item_gb_1940").first()?.sectionId)

            // Creating a new GB country-scoped temporal section must not overwrite preserved links on unassigned sections
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_gb_override",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "GB KGVI",
                    startYear = 1936L,
                    endYear = 1952L,
                ),
            )
            assertEquals(
                "sec_preserved_unassigned",
                referenceItemsRepository.getReferenceItemById("item_gb_1940").first()?.sectionId,
                "New country-scoped temporal section must not silently steal items from an unassigned section",
            )
        }

    @Test
    fun testGetSectionsByCountryGroupIncludesOverlappingGroupSections() =
        runTest {
            val groupRepo = org.edranor.omnix.feature.referencedata.data.CountryGroupRepository(database, UnconfinedTestDispatcher())
            database.collectiblesQueries.insertCountry("co_au", "Australia", "AU", "Australia")
            database.collectiblesQueries.insertCountry("co_fr", "France", "FR", "France")

            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_au"),
                ),
            )
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_anz",
                    name = "Australasia",
                    memberCountryIds = listOf("co_au"),
                ),
            )
            groupRepo.saveGroup(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_eu",
                    name = "Europe",
                    memberCountryIds = listOf("co_fr"),
                ),
            )

            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_cw",
                    categoryId = "cat_stamps",
                    name = "Commonwealth QEII",
                    countryGroupId = "grp_cw",
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_anz",
                    categoryId = "cat_stamps",
                    name = "Australasia Issues",
                    countryGroupId = "grp_anz",
                ),
            )
            sectionRepository.saveSection(
                CatalogSectionModel(
                    id = "sec_eu",
                    categoryId = "cat_stamps",
                    name = "European Issues",
                    countryGroupId = "grp_eu",
                ),
            )

            val cwSections = sectionRepository.getSectionsByCountryGroupAndCategory("grp_cw", "cat_stamps").first()
            val cwIds = cwSections.map { it.id }.toSet()
            assertTrue("sec_cw" in cwIds)
            assertTrue("sec_anz" in cwIds, "Overlapping subgroup section applying to AU should appear under British Commonwealth")
            assertTrue("sec_eu" !in cwIds, "Disjoint group section should not appear under British Commonwealth")
        }
}

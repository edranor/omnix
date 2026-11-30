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

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CountryGroupRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CountryGroupRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)
        repository = CountryGroupRepository(database, testDispatcher)

        database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
        database.collectiblesQueries.insertCountry("co_ca", "Canada", "CA", "Canada")
        database.collectiblesQueries.insertCountry("co_au", "Australia", "AU", "Australia")
        database.collectiblesQueries.insertCountry("co_us", "United States", "US", "USA")
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testSaveAndRetrieveGroupWithMembers() =
        runTest {
            val group =
                CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    displayName = "Commonwealth",
                    code = "COMMONWEALTH",
                    description = "Commonwealth territories",
                    memberCountryIds = listOf("co_gb", "co_ca", "co_au"),
                )

            val savedId = repository.saveGroup(group)
            assertEquals("grp_cw", savedId)

            val fetched = repository.getGroupById("grp_cw").first()
            assertNotNull(fetched)
            assertEquals("British Commonwealth", fetched.name)
            assertEquals("Commonwealth", fetched.displayName)
            assertEquals("COMMONWEALTH", fetched.code)
            assertEquals(3, fetched.memberCountryIds.size)
            assertTrue(fetched.memberCountryIds.contains("co_gb"))
            assertTrue(fetched.memberCountryIds.contains("co_ca"))
            assertTrue(fetched.memberCountryIds.contains("co_au"))

            val allGroups = repository.getAllGroups().first()
            assertEquals(1, allGroups.size)
            assertEquals("British Commonwealth", allGroups[0].name)
            assertEquals("Commonwealth", allGroups[0].displayName)
        }

    @Test
    fun testUpdateGroupMembers() =
        runTest {
            val initial =
                CountryGroupModel(
                    id = "grp_1",
                    name = "Group 1",
                    memberCountryIds = listOf("co_gb", "co_ca"),
                )
            repository.saveGroup(initial)

            val updated =
                initial.copy(
                    name = "Updated Group 1",
                    displayName = "G1",
                    memberCountryIds = listOf("co_au"),
                )
            repository.saveGroup(updated)

            val fetched = repository.getGroupById("grp_1").first()
            assertNotNull(fetched)
            assertEquals("Updated Group 1", fetched.name)
            assertEquals("G1", fetched.displayName)
            assertEquals(listOf("co_au"), fetched.memberCountryIds)
        }

    @Test
    fun testDeleteGroupCascadesMembers() =
        runTest {
            val group =
                CountryGroupModel(
                    id = "grp_delete",
                    name = "To Delete",
                    memberCountryIds = listOf("co_gb", "co_ca"),
                )
            repository.saveGroup(group)
            assertNotNull(repository.getGroupById("grp_delete").first())

            repository.deleteGroup("grp_delete")
            assertNull(repository.getGroupById("grp_delete").first())

            val remainingMembers = database.collectiblesQueries.getMembersForCountryGroup("grp_delete").executeAsList()
            assertTrue(remainingMembers.isEmpty())
        }

    @Test
    fun testGetGroupIdsForCountry() =
        runTest {
            val group1 = CountryGroupModel(id = "grp_1", name = "Group 1", memberCountryIds = listOf("co_gb"))
            val group2 = CountryGroupModel(id = "grp_2", name = "Group 2", memberCountryIds = listOf("co_gb", "co_au"))
            repository.saveGroup(group1)
            repository.saveGroup(group2)

            val gbGroups = repository.getGroupIdsForCountry("co_gb").first()
            assertEquals(2, gbGroups.size)
            assertTrue(gbGroups.contains("grp_1"))
            assertTrue(gbGroups.contains("grp_2"))

            val auGroups = repository.getGroupIdsForCountry("co_au").first()
            assertEquals(listOf("grp_2"), auGroups)
        }

    @Test
    fun testGetAllGroupsReactiveEmissionOnMemberChange() =
        runTest {
            val initial =
                CountryGroupModel(
                    id = "grp_react",
                    name = "Reactive Group",
                    memberCountryIds = listOf("co_gb"),
                )
            repository.saveGroup(initial)

            val emissions = mutableListOf<List<CountryGroupModel>>()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    repository.getAllGroups().collect { emissions.add(it) }
                }

            assertEquals(1, emissions.size)
            assertEquals(1, emissions.last()[0].memberCountryIds.size)
            assertEquals(listOf("co_gb"), emissions.last()[0].memberCountryIds)

            // Update only member countries (add and remove)
            val updated =
                initial.copy(
                    memberCountryIds = listOf("co_ca", "co_au"),
                )
            repository.saveGroup(updated)

            // Verify a new emission was triggered with updated member count and IDs
            assertTrue(emissions.size >= 2)
            val latest = emissions.last().first { it.id == "grp_react" }
            assertEquals(2, latest.memberCountryIds.size)
            assertEquals(listOf("co_au", "co_ca"), latest.memberCountryIds.sorted())

            // Test setGroupMembers directly
            repository.setGroupMembers("grp_react", listOf("co_us"))
            val afterSetMembers = emissions.last().first { it.id == "grp_react" }
            assertEquals(1, afterSetMembers.memberCountryIds.size)
            assertEquals(listOf("co_us"), afterSetMembers.memberCountryIds)

            collectJob.cancel()
        }
}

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
    private lateinit var importer: ReferenceDataImporter

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        inventoryRepository = InventoryRepository(database, testDispatcher)
        importer =
            ReferenceDataImporter(
                database = database,
                inventoryRepository = inventoryRepository,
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
                    publishers = mapOf("SG" to "Stanley Gibbons"),
                )

            importer.importReferenceData(overrides)

            val locations = inventoryRepository.getAllLocations().first()
            assertEquals(2, locations.size)
            assertTrue(locations.any { it.name == "Safe Box" && it.type == "Safe" })
            assertTrue(locations.any { it.name == "Binder Alpha" && it.type == "Binder" })

            val pub = database.collectiblesQueries.getPublisherByCode("SG").executeAsOneOrNull()
            kotlin.test.assertNotNull(pub)
            assertEquals("Stanley Gibbons", pub.name)
        }
}

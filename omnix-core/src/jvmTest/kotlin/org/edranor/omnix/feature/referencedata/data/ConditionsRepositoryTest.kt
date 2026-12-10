@file:Suppress("ktlint:standard:max-line-length")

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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ConditionsRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ConditionsRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ConditionsRepository(database, testDispatcher)
    }

    @Test
    fun testAddAndGetConditions() =
        runTest {
            repository.addCondition("MNH", "Mint Never Hinged", null)

            val conditions = repository.getAllConditions().first()
            assertEquals(1, conditions.size)
            assertEquals("MNH", conditions[0].code)
            assertEquals("Mint Never Hinged", conditions[0].description)
        }

    @Test
    fun testUpdateCondition() =
        runTest {
            repository.addCondition("MNH", "Mint", null)
            val conditionId = repository.getAllConditions().first()[0].id

            repository.updateCondition(conditionId, "MNH", "Mint Never Hinged", null)

            val updated = repository.getAllConditions().first()
            assertEquals(1, updated.size)
            assertEquals("Mint Never Hinged", updated[0].description)
        }

    @Test
    fun testDeleteCondition() =
        runTest {
            repository.addCondition("MNH", "Mint Never Hinged", null)
            val conditionId = repository.getAllConditions().first()[0].id

            repository.deleteCondition(conditionId)

            val conditions = repository.getAllConditions().first()
            assertEquals(0, conditions.size)
        }

    @Test
    fun testCountConditionItems() =
        runTest {
            repository.addCondition("MNH", "Mint Never Hinged", null)
            val conditions = repository.getAllConditions().first()
            val id = conditions[0].id

            // Add an inventory item using this condition_id
            database.collectiblesQueries.insertInventoryItem(
                id = "inv1",
                reference_item_id = "ref1",
                condition_id = id,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            val count = repository.countConditionItems(id)
            assertEquals(1L, count)
        }

    @Test
    fun testDuplicateConditionGradeConstraints() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)

            // Insert valid condition grade for category
            repository.addCondition("VF", "Very Fine", "cat_stamps")

            // Duplicate code for the same category should fail constraint
            kotlin.test.assertFails {
                database.collectiblesQueries.insertCondition("VF", "Another Description", "cat_stamps")
            }

            // Duplicate description for the same category should fail constraint
            kotlin.test.assertFails {
                database.collectiblesQueries.insertCondition("VF2", "Very Fine", "cat_stamps")
            }

            // Same code for different category should succeed
            database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)
            repository.addCondition("VF", "Very Fine Coin", "cat_coins")

            // Empty/whitespace code should fail CHECK constraint
            kotlin.test.assertFails {
                database.collectiblesQueries.insertCondition("  ", "Description", "cat_stamps")
            }
        }

    @Test
    fun testConditionValueMultiplierPersistenceAndUpdate() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)

            repository.addCondition("FAULTY", "Faulty / Thinned", "cat_stamps", valueMultiplier = 0.15)
            val created = repository.getAllConditions().first().first { it.code == "FAULTY" }
            assertEquals(0.15, created.valueMultiplier, 0.0001)

            repository.updateCondition(created.id, "FAULTY", "Faulty / Spacefiller", "cat_stamps", valueMultiplier = 0.25)
            val updated = repository.getAllConditions().first().first { it.id == created.id }
            assertEquals(0.25, updated.valueMultiplier, 0.0001)
            assertEquals("Faulty / Spacefiller", updated.description)
        }

    @Test
    fun testConditionMarketStatePersistenceUpdateAndClear() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)

            repository.addCondition(
                code = "SPACE",
                description = "Spacefiller copy",
                categoryId = "cat_stamps",
                valueMultiplier = 0.15,
                marketState = " USED ",
            )
            val created = repository.getAllConditions().first().first { it.code == "SPACE" }
            assertEquals("used", created.marketState)

            repository.updateCondition(
                id = created.id,
                code = "SPACE",
                description = "Spacefiller mint",
                categoryId = "cat_stamps",
                valueMultiplier = 0.20,
                marketState = "mint_hinged",
            )
            val updated = repository.getAllConditions().first().first { it.id == created.id }
            assertEquals("mint_hinged", updated.marketState)

            repository.updateCondition(
                id = created.id,
                code = "SPACE",
                description = "Spacefiller auto",
                categoryId = "cat_stamps",
                valueMultiplier = 0.20,
                marketState = null,
            )
            val cleared = repository.getAllConditions().first().first { it.id == created.id }
            assertEquals(null, cleared.marketState)
        }
}

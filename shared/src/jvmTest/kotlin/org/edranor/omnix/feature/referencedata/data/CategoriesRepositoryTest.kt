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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CategoriesRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
    }

    @org.junit.After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testAddAndGetCategories() =
        runTest {
            repository.addCategory(null, "Stamps", "[]", null)

            val categories = repository.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("Stamps", categories[0].name)
            assertEquals("[]", categories[0].schemaDefinition)
        }

    @Test
    fun testEnsureCategoryExists() =
        runTest {
            repository.ensureCategoryExists("stamps", "Stamps", null)
            val categories = repository.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("stamps", categories[0].code)
            assertEquals("Stamps", categories[0].name)
            assertTrue(categories[0].schemaDefinition.contains("\"Themes\""))
        }

    @Test
    fun testUpdateCategory() =
        runTest {
            repository.addCategory(null, "Stamps", "[]", null)
            val categoryId = repository.getAllCategories().first()[0].id

            repository.updateCategory(categoryId, null, "Coins", "[]", null)

            val updated = repository.getAllCategories().first()
            assertEquals(1, updated.size)
            assertEquals("Coins", updated[0].name)
        }

    @Test
    fun testDeleteCategory() =
        runTest {
            repository.addCategory(null, "Stamps", "[]", null)
            val categoryId = repository.getAllCategories().first()[0].id

            repository.deleteCategory(categoryId)

            val categories = repository.getAllCategories().first()
            assertEquals(0, categories.size)
        }
}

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

package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.DeleteCatalogItemsUseCase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteCatalogItemsUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var useCase: DeleteCatalogItemsUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        useCase = DeleteCatalogItemsUseCase(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testDeleteReferenceItem() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            repository.insertReferenceItem(item)

            useCase.deleteReferenceItem("item1")
            val loaded = repository.getReferenceItemById("item1").firstOrNull()
            assertNull(loaded)
        }

    @Test
    fun testDeleteAllMatching() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", "[]", "[]", null)
            for (i in 1..3) {
                val item =
                    ReferenceItemModel(
                        id = "item$i",
                        categoryId = CategoryId("cat1"),
                        categoryCode = null, categoryName = null, countryId = null,
                        countryName = null, countryShortName = null, title = "Coin $i",
                        issueYear = 2020, faceValueNum = null, denominationId = null,
                        denominationName = null, denominationSymbol = null,
                        denominationDisplayName = null, denominationIsSymbolPrefix = false,
                        catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                    )
                repository.insertReferenceItem(item)
            }

            val deletedCount = useCase.deleteAllMatching("cat1", "Coin")
            assertEquals(3, deletedCount)

            val remaining = repository.getReferenceItemById("item1").firstOrNull()
            assertNull(remaining)
        }
}

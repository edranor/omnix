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

package org.edranor.omnix.feature.catalog.domain.usecase

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.presentation.NavigationState
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailsNavigationUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var navigationUseCase: ItemDetailsNavigationUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        navigationUseCase = ItemDetailsNavigationUseCase(repository)

        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", "[]", "[]", null)
            val itemA = createItem("itemA", "Alpha", 2020)
            val itemB = createItem("itemB", "Beta", 2021)
            val itemC = createItem("itemC", "Gamma", 2022)
            repository.insertReferenceItem(itemA)
            repository.insertReferenceItem(itemB)
            repository.insertReferenceItem(itemC)
        }
    }

    private fun createItem(
        id: String,
        title: String,
        year: Long,
    ): ReferenceItemModel =
        ReferenceItemModel(
            id = id,
            categoryId = CategoryId("cat1"),
            categoryCode = null, categoryName = null, countryId = null,
            countryName = null, countryShortName = null, title = title,
            issueYear = year, faceValueNum = null, denominationId = null,
            denominationName = null, denominationSymbol = null,
            denominationDisplayName = null, denominationIsSymbolPrefix = false,
            catalogCode = null, defaultCatalogName = null, details = emptyMap(),
        )

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testComputeNavigationState_respectsSorting() =
        runTest(testDispatcher) {
            val stateAsc =
                navigationUseCase.computeNavigationState(
                    query = "",
                    sortQuery = "title ASC",
                    categoryId = "cat1",
                    currentItemId = "itemB",
                )
            assertEquals(3, stateAsc.total)
            assertEquals(listOf("itemA", "itemB", "itemC"), stateAsc.itemIds)
            assertEquals(1, stateAsc.currentIndex)

            val stateDesc =
                navigationUseCase.computeNavigationState(
                    query = "",
                    sortQuery = "title DESC",
                    categoryId = "cat1",
                    currentItemId = "itemB",
                )
            assertEquals(3, stateDesc.total)
            assertEquals(listOf("itemC", "itemB", "itemA"), stateDesc.itemIds)
            assertEquals(1, stateDesc.currentIndex)
        }

    @Test
    fun testGetNextAndPreviousItemId() {
        val state = NavigationState(currentIndex = 1, total = 3, itemIds = listOf("item1", "item2", "item3"))
        assertEquals("item3", navigationUseCase.getNextItemId(state))
        assertEquals("item1", navigationUseCase.getPreviousItemId(state))

        val atEnd = NavigationState(currentIndex = 2, total = 3, itemIds = listOf("item1", "item2", "item3"))
        assertNull(navigationUseCase.getNextItemId(atEnd))
        assertEquals("item2", navigationUseCase.getPreviousItemId(atEnd))

        val atStart = NavigationState(currentIndex = 0, total = 3, itemIds = listOf("item1", "item2", "item3"))
        assertEquals("item2", navigationUseCase.getNextItemId(atStart))
        assertNull(navigationUseCase.getPreviousItemId(atStart))

        val empty = NavigationState()
        assertNull(navigationUseCase.getNextItemId(empty))
        assertNull(navigationUseCase.getPreviousItemId(empty))
    }

    @Test
    fun testUpdateCurrentIndex() {
        val state = NavigationState(currentIndex = 0, total = 3, itemIds = listOf("item1", "item2", "item3"))
        val updated = navigationUseCase.updateCurrentIndex(state, "item3")
        assertEquals(2, updated.currentIndex)

        val nonExistent = navigationUseCase.updateCurrentIndex(state, "unknown")
        assertEquals(0, nonExistent.currentIndex)

        val nullItem = navigationUseCase.updateCurrentIndex(state, null)
        assertEquals(0, nullItem.currentIndex)
    }

    @Test
    fun testComputeNavigationState_largeDataset_handlesThousandsOfItemsWithoutSQLiteVariableOverflow() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_large", "CL", "Cat Large", "[]", "[]", null)
            val count = 1100
            for (i in 0 until count) {
                val formattedIndex = i.toString().padStart(4, '0')
                repository.insertReferenceItem(
                    createItem(
                        id = "item_$formattedIndex",
                        title = "Item $formattedIndex",
                        year = 2000L + (i % 25),
                    ).copy(categoryId = CategoryId("cat_large")),
                )
            }

            val state =
                navigationUseCase.computeNavigationState(
                    query = "",
                    sortQuery = "title ASC",
                    categoryId = "cat_large",
                    currentItemId = "item_0500",
                )

            assertEquals(1100, state.total)
            assertEquals(500, state.currentIndex)
            assertEquals("item_0500", state.itemIds[state.currentIndex])
            assertEquals("item_0501", navigationUseCase.getNextItemId(state))
            assertEquals("item_0499", navigationUseCase.getPreviousItemId(state))
        }
}

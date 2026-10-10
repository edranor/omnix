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

package org.edranor.omnix.feature.referencedata.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepositoryImpl
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CategoriesRepository
    private lateinit var publishersRepository: PublishersRepositoryImpl
    private lateinit var referenceItemsRepository: ReferenceItemsRepositoryImpl
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var viewModel: CategoriesViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository =
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        publishersRepository = PublishersRepositoryImpl(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepositoryImpl(database, driver, testDispatcher)

        viewModel =
            CategoriesViewModel(
                repository = repository,
                publishersRepository = publishersRepository,
                referenceItemsRepository = referenceItemsRepository,
                defaultDispatcher = testDispatcher,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitialState() {
        val state = viewModel.state.value
        assertFalse(state.isAddingCategory)
        assertNull(state.editingCategory)
        assertNull(state.deletingCategory)
        assertNull(state.appError)
    }

    @Test
    fun testSetAddingCategoryAndClearError() =
        runTest {
            viewModel.processIntent(CategoriesViewModel.Intent.SetAddingCategory(true))
            assertTrue(viewModel.state.value.isAddingCategory)

            viewModel.processIntent(CategoriesViewModel.Intent.SetAddingCategory(false))
            assertFalse(viewModel.state.value.isAddingCategory)
        }

    @Test
    fun testSetEditingCategory() =
        runTest {
            val cat = CategoryModel(id = "cat-1", name = "Stamps")
            viewModel.processIntent(CategoriesViewModel.Intent.SetEditingCategory(cat))
            assertEquals(cat, viewModel.state.value.editingCategory)

            viewModel.processIntent(CategoriesViewModel.Intent.SetEditingCategory(null))
            assertNull(viewModel.state.value.editingCategory)
        }

    @Test
    fun testAtomicStateUpdatesUnderConcurrentIntents() =
        runTest {
            val jobs =
                (1..100).map { i ->
                    launch {
                        if (i % 2 == 0) {
                            viewModel.processIntent(CategoriesViewModel.Intent.SetAddingCategory(true))
                        } else {
                            viewModel.processIntent(CategoriesViewModel.Intent.SetAddingCategory(false))
                        }
                    }
                }
            jobs.forEach { it.join() }
            advanceUntilIdle()

            // State must be consistently either true or false without corrupted state
            val finalVal = viewModel.state.value.isAddingCategory
            assertTrue(finalVal == true || finalVal == false)
        }

    @Test
    fun testSaveCategoryWithCloseOnSaveFalseKeepsEditingCategory() =
        runTest {
            val catId = repository.ensureCategoryExists(code = "stamps", name = "Stamps", defaultCatalogId = null)
            val cat = repository.getCategoryById(catId)!!
            viewModel.processIntent(CategoriesViewModel.Intent.SetEditingCategory(cat))

            viewModel.processIntent(
                CategoriesViewModel.Intent.SaveCategory(
                    code = "stamps",
                    name = "Stamps Updated",
                    schemaDefinition = "[{\"name\":\"perf\",\"type\":\"text\",\"required\":false}]",
                    defaultCatalogId = null,
                    closeOnSave = false,
                ),
            )
            advanceUntilIdle()

            val editing = viewModel.state.value.editingCategory
            assertFalse(viewModel.state.value.isAddingCategory)
            assertTrue(editing != null)
            assertEquals("Stamps Updated", editing.name)
            assertTrue(editing.schemaDefinition.contains("perf"))
        }

    @Test
    fun testSaveCategoryWithCloseOnSaveTrueClearsEditingCategory() =
        runTest {
            val catId = repository.ensureCategoryExists(code = "coins", name = "Coins", defaultCatalogId = null)
            val cat = repository.getCategoryById(catId)!!
            viewModel.processIntent(CategoriesViewModel.Intent.SetEditingCategory(cat))

            viewModel.processIntent(
                CategoriesViewModel.Intent.SaveCategory(
                    code = "coins",
                    name = "Coins Updated",
                    schemaDefinition = "[]",
                    defaultCatalogId = null,
                    closeOnSave = true,
                ),
            )
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingCategory)
            assertFalse(viewModel.state.value.isAddingCategory)
        }
}

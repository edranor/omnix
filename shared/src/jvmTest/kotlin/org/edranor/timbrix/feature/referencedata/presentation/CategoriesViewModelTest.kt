package org.edranor.timbrix.feature.referencedata.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.PublishersRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var publishersRepository: PublishersRepository
    private lateinit var viewModel: CategoriesViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        categoriesRepository = CategoriesRepository(database, testDispatcher)
        publishersRepository = PublishersRepository(database, testDispatcher)
        val referenceItemsRepository = org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
        viewModel = CategoriesViewModel(categoriesRepository, publishersRepository, referenceItemsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testSetAddingCategory() {
        assertFalse(viewModel.isAddingCategory.value)
        viewModel.setAddingCategory(true)
        assertTrue(viewModel.isAddingCategory.value)
    }

    @Test
    fun testSaveCategory() =
        runTest {
            viewModel.setAddingCategory(true)
            viewModel.saveCategory("Stamps", "[]", null)

            viewModel.isAddingCategory.first { !it }

            val categories = viewModel.categories.first { it.isNotEmpty() }
            assertEquals(1, categories.size)
            assertEquals("Stamps", categories[0].name)
        }

    @Test
    fun testAttemptDeleteCategoryAndConfirm() =
        runTest {
            viewModel.setAddingCategory(true)
            viewModel.saveCategory("Stamps", "[]", null)

            viewModel.isAddingCategory.first { !it }

            val categories = viewModel.categories.first { it.isNotEmpty() }
            val category = categories[0]

            viewModel.attemptDeleteCategory(category)
            viewModel.deletingCategory.first { it != null }
            assertEquals(category, viewModel.deletingCategory.value)

            viewModel.confirmDeleteCategory()
            viewModel.deletingCategory.first { it == null }

            // Ensure that getAllCategories flow emits the updated list (it might take a moment since flow emits asynchronously)
            // A simple way is to retry reading the flow until size is 0
            var updatedCategories = viewModel.categories.first()
            while (updatedCategories.size > 0) {
                kotlinx.coroutines.delay(10)
                updatedCategories = viewModel.categories.first()
            }
            assertEquals(0, updatedCategories.size)
        }
}

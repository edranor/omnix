package org.edranor.timbrix.feature.referencedata.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
import kotlin.test.assertNull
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
        try {
            Dispatchers.setMain(testDispatcher)
        } catch (e: IllegalStateException) {
            // Ignore if already set by another test
        }

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        categoriesRepository = CategoriesRepository(database, testDispatcher)
        publishersRepository = PublishersRepository(database, testDispatcher)
        val referenceItemsRepository = org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
        viewModel = CategoriesViewModel(categoriesRepository, publishersRepository, referenceItemsRepository, testDispatcher)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        try {
            Dispatchers.resetMain()
        } catch (e: IllegalStateException) {
            // Ignore
        }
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
            viewModel.saveCategory("stamps", "Stamps", "[]", null)

            viewModel.isAddingCategory.first { !it }

            val categories = viewModel.categories.first { it.isNotEmpty() }
            assertEquals(1, categories.size)
            assertEquals("Stamps", categories[0].name)
        }

    @Test
    fun testAttemptDeleteCategoryAndConfirm() =
        runTest {
            viewModel.setAddingCategory(true)
            viewModel.saveCategory("stamps", "Stamps", "[]", null)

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

    @Test
    fun testSetEditingCategory() =
        runTest {
            assertNull(viewModel.editingCategory.value)
            val category = org.edranor.timbrix.feature.referencedata.domain.CategoryModel("id", "code", "Name", "[]", null)
            viewModel.setEditingCategory(category)
            assertEquals(category, viewModel.editingCategory.value)
        }

    @Test
    fun testCancelDeleteCategory() =
        runTest {
            viewModel.setAddingCategory(true)
            viewModel.saveCategory("to-delete", "To Delete", "[]", null)

            val categories = viewModel.categories.first { it.isNotEmpty() }
            val category = categories[0]

            viewModel.attemptDeleteCategory(category)

            // Wait for background coroutine to finish
            viewModel.deletingCategory.first { it == category }

            viewModel.cancelDeleteCategory()
            viewModel.deletingCategory.first { it == null }
        }

    @Test
    fun testClearError() =
        runTest {
            assertNull(viewModel.appError.value)
            viewModel.clearError()
            assertNull(viewModel.appError.value)
        }

    @Test
    fun testInferSchemaForCategory() =
        runTest {
            val currentSchema = "[]"
            val inferred = viewModel.inferSchemaForCategory("cat1", currentSchema)
            assertEquals("[]", inferred)
        }

    @Test
    fun testTriggerReapplySchema() =
        runTest {
            viewModel.setAddingCategory(true)
            viewModel.saveCategory("schema-category", "Schema Category", "[]", null)

            val categoryId = viewModel.categories.first { it.isNotEmpty() }[0].id
            viewModel.triggerReapplySchema(categoryId)
            // Hardcoded delay to let the viewModelScope.launch(Dispatchers.Default) complete before we close DB
            kotlinx.coroutines.delay(100)
        }
}

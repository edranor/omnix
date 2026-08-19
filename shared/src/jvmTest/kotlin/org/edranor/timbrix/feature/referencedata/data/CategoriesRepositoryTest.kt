package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: CategoriesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = CategoriesRepository(database, testDispatcher)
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
            assertEquals("stamps", categories[0].id)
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

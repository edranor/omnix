package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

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
            repository.addCategory("Stamps", "{}", "{}", null)

            val categories = repository.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("Stamps", categories[0].name)
            val defaultUiSchema =
                """{"default_table_columns":["fix_country","fix_catalog","fix_issued",""" +
                    """"fix_title","fix_variant","fix_face_value","fix_denomination","fix_source_ref"]}"""
            assertEquals(defaultUiSchema, categories[0].uiSchema)
        }

    @Test
    fun testEnsureCategoryExists() =
        runTest {
            repository.ensureCategoryExists("stamps", "Stamps", null)
            val categories = repository.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("stamps", categories[0].id)
            assertEquals("Stamps", categories[0].name)
            val defaultUiSchema =
                """{"default_table_columns":["fix_country","fix_catalog","fix_issued",""" +
                    """"fix_title","fix_variant","fix_face_value","fix_denomination","fix_source_ref"]}"""
            assertEquals(defaultUiSchema, categories[0].uiSchema)
        }

    @Test
    fun testUpdateCategory() =
        runTest {
            repository.addCategory("Stamps", "{}", "{}", null)
            val categoryId = repository.getAllCategories().first()[0].id

            repository.updateCategory(categoryId, "Coins", "{}", "{}", null)

            val updated = repository.getAllCategories().first()
            assertEquals(1, updated.size)
            assertEquals("Coins", updated[0].name)
        }

    @Test
    fun testDeleteCategory() =
        runTest {
            repository.addCategory("Stamps", "{}", "{}", null)
            val categoryId = repository.getAllCategories().first()[0].id

            repository.deleteCategory(categoryId)

            val categories = repository.getAllCategories().first()
            assertEquals(0, categories.size)
        }
}

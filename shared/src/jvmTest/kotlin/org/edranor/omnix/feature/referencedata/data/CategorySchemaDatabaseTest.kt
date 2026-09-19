@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CategorySchemaDatabaseTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: CategoriesRepository
    private lateinit var dbSettingsRepo: DatabaseSettingsRepository

    @BeforeTest
    fun setup() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        dbSettingsRepo = DatabaseSettingsRepository(database, dispatcher)
        repository =
            CategoriesRepository(
                database = database,
                categoryGradingDefaultsManager = CategoryGradingDefaultsManager(null),
                databaseSettingsRepository = dbSettingsRepo,
                dispatcher = dispatcher,
            )
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testUpdateCategorySchemaDatabasePersistence() =
        runTest {
            repository.addCategory("coins", "Coins", "[]", null)
            val category = repository.getAllCategories().first().first { it.code == "coins" }

            val newSchema =
                listOf(
                    FieldDefinition(name = "Mint Mark", label = "Mint", type = FieldDataType.TEXT),
                    FieldDefinition(name = "Diameter", label = "Diameter (mm)", type = FieldDataType.NUMBER),
                )

            repository.updateCategorySchema(category.id, category.code, category.name, newSchema, null)

            val retrieved = repository.getCategoryById(category.id)
            assertNotNull(retrieved)
            assertTrue(retrieved.schemaDefinition.contains("Mint Mark"))
            assertTrue(retrieved.schemaDefinition.contains("Diameter (mm)"))
        }

    @Test
    fun testEnsureCategoryExistsFallbackFactorySchema() =
        runTest {
            val id = repository.ensureCategoryExists("stamps", "Stamps", null)
            val category = repository.getCategoryById(id)
            assertNotNull(category)
            assertTrue(category.schemaDefinition.contains("Themes"))
        }

    @Test
    fun testEnsureCategoryExistsFallbackGenericSchema() =
        runTest {
            val id = repository.ensureCategoryExists("rocks", "Rocks & Minerals", null)
            val category = repository.getCategoryById(id)
            assertNotNull(category)
            assertTrue(category.schemaDefinition.contains("Country") || category.schemaDefinition.contains("Title"))
        }

    @Test
    fun testCategorySchemaRetrievalViaFlow() =
        runTest {
            repository.addCategory("books", "Books", "[{\"name\":\"ISBN\"}]", null)
            val list = repository.getAllCategories().first()
            val bookCat = list.find { it.code == "books" }
            assertNotNull(bookCat)
            assertEquals("[{\"name\":\"ISBN\"}]", bookCat.schemaDefinition)
        }

    @Test
    fun testCategorySummaryViaRepository() =
        runTest {
            repository.addCategory("coins", "Coins", "[]", null)
            val coinCat = repository.getAllCategories().first().first { it.code == "coins" }

            val initialSummaries = repository.getAllCategorySummaries().first()
            val initialCoinSummary = initialSummaries.find { it.id == coinCat.id }
            assertNotNull(initialCoinSummary)
            assertEquals(0L, initialCoinSummary.totalReferenceItems)
            assertEquals(0L, initialCoinSummary.totalInventoryItems)
            assertEquals(0L, initialCoinSummary.ownedCount)
            assertEquals(0L, initialCoinSummary.wantedCount)

            // Insert reference item and inventory items
            val queries = database.collectiblesQueries
            queries.insertReferenceItem(
                id = "coin_ref_1",
                data_source_id = null,
                data_source_item_id = null,
                category_id = coinCat.id,
                country_id = null,
                title = "Silver Dollar",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            queries.insertInventoryItem("coin_inv_1", "coin_ref_1", null, "OWNED", 50.0, "2024-01-01", "{}", null, null, null, null, null)

            val updatedSummary = repository.getCategorySummaryById(coinCat.id).first()
            assertNotNull(updatedSummary)
            assertEquals(1L, updatedSummary.totalReferenceItems)
            assertEquals(1L, updatedSummary.totalInventoryItems)
            assertEquals(1L, updatedSummary.ownedCount)
            assertEquals(0L, updatedSummary.wantedCount)
        }
}

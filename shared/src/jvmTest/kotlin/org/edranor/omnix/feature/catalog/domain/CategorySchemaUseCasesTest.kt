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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.usecase.CategorySchemaUseCases
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategorySchemaUseCasesTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var coreSchemaManager: CoreSchemaManager
    private lateinit var useCases: CategorySchemaUseCases

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        val settings = SettingsRepository(com.russhwolf.settings.MapSettings())
        val dbSettings = DatabaseSettingsRepository(database, testDispatcher)
        coreSchemaManager = CoreSchemaManager(dbSettings, settings)

        useCases = CategorySchemaUseCases(categoriesRepository, coreSchemaManager, referenceItemsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testGetCategorySchema_emptyOrNull() {
        val schemaNull = useCases.getCategorySchema(null)
        assertTrue(schemaNull.isEmpty())

        val schemaNotFound = useCases.getCategorySchema("non_existent")
        assertTrue(schemaNotFound.isEmpty())
    }

    @Test
    fun testUpdateAndGetCategorySchema() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", "[]", "[]", null)

            val newFields =
                listOf(
                    FieldDefinition(name = "CustomField", label = "Custom Field", type = FieldDataType.TEXT),
                )
            useCases.updateCategorySchema("cat1", newFields)

            val loadedSchema = useCases.getCategorySchema("cat1")
            assertTrue(loadedSchema.any { it.name == "CustomField" })
        }

    @Test
    fun testSaveCategorySchemaAsBlueprint() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat2", "C2", "Cat 2", "[]", "[]", null)

            var callbackCalled = false
            val newFields =
                listOf(
                    FieldDefinition(name = "BlueprintField", label = "Blueprint Field", type = FieldDataType.TEXT),
                )
            useCases.saveCategorySchemaAsBlueprint("cat2", newFields) {
                callbackCalled = true
            }

            assertTrue(callbackCalled)
            val loadedSchema = useCases.getCategorySchema("cat2")
            assertTrue(loadedSchema.any { it.name == "BlueprintField" })
        }

    @Test
    fun testGetOrphanKeys() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat3", "C3", "Cat 3", "[]", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat3"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = mapOf("UnusedDetail" to "Value1", "title" to "Item 1"),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val orphans = useCases.getOrphanKeys("cat3")
            assertTrue(orphans.contains("UnusedDetail"))
        }

    @Test
    fun testGetInventorySchema_emptyOrNull() {
        val schemaNull = useCases.getInventorySchema(null)
        assertTrue(schemaNull.isEmpty())

        val schemaNotFound = useCases.getInventorySchema("non_existent")
        assertTrue(schemaNotFound.isEmpty())
    }

    @Test
    fun testUpdateAndGetInventorySchema() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_inv1", "INV1", "Inv Cat 1", "[]", "[]", null)

            // Category starts with default inventory schema
            val initialInventorySchema = useCases.getInventorySchema("cat_inv1")
            assertTrue(initialInventorySchema.any { it.name == "Condition" })
            assertTrue(initialInventorySchema.any { it.name == "Condition Code" })
            assertTrue(initialInventorySchema.any { it.name == "Condition Name" })
            assertTrue(initialInventorySchema.any { it.name == "Location" })
            assertTrue(initialInventorySchema.any { it.name == "Quantity" })
            assertTrue(initialInventorySchema.any { it.name == "Inventory Status" })
            assertTrue(initialInventorySchema.any { it.name == "Purchase Price" })
            assertTrue(initialInventorySchema.any { it.name == "Acquisition Date" })
            assertTrue(initialInventorySchema.any { it.name == "Notes" })

            val customField = FieldDefinition(name = "Centering", label = "Centering", type = FieldDataType.TEXT)
            val updatedList = initialInventorySchema + customField
            useCases.updateInventorySchema("cat_inv1", updatedList)

            val loadedSchema = useCases.getInventorySchema("cat_inv1")
            assertTrue(loadedSchema.any { it.name == "Centering" })
            assertTrue(loadedSchema.any { it.name == "Condition" })
            assertTrue(loadedSchema.any { it.name == "Condition Code" })
            assertTrue(loadedSchema.any { it.name == "Condition Name" })
        }

    @Test
    fun testSaveInventorySchemaAsBlueprint() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_inv2", "INV2", "Inv Cat 2", "[]", "[]", null)

            var callbackCalled = false
            val customField = FieldDefinition(name = "Strike", label = "Strike Quality", type = FieldDataType.TEXT)
            useCases.saveInventorySchemaAsBlueprint("cat_inv2", listOf(customField)) {
                callbackCalled = true
            }

            assertTrue(callbackCalled)
            val loadedSchema = useCases.getInventorySchema("cat_inv2")
            assertTrue(loadedSchema.any { it.name == "Strike" })
        }

    @Test
    fun testGetSuggestedInventoryFields() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamp", "STAMPS", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_coin", "COINS", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_other", "BOOKS", "Books", "[]", "[]", null)

            val stampSuggestions = useCases.getSuggestedInventoryFields("cat_stamp")
            assertTrue(stampSuggestions.contains("Gum"))
            assertTrue(stampSuggestions.contains("Centering"))

            val coinSuggestions = useCases.getSuggestedInventoryFields("cat_coin")
            assertTrue(coinSuggestions.contains("Strike"))
            assertTrue(coinSuggestions.contains("Luster"))

            val otherSuggestions = useCases.getSuggestedInventoryFields("cat_other")
            assertTrue(otherSuggestions.contains("Certification Number"))
        }

    @Test
    fun testNormalizeInventorySchema_preservesCustomLabelMatchingName() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_inv_custom", "INV", "Inv Custom", "[]", "[]", null)

            // User customized label for "Inventory Status" to be "Inventory Status" (instead of default "Status")
            val customField =
                FieldDefinition(
                    name = "Inventory Status",
                    label = "Inventory Status",
                    type = FieldDataType.TEXT,
                    core_mapping = "inventory_status",
                )
            useCases.updateInventorySchema("cat_inv_custom", listOf(customField))

            val loadedSchema = useCases.getInventorySchema("cat_inv_custom")
            val statusField = loadedSchema.find { it.name == "Inventory Status" }
            assertTrue(statusField != null)
            kotlin.test.assertEquals("Inventory Status", statusField.label)
        }

    @Test
    fun testUpdateCategory_preservesExistingCatalogSchemaWhenNull() =
        runTest(testDispatcher) {
            val catSchema = """[{"name":"Perforation","type":"text"}]"""
            database.collectiblesQueries.insertCategory("cat_preserve", "PRE", "Preserve", catSchema, "[]", null)

            // Update category with schemaDefinition = null, only changing name
            categoriesRepository.updateCategory(
                id = "cat_preserve",
                code = "PRE",
                name = "Preserve Renamed",
                schemaDefinition = null,
                defaultCatalogId = null,
            )

            val cat = categoriesRepository.getCategoryById("cat_preserve")
            assertTrue(cat != null)
            kotlin.test.assertEquals("Preserve Renamed", cat.name)
            kotlin.test.assertEquals(catSchema, cat.schemaDefinition)
        }
}

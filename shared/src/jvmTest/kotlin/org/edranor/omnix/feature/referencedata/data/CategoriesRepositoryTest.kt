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
import org.edranor.omnix.feature.referencedata.domain.toSummaryModel
import org.junit.Before
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: CategoriesRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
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
    fun testAddAndUpdateCategoryWithDisplayName() =
        runTest {
            repository.addCategory("stamps", "Stamps", "[]", null, "Postage Stamps")
            val categories = repository.getAllCategories().first()
            assertEquals(1, categories.size)
            assertEquals("Postage Stamps", categories[0].displayName)

            repository.updateCategory(categories[0].id, "stamps", "Stamps", "[]", null, "[]", "Historic Stamps")
            val updated = repository.getAllCategories().first()
            assertEquals("Historic Stamps", updated[0].displayName)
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

    @Test
    fun testGetAllCategorySummaries() =
        runTest {
            repository.addCategory("stamps", "Stamps", "[]", null)
            val stampCat = repository.getAllCategories().first()[0]

            val queries = database.collectiblesQueries
            queries.insertReferenceItem(
                id = "ref_1",
                data_source_id = null,
                data_source_item_id = null,
                category_id = stampCat.id,
                country_id = null,
                title = "Penny Black",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            queries.insertInventoryItem("inv_1", "ref_1", null, "OWNED", 100.0, "2024-01-01", "{}", null, null, null, null, null)
            queries.insertInventoryItem("inv_2", "ref_1", null, "WANTED", 0.0, "2024-01-02", "{}", null, null, null, null, null)

            val summaries = repository.getAllCategorySummaries().first()
            assertEquals(1, summaries.size)
            val summary = summaries[0]
            assertEquals(stampCat.id, summary.id)
            assertEquals("stamps", summary.code)
            assertEquals("Stamps", summary.name)
            assertEquals(1L, summary.totalReferenceItems)
            assertEquals(2L, summary.totalInventoryItems)
            assertEquals(1L, summary.ownedCount)
            assertEquals(1L, summary.wantedCount)

            val byId = repository.getCategorySummaryById(stampCat.id).first()
            assertNotNull(byId)
            assertEquals(stampCat.id, byId.id)
            assertEquals(1L, byId.totalReferenceItems)
            assertEquals(2L, byId.totalInventoryItems)
            assertEquals(1L, byId.ownedCount)
            assertEquals(1L, byId.wantedCount)

            val byCode = repository.getCategorySummaryByCode("stamps").first()
            assertNotNull(byCode)
            assertEquals("stamps", byCode.code)
            assertEquals(1L, byCode.totalReferenceItems)
            assertEquals(2L, byCode.totalInventoryItems)
            assertEquals(1L, byCode.ownedCount)
            assertEquals(1L, byCode.wantedCount)

            // Non-existent ID/code via Flow
            val nullFlowById = repository.getCategorySummaryById("non_existent").first()
            assertNull(nullFlowById)
            val nullFlowByCode = repository.getCategorySummaryByCode("non_existent").first()
            assertNull(nullFlowByCode)

            // Synchronous lookup helpers
            val syncById = repository.getCategorySummaryByIdSync(stampCat.id)
            assertNotNull(syncById)
            assertEquals(1L, syncById.totalReferenceItems)
            assertEquals(2L, syncById.totalInventoryItems)

            val syncByCode = repository.getCategorySummaryByCodeSync("stamps")
            assertNotNull(syncByCode)
            assertEquals(1L, syncByCode.totalReferenceItems)
            assertEquals(2L, syncByCode.totalInventoryItems)

            val nullSyncById = repository.getCategorySummaryByIdSync("non_existent")
            assertNull(nullSyncById)
            val nullSyncByCode = repository.getCategorySummaryByCodeSync("non_existent")
            assertNull(nullSyncByCode)

            // Model conversions
            val categoryModel = summary.toCategoryModel()
            assertEquals(summary.id, categoryModel.id)
            assertEquals(summary.code, categoryModel.code)
            assertEquals(summary.name, categoryModel.name)

            val summaryRoundTrip =
                categoryModel.toSummaryModel(
                    totalReferenceItems = summary.totalReferenceItems,
                    totalInventoryItems = summary.totalInventoryItems,
                    ownedCount = summary.ownedCount,
                    wantedCount = summary.wantedCount,
                )
            assertEquals(summary.id, summaryRoundTrip.id)
            assertEquals(summary.totalReferenceItems, summaryRoundTrip.totalReferenceItems)
            assertEquals(summary.totalInventoryItems, summaryRoundTrip.totalInventoryItems)
            assertEquals(summary.ownedCount, summaryRoundTrip.ownedCount)
            assertEquals(summary.wantedCount, summaryRoundTrip.wantedCount)
        }

    @Test
    fun testCategoryLookupByCodeNameOrDisplayName() =
        runTest {
            repository.upsertCategory(
                org.edranor.omnix.feature.referencedata.domain.CategoryModel(
                    id = "cat_stamps_custom",
                    code = "stamps",
                    name = "Stamps",
                    displayName = "Postage Stamps",
                    schemaDefinition = "[]",
                    inventorySchemaDefinition = "[]",
                    defaultCatalogId = null,
                ),
            )

            val byName = repository.getCategoryByName("Stamps")
            assertNotNull(byName)
            assertEquals("cat_stamps_custom", byName.id)

            val byDisplayName = repository.getCategoryByName("Postage Stamps")
            assertNotNull(byDisplayName)
            assertEquals("cat_stamps_custom", byDisplayName.id)

            val byCode = repository.getCategoryByCodeOrName("stamps")
            assertNotNull(byCode)
            assertEquals("cat_stamps_custom", byCode.id)

            val byCaseInsensitive = repository.getCategoryByCodeOrName("STAMPS")
            assertNotNull(byCaseInsensitive)
            assertEquals("cat_stamps_custom", byCaseInsensitive.id)

            val byDisplayNameQuery = repository.getCategoryByCodeOrName("Postage Stamps")
            assertNotNull(byDisplayNameQuery)
            assertEquals("cat_stamps_custom", byDisplayNameQuery.id)
        }

    @Test
    fun testEnsureCategoryExistsMatchesByNameWhenCodeDiffers() =
        runTest {
            // User created category with custom code "STP" and name "Stamps"
            repository.addCategory("STP", "Stamps", "[]", null)
            val initialCategories = repository.getAllCategories().first()
            assertEquals(1, initialCategories.size)
            val existingId = initialCategories[0].id

            // Importer attempts to resolve category with Colnect standard code "stamps" and name "Stamps"
            val resolvedId = repository.ensureCategoryExists("stamps", "Stamps", null)
            assertEquals(existingId, resolvedId, "Must return existing category ID matching on name")

            // Ensure no duplicate category was inserted
            val afterCategories = repository.getAllCategories().first()
            assertEquals(1, afterCategories.size)
        }

    @Test
    fun testDuplicateCategoryNameOrCodeRejectedByConstraints() =
        runTest {
            driver.execute(
                null,
                "INSERT INTO category_schema (id, code, name, schema_definition) VALUES ('cat_1', 'coins', 'Coins', '[]')",
                0,
            )

            // Attempting to insert duplicate code directly should fail
            kotlin.test.assertFails {
                driver.execute(
                    null,
                    "INSERT INTO category_schema (id, code, name, schema_definition) VALUES ('cat_2', 'coins', 'Different Coins', '[]')",
                    0,
                )
            }

            // Attempting to insert duplicate name directly should fail
            kotlin.test.assertFails {
                driver.execute(
                    null,
                    "INSERT INTO category_schema (id, code, name, schema_definition) VALUES ('cat_3', 'other_coins', 'Coins', '[]')",
                    0,
                )
            }

            // Attempting to insert blank/empty name or code should fail CHECK constraint
            kotlin.test.assertFails {
                driver.execute(
                    null,
                    "INSERT INTO category_schema (id, code, name, schema_definition) VALUES ('cat_4', ' ', 'Valid Name', '[]')",
                    0,
                )
            }
            kotlin.test.assertFails {
                driver.execute(
                    null,
                    "INSERT INTO category_schema (id, code, name, schema_definition) VALUES ('cat_5', 'valid_code', '   ', '[]')",
                    0,
                )
            }
        }
}

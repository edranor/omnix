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
import org.edranor.omnix.feature.catalog.domain.usecase.ItemDetailsAutocompleteUseCase
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailsAutocompleteUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var coreSchemaManager: CoreSchemaManager
    private lateinit var useCase: ItemDetailsAutocompleteUseCase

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

        useCase = ItemDetailsAutocompleteUseCase(referenceItemsRepository, categoriesRepository, coreSchemaManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testEnrichItem_nullItem() =
        runTest(testDispatcher) {
            val result = useCase.enrichItem(null)
            assertTrue(result.validationRules.isEmpty())
            assertTrue(result.autocompleteValues.containsKey("Country"))
            assertTrue(result.autocompleteValues.containsKey("Publisher"))
        }

    @Test
    fun testEnrichItem_withSchemaAndTags() =
        runTest(testDispatcher) {
            val schemaJson =
                """
                [
                    {"name": "Color", "type": "TEXT", "autocomplete": true},
                    {"name": "Themes", "type": "TAGS"}
                ]
                """.trimIndent()
            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", schemaJson, "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null,
                    details = mapOf("Color" to "Blue", "Themes" to "Fauna, Flora | Birds"),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val result = useCase.enrichItem(item)
            assertEquals(2, result.validationRules.size)
            val colorVals = result.autocompleteValues["Color"]
            assertTrue(colorVals != null && colorVals.contains("Blue"))

            val themesVals = result.autocompleteValues["Themes"]
            assertTrue(themesVals != null)
            assertTrue(themesVals.contains("Fauna"))
            assertTrue(themesVals.contains("Flora"))
            assertTrue(themesVals.contains("Birds"))
        }
}

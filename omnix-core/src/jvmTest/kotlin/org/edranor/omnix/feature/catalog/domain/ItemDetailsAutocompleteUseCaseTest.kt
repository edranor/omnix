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
            assertTrue(result.autocompleteValues.containsKey("Denomination"))
            assertTrue(result.autocompleteValues.containsKey("denomination"))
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
            assertEquals(CoreSchemaManager.DEFAULT_SCHEMA.count { !it.ignored } + 2, result.validationRules.size)
            val colorVals = result.autocompleteValues["Color"]
            assertTrue(colorVals != null && colorVals.contains("Blue"))

            val themesVals = result.autocompleteValues["Themes"]
            assertTrue(themesVals != null)
            assertTrue(themesVals.contains("Fauna"))
            assertTrue(themesVals.contains("Flora"))
            assertTrue(themesVals.contains("Birds"))
        }

    @Test
    fun testEnrichItem_denominationsLoadedFromDatabaseTable() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCountry("c1", "Country 1", "C1", "CO1")
            database.collectiblesQueries.insertCountry("c2", "Country 2", "C2", "CO2")
            database.collectiblesQueries.insertCountryDenomination("den1", "c1", "Cent", "c", "Cent", 0, 1.0)
            database.collectiblesQueries.insertCountryDenomination("den2", "c2", "Dollar", "$", "Dollar", 1, 1.0)

            val schemaJson =
                """
                [
                    {"name": "Denomination", "type": "LIST", "select_list": "denominations"}
                ]
                """.trimIndent()
            database.collectiblesQueries.insertCategory("cat_denom", "CD", "Denom Category", schemaJson, "[]", null)

            // Item with null countryId loads all denominations from database
            val itemNoCountry =
                ReferenceItemModel(
                    id = "item_no_country",
                    categoryId = CategoryId("cat_denom"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item No Country",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null,
                    details = emptyMap(),
                )
            val resultNoCountry = useCase.enrichItem(itemNoCountry)
            val denomVals = resultNoCountry.autocompleteValues["Denomination"]
            kotlin.test.assertNotNull(denomVals)
            assertTrue(denomVals.contains("Cent"))
            assertTrue(denomVals.contains("Dollar"))

            // Item with specific countryId restricts to country denominations
            val itemWithCountry =
                itemNoCountry.copy(
                    id = "item_with_country",
                    countryId = CountryId("c1"),
                )
            val resultWithCountry = useCase.enrichItem(itemWithCountry)
            val countryDenomVals = resultWithCountry.autocompleteValues["Denomination"]
            kotlin.test.assertNotNull(countryDenomVals)
            assertTrue(countryDenomVals.contains("Cent"))
            kotlin.test.assertFalse(countryDenomVals.contains("Dollar"))
        }
}

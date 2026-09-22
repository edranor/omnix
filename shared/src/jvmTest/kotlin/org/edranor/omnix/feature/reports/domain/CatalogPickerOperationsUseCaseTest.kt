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

package org.edranor.omnix.feature.reports.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogPickerOperationsUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var useCase: CatalogPickerOperationsUseCase

    @BeforeTest
    fun setUp() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        categoriesRepository = CategoriesRepository(database, CategoryGradingDefaultsManager(null), null, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        useCase = CatalogPickerOperationsUseCase(categoriesRepository, referenceItemsRepository)

        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps", "STAMP", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "Great Britain", "GB", "UK")

            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item1",
                    catalogCode = "GB-001",
                    title = "Penny Black",
                    countryId = CountryId("co1"),
                    countryName = "Great Britain",
                    issueYear = 1840,
                    categoryId = CategoryId("cat_stamps"),
                ),
            )
        }
    }

    @Test
    fun testSearchItems_returnsMatchingItems() =
        runTest(testDispatcher) {
            val results = useCase.searchItems("Penny")
            assertEquals(1, results.size)
            assertEquals("Penny Black", results.first().title)
        }

    @Test
    fun testGetMatchCount_returnsCount() =
        runTest(testDispatcher) {
            val count = useCase.getMatchCount("Penny")
            assertEquals(1L, count)

            val noMatch = useCase.getMatchCount("NonExistent")
            assertEquals(0L, noMatch)
        }

    @Test
    fun testGetFieldSuggestions_returnsSuggestions() =
        runTest(testDispatcher) {
            val suggestions = useCase.getFieldSuggestions("country", "Great")
            assertNotNull(suggestions)
        }
}

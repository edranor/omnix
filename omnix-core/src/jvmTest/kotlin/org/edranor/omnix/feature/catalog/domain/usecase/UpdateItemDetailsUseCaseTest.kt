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

package org.edranor.omnix.feature.catalog.domain.usecase

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateItemDetailsUseCaseTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
    private lateinit var useCase: UpdateItemDetailsUseCase

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        useCase = UpdateItemDetailsUseCase(repository)
    }

    @Test
    fun testUpdateItemDetailsPreservesCountryIdEvenIfCountryDetailsProvided() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_1", "CAT", "Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "United Kingdom", "GB", "Great Britain")
            database.collectiblesQueries.insertCountry("co_fr", "France", "FR", "France")

            val initialItem =
                ReferenceItemModel(
                    id = "item_1",
                    categoryId = CategoryId("cat_1"),
                    countryId = CountryId("co_gb"),
                    countryName = "United Kingdom",
                    countryShortName = "Great Britain",
                    title = "King George VI",
                    issueYear = 1942L,
                    faceValue = "2'6",
                    details = emptyMap(),
                )
            repository.insertReferenceItem(initialItem)

            val updated =
                useCase.updateItemDetails(
                    currentItem = initialItem,
                    validationRules = emptyList(),
                    title = "King George VI - Updated",
                    issueDate = "1942-05-01",
                    faceValue = "2'6",
                    denominationText = null,
                    updatedDetailsMap =
                        mapOf(
                            "Country" to "France",
                            "Color" to "Green",
                        ),
                )

            assertNotNull(updated)
            assertEquals("King George VI - Updated", updated.title)
            // Country ID must be preserved strictly from currentItem and never mutated to France!
            assertEquals(CountryId("co_gb"), updated.countryId)
            assertEquals("Green", updated.details["Color"])
        }

    @Test
    fun testUpdateItemDetailsUpdatesSectionId() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_1", "CAT", "Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "United Kingdom", "GB", "Great Britain")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_1",
                category_id = "cat_1",
                country_id = "co_gb",
                parent_section_id = null,
                name = "Definitives",
                display_name = "King George VI Definitives",
                code = "DEF",
                start_year = 1937L,
                end_year = 1952L,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1L,
                section_type = "TEMPORAL",
                description = "General issue definitives",
                country_group_id = null,
                applies_to_all_countries = 0L,
            )

            val initialItem =
                ReferenceItemModel(
                    id = "item_section_test",
                    categoryId = CategoryId("cat_1"),
                    countryId = CountryId("co_gb"),
                    title = "2d Pale Orange",
                    sectionId = null,
                )
            repository.insertReferenceItem(initialItem)

            val updated =
                useCase.updateItemDetails(
                    currentItem = initialItem,
                    validationRules = emptyList(),
                    title = "2d Pale Orange - Updated",
                    issueDate = "1938-05-10",
                    faceValue = "2d",
                    denominationText = null,
                    updatedDetailsMap = emptyMap(),
                    sectionId = "sec_1",
                    updateSection = true,
                )

            assertNotNull(updated)
            assertEquals("sec_1", updated.sectionId)
            assertEquals("Definitives", updated.sectionName)
            assertEquals("King George VI Definitives", updated.sectionDisplayName)
        }

    @Test
    fun testUpdateItemDetailsSetsCountryWhenCountryIdIsNull() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_1", "CAT", "Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "United Kingdom", "GB", "Great Britain")

            val initialItem =
                ReferenceItemModel(
                    id = "item_no_country",
                    categoryId = CategoryId("cat_1"),
                    countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Unassigned Coin",
                    issueYear = 1942L,
                    faceValue = "1",
                    details = emptyMap(),
                )
            repository.insertReferenceItem(initialItem)

            val updated =
                useCase.updateItemDetails(
                    currentItem = initialItem,
                    validationRules = emptyList(),
                    title = "Unassigned Coin",
                    issueDate = "1942",
                    faceValue = "1",
                    denominationText = "Penny",
                    updatedDetailsMap =
                        mapOf(
                            "Country" to "Great Britain",
                            "Color" to "Bronze",
                        ),
                )

            assertNotNull(updated)
            assertEquals(CountryId("co_gb"), updated.countryId)
            assertEquals("United Kingdom", updated.countryName)
            assertEquals("Great Britain", updated.displayCountry)
            assertEquals("Penny", updated.denominationName)
            assertEquals("Bronze", updated.details["Color"])
            assertEquals(null, updated.details["Country"])
        }

    @Test
    fun testUpdateItemDetailsSetsCountryWhenCountryIsUnknownCountryPlaceholder() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_1", "CAT", "Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_unk", "Unknown Country", null, "Unknown Country")
            database.collectiblesQueries.insertCountry("co_fr", "France", "FR", "France")

            val initialItem =
                ReferenceItemModel(
                    id = "item_unknown_country",
                    categoryId = CategoryId("cat_1"),
                    countryId = CountryId("co_unk"),
                    countryName = "Unknown Country",
                    countryShortName = "Unknown Country",
                    title = "10 Centimes",
                    issueYear = 1920L,
                    faceValue = "10",
                    details = emptyMap(),
                )
            repository.insertReferenceItem(initialItem)

            val updated =
                useCase.updateItemDetails(
                    currentItem = initialItem,
                    validationRules = emptyList(),
                    title = "10 Centimes",
                    issueDate = "1920",
                    faceValue = "10",
                    denominationText = null,
                    updatedDetailsMap =
                        mapOf(
                            "Country" to "France",
                        ),
                )

            assertNotNull(updated)
            assertEquals(CountryId("co_fr"), updated.countryId)
            assertEquals("France", updated.countryName)
            assertEquals(null, updated.details["Country"])
        }
}

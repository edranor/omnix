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

package org.edranor.omnix.feature.catalog.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CollectibleSetRepositoryImpl
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddToSetViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var setRepository: CollectibleSetRepositoryImpl
    private lateinit var viewModel: AddToSetViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        database.collectiblesQueries.insertCategory("cat-stamps", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat-coins", "coins", "Coins", "[]", "[]", null)
        setRepository = CollectibleSetRepositoryImpl(database, testDispatcher)
        viewModel = AddToSetViewModel(setRepository)
    }

    private fun insertTestItem(
        id: String,
        categoryId: String = "cat-stamps",
    ) {
        database.collectiblesQueries.insertReferenceItem(
            id = id,
            category_id = categoryId,
            country_id = null,
            title = "Test Item $id",
            issue_year = 1952,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadSetsForCategory() =
        runTest {
            val set1 =
                CollectibleSetModel(
                    id = "set-cat-1",
                    categoryId = "cat-stamps",
                    name = "King George VI Definitives",
                    description = "Definitives",
                )
            val set2 =
                CollectibleSetModel(
                    id = "set-cat-2",
                    categoryId = "cat-coins",
                    name = "Silver Sovereigns",
                )
            setRepository.saveSet(set1)
            setRepository.saveSet(set2)

            viewModel.loadSets("cat-stamps")

            val state = viewModel.state.value
            assertEquals(1, state.availableSets.size)
            assertEquals("set-cat-1", state.availableSets.first().id)
            assertEquals("set-cat-1", state.selectedSetId)
            assertFalse(state.isCreatingNewSet)
        }

    @Test
    fun testAddSingleItemToExistingSet() =
        runTest {
            insertTestItem("item-101")
            val set =
                CollectibleSetModel(
                    id = "set-1",
                    categoryId = "cat-stamps",
                    name = "1943 Definitives",
                )
            setRepository.saveSet(set)
            viewModel.loadSets("cat-stamps")

            var successSetName: String? = null
            viewModel.addItemsToSet(
                itemIds = listOf("item-101"),
                categoryId = "cat-stamps",
                onSuccess = { successSetName = it },
                onError = {},
            )

            assertEquals("1943 Definitives", successSetName)
            val memberItems = setRepository.getSetItems("set-1").first()
            assertEquals(1, memberItems.size)
            assertEquals("item-101", memberItems.first().referenceItemId)
        }

    @Test
    fun testAddMultipleItemsToExistingSet() =
        runTest {
            insertTestItem("item-1")
            insertTestItem("item-2")
            insertTestItem("item-3")
            val set =
                CollectibleSetModel(
                    id = "set-bulk",
                    categoryId = "cat-stamps",
                    name = "Bulk Target Set",
                )
            setRepository.saveSet(set)
            viewModel.loadSets("cat-stamps")

            var successSetName: String? = null
            viewModel.addItemsToSet(
                itemIds = listOf("item-1", "item-2", "item-3"),
                categoryId = "cat-stamps",
                onSuccess = { successSetName = it },
                onError = {},
            )

            assertEquals("Bulk Target Set", successSetName)
            val memberItems = setRepository.getSetItems("set-bulk").first()
            assertEquals(3, memberItems.size)
            val ids = memberItems.map { it.referenceItemId }
            assertTrue(ids.containsAll(listOf("item-1", "item-2", "item-3")))
        }

    @Test
    fun testCreateNewSetAndAddItems() =
        runTest {
            insertTestItem("item-alpha")
            insertTestItem("item-beta")
            viewModel.loadSets("cat-stamps")
            viewModel.setCreatingNewSet(true)
            viewModel.setNewSetName("New Created Set")
            viewModel.setNewSetSeries("Definitives")
            viewModel.setNewSetExpectedCount("12")

            var successSetName: String? = null
            viewModel.addItemsToSet(
                itemIds = listOf("item-alpha", "item-beta"),
                categoryId = "cat-stamps",
                onSuccess = { successSetName = it },
                onError = {},
            )

            assertEquals("New Created Set", successSetName)

            val sets = setRepository.getSetsByCategory("cat-stamps").first()
            val created = sets.find { it.name == "New Created Set" }
            assertNotNull(created)
            assertEquals("Definitives", created.description)
            assertEquals(12L, created.expectedItemsCount)

            val memberItems = setRepository.getSetItems(created.id).first()
            assertEquals(2, memberItems.size)
            val ids = memberItems.map { it.referenceItemId }
            assertTrue(ids.containsAll(listOf("item-alpha", "item-beta")))
        }

    @Test
    fun testEmptySetNameValidation() =
        runTest {
            viewModel.setCreatingNewSet(true)
            viewModel.setNewSetName("   ")

            var errorMessage: String? = null
            viewModel.addItemsToSet(
                itemIds = listOf("item-1"),
                categoryId = "cat-stamps",
                onSuccess = {},
                onError = { errorMessage = it },
            )

            assertEquals("Set name cannot be empty", errorMessage)
            assertEquals("Set name cannot be empty", viewModel.state.value.errorMessage)
        }

    @Test
    fun testEmptyItemsValidation() =
        runTest {
            var errorMessage: String? = null
            viewModel.addItemsToSet(
                itemIds = emptyList(),
                categoryId = "cat-stamps",
                onSuccess = {},
                onError = { errorMessage = it },
            )

            assertEquals("No items selected to add to set", errorMessage)
        }

    @Test
    fun testReplaceExistingSetItems() =
        runTest {
            insertTestItem("item-1")
            insertTestItem("item-2")
            insertTestItem("item-3")
            insertTestItem("item-4")
            val set =
                CollectibleSetModel(
                    id = "set-replace-target",
                    categoryId = "cat-stamps",
                    name = "KGVI Definitives",
                )
            setRepository.saveSet(set)
            setRepository.setItems("set-replace-target", listOf("item-1", "item-2"))

            viewModel.loadSets("cat-stamps", "set-replace-target")
            assertEquals("set-replace-target", viewModel.state.value.selectedSetId)

            viewModel.setReplaceExistingItems(true)
            assertTrue(viewModel.state.value.replaceExistingItems)

            var successSetName: String? = null
            viewModel.addItemsToSet(
                itemIds = listOf("item-3", "item-4"),
                categoryId = "cat-stamps",
                onSuccess = { successSetName = it },
                onError = {},
            )

            assertEquals("KGVI Definitives", successSetName)
            val memberItems = setRepository.getSetItems("set-replace-target").first()
            assertEquals(2, memberItems.size)
            val memberIds = memberItems.map { it.referenceItemId }
            assertEquals(listOf("item-3", "item-4"), memberIds)
            assertFalse(memberIds.contains("item-1"))
            assertFalse(memberIds.contains("item-2"))
        }

    @Test
    fun testLoadSetsWithInitialSetId() =
        runTest {
            val set1 = CollectibleSetModel(id = "s-1", categoryId = "cat-stamps", name = "Set 1")
            val set2 = CollectibleSetModel(id = "s-2", categoryId = "cat-stamps", name = "Set 2")
            setRepository.saveSet(set1)
            setRepository.saveSet(set2)

            viewModel.loadSets("cat-stamps", "s-2")
            assertEquals("s-2", viewModel.state.value.selectedSetId)
        }

    @Test
    fun testCreateNewSetPreservesCountryAndSectionAndUpdatesAvailableSets() =
        runTest {
            database.collectiblesQueries.insertCountry("country-gb", "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec-qe2",
                category_id = "cat-stamps",
                country_id = "country-gb",
                parent_section_id = null,
                name = "Queen Elizabeth II",
                display_name = "QEII",
                code = "QE2",
                start_year = 1952,
                end_year = 2022,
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
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )
            insertTestItem("item-qe2-1")
            insertTestItem("item-qe2-2")

            viewModel.loadSets("cat-stamps")
            viewModel.setCreatingNewSet(true)
            viewModel.setNewSetName("Wilding Castles")
            viewModel.setNewSetSeries("High Values")
            viewModel.setNewSetExpectedCount("4")

            var successSetName: String? = null
            viewModel.addItemsToSet(
                itemIds = listOf("item-qe2-1", "item-qe2-2"),
                categoryId = "cat-stamps",
                countryId = "country-gb",
                sectionId = "sec-qe2",
                onSuccess = { successSetName = it },
                onError = {},
            )

            assertEquals("Wilding Castles", successSetName)

            val sets = setRepository.getSetsByCategory("cat-stamps").first()
            val created = sets.find { it.name == "Wilding Castles" }
            assertNotNull(created)
            assertEquals("country-gb", created.countryId)
            assertEquals("sec-qe2", created.sectionId)
            assertEquals(2L, created.memberItemsCount)

            // Reactive state should immediately include the new set and reset creation form fields
            val state = viewModel.state.value
            val inAvailableSets = state.availableSets.find { it.id == created.id }
            assertNotNull(inAvailableSets)
            assertEquals("country-gb", inAvailableSets.countryId)
            assertEquals("sec-qe2", inAvailableSets.sectionId)
            assertFalse(state.isCreatingNewSet)
            assertEquals("", state.newSetName)
            assertEquals(created.id, state.selectedSetId)
        }

    @Test
    fun testCreateNewSetNormalizesBlankCountryAndSectionToNull() =
        runTest {
            insertTestItem("item-blank-scope")
            viewModel.loadSets("cat-stamps")
            viewModel.setCreatingNewSet(true)
            viewModel.setNewSetName("Global Omnibus")

            viewModel.addItemsToSet(
                itemIds = listOf("item-blank-scope"),
                categoryId = "cat-stamps",
                countryId = "",
                sectionId = "   ",
                onSuccess = {},
                onError = {},
            )

            val created = setRepository.getSetsByCategory("cat-stamps").first().find { it.name == "Global Omnibus" }
            assertNotNull(created)
            assertEquals(null, created.countryId)
            assertEquals(null, created.sectionId)
        }
}

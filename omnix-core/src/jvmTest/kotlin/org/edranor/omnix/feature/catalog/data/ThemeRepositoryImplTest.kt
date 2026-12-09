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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThemeRepositoryImplTest {
    private lateinit var database: OmnixDatabase
    private lateinit var themeRepository: ThemeRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        themeRepository = ThemeRepositoryImpl(database, testDispatcher)

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
    }

    private fun insertTestItem(
        id: String,
        title: String,
    ) {
        database.collectiblesQueries.insertReferenceItem(
            id = id,
            category_id = "cat1",
            country_id = null,
            title = title,
            issue_year = 2020,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = id,
            details = "{}",
        )
    }

    @Test
    fun testThemeCrudOperations() =
        runTest {
            val theme =
                ThemeModel(
                    id = "theme_space",
                    name = "Space",
                    description = "Astronomy and space exploration",
                )
            themeRepository.insertTheme(theme)

            val retrieved = themeRepository.getThemeById("theme_space")
            assertNotNull(retrieved)
            assertEquals("Space", retrieved.name)
            assertEquals("Astronomy and space exploration", retrieved.description)
            assertNull(retrieved.parentThemeId)

            // Update
            val updated = retrieved.copy(name = "Outer Space", description = "Cosmic exploration")
            themeRepository.updateTheme(updated)
            val retrievedUpdated = themeRepository.getThemeById("theme_space")
            assertNotNull(retrievedUpdated)
            assertEquals("Outer Space", retrievedUpdated.name)
            assertEquals("Cosmic exploration", retrievedUpdated.description)

            // Flow
            val themesList = themeRepository.getAllThemesFlow().first()
            assertEquals(1, themesList.size)
            assertEquals("Outer Space", themesList[0].name)

            // Delete
            themeRepository.deleteTheme("theme_space")
            assertNull(themeRepository.getThemeById("theme_space"))
            assertTrue(themeRepository.getAllThemes().isEmpty())
        }

    @Test
    fun testHierarchicalThemeRelations() =
        runTest {
            val parentTheme =
                ThemeModel(
                    id = "theme_transport",
                    name = "Transportation",
                )
            val childTheme =
                ThemeModel(
                    id = "theme_aviation",
                    name = "Aviation",
                    parentThemeId = "theme_transport",
                    description = "Aircraft and flight",
                )
            themeRepository.insertTheme(parentTheme)
            themeRepository.insertTheme(childTheme)

            val aviation = themeRepository.getThemeById("theme_aviation")
            assertNotNull(aviation)
            assertEquals("theme_transport", aviation.parentThemeId)

            val allThemes = themeRepository.getAllThemes()
            assertEquals(2, allThemes.size)
        }

    @Test
    fun testAddAndRemoveItemsFromTheme() =
        runTest {
            insertTestItem("item1", "Concorde Stamp")
            insertTestItem("item2", "Apollo 11 Stamp")
            insertTestItem("item3", "Spitfire Stamp")

            val aviationTheme = ThemeModel(id = "th_aviation", name = "Aviation")
            val spaceTheme = ThemeModel(id = "th_space", name = "Space")
            themeRepository.insertTheme(aviationTheme)
            themeRepository.insertTheme(spaceTheme)

            // Associate items
            themeRepository.addItemsToTheme("th_aviation", listOf("item1", "item3"))
            themeRepository.addItemsToTheme("th_space", listOf("item2"))

            val aviationItems = themeRepository.getReferenceItemsForTheme("th_aviation")
            assertEquals(2, aviationItems.size)
            assertTrue(aviationItems.any { it.id == "item1" })
            assertTrue(aviationItems.any { it.id == "item3" })

            val item1Themes = themeRepository.getThemesForReferenceItemFlow("item1").first()
            assertEquals(1, item1Themes.size)
            assertEquals("th_aviation", item1Themes[0].id)

            // Remove item from theme
            themeRepository.removeItemFromTheme("th_aviation", "item1")
            val updatedAviationItems = themeRepository.getReferenceItemsForTheme("th_aviation")
            assertEquals(1, updatedAviationItems.size)
            assertEquals("item3", updatedAviationItems[0].id)

            // Remove all themes from item
            themeRepository.removeThemesFromItem("item3")
            assertTrue(themeRepository.getReferenceItemsForTheme("th_aviation").isEmpty())
        }

    @Test
    fun testThematicInventoryMetricsAndMissingItems() =
        runTest {
            insertTestItem("item1", "Concorde")
            insertTestItem("item2", "Boeing 747")

            val aviationTheme = ThemeModel(id = "th_aviation", name = "Aviation")
            themeRepository.insertTheme(aviationTheme)
            themeRepository.addItemsToTheme("th_aviation", listOf("item1", "item2"))

            // Initially both items are missing (no inventory items)
            val missingBefore = themeRepository.getMissingReferenceItemsForTheme("th_aviation")
            assertEquals(2, missingBefore.size)

            // Add item1 to inventory as OWNED
            database.collectiblesQueries.insertInventoryItem(
                id = "inv1",
                reference_item_id = "item1",
                condition_id = null,
                status = "OWNED",
                custom_attributes = null,
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            database.collectiblesQueries.insertInventoryItemFinancial(
                inventory_item_id = "inv1",
                currency = "USD",
                purchase_price = 15.0,
                original_purchase_price = 15.0,
                original_currency = "USD",
                cost_additional = 0.0,
                current_value = 25.0,
                replacement_value = null,
                sold_price = null,
            )

            // Missing should now only be item2
            val missingAfter = themeRepository.getMissingReferenceItemsForTheme("th_aviation")
            assertEquals(1, missingAfter.size)
            assertEquals("item2", missingAfter[0].id)

            // Check metrics rollup
            val metricsMap = themeRepository.getInventoryCountsByTheme()
            val aviationMetrics = metricsMap["th_aviation"]
            assertNotNull(aviationMetrics)
            assertEquals(2L, aviationMetrics.totalCatalogItems)
            assertEquals(1L, aviationMetrics.ownedDistinctItems)
            assertEquals(1L, aviationMetrics.ownedCopyCount)
            assertEquals(25.0, aviationMetrics.totalOwnedValue)
            assertEquals(15.0, aviationMetrics.totalCost)
            assertEquals(0.5, aviationMetrics.completionRate)
        }

    @Test
    fun testDeepHierarchicalThemeQueriesAndRollup() =
        runTest {
            // Level 1: Transportation -> Level 2: Aviation -> Level 3: Biplanes
            val transport = ThemeModel(id = "th_transport", name = "Transportation")
            val aviation = ThemeModel(id = "th_aviation", name = "Aviation", parentThemeId = "th_transport")
            val biplanes = ThemeModel(id = "th_biplanes", name = "Biplanes", parentThemeId = "th_aviation")
            themeRepository.insertTheme(transport)
            themeRepository.insertTheme(aviation)
            themeRepository.insertTheme(biplanes)

            insertTestItem("item_sopwith", "Sopwith Camel")
            insertTestItem("item_spitfire", "Spitfire")
            insertTestItem("item_train", "Steam Train")

            themeRepository.addItemsToTheme("th_biplanes", listOf("item_sopwith"))
            themeRepository.addItemsToTheme("th_aviation", listOf("item_spitfire"))
            themeRepository.addItemsToTheme("th_transport", listOf("item_train"))

            // Querying biplanes -> only sopwith
            val biplaneItems = themeRepository.getReferenceItemsForTheme("th_biplanes")
            assertEquals(1, biplaneItems.size)
            assertEquals("item_sopwith", biplaneItems[0].id)

            // Querying aviation -> spitfire AND sopwith
            val aviationItems = themeRepository.getReferenceItemsForTheme("th_aviation")
            assertEquals(2, aviationItems.size)
            assertTrue(aviationItems.any { it.id == "item_sopwith" })
            assertTrue(aviationItems.any { it.id == "item_spitfire" })

            // Querying transport (root) -> all 3 items across all 3 levels
            val transportItems = themeRepository.getReferenceItemsForTheme("th_transport")
            assertEquals(3, transportItems.size)
            assertTrue(transportItems.any { it.id == "item_sopwith" })
            assertTrue(transportItems.any { it.id == "item_spitfire" })
            assertTrue(transportItems.any { it.id == "item_train" })

            // Inventory: Own sopwith ($40), want spitfire
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_sopwith",
                reference_item_id = "item_sopwith",
                condition_id = null,
                status = "OWNED",
                custom_attributes = null,
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            database.collectiblesQueries.insertInventoryItemFinancial(
                inventory_item_id = "inv_sopwith",
                currency = "USD",
                purchase_price = 20.0,
                original_purchase_price = 20.0,
                original_currency = "USD",
                cost_additional = 0.0,
                current_value = 40.0,
                replacement_value = null,
                sold_price = null,
            )
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_spitfire",
                reference_item_id = "item_spitfire",
                condition_id = null,
                status = "WANTED",
                custom_attributes = null,
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            val counts = themeRepository.getInventoryCountsByTheme()
            val transportMetrics = counts["th_transport"]
            assertNotNull(transportMetrics)
            assertEquals(3L, transportMetrics.totalCatalogItems)
            assertEquals(1L, transportMetrics.ownedDistinctItems)
            assertEquals(1L, transportMetrics.ownedCopyCount)
            assertEquals(1L, transportMetrics.wantedCopyCount)
            assertEquals(40.0, transportMetrics.totalOwnedValue)
            assertEquals(20.0, transportMetrics.totalCost)
        }

    @Test
    fun testDeleteThemeRemovesJunctionRecords() =
        runTest {
            insertTestItem("item1", "Concorde Stamp")
            val theme = ThemeModel(id = "th_temp", name = "Temp")
            themeRepository.insertTheme(theme)
            themeRepository.addItemsToTheme("th_temp", listOf("item1"))

            assertEquals(1, themeRepository.getReferenceItemsForTheme("th_temp").size)

            themeRepository.deleteTheme("th_temp")

            assertNull(themeRepository.getThemeById("th_temp"))
            assertEquals(0, themeRepository.getReferenceItemsForTheme("th_temp").size)
            assertTrue(themeRepository.getThemesForReferenceItemFlow("item1").first().isEmpty())
        }
}

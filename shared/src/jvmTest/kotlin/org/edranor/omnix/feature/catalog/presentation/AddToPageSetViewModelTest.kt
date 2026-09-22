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
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddToPageSetViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var settingsRepository: SettingsRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        pageSetRepository = PageSetRepository(database, testDispatcher)
        settingsRepository = SettingsRepository(MapSettings())
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testEmptyPageSetsInitialState() =
        runTest(testDispatcher) {
            val viewModel = AddToPageSetViewModel(pageSetRepository, settingsRepository)
            val state = viewModel.state.value

            assertTrue(state.pageSets.isEmpty())
            assertTrue(state.pages.isEmpty())
            assertEquals(null, state.selectedPageSet)
            assertEquals(null, state.selectedPage)
            assertFalse(state.isConfirmMode)
        }

    @Test
    fun testCreatePageSetAndPage() =
        runTest(testDispatcher) {
            val viewModel = AddToPageSetViewModel(pageSetRepository, settingsRepository)

            viewModel.createPageSet("Great Britain 1952-1970")

            val state = viewModel.state.value
            assertEquals(1, state.pageSets.size)
            assertEquals("Great Britain 1952-1970", state.selectedPageSet?.name)
            assertEquals(1, state.pages.size)
            assertEquals("Page 1", state.selectedPage?.name)
            assertEquals("Page 1", state.selectedPage?.title)

            // Now add another page
            viewModel.createPage("Page 2 - Commemoratives")
            val stateAfterPage = viewModel.state.value
            assertEquals(2, stateAfterPage.pages.size)
            assertEquals("Page 2 - Commemoratives", stateAfterPage.selectedPage?.name)
            assertEquals("Page 2 - Commemoratives", stateAfterPage.selectedPage?.title)
        }

    @Test
    fun testAddReferenceItemToPage() =
        runTest(testDispatcher) {
            val viewModel = AddToPageSetViewModel(pageSetRepository, settingsRepository)
            viewModel.createPageSet("US Classics")

            var callbackCalled = false
            viewModel.addReferenceItemToPage("ref_stamp_1") {
                callbackCalled = true
            }

            assertTrue(callbackCalled)
            val pageId = viewModel.state.value.selectedPage!!.id
            val elements = pageSetRepository.getElementsForPage(pageId)
            assertEquals(1, elements.size)
            assertEquals("ref_stamp_1", elements.first().referenceItemId)
        }

    @Test
    fun testAddMultipleItemsToPage() =
        runTest(testDispatcher) {
            val viewModel = AddToPageSetViewModel(pageSetRepository, settingsRepository)
            viewModel.createPageSet("Bulk Page Set")

            var callbackCalled = false
            val itemIds = listOf("ref_1", "ref_2", "ref_3")
            viewModel.addMultipleItemsToPage(itemIds) {
                callbackCalled = true
            }

            assertTrue(callbackCalled)
            val pageId = viewModel.state.value.selectedPage!!.id
            val elements = pageSetRepository.getElementsForPage(pageId)
            assertEquals(3, elements.size)
            assertEquals("ref_1", elements[0].referenceItemId)
            assertEquals("ref_2", elements[1].referenceItemId)
            assertEquals("ref_3", elements[2].referenceItemId)
        }
}

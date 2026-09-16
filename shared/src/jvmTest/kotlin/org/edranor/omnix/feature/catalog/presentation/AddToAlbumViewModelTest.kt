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
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddToAlbumViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var albumRepository: AlbumRepository
    private lateinit var settingsRepository: SettingsRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        albumRepository = AlbumRepository(database, testDispatcher)
        settingsRepository = SettingsRepository(MapSettings())
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testEmptyAlbumsInitialState() =
        runTest(testDispatcher) {
            val viewModel = AddToAlbumViewModel(albumRepository, settingsRepository)
            val state = viewModel.state.value

            assertTrue(state.albums.isEmpty())
            assertTrue(state.pages.isEmpty())
            assertEquals(null, state.selectedAlbum)
            assertEquals(null, state.selectedPage)
            assertFalse(state.isConfirmMode)
        }

    @Test
    fun testCreateAlbumAndPage() =
        runTest(testDispatcher) {
            val viewModel = AddToAlbumViewModel(albumRepository, settingsRepository)

            viewModel.createAlbum("Great Britain 1952-1970")

            val state = viewModel.state.value
            assertEquals(1, state.albums.size)
            assertEquals("Great Britain 1952-1970", state.selectedAlbum?.name)
            assertEquals(1, state.pages.size)
            assertEquals("Page 1", state.selectedPage?.title)

            // Now add another page
            viewModel.createPage("Page 2 - Commemoratives")
            val stateAfterPage = viewModel.state.value
            assertEquals(2, stateAfterPage.pages.size)
            assertEquals("Page 2 - Commemoratives", stateAfterPage.selectedPage?.title)
        }

    @Test
    fun testAddReferenceItemToPage() =
        runTest(testDispatcher) {
            val viewModel = AddToAlbumViewModel(albumRepository, settingsRepository)
            viewModel.createAlbum("US Classics")

            var callbackCalled = false
            viewModel.addReferenceItemToPage("ref_stamp_1", "inv_stamp_1") {
                callbackCalled = true
            }

            assertTrue(callbackCalled)
            val pageId = viewModel.state.value.selectedPage!!.id
            val elements = albumRepository.getElementsForPage(pageId)
            assertEquals(1, elements.size)
            assertEquals("ref_stamp_1", elements.first().referenceItemId)
            assertEquals("inv_stamp_1", elements.first().inventoryItemId)
        }

    @Test
    fun testAddMultipleItemsToPage() =
        runTest(testDispatcher) {
            val viewModel = AddToAlbumViewModel(albumRepository, settingsRepository)
            viewModel.createAlbum("Bulk Album")

            var callbackCalled = false
            val items =
                listOf(
                    "ref_1" to "inv_1",
                    "ref_2" to "inv_2",
                    "ref_3" to null,
                )
            viewModel.addMultipleItemsToPage(items) {
                callbackCalled = true
            }

            assertTrue(callbackCalled)
            val pageId = viewModel.state.value.selectedPage!!.id
            val elements = albumRepository.getElementsForPage(pageId)
            assertEquals(3, elements.size)
            assertEquals("ref_1", elements[0].referenceItemId)
            assertEquals("inv_1", elements[0].inventoryItemId)
            assertEquals("ref_2", elements[1].referenceItemId)
            assertEquals("inv_2", elements[1].inventoryItemId)
            assertEquals("ref_3", elements[2].referenceItemId)
            assertEquals(null, elements[2].inventoryItemId)
        }
}

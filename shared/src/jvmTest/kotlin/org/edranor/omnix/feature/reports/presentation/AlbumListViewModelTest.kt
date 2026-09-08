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

package org.edranor.omnix.feature.reports.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlbumListViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: AlbumRepository
    private lateinit var viewModel: AlbumListViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setupStaticColumns() {
        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
            listOf(
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("image", "Image"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("title", "Title"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("country", "Country"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("catalog_code", "Catalog"),
            )
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = AlbumRepository(database, UnconfinedTestDispatcher(testDispatcher.scheduler))
        viewModel = AlbumListViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateIsEmpty() =
        runTest {
            val albums = viewModel.state.first().albums
            assertTrue(albums.isEmpty())
            assertNull(viewModel.state.first().message)
        }

    @Test
    fun testCreateAlbumSuccess() =
        runTest {
            viewModel.processIntent(AlbumListViewModel.Action.CreateAlbum("My First Album", "template.txt"))
            testDispatcher.scheduler.advanceUntilIdle()

            val albums = viewModel.state.first().albums
            assertEquals(1, albums.size)
            assertEquals("My First Album", albums[0].name)
            assertEquals("template.txt", albums[0].templateFilename)

            assertEquals("Album created successfully.", viewModel.state.first().message)
        }

    @Test
    fun testDeleteAlbumSuccess() =
        runTest {
            viewModel.processIntent(AlbumListViewModel.Action.CreateAlbum("Album To Delete", null))
            testDispatcher.scheduler.advanceUntilIdle()

            val albumsBefore = viewModel.state.first().albums
            assertEquals(1, albumsBefore.size)
            val albumId = albumsBefore[0].id

            viewModel.processIntent(AlbumListViewModel.Action.DeleteAlbum(albumId))
            testDispatcher.scheduler.advanceUntilIdle()

            val albumsAfter = viewModel.state.first().albums
            assertTrue(albumsAfter.isEmpty())
        }
}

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

package org.edranor.timbrix.feature.reports.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AlbumRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: AlbumRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = AlbumRepository(database, testDispatcher)
    }

    @Test
    fun testInsertAndGetAlbum() =
        runTest {
            val album =
                Printable_album(
                    id = "album_1",
                    owner_user_id = null,
                    name = "Test Album",
                    template_filename = "test_template.txt",
                    page_width = 215.9,
                    page_height = 279.4,
                    top_margin = 20.0,
                    bottom_margin = 20.0,
                    left_margin = 20.0,
                    right_margin = 20.0,
                    horizontal_spacing = 5.0,
                    vertical_spacing = 5.0,
                    mount_border_size = 2.0,
                    default_header = "Test Album",
                    default_sub_header = null,
                    default_footer = null,
                    dataset_id = null,
                    created_at = null,
                )

            repository.insertAlbum(album)

            val albums = repository.getAllAlbums()
            assertEquals(1, albums.size)

            val retrievedAlbum = repository.getAlbumById("album_1")
            assertNotNull(retrievedAlbum)
            assertEquals("Test Album", retrievedAlbum.name)
            assertEquals(215.9, retrievedAlbum.page_width)
        }

    @Test
    fun testDeleteAlbum() =
        runTest {
            val album =
                Printable_album(
                    id = "album_2",
                    owner_user_id = null,
                    name = "Delete Me",
                    template_filename = null,
                    page_width = 215.9,
                    page_height = 279.4,
                    top_margin = 20.0,
                    bottom_margin = 20.0,
                    left_margin = 20.0,
                    right_margin = 20.0,
                    horizontal_spacing = 5.0,
                    vertical_spacing = 5.0,
                    mount_border_size = 2.0,
                    default_header = "Delete Me",
                    default_sub_header = null,
                    default_footer = null,
                    dataset_id = null,
                    created_at = null,
                )

            repository.insertAlbum(album)
            assertEquals(1, repository.getAllAlbums().size)

            repository.deleteAlbum("album_2")
            assertTrue(repository.getAllAlbums().isEmpty())
        }
}

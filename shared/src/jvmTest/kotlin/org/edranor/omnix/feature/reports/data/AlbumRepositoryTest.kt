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

package org.edranor.omnix.feature.reports.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AlbumRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: AlbumRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = AlbumRepository(database, testDispatcher)
    }

    @Test
    fun testInsertAndGetAlbum() =
        runTest {
            val album =
                org.edranor.omnix.feature.reports.domain.AlbumModel(
                    id = "album_1",
                    name = "Test Album",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                    defaultHeader = "Test Album",
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )

            repository.insertAlbum(album)

            val albums = repository.getAllAlbums()
            assertEquals(1, albums.size)

            val retrievedAlbum = repository.getAlbumById("album_1")
            assertNotNull(retrievedAlbum)
            assertEquals("Test Album", retrievedAlbum.name)
            assertEquals(215.9, retrievedAlbum.pageWidth)
        }

    @Test
    fun testDeleteAlbum() =
        runTest {
            val album =
                org.edranor.omnix.feature.reports.domain.AlbumModel(
                    id = "album_2",
                    name = "Delete Me",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                    defaultHeader = "Delete Me",
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )

            repository.insertAlbum(album)
            assertEquals(1, repository.getAllAlbums().size)

            repository.deleteAlbum("album_2")
            assertTrue(repository.getAllAlbums().isEmpty())
        }
}

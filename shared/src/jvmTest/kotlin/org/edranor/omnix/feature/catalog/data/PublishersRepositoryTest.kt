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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PublishersRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: PublishersRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        // Inject UnconfinedTestDispatcher for immediate flow emission
        val testDispatcher = UnconfinedTestDispatcher()
        repository = PublishersRepository(database, testDispatcher)
    }

    @Test
    fun testAddAndGetAllCatalogs() =
        runTest {
            var catalogs = repository.getAllPublishers().first()
            assertTrue(catalogs.isEmpty())

            repository.addPublisher("SCOTT", "Scott Standard Postage Stamp Catalogue")

            catalogs = repository.getAllPublishers().first()
            assertEquals(1, catalogs.size)
            assertEquals("SCOTT", catalogs[0].code)
            assertEquals("Scott Standard Postage Stamp Catalogue", catalogs[0].name)
        }

    @Test
    fun testUpdatePublisher() =
        runTest {
            repository.addPublisher("YVERT", "Yvert et Tellier")
            var catalog = repository.getAllPublishers().first()[0]

            repository.updatePublisher(catalog.id, "YVERT", "Yvert & Tellier Updated")

            catalog = repository.getAllPublishers().first()[0]
            assertEquals("Yvert & Tellier Updated", catalog.name)
        }

    @Test
    fun testDeletePublisher() =
        runTest {
            repository.addPublisher("SG", "Stanley Gibbons")
            val catalog = repository.getAllPublishers().first()[0]

            repository.deletePublisher(catalog.id)

            val catalogs = repository.getAllPublishers().first()
            assertTrue(catalogs.isEmpty())
        }
}

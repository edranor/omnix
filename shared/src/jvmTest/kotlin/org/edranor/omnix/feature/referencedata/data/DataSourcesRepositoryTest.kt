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

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DataSourcesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var repository: DataSourcesRepository

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = DataSourcesRepository(database)
    }

    @After
    fun teardown() {
        driver.close()
    }

    @Test
    fun testAddAndRetrieveDataSources() =
        runTest {
            repository.addDataSource(
                id = "src1",
                name = "Source One",
                code = "SRC1",
                baseUrl = "http://example.com",
            )

            val sources = repository.getAllDataSources().first()
            assertEquals(1, sources.size)
            assertEquals("src1", sources[0].id)
            assertEquals("Source One", sources[0].name)
        }

    @Test
    fun testUpdateDataSource() =
        runTest {
            repository.addDataSource("src2", "Source Two", "SRC2", null)
            repository.updateDataSource("src2", "Source Two Updated", "S2", "http://updated.com")

            val sources = repository.getAllDataSources().first()
            assertEquals("Source Two Updated", sources[0].name)
            assertEquals("S2", sources[0].code)
            assertEquals("http://updated.com", sources[0].baseUrl)
        }

    @Test
    fun testDeleteDataSource() =
        runTest {
            repository.addDataSource("src3", "Source Three", "SRC3", null)
            repository.deleteDataSource("src3")

            val sources = repository.getAllDataSources().first()
            assertTrue(sources.isEmpty())
        }

    @Test
    fun testDeleteDataSourceWithItemsThrows() =
        runTest {
            repository.addDataSource("src4", "Source Four", "SRC4", null)

            // Insert a reference item pointing to src4
            database.collectiblesQueries.insertReferenceItem(
                id = "ref1",
                source_id = "src4",
                source_ref = "ref1_source",
                category_id = "cat1",
                country_id = null,
                title = "Title",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                major_variant_root_source_id = null,
                major_variant_root_source_ref = null,
                minor_variant_root_source_id = null,
                minor_variant_root_source_ref = null,
                overprint_root_source_id = null,
                overprint_root_source_ref = null,
                details = "{}",
            )

            assertFailsWith<IllegalStateException> {
                repository.deleteDataSource("src4")
            }
        }
}

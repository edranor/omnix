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
            )

            val sources = repository.getAllDataSources().first()
            assertEquals(1, sources.size)
            assertEquals("src1", sources[0].id)
            assertEquals("Source One", sources[0].name)
        }

    @Test
    fun testUpdateDataSource() =
        runTest {
            repository.addDataSource("src2", "Source Two", "SRC2")
            repository.updateDataSource("src2", "Source Two Updated", "S2")

            val sources = repository.getAllDataSources().first()
            assertEquals("Source Two Updated", sources[0].name)
            assertEquals("S2", sources[0].code)
        }

    @Test
    fun testDeleteDataSource() =
        runTest {
            repository.addDataSource("src3", "Source Three", "SRC3")
            repository.deleteDataSource("src3")

            val sources = repository.getAllDataSources().first()
            assertTrue(sources.isEmpty())
        }

    @Test
    fun testDeleteDataSourceWithItemsThrows() =
        runTest {
            repository.addDataSource("src4", "Source Four", "SRC4")

            // Insert a reference item pointing to src4
            database.collectiblesQueries.insertReferenceItem(
                id = "ref1",
                data_source_id = "src4",
                data_source_item_id = "ref1_source",
                category_id = "cat1",
                country_id = null,
                title = "Title",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            assertFailsWith<IllegalStateException> {
                repository.deleteDataSource("src4")
            }
        }

    @Test
    fun testDuplicateDataSourceNameOrCode() =
        runTest {
            repository.addDataSource("src_unique", "Unique Source", "USRC")

            // Adding same data source via repository is idempotent (does not duplicate or throw)
            repository.addDataSource("src_unique_2", "Unique Source", "USRC2")
            val sources = repository.getAllDataSources().first()
            assertEquals(1, sources.size)

            // Direct duplicate name insertion should fail constraint
            kotlin.test.assertFails {
                driver.execute(null, "INSERT INTO data_source (id, name, code) VALUES ('src_err_1', 'Unique Source', 'DIFF')", 0)
            }

            // Direct duplicate code insertion should fail constraint
            kotlin.test.assertFails {
                driver.execute(null, "INSERT INTO data_source (id, name, code) VALUES ('src_err_2', 'Different Source', 'USRC')", 0)
            }

            // Direct empty name insertion should fail CHECK constraint
            kotlin.test.assertFails {
                driver.execute(null, "INSERT INTO data_source (id, name, code) VALUES ('src_err_3', '   ', 'BLANK')", 0)
            }
            kotlin.test.assertFails {
                driver.execute(null, "INSERT INTO data_source (id, name, code) VALUES ('src_err_4', 'Valid Name', '  ')", 0)
            }
        }
}

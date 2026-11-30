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
import org.edranor.omnix.feature.catalog.domain.repository.TagRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class TagRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var tagRepository: TagRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        tagRepository = TagRepository(database, UnconfinedTestDispatcher())

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat2", "coins", "Coins", "[]", "[]", null)
    }

    @Test
    fun testGetAllTagsParsesDelimitersAndSorts() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "item1",
                category_id = "cat1",
                country_id = null,
                title = "Item 1",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "1",
                details = """{"Themes":"Animals, Birds| Nature"}""",
            )

            database.collectiblesQueries.insertReferenceItem(
                id = "item2",
                category_id = "cat1",
                country_id = null,
                title = "Item 2",
                issue_year = 2001,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "2",
                details = """{"Themes":"Birds, Aviation"}""",
            )

            val tags = tagRepository.getAllTags().first()
            assertEquals(listOf("Animals", "Aviation", "Birds", "Nature"), tags)
        }

    @Test
    fun testGetAllTagsFilteredByCategory() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp1",
                category_id = "cat1",
                country_id = null,
                title = "Stamp 1",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "s1",
                details = """{"Themes":"StampsTag"}""",
            )

            database.collectiblesQueries.insertReferenceItem(
                id = "coin1",
                category_id = "cat2",
                country_id = null,
                title = "Coin 1",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "c1",
                details = """{"Themes":"CoinsTag"}""",
            )

            val cat1Tags = tagRepository.getAllTags("cat1").first()
            val cat2Tags = tagRepository.getAllTags("cat2").first()

            assertEquals(listOf("StampsTag"), cat1Tags)
            assertEquals(listOf("CoinsTag"), cat2Tags)
        }
}

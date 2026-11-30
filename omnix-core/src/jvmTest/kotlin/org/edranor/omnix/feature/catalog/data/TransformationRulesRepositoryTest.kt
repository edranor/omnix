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
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TransformationRulesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: TransformationRulesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        val dbSettingsRepo = DatabaseSettingsRepository(database, UnconfinedTestDispatcher())
        repository = TransformationRulesRepository(database, dbSettingsRepo, UnconfinedTestDispatcher())

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
    }

    @Test
    fun testSaveAndGetRules() =
        runTest {
            val rules =
                listOf(
                    TransformationRule(
                        id = "rule1",
                        targetField = "display_title",
                        expression = "title.trim()",
                        requiredFields = listOf("title"),
                    ),
                )

            repository.saveRules(rules)

            val retrieved = repository.getRules()
            assertEquals(1, retrieved.size)
            assertEquals("rule1", retrieved[0].id)
            assertEquals("display_title", retrieved[0].targetField)

            val fromFlow = repository.getRulesFlow().first()
            assertEquals(1, fromFlow.size)
            assertEquals("rule1", fromFlow[0].id)
        }

    @Test
    fun testReapplyFormattingRules() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "item1",
                category_id = "cat1",
                country_id = null,
                title = "1840 Penny Black",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = null,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"raw_val":"42"}""",
            )

            val rules =
                listOf(
                    TransformationRule(
                        id = "rule1",
                        targetField = "formatted_val",
                        expression = "val_\${raw_val}",
                        requiredFields = listOf("raw_val"),
                    ),
                )

            repository.reapplyFormattingRules(rules)

            val updated = database.collectiblesQueries.getReferenceItemById("item1").executeAsOne()
            assertTrue(updated.details?.contains(""""formatted_val":"val_42"""") == true)
            assertEquals(18400506L, updated.issue_date_num)
        }
}

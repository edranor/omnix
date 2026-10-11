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

package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TransformationRulesManagerTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var manager: TransformationRulesManager

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        manager = TransformationRulesManager(databaseSettingsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testSaveAndGetRules() {
        val rules =
            listOf(
                TransformationRule(
                    id = "rule1",
                    targetField = "Color",
                    expression = "Red",
                    requiredFields = emptyList(),
                    sourceId = null,
                    categoryName = null,
                ),
            )

        manager.saveRules(rules)

        val retrieved = manager.getRules()
        assertEquals(1, retrieved.size)
        assertEquals("rule1", retrieved[0].id)
        assertEquals("Color", retrieved[0].targetField)
    }

    @Test
    fun testGetRulesFlow() =
        runTest {
            var flowRules = manager.getRulesFlow().first()
            assertEquals(TransformationRulesManager.DEFAULT_RULES, flowRules)

            val rules =
                listOf(
                    TransformationRule(
                        id = "rule2",
                        targetField = "Width",
                        expression = "20mm",
                        requiredFields = emptyList(),
                        sourceId = null,
                        categoryName = null,
                    ),
                )

            manager.saveRules(rules)

            flowRules = manager.getRulesFlow().first { it.any { r -> r.id == "rule2" } }
            assertEquals(1, flowRules.size)
            assertEquals("rule2", flowRules[0].id)
        }

    @Test
    fun testExplicitEmptyRules() =
        runTest {
            manager.saveRules(emptyList())
            val retrieved = manager.getRules()
            assertTrue(retrieved.isEmpty())
            val flowRules = manager.getRulesFlow().first()
            assertTrue(flowRules.isEmpty())
        }

    @Test
    fun testDefaultRulesLoadedFromResources() =
        runTest {
            val rules = TransformationRulesManager.DEFAULT_RULES
            assertEquals(1, rules.size)
            val themeRule = rules[0]
            assertEquals("default_themes_to_tags", themeRule.id)
            assertEquals("Tags", themeRule.targetField)
            assertEquals("\${Themes}", themeRule.expression)
            assertTrue(themeRule.removeSourceFields)

            val loaded = TransformationRulesManager.loadDefaultRulesFromResources()
            assertEquals(1, loaded.size)
            assertEquals("default_themes_to_tags", loaded[0].id)
        }
}

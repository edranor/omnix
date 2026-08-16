package org.edranor.timbrix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TransformationRulesManagerTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var manager: TransformationRulesManager

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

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
            assertTrue(flowRules.isEmpty())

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

            flowRules = manager.getRulesFlow().first { it.isNotEmpty() }
            assertEquals(1, flowRules.size)
            assertEquals("rule2", flowRules[0].id)
        }
}

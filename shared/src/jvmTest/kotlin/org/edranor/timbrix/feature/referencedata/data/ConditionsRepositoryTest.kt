package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ConditionsRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: ConditionsRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ConditionsRepository(database, testDispatcher)
    }

    @Test
    fun testAddAndGetConditions() =
        runTest {
            repository.addCondition("MNH", "Mint Never Hinged", null)

            val conditions = repository.getAllConditions().first()
            assertEquals(1, conditions.size)
            assertEquals("MNH", conditions[0].code)
            assertEquals("Mint Never Hinged", conditions[0].description)
        }

    @Test
    fun testUpdateCondition() =
        runTest {
            repository.addCondition("MNH", "Mint", null)
            val conditionId = repository.getAllConditions().first()[0].id

            repository.updateCondition(conditionId, "MNH", "Mint Never Hinged", null)

            val updated = repository.getAllConditions().first()
            assertEquals(1, updated.size)
            assertEquals("Mint Never Hinged", updated[0].description)
        }

    @Test
    fun testDeleteCondition() =
        runTest {
            repository.addCondition("MNH", "Mint Never Hinged", null)
            val conditionId = repository.getAllConditions().first()[0].id

            repository.deleteCondition(conditionId)

            val conditions = repository.getAllConditions().first()
            assertEquals(0, conditions.size)
        }

    @Test
    fun testCountConditionItems() =
        runTest {
            repository.addCondition("MNH", "Mint Never Hinged", null)
            val conditions = repository.getAllConditions().first()
            val id = conditions[0].id

            // Add an inventory item using this condition_id
            database.collectiblesQueries.insertInventoryItem(
                id = "inv1",
                reference_item_id = "ref1",
                owner_user_id = null,
                condition_id = id,
                status = "OWNED",
                purchase_price = null,
                acquisition_date = null,
                custom_attributes = "{}",
            )

            val count = repository.countConditionItems(id)
            assertEquals(1L, count)
        }
}

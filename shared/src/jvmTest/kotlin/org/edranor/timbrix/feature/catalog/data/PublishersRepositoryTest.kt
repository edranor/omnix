package org.edranor.timbrix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PublishersRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: PublishersRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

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

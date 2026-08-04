package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogsRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: CatalogsRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        // Inject UnconfinedTestDispatcher for immediate flow emission
        val testDispatcher = UnconfinedTestDispatcher()
        repository = CatalogsRepository(database, testDispatcher)
    }

    @Test
    fun testAddAndGetAllCatalogs() =
        runTest {
            var catalogs = repository.getAllCatalogs().first()
            assertTrue(catalogs.isEmpty())

            repository.addCatalog("SCOTT", "Scott Standard Postage Stamp Catalogue")

            catalogs = repository.getAllCatalogs().first()
            assertEquals(1, catalogs.size)
            assertEquals("SCOTT", catalogs[0].code)
            assertEquals("Scott Standard Postage Stamp Catalogue", catalogs[0].name)
        }

    @Test
    fun testUpdateCatalog() =
        runTest {
            repository.addCatalog("YVERT", "Yvert et Tellier")
            var catalog = repository.getAllCatalogs().first()[0]

            repository.updateCatalog(catalog.id, "YVERT", "Yvert & Tellier Updated")

            catalog = repository.getAllCatalogs().first()[0]
            assertEquals("Yvert & Tellier Updated", catalog.name)
        }

    @Test
    fun testSetSystemDefault() =
        runTest {
            repository.addCatalog("MICHEL", "Michel Katalog")
            repository.addCatalog("SG", "Stanley Gibbons")

            var catalogs = repository.getAllCatalogs().first()
            val michelId = catalogs.find { it.code == "MICHEL" }!!.id
            val sgId = catalogs.find { it.code == "SG" }!!.id

            repository.setCatalogAsSystemDefault(michelId)

            catalogs = repository.getAllCatalogs().first()
            assertTrue(catalogs.find { it.id == michelId }!!.isSystemDefault)
            assertFalse(catalogs.find { it.id == sgId }!!.isSystemDefault)

            // Switch default
            repository.setCatalogAsSystemDefault(sgId)

            catalogs = repository.getAllCatalogs().first()
            assertFalse(catalogs.find { it.id == michelId }!!.isSystemDefault)
            assertTrue(catalogs.find { it.id == sgId }!!.isSystemDefault)
        }

    @Test
    fun testDeleteCatalog() =
        runTest {
            repository.addCatalog("SG", "Stanley Gibbons")
            val catalog = repository.getAllCatalogs().first()[0]

            repository.deleteCatalog(catalog.id)

            val catalogs = repository.getAllCatalogs().first()
            assertTrue(catalogs.isEmpty())
        }
}

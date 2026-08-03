package org.edranor.timbrix.shared.importer

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.domain.CollectiblesRepository
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

class ColnectImporterTest {
    @Test
    fun testImportingColnectCsvFile() =
        runTest {
            // Setup Database and Repository
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            TimbrixDatabase.Schema.create(driver)
            val database = TimbrixDatabase(driver)
            val repository = CollectiblesRepository(database)

            val importer = ColnectImporter(repository)

            // Target a specific file from the jvmTest resources folder
            // The test runner executes from the 'shared' folder
            val csvFile = File("src/jvmTest/resources/test_colnect.csv")

            assertTrue(csvFile.exists(), "Test CSV file does not exist at ${csvFile.absolutePath}")

            importer.importCsv(csvFile)

            val catalogItems = repository.getAllCatalogItems().first()

            // The file contains exactly 1 stamp according to its header
            assertTrue(catalogItems.isNotEmpty(), "Database should have imported stamps")

            val firstItem = catalogItems.first()
            println("Successfully imported: ${firstItem.title} (Year: ${firstItem.issueYear})")
            println("Details JSON Payload: ${firstItem.details}")
        }
}

package org.edranor.timbrix

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.importer.ColnectImporter
import java.io.File

/**
 * A utility script to populate your real local SQLite database (timbrix.db)
 * using all the CSV files in your import-data directory.
 */
fun main() {
    println("Starting Colnect Bulk Import...")

    // Connect to the real database file on disk (creates it if missing)
    val dbFile = File("timbrix.db")
    val isNewDb = !dbFile.exists()
    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")

    if (isNewDb) {
        println("Creating new database schema at ${dbFile.absolutePath}")
        TimbrixDatabase.Schema.create(driver)
    }

    val database = TimbrixDatabase(driver)
    val importer = ColnectImporter(database)

    // Locate the import-data directory (assuming script runs from project root)
    val importDir = File("import-data")
    if (!importDir.exists() || !importDir.isDirectory) {
        println("Error: Could not find 'import-data' directory at ${importDir.absolutePath}")
        return
    }

    // Find all CSV files and import them
    val csvFiles = importDir.listFiles { file -> file.extension.lowercase() == "csv" } ?: emptyArray()

    if (csvFiles.isEmpty()) {
        println("No CSV files found in 'import-data' directory.")
        return
    }

    println("Found ${csvFiles.size} CSV files. Beginning import...")

    csvFiles.forEach { file ->
        println("Importing ${file.name}...")
        val result = importer.importCsv(file.readText(), file.name)
        if (result.errors.isNotEmpty()) {
            result.errors.forEach { println(" - $it") }
        }
        println("Successfully imported ${result.importedCount} items from ${file.name}")
    }

    println("Done! You can now run the Desktop App to see your items.")
}

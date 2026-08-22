@file:Suppress("MaxLineLength")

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

package org.edranor.omnix

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.importer.ColnectImporter
import java.io.File

/**
 * A utility script to populate your real local SQLite database (omnix.db)
 * using all the CSV files in your import-data directory.
 */
fun main() {
    println("Starting Colnect Bulk Import...")

    // Connect to the real database file on disk (creates it if missing)
    val dbFile = File("omnix.db")
    val isNewDb = !dbFile.exists()
    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")

    if (isNewDb) {
        println("Creating new database schema at ${dbFile.absolutePath}")
        OmnixDatabase.Schema.create(driver)
    }

    val database = OmnixDatabase(driver)
    val db = database
    val defaultsManager = org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null)
    val categoriesRepo = org.edranor.omnix.feature.referencedata.data.CategoriesRepository(db, defaultsManager)
    val publishersRepo = org.edranor.omnix.feature.catalog.data.PublishersRepository(db)
    val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(db)
    val referenceItemsRepo = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(db, driver)

    val importer = ColnectImporter(categoriesRepo, publishersRepo, countriesRepo, referenceItemsRepo)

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

    kotlinx.coroutines.runBlocking {
        csvFiles.forEach { file ->
            println("Importing ${file.name}...")
            val result = importer.importCsv(file.readText(), file.name)
            if (result.errors.isNotEmpty()) {
                result.errors.forEach { println(" - $it") }
            }
            println("Successfully imported ${result.importedCount} items from ${file.name}")
        }
    }

    println("Done! You can now run the Desktop App to see your items.")
}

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

import java.io.File

/**
 * A utility script to populate your real local SQLite database (omnix.db)
 * using all the CSV files in your import-data directory.
 */
fun main() {
    println("Starting Colnect Bulk Import...")

    // Connect to the real database file on disk (creates it if missing)
    val dbFile = File("omnix.db")
    val koinApp =
        org.koin.core.context.startKoin {
            modules(
                org.edranor.omnix.di.appModule,
                org.edranor.omnix.di.repositoryModule,
                org.edranor.omnix.di.desktopAppModule,
                org.koin.dsl.module {
                    single<String>(org.koin.core.qualifier.named("dbPath")) { dbFile.absolutePath }
                    single<java.util.prefs.Preferences> { java.util.prefs.Preferences.userRoot().node("import_dummy") }
                },
            )
        }
    val categoriesRepo = koinApp.koin.get<org.edranor.omnix.feature.referencedata.data.CategoriesRepository>()
    val publishersRepo = koinApp.koin.get<org.edranor.omnix.feature.catalog.data.PublishersRepository>()
    val countriesRepo = koinApp.koin.get<org.edranor.omnix.feature.referencedata.data.CountriesRepository>()
    val referenceItemsRepo = koinApp.koin.get<org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository>()
    val dataSourcesRepo = koinApp.koin.get<org.edranor.omnix.feature.referencedata.data.DataSourcesRepository>()
    val inventoryRepo = koinApp.koin.get<org.edranor.omnix.feature.inventory.data.InventoryRepository>()
    val currenciesRepo = koinApp.koin.get<org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository>()
    val imageRepo = koinApp.koin.get<org.edranor.omnix.feature.catalog.domain.repository.ImageRepository>()
    val variantsRepo = koinApp.koin.get<org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository>()
    val savedDatasetsRepo = koinApp.koin.get<org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository>()

    val jsonImporter =
        org.edranor.omnix.importer.OmnixJsonImporter(
            categoriesRepository = categoriesRepo,
            countriesRepository = countriesRepo,
            publishersRepository = publishersRepo,
            referenceItemsRepository = referenceItemsRepo,
            dataSourcesRepository = dataSourcesRepo,
            inventoryRepository = inventoryRepo,
            variantsRepository = variantsRepo,
            imageRepository = imageRepo,
            currenciesRepository = currenciesRepo,
            savedDatasetsRepository = savedDatasetsRepo,
            conditionsRepository = koinApp.koin.getOrNull(),
            storefrontRepository = koinApp.koin.getOrNull(),
            countryGroupRepository = koinApp.koin.getOrNull(),
        )
    val importer = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)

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

    org.koin.core.context.stopKoin()
    println("Done! You can now run the Desktop App to see your items.")
}

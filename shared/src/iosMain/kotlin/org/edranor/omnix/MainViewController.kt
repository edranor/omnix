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

import androidx.compose.ui.window.ComposeUIViewController
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.russhwolf.settings.NSUserDefaultsSettings
import kotlinx.coroutines.launch
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

// The SQLite driver and database are process-level singletons.
// They must NOT be created inside the composable content lambda, as that lambda can be
// re-invoked on recomposition, hot-reload, or ViewController recreation.
private val iosDriver by lazy {
    val d = NativeSqliteDriver(OmnixDatabase.Schema, "omnix.db")
    org.edranor.omnix.database.DatabaseMigrationManager().migrateIfNeeded(d)
    d
}
private val iosDatabase by lazy { OmnixDatabase(iosDriver) }

// Koin is also initialized once, outside the composable.
// Placing KoinApplication *inside* a composable means it starts via `remember`, which is
// scoped to a single composition. If the composition is torn down and re-created (e.g., the
// ViewController is recreated, the app returns from background, or Xcode re-sets content),
// Koin starts a second time and throws KoinApplicationAlreadyStartedException — an unhandled
// Kotlin exception that crosses the Kotlin/Native → ObjC boundary and triggers
// terminateWithUnhandledException / abort().
private val koinApp by lazy {
    val iosPlatformModule =
        module {
            single<app.cash.sqldelight.db.SqlDriver> { iosDriver }
            single { iosDatabase }
            single<com.russhwolf.settings.Settings> {
                NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)
            }
            single<org.edranor.omnix.core.utils.TemplateEngine> { org.edranor.omnix.core.utils.FallbackTemplateEngine() }
        }
    koinApplication {
        modules(appModule, repositoryModule, iosPlatformModule)
    }
}

@Suppress("FunctionName", "FunctionNaming")
fun MainViewController(
    onImportRequested: () -> Boolean = { false },
    onExportRequested: (String, String) -> Unit = { _, _ -> },
    onBackupRequested: () -> Unit = {},
    onRestoreRequested: () -> Unit = {},
) = ComposeUIViewController {
    App(
        koin = koinApp.koin,
        onImportRequested = onImportRequested,
        onExportRequested = onExportRequested,
        onBackupRequested = onBackupRequested,
        onRestoreRequested = onRestoreRequested,
    )
}

fun getDatabasePath(): String {
    // NativeSqliteDriver creates the db in NSDocumentDirectory or ApplicationSupport depending on version.
    // It's safer to just return the path directly from the platform.
    val fileManager = platform.Foundation.NSFileManager.defaultManager
    val appSupport =
        fileManager.URLsForDirectory(
            platform.Foundation.NSApplicationSupportDirectory,
            platform.Foundation.NSUserDomainMask,
        ).first() as platform.Foundation.NSURL
    val basePath = appSupport.path ?: error("Application Support directory path not found")
    return "$basePath/databases/omnix.db"
}

fun checkpointDatabase() {
    try {
        iosDriver.execute(null, "PRAGMA wal_checkpoint(TRUNCATE);", 0)
    } catch (e: Exception) {
        org.edranor.omnix.core.logging.OmnixLogger.e("MainViewController", "Error during WAL checkpoint: ${e.message}", e)
    }
}

fun closeDatabase() {
    try {
        iosDriver.close()
    } catch (e: Exception) {
        org.edranor.omnix.core.logging.OmnixLogger.e("MainViewController", "Error closing database: ${e.message}", e)
    }
}

private val iosScope =
    kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.Dispatchers.Default + kotlinx.coroutines.SupervisorJob(),
    )

/**
 * Processes an imported CSV file on iOS using background coroutines.
 */
fun processImportedCsv(
    fileName: String,
    content: String,
    customScriptId: Long? = null,
) {
    val koin = koinApp.koin
    val jsonImporter =
        org.edranor.omnix.importer.OmnixJsonImporter(
            categoriesRepository = koin.get(),
            countriesRepository = koin.get(),
            publishersRepository = koin.get(),
            referenceItemsRepository = koin.get(),
            dataSourcesRepository = koin.get(),
            inventoryRepository = koin.getOrNull(),
            variantsRepository = koin.getOrNull(),
            imageRepository = koin.getOrNull(),
            settingsRepository = koin.getOrNull(),
            currenciesRepository = koin.getOrNull(),
            savedDatasetsRepository = koin.getOrNull(),
        )
    val customScriptRepo = koin.get<org.edranor.omnix.importer.CustomScriptRepository>()
    val script = customScriptId?.let { customScriptRepo.getScriptById(it) }

    iosScope.launch {
        val result: org.edranor.omnix.importer.ImportResult
        if (script != null) {
            val jsImporter = org.edranor.omnix.importer.CustomQuickJsImporter(jsonImporter, script.scriptContent)
            result = jsImporter.importCsv(content, fileName)
        } else {
            val jsImporter = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)
            result = jsImporter.importCsv(content, fileName)
        }
        org.edranor.omnix.core.logging.OmnixLogger.i(
            "MainViewController",
            "Imported ${result.importedCount} items from $fileName. Errors: ${result.errors.size}",
        )
        if (result.errors.isNotEmpty()) {
            org.edranor.omnix.core.logging.OmnixLogger.w("MainViewController", "First error: ${result.errors.first()}")
        }
    }
}

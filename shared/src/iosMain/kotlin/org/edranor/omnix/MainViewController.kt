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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.russhwolf.settings.NSUserDefaultsSettings
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.launch
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import platform.posix.memcpy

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

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
private val exceptionHookInstalled by lazy {
    setUnhandledExceptionHook { throwable ->
        org.edranor.omnix.core.logging.OmnixLogger.e(
            "iOSCrash",
            "FATAL UNHANDLED EXCEPTION: ${throwable.message}\n${throwable.stackTraceToString()}",
            throwable,
        )
        println("FATAL UNHANDLED EXCEPTION: ${throwable.message}\n${throwable.stackTraceToString()}")
    }
    true
}

/**
 * Main UIViewController entry point for iOS hosting the Compose Multiplatform UI.
 */
@Suppress("FunctionName", "FunctionNaming")
fun MainViewController(
    onImportRequested: () -> Boolean = { false },
    onBulkImageImportRequested: () -> Unit = {},
    onExportRequested: (String, String) -> Unit = { _, _ -> },
    onBackupRequested: () -> Unit = {},
    onRestoreRequested: () -> Unit = {},
): UIViewController {
    exceptionHookInstalled

    var startupError: String? = null
    try {
        println("[Omnix] Preflight Step 1: Initializing driver and DB...")
        val d = iosDriver
        val db = iosDatabase
        println("[Omnix] Preflight Step 2: Initializing Koin Application...")
        val koin = koinApp.koin
        println("[Omnix] Preflight Step 3: Checking core dependencies...")
        koin.get<org.edranor.omnix.core.domain.tools.PluginHookCoordinator>()
        koin.get<org.edranor.omnix.feature.reports.domain.ReportsAutomationCoordinator>()
        koin.get<org.edranor.omnix.core.domain.tools.BundledPluginsManager>()
        koin.get<org.edranor.omnix.feature.catalog.domain.CoreSchemaManager>()
        koin.get<org.edranor.omnix.feature.settings.presentation.SettingsViewModel>()
        koin.get<org.edranor.omnix.feature.catalog.presentation.CatalogViewModel>()
        println("[Omnix] Preflight success! All core services resolved.")
    } catch (t: Throwable) {
        val msg = "STARTUP FAILURE in ${t::class.simpleName}: ${t.message}\n${t.stackTraceToString()}"
        platform.Foundation.NSLog("%s", "OMNIX_CRASH: $msg")
        println("OMNIX_CRASH: $msg")
        startupError = msg
    }

    if (startupError != null) {
        val err = startupError
        return ComposeUIViewController {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxSize(),
                color = androidx.compose.material3.MaterialTheme.colorScheme.errorContainer,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.lazy.LazyColumn {
                        item {
                            androidx.compose.material3.Text(
                                text = "Startup Error",
                                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            androidx.compose.material3.Text(
                                text = err,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }

    return ComposeUIViewController {
        val viewModelStore = androidx.compose.runtime.remember { androidx.lifecycle.ViewModelStore() }
        val viewModelStoreOwner =
            androidx.compose.runtime.remember {
                object : androidx.lifecycle.ViewModelStoreOwner {
                    override val viewModelStore = viewModelStore
                }
            }
        androidx.compose.runtime.DisposableEffect(Unit) {
            onDispose { viewModelStore.clear() }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides viewModelStoreOwner,
        ) {
            App(
                koin = koinApp.koin,
                onImportRequested = {
                    println("[Omnix] onImportRequested triggered from UI")
                    onImportRequested()
                },
                onBulkImageImportRequested = {
                    println("[Omnix] onBulkImageImportRequested triggered from UI")
                    onBulkImageImportRequested()
                },
                onExportRequested = onExportRequested,
                onBackupRequested = onBackupRequested,
                onRestoreRequested = onRestoreRequested,
            )
        }
    }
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
        iosDriver.executeQuery(
            identifier = null,
            sql = "PRAGMA wal_checkpoint(TRUNCATE);",
            mapper = { cursor ->
                cursor.next()
                app.cash.sqldelight.db.QueryResult.Unit
            },
            parameters = 0,
            binders = null,
        )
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
 * Processes an imported CSV or JSON file on iOS using background coroutines.
 */
fun processImportedCsv(
    fileName: String,
    content: String,
) = processImportedCsv(fileName, content, null, null)

/**
 * Processes an imported CSV or JSON file on iOS using background coroutines with an optional custom script.
 */
fun processImportedCsv(
    fileName: String,
    content: String,
    customScriptId: Long?,
) = processImportedCsv(fileName, content, customScriptId, null)

/**
 * Processes an imported CSV or JSON file on iOS using background coroutines with an optional custom script and result callback.
 */
fun processImportedCsv(
    fileName: String,
    content: String,
    customScriptId: Long? = null,
    onResult: ((Int, List<String>) -> Unit)? = null,
) {
    val koin = koinApp.koin
    val db = iosDatabase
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
            collectibleSetRepository = koin.getOrNull(),
            catalogSectionRepository = koin.getOrNull(),
        )
    val customScriptRepo = koin.get<org.edranor.omnix.importer.CustomScriptRepository>()
    val script = customScriptId?.let { customScriptRepo.getScriptById(it) }

    iosScope.launch {
        var result: org.edranor.omnix.importer.ImportResult
        try {
            if (script != null) {
                val jsImporter = org.edranor.omnix.importer.CustomQuickJsImporter(jsonImporter, script.scriptContent)
                result = jsImporter.importCsv(content, fileName)
            } else if (fileName.endsWith(".json", ignoreCase = true)) {
                result = jsonImporter.importJson(content)
            } else if (org.edranor.omnix.importer.OmnixCsvImporter.isOmnixFormat(content)) {
                val csvImporter =
                    org.edranor.omnix.importer.OmnixCsvImporter(
                        categoriesRepository = koin.get(),
                        countriesRepository = koin.get(),
                        publishersRepository = koin.get(),
                        referenceItemsRepository = koin.get(),
                        dataSourcesRepository = koin.get(),
                        variantsRepository = koin.getOrNull(),
                    )
                result = csvImporter.importCsv(content)
            } else {
                val jsImporter = org.edranor.omnix.importer.ColnectQuickJsImporter(jsonImporter)
                result = jsImporter.importCsv(content, fileName)
            }
        } catch (t: Throwable) {
            platform.Foundation.NSLog("%s", "OMNIX_IMPORT_EXCEPTION: ${t.stackTraceToString()}")
            result = org.edranor.omnix.importer.ImportResult(0, listOf(t.message ?: "Unknown import exception"))
        }

        try {
            val variantsRepo = org.edranor.omnix.feature.catalog.data.VariantsRepository(db)
            variantsRepo.normalizeMinorVariantRoots()
        } catch (e: Exception) {
            org.edranor.omnix.core.logging.OmnixLogger.w("MainViewController", "Variant normalization error: ${e.message}")
        }

        if (result.importedCount > 0) {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance.notifyReferenceItemUpdated()
        }

        platform.Foundation.NSLog(
            "%s",
            "OMNIX_IMPORT: Imported ${result.importedCount} items from $fileName, errors: ${result.errors.size}",
        )
        println("[Omnix] Imported ${result.importedCount} items from $fileName. Errors: ${result.errors.size}")
        if (result.errors.isNotEmpty()) {
            println("[Omnix] First import error: ${result.errors.first()}")
        }

        val count = result.importedCount
        val errors = result.errors
        platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) {
            onResult?.invoke(count, errors)
        }
    }
}

/**
 * Processes bulk imported image files in the background on iOS.
 */
@OptIn(ExperimentalForeignApi::class)
fun processBulkImageFiles(
    filePaths: List<String>,
    replaceExisting: Boolean = false,
    onProgress: ((Int, Int, String) -> Unit)? = null,
    onComplete: ((Int, Int, Int, Int, Int) -> Unit)? = null,
) {
    val koin = koinApp.koin
    val useCase = koin.get<org.edranor.omnix.feature.catalog.domain.BulkImageImportUseCase>()
    val conflict =
        if (replaceExisting) {
            org.edranor.omnix.feature.catalog.domain.ImportConflictResolution.REPLACE
        } else {
            org.edranor.omnix.feature.catalog.domain.ImportConflictResolution.IGNORE
        }

    iosScope.launch(kotlinx.coroutines.Dispatchers.Default) {
        var imported = 0
        var updated = 0
        var skipped = 0
        var unmatched = 0
        var failed = 0
        val total = filePaths.size

        for ((index, path) in filePaths.withIndex()) {
            val fileName = path.substringAfterLast('/')
            platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) {
                onProgress?.invoke(index + 1, total, fileName)
            }

            try {
                val data = platform.Foundation.NSFileManager.defaultManager.contentsAtPath(path)
                if (data == null) {
                    failed++
                    continue
                }
                val length = data.length.toInt()
                if (length == 0) {
                    failed++
                    continue
                }
                val bytes = ByteArray(length)
                bytes.usePinned { pinned ->
                    memcpy(pinned.addressOf(0), data.bytes, data.length)
                }

                val result = useCase.processImageWithResult(fileName, bytes, conflict)
                when (result.outcome) {
                    org.edranor.omnix.feature.catalog.domain.ImageImportOutcome.IMPORTED -> imported++
                    org.edranor.omnix.feature.catalog.domain.ImageImportOutcome.UPDATED -> updated++
                    org.edranor.omnix.feature.catalog.domain.ImageImportOutcome.SKIPPED_DUPLICATE -> skipped++
                    org.edranor.omnix.feature.catalog.domain.ImageImportOutcome.UNMATCHED_REF -> unmatched++
                    org.edranor.omnix.feature.catalog.domain.ImageImportOutcome.FAILED -> failed++
                }
            } catch (e: Exception) {
                org.edranor.omnix.core.logging.OmnixLogger.e("MainViewController", "Error importing image $fileName: ${e.message}", e)
                failed++
            }
        }

        if (imported > 0 || updated > 0) {
            org.edranor.omnix.data.repository.DatabaseSettingsEventBus.defaultInstance.notifyReferenceItemUpdated()
        }

        platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) {
            onComplete?.invoke(imported, updated, skipped, unmatched, failed)
        }
    }
}

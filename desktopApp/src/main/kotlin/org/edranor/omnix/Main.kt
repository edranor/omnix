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

@file:Suppress(
    "LongMethod",
    "CyclomaticComplexMethod",
    "TooManyFunctions",
    "MaxLineLength",
    "FunctionNaming",
    "TooGenericExceptionCaught",
    "SwallowedException",
)

package org.edranor.omnix

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.importer.ColnectImporter
import org.edranor.omnix.importer.OmnixCsvImporter
import org.edranor.omnix.ui.DeleteDatabaseDialog
import org.edranor.omnix.ui.SelectFileDialog
import org.edranor.omnix.ui.SwitchDatabaseDialog
import org.edranor.omnix.ui.components.InfoDialog
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.prefs.Preferences
import javax.swing.JFileChooser

private const val DEFAULT_WINDOW_WIDTH = 1200f
private const val DEFAULT_WINDOW_HEIGHT = 800f
const val DEFAULT_DATABASE_NAME = "omnix.db"

/**
 * Retrieves the workspace directory for the databases based on user preferences.
 * Defaults to the 'Documents/Omnix/Databases' folder in the user's home directory.
 */
private fun getDatabaseWorkspaceDir(prefs: Preferences): String {
    val configured = prefs.get("database_workspace_dir", "")
    if (configured.isNotEmpty()) return configured
    return System.getProperty("user.home") + File.separator + "Documents" + File.separator + "Omnix" + File.separator + "Databases"
}

/**
 * Initializes the SQLite driver and returns it along with the [OmnixDatabase] instance.
 * It will create the database file and directory if they don't exist, and migrate the schema.
 */
private fun initDatabase(prefs: Preferences): Pair<app.cash.sqldelight.db.SqlDriver, OmnixDatabase> {
    val dbDir = getDatabaseWorkspaceDir(prefs)
    File(dbDir).mkdirs()

    val dbName = prefs.get("active_database_name", DEFAULT_DATABASE_NAME)
    val dbFile = File(dbDir, dbName)

    // Legacy migration: if they have a omnix.db in the working directory, and the new one doesn't exist
    val legacyFile = File("omnix.db")
    if (dbName == "omnix.db" && !dbFile.exists() && legacyFile.exists()) {
        legacyFile.copyTo(dbFile)
    }

    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")

    val currentVer =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                app.cash.sqldelight.db.QueryResult.Value(
                    if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                )
            },
            parameters = 0,
            binders = null,
        ).value

    val tablesCount =
        driver.executeQuery(
            identifier = null,
            sql = "SELECT count(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';",
            mapper = { cursor ->
                app.cash.sqldelight.db.QueryResult.Value(
                    if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                )
            },
            parameters = 0,
            binders = null,
        ).value

    val schemaVer = OmnixDatabase.Schema.version

    if (currentVer == 0L) {
        if (tablesCount == 0L) {
            // Brand new database
            OmnixDatabase.Schema.create(driver).value
        } else {
            // Legacy database with tables but no user_version set.
            // Assume it is version 1. Migrate it if schemaVer > 1.
            val legacyVer = 1L
            if (legacyVer < schemaVer) {
                OmnixDatabase.Schema.migrate(driver, legacyVer, schemaVer).value
            }
        }
        driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
    } else if (currentVer < schemaVer) {
        OmnixDatabase.Schema.migrate(driver, currentVer, schemaVer).value
        driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
    }

    return Pair(driver, OmnixDatabase(driver))
}

private fun getBackupLocation(prefs: Preferences): String {
    val configured = prefs.get("default_backup_location", "")
    val location =
        if (configured.isNotEmpty()) {
            configured
        } else {
            System.getProperty("user.home") + File.separator + "Documents" +
                File.separator + "Omnix" + File.separator + "Backups"
        }
    val file = File(location)
    if (!file.exists()) {
        file.mkdirs()
    }
    return location
}

private fun getTransferLocation(prefs: Preferences): String {
    val configured = prefs.get("default_transfer_location", "")
    val location =
        if (configured.isNotEmpty()) {
            configured
        } else {
            System.getProperty("user.home") + File.separator + "Documents" +
                File.separator + "Omnix" + File.separator + "Transfers"
        }
    val file = File(location)
    if (!file.exists()) {
        file.mkdirs()
    }
    return location
}

private fun handleExport(
    content: String,
    defaultName: String,
    prefs: Preferences,
): String {
    val transferDir = getTransferLocation(prefs)
    val destFile = File(transferDir, defaultName)
    destFile.writeText(content)
    println("Exported CSV to ${destFile.absolutePath}")
    return destFile.absolutePath
}

private fun handleBackup(prefs: Preferences): String? {
    val backupDir = getBackupLocation(prefs)
    val formatter = DateTimeFormatter.ofPattern("yyyyMMdd.HHmmssSSS")
    val timestamp = LocalDateTime.now().format(formatter)

    val dbDir = getDatabaseWorkspaceDir(prefs)
    val dbName = prefs.get("active_database_name", "omnix.db")
    val nameWithoutExt = dbName.removeSuffix(".db")
    val fileName = "${nameWithoutExt}_backup_$timestamp.db"

    val destFile = File(backupDir, fileName)
    val sourceFile = File(dbDir, dbName)

    if (sourceFile.exists()) {
        sourceFile.copyTo(destFile, overwrite = true)
        println("Database backed up to ${destFile.absolutePath}")
        return destFile.absolutePath
    }

    return null
}

private fun handleRestore(prefs: Preferences): Boolean {
    val dialog = FileDialog(null as Frame?, "Restore Database Backup", FileDialog.LOAD)
    dialog.directory = getBackupLocation(prefs)
    dialog.file = "*.db"
    dialog.isVisible = true

    val selectedDir = dialog.directory
    val selectedFile = dialog.file

    if (selectedDir != null && selectedFile != null) {
        val sourceFile = File(selectedDir, selectedFile)
        val dbDir = getDatabaseWorkspaceDir(prefs)
        val dbName = prefs.get("active_database_name", "omnix.db")
        val destFile = File(dbDir, dbName)
        if (sourceFile.exists()) {
            sourceFile.copyTo(destFile, overwrite = true)
            println("Database restored from ${sourceFile.absolutePath}")
            return true
        }
    }
    return false
}

private fun handleDirectorySelection(
    title: String,
    currentDir: String,
    onSelected: (String) -> Unit,
) {
    val fileChooser =
        JFileChooser(currentDir).apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            dialogTitle = title
        }
    val result = fileChooser.showOpenDialog(null)
    if (result == JFileChooser.APPROVE_OPTION) {
        onSelected(fileChooser.selectedFile.absolutePath)
    }
}

private fun handleFileSelection(
    title: String,
    currentDir: String,
    onSelected: (String) -> Unit,
) {
    val fileChooser =
        JFileChooser(currentDir).apply {
            fileSelectionMode = JFileChooser.FILES_ONLY
            dialogTitle = title
        }
    val result = fileChooser.showOpenDialog(null)
    if (result == JFileChooser.APPROVE_OPTION) {
        onSelected(fileChooser.selectedFile.absolutePath)
    }
}

private fun createPlatformModule(
    driver: app.cash.sqldelight.db.SqlDriver,
    database: org.edranor.omnix.database.OmnixDatabase,
) = org.koin.dsl.module {
    single<app.cash.sqldelight.db.SqlDriver> { driver }
    single { database }
    single<com.russhwolf.settings.Settings> {
        com.russhwolf.settings.PreferencesSettings(Preferences.userRoot().node("omnix_settings"))
    }
    single<org.edranor.omnix.core.utils.TemplateEngine> { org.edranor.omnix.core.utils.PebbleTemplateEngine() }
}

private fun saveWindowState(
    prefs: Preferences,
    windowState: androidx.compose.ui.window.WindowState,
) {
    prefs.putFloat("width", windowState.size.width.value)
    prefs.putFloat("height", windowState.size.height.value)
    if (windowState.position is WindowPosition.Absolute) {
        val absPos = windowState.position as WindowPosition.Absolute
        prefs.putFloat("x", absPos.x.value)
        prefs.putFloat("y", absPos.y.value)
    }
}

fun main() {
    try {
        javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName())
    } catch (e: Exception) {
        // Ignore
    }
    application {
        val appSettingsPrefs = Preferences.userRoot().node("omnix_settings")
        var databaseRestartTrigger by remember { mutableStateOf(0) }
        val prefs = Preferences.userRoot().node("omnix_window")

        val savedWidth = prefs.getFloat("width", DEFAULT_WINDOW_WIDTH)
        val savedHeight = prefs.getFloat("height", DEFAULT_WINDOW_HEIGHT)
        val savedX = prefs.getFloat("x", Float.NaN)
        val savedY = prefs.getFloat("y", Float.NaN)

        val initialSize = DpSize(savedWidth.dp, savedHeight.dp)
        val initialPosition =
            if (savedX.isNaN() || savedY.isNaN()) {
                WindowPosition.PlatformDefault
            } else {
                WindowPosition(savedX.dp, savedY.dp)
            }

        val windowState =
            rememberWindowState(
                size = initialSize,
                position = initialPosition,
            )

        Window(
            onCloseRequest = {
                saveWindowState(prefs, windowState)
                exitApplication()
            },
            state = windowState,
            title = "Omnix Collect",
        ) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                // Workaround for Compose Desktop Linux clipping bug on initial launch
                val currentWidth = window.width
                val currentHeight = window.height
                window.setSize(currentWidth, currentHeight + 1)
                @Suppress("MagicNumber")
                kotlinx.coroutines.delay(50)
                window.setSize(currentWidth, currentHeight)
            }

            var restoreComplete by remember { mutableStateOf(false) }
            var databaseSwitched by remember { mutableStateOf<String?>(null) }

            var bulkImportFiles by remember { mutableStateOf<List<java.io.File>?>(null) }

            androidx.compose.runtime.key(databaseRestartTrigger) {
                val (driver, database) = remember(databaseRestartTrigger) { initDatabase(appSettingsPrefs) }
                val platformModule = remember(databaseRestartTrigger) { createPlatformModule(driver, database) }
                val scope = rememberCoroutineScope()
                var importedCount by remember { mutableStateOf<Int?>(null) }
                var settingsToImport by remember { mutableStateOf<Map<String, String>?>(null) }
                var pendingRestart by remember { mutableStateOf(false) }
                val databaseSettingsRepo =
                    remember(databaseRestartTrigger) {
                        org.edranor.omnix.data.repository.DatabaseSettingsRepository(database)
                    }
                var backupPath by remember { mutableStateOf<String?>(null) }
                var exportedPath by remember { mutableStateOf<String?>(null) }
                var showSwitchDatabaseDialog by remember { mutableStateOf(false) }
                var showDeleteDatabaseDialog by remember { mutableStateOf(false) }
                var showDeleteDataFileDialog by remember { mutableStateOf(false) }
                var fileRefreshTrigger by remember { mutableStateOf(0) }
                var dbFilesRefreshTrigger by remember { mutableStateOf(0) }
                var showImportDialog by remember { mutableStateOf(false) }

                val viewModelStore = remember(databaseRestartTrigger) { ViewModelStore() }
                val viewModelStoreOwner =
                    remember(databaseRestartTrigger) {
                        object : ViewModelStoreOwner {
                            override val viewModelStore = viewModelStore
                        }
                    }
                DisposableEffect(databaseRestartTrigger) {
                    onDispose {
                        viewModelStore.clear()
                    }
                }

                CompositionLocalProvider(
                    LocalViewModelStoreOwner provides viewModelStoreOwner,
                ) {
                    App(
                        platformModule = platformModule,
                        onImportRequested = {
                            showImportDialog = true
                            true
                        },
                        onBulkImageImportRequested = {
                            val dialog =
                                java.awt.FileDialog(
                                    window,
                                    "Select ANY image to import its ENTIRE folder",
                                    java.awt.FileDialog.LOAD,
                                )
                            dialog.isMultipleMode = true
                            dialog.isVisible = true

                            val selectedFiles = dialog.files ?: emptyArray()
                            if (selectedFiles.isNotEmpty()) {
                                val imagesToProcess =
                                    if (selectedFiles.size == 1) {
                                        // Workaround for Linux native dialog not supporting folder selection:
                                        // If they pick 1 file, we import the entire parent folder.
                                        selectedFiles.first().parentFile?.listFiles()?.filter {
                                            it.isFile && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")
                                        } ?: emptyList()
                                    } else {
                                        // If they selected multiple specific files, just import those.
                                        selectedFiles.filter {
                                            it.isFile && it.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp")
                                        }
                                    }

                                if (imagesToProcess.isNotEmpty()) {
                                    bulkImportFiles = imagesToProcess
                                }
                            }
                        },
                        onBackupRequested = {
                            javax.swing.SwingUtilities.invokeLater {
                                backupPath = handleBackup(appSettingsPrefs)
                            }
                        },
                        onRestoreRequested = {
                            javax.swing.SwingUtilities.invokeLater {
                                if (handleRestore(appSettingsPrefs)) {
                                    driver.close()
                                    org.koin.core.context.stopKoin()
                                    databaseRestartTrigger++
                                    restoreComplete = true
                                }
                            }
                        },
                        onExportRequested = { content, defaultName ->
                            exportedPath = handleExport(content, defaultName, appSettingsPrefs)
                        },
                        onSwitchDatabaseRequested = {
                            showSwitchDatabaseDialog = true
                        },
                        onDeleteDatabaseRequested = {
                            showDeleteDatabaseDialog = true
                        },
                        onDeleteDataFileRequested = {
                            showDeleteDataFileDialog = true
                        },
                        onExitRequested = {
                            saveWindowState(prefs, windowState)
                            exitApplication()
                        },
                        onSelectDirectory = { title, current, onSelected ->
                            javax.swing.SwingUtilities.invokeLater {
                                handleDirectorySelection(title, current, onSelected)
                            }
                        },
                        onSelectFile = { title, current, onSelected ->
                            javax.swing.SwingUtilities.invokeLater {
                                handleFileSelection(title, current, onSelected)
                            }
                        },
                    )
                }

                val isDark = androidx.compose.foundation.isSystemInDarkTheme()
                val m3Colors = if (isDark) org.edranor.omnix.theme.DarkColors else org.edranor.omnix.theme.LightColors
                val m2Colors =
                    if (isDark) {
                        androidx.compose.material.darkColors(
                            primary = m3Colors.primary,
                            primaryVariant = m3Colors.primaryContainer,
                            secondary = m3Colors.secondary,
                            background = m3Colors.background,
                            surface = m3Colors.surface,
                            onPrimary = m3Colors.onPrimary,
                            onSecondary = m3Colors.onSecondary,
                            onBackground = m3Colors.onBackground,
                            onSurface = m3Colors.onSurface,
                        )
                    } else {
                        androidx.compose.material.lightColors(
                            primary = m3Colors.primary,
                            primaryVariant = m3Colors.primaryContainer,
                            secondary = m3Colors.secondary,
                            background = m3Colors.background,
                            surface = m3Colors.surface,
                            onPrimary = m3Colors.onPrimary,
                            onSecondary = m3Colors.onSecondary,
                            onBackground = m3Colors.onBackground,
                            onSurface = m3Colors.onSurface,
                        )
                    }

                androidx.compose.material3.MaterialTheme(colorScheme = m3Colors) {
                    androidx.compose.material.MaterialTheme(colors = m2Colors) {
                        bulkImportFiles?.let { files ->
                            org.edranor.omnix.ui.BulkImportPreviewDialog(
                                files = files,
                                useCase = org.koin.core.context.GlobalContext.get().get(),
                                onDismiss = { refreshNeeded ->
                                    bulkImportFiles = null
                                    if (refreshNeeded) {
                                        databaseRestartTrigger++
                                    }
                                },
                            )
                        }

                        // Show a popup when import finishes
                        val count = importedCount
                        if (count != null) {
                            InfoDialog(
                                title = "Import Complete",
                                text = "Successfully imported $count items into your collection.",
                                onDismiss = {
                                    importedCount = null
                                },
                            )
                        }

                        // Show a popup when backup finishes
                        val path = backupPath
                        if (path != null) {
                            InfoDialog(
                                title = "Backup Complete",
                                text = "Database has been successfully backed up to:\n\n$path",
                                onDismiss = { backupPath = null },
                            )
                        }

                        // Show a popup when export finishes
                        val ePath = exportedPath
                        if (ePath != null) {
                            InfoDialog(
                                title = "Export Complete",
                                text = "Data has been successfully exported to:\n\n$ePath",
                                onDismiss = { exportedPath = null },
                            )
                        }

                        if (showSwitchDatabaseDialog) {
                            val dbDir = getDatabaseWorkspaceDir(appSettingsPrefs)
                            val currentDb = appSettingsPrefs.get("active_database_name", "omnix.db")
                            val files =
                                remember(dbFilesRefreshTrigger) {
                                    File(dbDir).listFiles { f -> f.extension == "db" }?.map { it.name } ?: emptyList()
                                }

                            SwitchDatabaseDialog(
                                availableDatabases = files,
                                currentDatabase = currentDb,
                                onDismiss = { showSwitchDatabaseDialog = false },
                                onDatabaseSelected = { selectedDb ->
                                    appSettingsPrefs.put("active_database_name", selectedDb)
                                    appSettingsPrefs.flush()
                                    showSwitchDatabaseDialog = false
                                    driver.close()
                                    org.koin.core.context.stopKoin()
                                    databaseRestartTrigger++
                                    databaseSwitched = selectedDb
                                },
                            )
                        }

                        if (showDeleteDatabaseDialog) {
                            val dbDir = getDatabaseWorkspaceDir(appSettingsPrefs)
                            val currentDb = appSettingsPrefs.get("active_database_name", "omnix.db")
                            val files =
                                remember(dbFilesRefreshTrigger) {
                                    File(dbDir).listFiles { f -> f.extension == "db" }?.map { it.name } ?: emptyList()
                                }

                            DeleteDatabaseDialog(
                                availableDatabases = files,
                                currentDatabase = currentDb,
                                onDismiss = { showDeleteDatabaseDialog = false },
                                onDatabaseDeleted = { db ->
                                    val dbFile = File(dbDir, db)
                                    if (dbFile.exists()) {
                                        dbFile.delete()
                                        dbFilesRefreshTrigger++
                                    }
                                    showDeleteDatabaseDialog = false
                                },
                            )
                        }

                        if (showDeleteDataFileDialog) {
                            val transferDir = getTransferLocation(appSettingsPrefs)
                            val files =
                                remember(fileRefreshTrigger) {
                                    File(transferDir).listFiles { f ->
                                        f.extension == "csv" || f.extension == "json"
                                    }?.map { it.name } ?: emptyList()
                                }

                            org.edranor.omnix.ui.DeleteDataFileDialog(
                                availableFiles = files,
                                onDismiss = { showDeleteDataFileDialog = false },
                                onFileDeleted = { file ->
                                    val targetFile = File(transferDir, file)
                                    if (targetFile.exists()) {
                                        targetFile.delete()
                                        fileRefreshTrigger++
                                    }
                                },
                            )
                        }

                        if (showImportDialog) {
                            val transferDir = getTransferLocation(appSettingsPrefs)
                            val files =
                                File(transferDir).listFiles { f ->
                                    f.extension == "csv" || f.extension == "json"
                                }?.map { it.name } ?: emptyList()
                            SelectFileDialog(
                                title = "Select Data File to Import",
                                availableFiles = files,
                                onDismiss = { showImportDialog = false },
                                onFileSelected = { selectedFiles ->
                                    showImportDialog = false
                                    scope.launch(Dispatchers.IO) {
                                        var totalImported = 0
                                        val combinedSettings = mutableMapOf<String, String>()

                                        for (selectedFile in selectedFiles) {
                                            val filePath = File(transferDir, selectedFile).absolutePath
                                            val file = File(filePath)
                                            var result: org.edranor.omnix.importer.ImportResult? = null
                                            if (file.exists()) {
                                                val content = file.readText()
                                                if (file.extension == "json") {
                                                    val importer =
                                                        org.edranor.omnix.importer.OmnixJsonImporter(
                                                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                                                database,
                                                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(
                                                                    null,
                                                                ),
                                                            ),
                                                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                                                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                                                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(
                                                                database,
                                                                driver,
                                                            ),
                                                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                                                        )
                                                    result = importer.importJson(content)
                                                } else if (content.startsWith("Source:Omnix")) {
                                                    val importer =
                                                        org.edranor.omnix.importer.OmnixCsvImporter(
                                                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                                                database,
                                                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(
                                                                    null,
                                                                ),
                                                            ),
                                                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                                                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                                                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(
                                                                database,
                                                                driver,
                                                            ),
                                                            org.edranor.omnix.feature.referencedata.data.DataSourcesRepository(database),
                                                        )
                                                    result = importer.importCsv(content)
                                                } else {
                                                    val importer =
                                                        ColnectImporter(
                                                            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                                                                database,
                                                                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(
                                                                    null,
                                                                ),
                                                            ),
                                                            org.edranor.omnix.feature.catalog.data.PublishersRepository(database),
                                                            org.edranor.omnix.feature.referencedata.data.CountriesRepository(database),
                                                            org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(
                                                                database,
                                                                driver,
                                                            ),
                                                        )
                                                    result = importer.importCsv(content, file.name)
                                                }
                                            }
                                            if (result != null) {
                                                totalImported += result.importedCount
                                                result.settingsToImport?.let { combinedSettings.putAll(it) }
                                            }
                                        }

                                        javax.swing.SwingUtilities.invokeLater {
                                            importedCount = totalImported
                                            if (combinedSettings.isNotEmpty()) {
                                                settingsToImport = combinedSettings
                                            }
                                            pendingRestart = true
                                        }
                                    }
                                },
                            )
                        }

                        val importedSettings = settingsToImport
                        if (importedSettings != null) {
                            org.edranor.omnix.ui.components.ConfirmationDialog(
                                title = "Import Custom Settings?",
                                text = "This file contains custom layouts and rules. Would you like to import them too?",
                                confirmText = "Import Settings",
                                cancelText = "Skip",
                                onConfirm = {
                                    scope.launch(Dispatchers.IO) {
                                        importedSettings.forEach { (key, value) ->
                                            databaseSettingsRepo.upsertSetting(key, value)
                                        }
                                        org.edranor.omnix.data.repository.DatabaseSettingsEventBus.notifySettingsImported()
                                        settingsToImport = null
                                    }
                                },
                                onDismiss = { settingsToImport = null },
                            )
                        }

                        val pathExp = exportedPath
                        if (pathExp != null) {
                            InfoDialog(
                                title = "Export Complete",
                                text = "CSV has been successfully exported to:\n\n$pathExp",
                                onDismiss = { exportedPath = null },
                            )
                        }

                        if (pendingRestart && importedCount == null && settingsToImport == null) {
                            androidx.compose.runtime.LaunchedEffect(Unit) {
                                pendingRestart = false
                                databaseRestartTrigger++
                            }
                        }

                        // Show a popup when restore finishes
                        if (restoreComplete) {
                            InfoDialog(
                                title = "Restore Complete",
                                text = "Database has been restored successfully.",
                                onDismiss = { restoreComplete = false },
                            )
                        }

                        val switched = databaseSwitched
                        if (switched != null) {
                            InfoDialog(
                                title = "Database Switched",
                                text = "Active database is now $switched.",
                                onDismiss = { databaseSwitched = null },
                            )
                        }
                    } // End Material 2 Theme
                } // End Material 3 Theme
            }
        }
    }
}

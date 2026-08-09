@file:Suppress("LongMethod", "CyclomaticComplexMethod", "TooManyFunctions", "MaxLineLength", "FunctionNaming")

package org.edranor.timbrix

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.importer.ColnectImporter
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.prefs.Preferences
import javax.swing.JFileChooser

private const val DEFAULT_WINDOW_WIDTH = 1200f
private const val DEFAULT_WINDOW_HEIGHT = 800f

private fun getDatabaseWorkspaceDir(prefs: Preferences): String {
    val configured = prefs.get("database_workspace_dir", "")
    if (configured.isNotEmpty()) return configured
    return System.getProperty("user.home") + File.separator + "Documents" + File.separator + "Timbrix" + File.separator + "Databases"
}

private fun initDatabase(prefs: Preferences): Pair<app.cash.sqldelight.db.SqlDriver, TimbrixDatabase> {
    val dbDir = getDatabaseWorkspaceDir(prefs)
    File(dbDir).mkdirs()

    val dbName = prefs.get("active_database_name", "timbrix.db")
    val dbFile = File(dbDir, dbName)

    // Legacy migration: if they have a timbrix.db in the working directory, and the new one doesn't exist
    val legacyFile = File("timbrix.db")
    if (dbName == "timbrix.db" && !dbFile.exists() && legacyFile.exists()) {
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

    val schemaVer = TimbrixDatabase.Schema.version

    if (currentVer == 0L) {
        if (tablesCount == 0L) {
            // Brand new database
            TimbrixDatabase.Schema.create(driver)
        } else {
            // Legacy database with tables but no user_version set.
            // Assume it is version 1. Migrate it if schemaVer > 1.
            val legacyVer = 1L
            if (legacyVer < schemaVer) {
                TimbrixDatabase.Schema.migrate(driver, legacyVer, schemaVer)
            }
        }
        driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
    } else if (currentVer < schemaVer) {
        TimbrixDatabase.Schema.migrate(driver, currentVer, schemaVer)
        driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
    }

    return Pair(driver, TimbrixDatabase(driver))
}

private fun handleImport(
    driver: app.cash.sqldelight.db.SqlDriver,
    database: TimbrixDatabase,
    scope: kotlinx.coroutines.CoroutineScope,
    importFilePath: String,
    onImportComplete: (Int) -> Unit,
) {
    scope.launch(Dispatchers.IO) {
        var total = 0
        val file = File(importFilePath)
        if (file.exists()) {
            val content = file.readText()
            if (content.startsWith("Source:Timbrix")) {
                val importer =
                    org.edranor.timbrix.importer.TimbrixCsvImporter(
                        org.edranor.timbrix.feature.referencedata.data.CategoriesRepository(database),
                        org.edranor.timbrix.feature.referencedata.data.CountriesRepository(database),
                        org.edranor.timbrix.feature.catalog.data.PublishersRepository(database),
                        org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                        org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository(database),
                    )
                val result = importer.importCsv(content)
                total = result.importedCount
            } else {
                val importer =
                    ColnectImporter(
                        org.edranor.timbrix.feature.referencedata.data.CategoriesRepository(database),
                        org.edranor.timbrix.feature.catalog.data.PublishersRepository(database),
                        org.edranor.timbrix.feature.referencedata.data.CountriesRepository(database),
                        org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                    )
                val result = importer.importCsv(content, file.name)
                total = result.importedCount
            }
        }
        onImportComplete(total)
    }
}

private fun getBackupLocation(prefs: Preferences): String {
    val configured = prefs.get("default_backup_location", "")
    val location =
        if (configured.isNotEmpty()) {
            configured
        } else {
            System.getProperty("user.home") + File.separator + "Documents" +
                File.separator + "Timbrix" + File.separator + "Backups"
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
                File.separator + "Timbrix" + File.separator + "Transfers"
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
    val dbName = prefs.get("active_database_name", "timbrix.db")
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
        val dbName = prefs.get("active_database_name", "timbrix.db")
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
    currentDir: String,
    onSelected: (String) -> Unit,
) {
    val fileChooser =
        JFileChooser(currentDir).apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            dialogTitle = "Select Default Backup Location"
        }
    val result = fileChooser.showOpenDialog(null)
    if (result == JFileChooser.APPROVE_OPTION) {
        onSelected(fileChooser.selectedFile.absolutePath)
    }
}

private fun createPlatformModule(
    driver: app.cash.sqldelight.db.SqlDriver,
    database: org.edranor.timbrix.database.TimbrixDatabase,
) = org.koin.dsl.module {
    single<app.cash.sqldelight.db.SqlDriver> { driver }
    single { database }
    single<com.russhwolf.settings.Settings> {
        com.russhwolf.settings.PreferencesSettings(Preferences.userRoot().node("timbrix_settings"))
    }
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

fun main() =
    application {
        val appSettingsPrefs = Preferences.userRoot().node("timbrix_settings")
        var databaseRestartTrigger by remember { mutableStateOf(0) }
        val prefs = Preferences.userRoot().node("timbrix_window")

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
            title = "Timbrix Collectibles",
        ) {
            var restoreComplete by remember { mutableStateOf(false) }
            var databaseSwitched by remember { mutableStateOf<String?>(null) }

            androidx.compose.runtime.key(databaseRestartTrigger) {
                val (driver, database) = remember(databaseRestartTrigger) { initDatabase(appSettingsPrefs) }
                val platformModule = remember(databaseRestartTrigger) { createPlatformModule(driver, database) }
                val scope = rememberCoroutineScope()
                var importedCount by remember { mutableStateOf<Int?>(null) }
                var backupPath by remember { mutableStateOf<String?>(null) }
                var exportedPath by remember { mutableStateOf<String?>(null) }
                var showSwitchDatabaseDialog by remember { mutableStateOf(false) }
                var showDeleteDatabaseDialog by remember { mutableStateOf(false) }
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
                        onExportCsvRequested = { content, defaultName ->
                            exportedPath = handleExport(content, defaultName, appSettingsPrefs)
                        },
                        onSwitchDatabaseRequested = {
                            showSwitchDatabaseDialog = true
                        },
                        onDeleteDatabaseRequested = {
                            showDeleteDatabaseDialog = true
                        },
                        onSelectDirectory = { current, onSelected ->
                            javax.swing.SwingUtilities.invokeLater {
                                handleDirectorySelection(current, onSelected)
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
                        onDismiss = { importedCount = null }
                    )
                }

                // Show a popup when backup finishes
                val path = backupPath
                if (path != null) {
                    InfoDialog(
                        title = "Backup Complete",
                        text = "Database has been successfully backed up to:\n\n$path",
                        onDismiss = { backupPath = null }
                    )
                }

                if (showSwitchDatabaseDialog) {
                    val dbDir = getDatabaseWorkspaceDir(appSettingsPrefs)
                    val currentDb = appSettingsPrefs.get("active_database_name", "timbrix.db")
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
                            showSwitchDatabaseDialog = false
                            driver.close()
                            org.koin.core.context.stopKoin()
                            databaseRestartTrigger++
                            databaseSwitched = selectedDb
                        }
                    )
                }

                if (showDeleteDatabaseDialog) {
                    val dbDir = getDatabaseWorkspaceDir(appSettingsPrefs)
                    val currentDb = appSettingsPrefs.get("active_database_name", "timbrix.db")
                    val files =
                        remember(dbFilesRefreshTrigger) {
                            File(dbDir).listFiles { f -> f.extension == "db" }?.map { it.name } ?: emptyList()
                        }

                    DeleteDatabaseDialog(
                        availableDatabases = files,
                        currentDatabase = currentDb,
                        onDismiss = { showDeleteDatabaseDialog = false },
                        onDatabaseDeleted = { dbToDelete ->
                            val file = File(dbDir, dbToDelete)
                            if (file.exists()) {
                                file.delete()
                                dbFilesRefreshTrigger++
                            }
                        }
                    )
                }

                if (showImportDialog) {
                    val transferDir = getTransferLocation(appSettingsPrefs)
                    val files = File(transferDir).listFiles { f -> f.extension == "csv" }?.map { it.name } ?: emptyList()
                    SelectFileDialog(
                        title = "Select CSV File to Import",
                        availableFiles = files,
                        onDismiss = { showImportDialog = false },
                        onFileSelected = { selectedFile ->
                            showImportDialog = false
                            val filePath = File(transferDir, selectedFile).absolutePath
                            handleImport(driver, database, scope, filePath) { total ->
                                importedCount = total
                            }
                        },
                    )
                }

                val pathExp = exportedPath
                if (pathExp != null) {
                    InfoDialog(
                        title = "Export Complete",
                        text = "CSV has been successfully exported to:\n\n$pathExp",
                        onDismiss = { exportedPath = null }
                    )
                }
            }

            // Show a popup when restore finishes
            if (restoreComplete) {
                InfoDialog(
                    title = "Restore Complete",
                    text = "Database has been restored successfully.",
                    onDismiss = { restoreComplete = false }
                )
            }

            val switched = databaseSwitched
            if (switched != null) {
                InfoDialog(
                    title = "Database Switched",
                    text = "Active database is now $switched.",
                    onDismiss = { databaseSwitched = null }
                )
            }
        }
    }

@Composable
private fun SwitchDatabaseDialog(
    availableDatabases: List<String>,
    currentDatabase: String,
    onDismiss: () -> Unit,
    onDatabaseSelected: (String) -> Unit
) {
    var isCreatingNew by remember { mutableStateOf(false) }
    var newDbName by remember { mutableStateOf("") }

    Dialog(onCloseRequest = onDismiss, title = "Switch Database") {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!isCreatingNew) {
                Text("Select a database to open:", style = MaterialTheme.typography.h6)
                Spacer(modifier = Modifier.padding(8.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(availableDatabases.size) { index ->
                        val db = availableDatabases[index]
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { onDatabaseSelected(db) },
                            elevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val dbText = buildString {
                                    append(db)
                                    if (db == "timbrix.db") append(" (Default)")
                                    if (db == currentDatabase) append(" (Current)")
                                }
                                Text(
                                    text = dbText,
                                    fontWeight = if (db == currentDatabase || db == "timbrix.db") FontWeight.Bold else null,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { isCreatingNew = true }) { Text("New Database") }
                }
            } else {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                Text("Create New Database", style = MaterialTheme.typography.h6)
                Spacer(modifier = Modifier.padding(8.dp))
                TextField(
                    value = newDbName,
                    onValueChange = { newDbName = it },
                    label = { Text("Database Name") },
                    singleLine = true,
                    modifier =
                        Modifier.fillMaxWidth().focusRequester(focusRequester).onKeyEvent {
                            if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                val finalName = if (newDbName.endsWith(".db")) newDbName else "$newDbName.db"
                                if (finalName.isNotBlank()) {
                                    onDatabaseSelected(finalName)
                                }
                                true
                            } else {
                                false
                            }
                        },
                )
                Spacer(modifier = Modifier.padding(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { isCreatingNew = false }) { Text("Back") }
                    Button(
                        onClick = {
                            val finalName = if (newDbName.endsWith(".db")) newDbName else "$newDbName.db"
                            if (finalName.isNotBlank()) {
                                onDatabaseSelected(finalName)
                            }
                        },
                        enabled = newDbName.isNotBlank(),
                    ) { Text("Create & Switch") }
                }
            }
        }
    }
}

@Suppress("ktlint:standard:function-naming", "FunctionName")
@Composable
private fun SelectFileDialog(
    title: String,
    availableFiles: List<String>,
    onDismiss: () -> Unit,
    onFileSelected: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (availableFiles.isEmpty()) {
                Text("No files found.")
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                ) {
                    items(availableFiles.size) { index ->
                        val file = availableFiles[index]
                        TextButton(
                            onClick = { onFileSelected(file) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(file)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun InfoDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .onKeyEvent {
                        if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                            onDismiss()
                            true
                        } else false
                    }
            ) {
                Text("OK")
            }
        }
    )
}

@Composable
private fun DeleteDatabaseDialog(
    availableDatabases: List<String>,
    currentDatabase: String,
    onDismiss: () -> Unit,
    onDatabaseDeleted: (String) -> Unit,
) {
    var dbToDelete by remember { mutableStateOf<String?>(null) }
    var confirmDbName by remember { mutableStateOf("") }

    Dialog(onCloseRequest = onDismiss, title = "Delete Database") {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Select a database to delete:", style = MaterialTheme.typography.h6)
            Spacer(modifier = Modifier.padding(8.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(availableDatabases.size) { index ->
                    val db = availableDatabases[index]
                    Card(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        elevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val dbText = buildString {
                                append(db)
                                if (db == "timbrix.db") append(" (Default)")
                                if (db == currentDatabase) append(" (Current)")
                            }
                            Text(
                                text = dbText,
                                fontWeight = if (db == currentDatabase || db == "timbrix.db") FontWeight.Bold else null,
                                modifier = Modifier.weight(1f),
                            )
                            if (db != currentDatabase && db != "timbrix.db") {
                                androidx.compose.material.TextButton(onClick = { 
                                    dbToDelete = db 
                                    confirmDbName = ""
                                }) {
                                    androidx.compose.material.Text(
                                        "Delete",
                                        color = androidx.compose.ui.graphics.Color.Red,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (dbToDelete != null) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(dbToDelete) {
                    focusRequester.requestFocus()
                }
                AlertDialog(
                    onDismissRequest = { dbToDelete = null },
                    title = { Text("Delete Database") },
                    text = {
                        Column {
                            Text("Are you sure you want to delete '$dbToDelete'? This cannot be undone.")
                            Spacer(modifier = Modifier.padding(8.dp))
                            Text("Please type '$dbToDelete' to confirm.")
                            Spacer(modifier = Modifier.padding(4.dp))
                            TextField(
                                value = confirmDbName,
                                onValueChange = { confirmDbName = it },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .onKeyEvent {
                                        if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                            if (confirmDbName == dbToDelete) {
                                                dbToDelete?.let { db -> onDatabaseDeleted(db) }
                                                dbToDelete = null
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                dbToDelete?.let { onDatabaseDeleted(it) }
                                dbToDelete = null
                            },
                            enabled = confirmDbName == dbToDelete,
                            colors =
                                androidx.compose.material.ButtonDefaults.buttonColors(
                                    backgroundColor = androidx.compose.ui.graphics.Color.Red,
                                ),
                        ) {
                            Text("Delete", color = androidx.compose.ui.graphics.Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { dbToDelete = null }) { Text("Cancel") }
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    }
}

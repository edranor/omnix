package org.edranor.timbrix

import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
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

private fun initDatabase(): Pair<app.cash.sqldelight.db.SqlDriver, TimbrixDatabase> {
    val dbFile = File("timbrix.db")
    val isNewDb = !dbFile.exists() || dbFile.length() == 0L
    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")

    if (isNewDb) {
        TimbrixDatabase.Schema.create(driver)
    }

    return Pair(driver, TimbrixDatabase(driver))
}

private fun handleImport(
    driver: app.cash.sqldelight.db.SqlDriver,
    database: TimbrixDatabase,
    scope: kotlinx.coroutines.CoroutineScope,
    onImportComplete: (Int) -> Unit,
): Boolean {
    val dialog = FileDialog(null as Frame?, "Select Colnect CSV Files", FileDialog.LOAD)
    dialog.isMultipleMode = true
    dialog.file = "*.csv"
    dialog.isVisible = true

    val selectedFiles = dialog.files

    if (selectedFiles.isNotEmpty()) {
        scope.launch(Dispatchers.IO) {
            val importer =
                ColnectImporter(
                    org.edranor.timbrix.feature.referencedata.data.CategoriesRepository(database),
                    org.edranor.timbrix.feature.catalog.data.PublishersRepository(database),
                    org.edranor.timbrix.feature.referencedata.data.CountriesRepository(database),
                    org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository(database, driver),
                )
            var total = 0
            selectedFiles.forEach { file ->
                println("Importing ${file.name} from UI...")
                val result = importer.importCsv(file.readText(), file.name)
                total += result.importedCount
                if (result.errors.isNotEmpty()) {
                    println("Errors for ${file.name}:")
                    result.errors.forEach { println(" - $it") }
                }
            }
            println("UI Import Complete! Total: $total")
            onImportComplete(total)
        }
        return true
    }
    return false
}

private fun getBackupLocation(prefs: Preferences): String {
    val configured = prefs.get("default_backup_location", "")
    val location = if (configured.isNotEmpty()) configured else System.getProperty("user.home") + File.separator + "Documents"
    val file = File(location)
    if (!file.exists()) {
        file.mkdirs()
    }
    return location
}

private fun handleBackup(prefs: Preferences): Boolean {
    val dialog = FileDialog(null as Frame?, "Save Database Backup", FileDialog.SAVE)
    dialog.directory = getBackupLocation(prefs)

    val formatter = DateTimeFormatter.ofPattern("yyyyMMdd.HHmmssSSS")
    val timestamp = LocalDateTime.now().format(formatter)
    dialog.file = "timbrix_backup_$timestamp.db"
    dialog.isVisible = true

    val selectedDir = dialog.directory
    val selectedFile = dialog.file

    if (selectedDir != null && selectedFile != null) {
        val destFile = File(selectedDir, selectedFile)
        val sourceFile = File("timbrix.db")
        if (sourceFile.exists()) {
            sourceFile.copyTo(destFile, overwrite = true)
            println("Database backed up to ${destFile.absolutePath}")
            return true
        }
    }
    return false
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
        val destFile = File("timbrix.db")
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
        val (driver, database) = initDatabase()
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

        val platformModule = createPlatformModule(driver, database)

        Window(
            onCloseRequest = {
                saveWindowState(prefs, windowState)
                exitApplication()
            },
            state = windowState,
            title = "Timbrix Collectibles",
        ) {
            val scope = rememberCoroutineScope()
            var importedCount by remember { mutableStateOf<Int?>(null) }
            var backupComplete by remember { mutableStateOf(false) }
            var restoreComplete by remember { mutableStateOf(false) }

            val appSettingsPrefs = Preferences.userRoot().node("timbrix_settings")

            App(
                platformModule = platformModule,
                onImportRequested = {
                    handleImport(driver, database, scope) { total ->
                        importedCount = total
                    }
                },
                onBackupRequested = {
                    if (handleBackup(appSettingsPrefs)) {
                        backupComplete = true
                    }
                },
                onRestoreRequested = {
                    if (handleRestore(appSettingsPrefs)) {
                        restoreComplete = true
                    }
                },
                onSelectDirectory = { current, onSelected ->
                    handleDirectorySelection(current, onSelected)
                },
            )

            // Show a popup when import finishes
            importedCount?.let { count ->
                AlertDialog(
                    onDismissRequest = { importedCount = null },
                    title = { Text("Import Complete") },
                    text = { Text("Successfully imported $count items into your collection.") },
                    confirmButton = {
                        TextButton(onClick = { importedCount = null }) {
                            Text("OK")
                        }
                    },
                )
            }

            // Show a popup when backup finishes
            if (backupComplete) {
                AlertDialog(
                    onDismissRequest = { backupComplete = false },
                    title = { Text("Backup Complete") },
                    text = { Text("Database has been successfully backed up.") },
                    confirmButton = {
                        TextButton(onClick = { backupComplete = false }) {
                            Text("OK")
                        }
                    },
                )
            }

            // Show a popup when restore finishes
            if (restoreComplete) {
                AlertDialog(
                    onDismissRequest = { restoreComplete = false },
                    title = { Text("Restore Complete") },
                    text = {
                        Text(
                            "Database has been restored successfully.\n\nPlease restart the application to load the restored data.",
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { restoreComplete = false }) {
                            Text("OK")
                        }
                    },
                )
            }
        }
    }

package org.edranor.timbrix

import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.importer.ColnectImporter
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

fun main() =
    application {
        // 1. Initialize SQLite Database for Desktop
        val dbFile = File("timbrix.db")
        val isNewDb = !dbFile.exists() || dbFile.length() == 0L
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")

        if (isNewDb) {
            TimbrixDatabase.Schema.create(driver)
        }
        driver.execute(null, "CREATE TABLE IF NOT EXISTS app_settings (key TEXT PRIMARY KEY, value TEXT NOT NULL);", 0)

        val database = TimbrixDatabase(driver)

        Window(
            onCloseRequest = ::exitApplication,
            title = "Timbrix Collectibles",
        ) {
            val scope = rememberCoroutineScope()
            var importedCount by remember { mutableStateOf<Int?>(null) }

            App(
                database = database,
                onImportRequested = {
                    // Open native file picker dialog
                    val dialog = FileDialog(null as Frame?, "Select Colnect CSV Files", FileDialog.LOAD)
                    dialog.isMultipleMode = true
                    dialog.file = "*.csv"
                    dialog.isVisible = true

                    val selectedFiles = dialog.files

                    if (selectedFiles.isNotEmpty()) {
                        scope.launch(Dispatchers.IO) {
                            val importer = ColnectImporter(database)
                            var total = 0
                            selectedFiles.forEach { file ->
                                println("Importing ${file.name} from UI...")
                                val result = importer.importCsv(file)
                                total += result.importedCount
                                if (result.errors.isNotEmpty()) {
                                    println("Errors for ${file.name}:")
                                    result.errors.forEach { println(" - $it") }
                                }
                            }
                            println("UI Import Complete! Total: $total")
                            importedCount = total
                        }
                    }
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
        }
    }

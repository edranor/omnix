package org.edranor.omnix

import org.edranor.omnix.database.OmnixDatabase
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.prefs.Preferences
import javax.swing.JFileChooser

const val DEFAULT_DATABASE_NAME = "omnix.db"

class AppOrchestrator(
    private val prefs: Preferences,
    private val defaultDatabaseName: String = "omnix.db",
    private val userHomeDir: String = System.getProperty("user.home"),
) {
    private var currentDriver: app.cash.sqldelight.db.SqlDriver? = null

    fun getDatabaseWorkspaceDir(): String {
        val configured = prefs.get("database_workspace_dir", "")
        if (configured.isNotEmpty()) return configured
        return userHomeDir + File.separator + "Documents" + File.separator + "Omnix" + File.separator + "Databases"
    }

    fun initDatabase(): OmnixDatabase {
        val dbDir = getDatabaseWorkspaceDir()
        File(dbDir).mkdirs()

        val dbName = prefs.get("active_database_name", defaultDatabaseName)
        val dbFile = File(dbDir, dbName)

        val legacyFile = File(defaultDatabaseName)
        if (dbName == defaultDatabaseName && !dbFile.exists() && legacyFile.exists()) {
            legacyFile.copyTo(dbFile)
        }

        val koinApp =
            org.koin.core.context.startKoin {
                modules(
                    org.edranor.omnix.di.desktopAppModule,
                    org.koin.dsl.module {
                        single<String>(org.koin.core.qualifier.named("dbPath")) { dbFile.absolutePath }
                        single<java.util.prefs.Preferences> { prefs }
                    },
                )
            }

        currentDriver?.close()
        val driver = koinApp.koin.get<app.cash.sqldelight.db.SqlDriver>()
        currentDriver = driver
        val database = koinApp.koin.get<OmnixDatabase>()
        org.koin.core.context.stopKoin()
        return database
    }

    fun closeDatabase() {
        currentDriver?.close()
        currentDriver = null
    }

    fun createImportOrchestrator(database: OmnixDatabase): ImportOrchestrator {
        return ImportOrchestrator(database, currentDriver!!, getTransferLocation())
    }

    fun getBackupLocation(): String {
        val configured = prefs.get("default_backup_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                userHomeDir + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Backups"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    fun getTransferLocation(): String {
        val configured = prefs.get("default_transfer_location", "")
        val location =
            if (configured.isNotEmpty()) {
                configured
            } else {
                userHomeDir + File.separator + "Documents" +
                    File.separator + "Omnix" + File.separator + "Transfers"
            }
        val file = File(location)
        if (!file.exists()) {
            file.mkdirs()
        }
        return location
    }

    fun handleExport(
        content: String,
        defaultName: String,
    ): String {
        val transferDir = getTransferLocation()
        val destFile = File(transferDir, defaultName)
        destFile.writeText(content)
        println("Exported CSV to ${destFile.absolutePath}")
        return destFile.absolutePath
    }

    fun handleBackup(): String? {
        val backupDir = getBackupLocation()
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd.HHmmssSSS")
        val timestamp = LocalDateTime.now().format(formatter)

        val dbDir = getDatabaseWorkspaceDir()
        val dbName = prefs.get("active_database_name", defaultDatabaseName)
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

    fun handleRestore(): Boolean {
        val dialog = FileDialog(null as Frame?, "Restore Database Backup", FileDialog.LOAD)
        dialog.directory = getBackupLocation()
        dialog.file = "*.db"
        dialog.isVisible = true

        val selectedDir = dialog.directory
        val selectedFile = dialog.file

        if (selectedDir != null && selectedFile != null) {
            val sourceFile = File(selectedDir, selectedFile)
            val dbDir = getDatabaseWorkspaceDir()
            val dbName = prefs.get("active_database_name", defaultDatabaseName)
            val destFile = File(dbDir, dbName)
            if (sourceFile.exists()) {
                sourceFile.copyTo(destFile, overwrite = true)
                println("Database restored from ${sourceFile.absolutePath}")
                return true
            }
        }
        return false
    }

    fun handleDirectorySelection(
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

    fun handleFileSelection(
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

    fun createPlatformModule(database: org.edranor.omnix.database.OmnixDatabase) =
        org.koin.dsl.module {
            single<app.cash.sqldelight.db.SqlDriver> { currentDriver!! }
            single { database }
            single<com.russhwolf.settings.Settings> {
                com.russhwolf.settings.PreferencesSettings(prefs)
            }
            single<org.edranor.omnix.core.utils.TemplateEngine> { org.edranor.omnix.core.utils.PebbleTemplateEngine() }
        }
}
